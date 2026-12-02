package com.arrowclickfx.swarm;

import com.arrowclickfx.audio.AudioReactiveEngine;
import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.combat.SmartKillEngine;
import com.arrowclickfx.config.ModConfig;
import com.arrowclickfx.particle.CustomParticleEngine;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Autonomous cursor swarm: orbits the player, attacks, mines, bridges.
 * World interactions only in singleplayer (or when onlySingleplayer is off).
 */
public final class CursorSwarmManager {

    public static final int MAX_AGENTS = 250;

    private static final double[] x = new double[MAX_AGENTS];
    private static final double[] y = new double[MAX_AGENTS];
    private static final double[] z = new double[MAX_AGENTS];
    private static final double[] vx = new double[MAX_AGENTS];
    private static final double[] vy = new double[MAX_AGENTS];
    private static final double[] vz = new double[MAX_AGENTS];
    private static final float[] phase = new float[MAX_AGENTS];
    private static final float[] size = new float[MAX_AGENTS];
    private static final int[] color = new int[MAX_AGENTS];
    private static final byte[] state = new byte[MAX_AGENTS]; // 0 orbit, 1 dive, 2 mine, 3 place

    private static int alive = 0;
    private static final Random RND = new Random();
    private static final List<LivingEntity> attackQueue = new ArrayList<>();
    private static int attackQueueCooldown;
    private static boolean defenseFocus;
    private static boolean initialized = false;

    private static Entity focusTarget = null;
    private static boolean manualFocusTarget = false;
    private static boolean manualMiningTarget = false;
    private static long focusUntil = 0;
    private static int attackCooldown = 0;
    private static int lastAttackEntityId = -1;
    private static int mineCooldown = 0;
    private static int mineSearchCooldown = 0;
    private static int placeCooldown = 0;
    private static BlockPos miningPos = null;

    private static boolean remoteActive = false;
    private static Vec3d remoteAnchor = null;

    private static float stamina = 1f;

    private CursorSwarmManager() {}

    public static void initIfNeeded(MinecraftClient client) {
        if (initialized || client.player == null) return;
        spawnAroundPlayer(client, Math.min(MAX_AGENTS, Math.max(8, ArrowClickFXClient.CONFIG.swarmCount)));
        initialized = true;
    }

    public static void reset() {
        alive = 0;
        initialized = false;
        focusTarget = null;
        defenseFocus = false;
        manualFocusTarget = false;
        manualMiningTarget = false;
        attackCooldown = 0;
        lastAttackEntityId = -1;
        miningPos = null;
        mineSearchCooldown = 0;
        remoteActive = false;
        attackQueue.clear();
        attackQueueCooldown = 0;
        stamina = 1f;
    }

    public static float getStamina() { return stamina; }
    public static float getHunger() { return 1f; }
    public static float getMood() { return 1f; }
    public static int getAlive() { return alive; }
    public static boolean isRemoteActive() { return remoteActive; }
    public static Entity getFocusTarget() { return focusTarget; }
    public static BlockPos getMiningTarget() { return miningPos == null ? null : miningPos.toImmutable(); }
    public static boolean isManualMiningTarget() { return manualMiningTarget; }
    public static boolean isManualFocusTarget() { return manualFocusTarget; }

    public static void assignTarget(Entity e) {
        if (e == null || e.isRemoved()) return;
        focusTarget = e;
        manualFocusTarget = true;
        defenseFocus = false;
        focusUntil = Long.MAX_VALUE;
    }

    public static void setFocusTarget(Entity e, long durationMs) {
        focusTarget = e;
        manualFocusTarget = false;
        defenseFocus = false;
        focusUntil = System.currentTimeMillis() + durationMs;
    }

    /** Assign the block or living entity under the crosshair as a persistent swarm task. */
    public static boolean assignCrosshairTarget(MinecraftClient client) {
        if (client == null || client.player == null || client.world == null) return false;
        if (client.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity living && living.isAlive()) {
            focusTarget = living;
            defenseFocus = false;
            manualFocusTarget = true;
            focusUntil = Long.MAX_VALUE;
            return true;
        }
        if (client.crosshairTarget instanceof BlockHitResult hit
                && hit.getType() != net.minecraft.util.hit.HitResult.Type.MISS) {
            BlockPos pos = hit.getBlockPos().toImmutable();
            BlockState block = client.world.getBlockState(pos);
            if (!block.isAir() && block.getHardness(client.world, pos) >= 0
                    && client.world.getBlockEntity(pos) == null
                    && client.player.squaredDistanceTo(Vec3d.ofCenter(pos)) <= 4.25 * 4.25) {
                miningPos = pos;
                manualMiningTarget = true;
                mineSearchCooldown = 0;
                return true;
            }
        }
        return false;
    }

    public static void clearAssignedTarget() {
        if (manualFocusTarget || defenseFocus) focusTarget = null;
        if (manualMiningTarget) miningPos = null;
        defenseFocus = false;
        manualFocusTarget = false;
        manualMiningTarget = false;
    }

    /** Queue one vanilla-reach hit per cooldown against every visible hostile in radar range. */
    public static void commandAttackVisibleTargets(MinecraftClient client) {
        if (client == null || client.player == null || client.world == null
                || client.interactionManager == null || !client.isInSingleplayer()) return;
        attackQueue.clear();
        double radius = Math.max(3.0, Math.min(32.0, ArrowClickFXClient.CONFIG.combatScanRadius));
        Box area = client.player.getBoundingBox().expand(radius);
        List<LivingEntity> visible = client.world.getEntitiesByClass(LivingEntity.class, area,
                entity -> entity != client.player && entity.isAlive() && !entity.isRemoved()
                        && (entity instanceof HostileEntity
                            || (entity instanceof PlayerEntity && ArrowClickFXClient.CONFIG.attackPlayers))
                        && entity.squaredDistanceTo(client.player) <= radius * radius
                        && client.player.canSee(entity));
        visible.sort((a, b) -> Double.compare(a.squaredDistanceTo(client.player),
                b.squaredDistanceTo(client.player)));
        attackQueue.addAll(visible);
        attackQueueCooldown = 0;
    }

    public static void onPlayerAttackedEntity(Entity target) {
        if (target != null) setFocusTarget(target, 3000);
    }

    public static void toggleRemote(MinecraftClient client) {
        if (remoteActive) {
            remoteActive = false;
            remoteAnchor = null;
        } else {
            startRemote(client);
        }
    }

    public static void startRemote(MinecraftClient client) {
        if (client.player == null) return;
        remoteActive = true;
        Vec3d look = client.player.getRotationVec(1f);
        remoteAnchor = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ())
                .add(look.multiply(6.0));
    }

    public static void onPlayerDeath(MinecraftClient client) {
        for (int i = 0; i < alive; i++) {
            vx[i] = (RND.nextFloat() - 0.5f) * 1.2f;
            vy[i] = RND.nextFloat() * 0.8f + 0.2f;
            vz[i] = (RND.nextFloat() - 0.5f) * 1.2f;
            state[i] = 0;
        }
    }

    public static void tick(MinecraftClient client) {
        ModConfig cfg = ArrowClickFXClient.CONFIG;
        if (!cfg.swarmEnabled || client.player == null || client.world == null) return;

        SwarmEvolutionSystem.setCreativeStage(cfg.swarmCreativeStage);
        SwarmEvolutionSystem.tick(client);
        initIfNeeded(client);
        if (alive <= 0) {
            spawnAroundPlayer(client, Math.min(MAX_AGENTS, Math.max(8, cfg.swarmCount)));
        }

        // Resync count if user changed slider
        int want = Math.min(MAX_AGENTS, Math.max(1, cfg.swarmCount));
        if (want != alive) {
            spawnAroundPlayer(client, want);
        }

        PlayerEntity player = client.player;
        World world = client.world;
        boolean canInteract = client.isInSingleplayer();

        if (attackQueueCooldown > 0) attackQueueCooldown--;
        if (canInteract && attackQueueCooldown <= 0 && !attackQueue.isEmpty()) {
            LivingEntity next = attackQueue.remove(0);
            if (next != null && next.isAlive() && !next.isRemoved()
                    && player.canSee(next)) {
                doAttack(client, next);
                attackQueueCooldown = 4;
            }
        }

        if (focusTarget != null && (focusTarget.isRemoved() || !focusTarget.isAlive())) {
            SwarmEvolutionSystem.recordKill(client);
        }
        if (focusTarget != null && (focusTarget.isRemoved() || !focusTarget.isAlive()
                || (!manualFocusTarget && System.currentTimeMillis() > focusUntil)
                || focusTarget.squaredDistanceTo(player) > (double) Math.max(6f, cfg.combatScanRadius) * Math.max(6f, cfg.combatScanRadius))) {
            focusTarget = null;
            manualFocusTarget = false;
            defenseFocus = false;
        }

        // Defensive response: prioritize a hostile that is actively targeting the player.
        if (!manualFocusTarget && cfg.swarmDefendPlayer) {
            LivingEntity aggressor = findHostileTargetingPlayer(world, player, cfg.combatScanRadius);
            if (aggressor != null) {
                focusTarget = aggressor;
                defenseFocus = true;
                focusUntil = System.currentTimeMillis() + 1800;
            }
        }

        // Auto-acquire target: nearest hostile in range
        if (focusTarget == null && cfg.combatEnabled && !cfg.swarmManualOrdersOnly && cfg.swarmAutoAttack) {
            focusTarget = findNearestHostile(world, player, cfg.combatScanRadius);
            if (focusTarget != null) focusUntil = System.currentTimeMillis() + 2500;
        }

        // Cursor attacks rotate across nearby visible hostiles.
        // Vanilla reach and the integrated server still validate every hit.
        if (attackCooldown > 0) attackCooldown--;
        if (canInteract && cfg.combatEnabled && (manualFocusTarget || defenseFocus || !cfg.swarmManualOrdersOnly && cfg.swarmAutoAttack) && attackCooldown <= 0
                && player.getAttackCooldownProgress(0.5f) >= 0.90f
                && (!Boolean.TRUE.equals(cfg.combatCriticalAssist) || player.isOnGround()
                    || SmartKillEngine.canCrit(player))) {
            LivingEntity nextTarget;
            if (manualFocusTarget || defenseFocus) {
                // Keep the selected or player-threatening mob as the only target.
                // The swarm waits until vanilla attack reach/line-of-sight is valid;
                // it must not silently switch to a different nearby hostile.
                double commandRange = Math.max(3.0, Math.min(32.0, cfg.combatScanRadius));
                nextTarget = focusTarget instanceof LivingEntity assigned && assigned.isAlive()
                        && assigned.squaredDistanceTo(player) <= commandRange * commandRange
                        && player.canSee(assigned) ? assigned : null;
            } else {
                nextTarget = findNextAttackableHostile(world, player);
            }
            if (nextTarget != null) {
                focusTarget = nextTarget;
                focusUntil = System.currentTimeMillis() + 1200;
                doAttack(client, nextTarget);
                lastAttackEntityId = nextTarget.getId();
                attackCooldown = 10;
            }
        }

        // Mining is independent from target acquisition: nearby mobs no longer
        // permanently suspend the mining worker. Keep the break-progress call
        // on consecutive ticks, as required by vanilla block breaking.
        if (canInteract && cfg.swarmMiningEnabled && (manualMiningTarget || !cfg.swarmManualOrdersOnly && cfg.swarmAutoMine)
                && mineCooldown <= 0 && !client.options.attackKey.isPressed()) {
            tryMine(client, player, world, cfg);
            mineCooldown = 0;
        } else if (mineCooldown > 0) {
            mineCooldown--;
        }

        stamina = MathHelper.clamp(stamina + 0.01f, 0.2f, 1f);

        // Orbit motion around PLAYER body (not crosshair)
        double px = player.getX();
        double py = player.getY() + 1.0;
        double pz = player.getZ();
        float t = (System.currentTimeMillis() % 100000) / 1000f;
        float countFactor = 1f + Math.min(0.55f, Math.max(0, alive - 1) * 0.012f);
        float speed = 0.65f * cfg.swarmSpeed * stamina * countFactor;
        double orbitR = cfg.swarmOrbitRadius * (cfg.swarmCompactMode ? 0.72 : 1.0) + (player.isSprinting() ? 0.18 : 0) + AudioReactiveEngine.orbitScale() * 0.10;

        // Resolve player-facing formation once per tick, not once per cursor.
        // This removes hundreds of identical vector/enum calculations at high counts.
        Vec3d look = player.getRotationVec(1f);
        double flatLength = Math.sqrt(look.x * look.x + look.z * look.z);
        double fx = flatLength < 1.0e-4 ? 0 : look.x / flatLength;
        double fz = flatLength < 1.0e-4 ? 1 : look.z / flatLength;
        double sideX = -fz;
        double sideZ = fx;
        com.arrowclickfx.swarm.SwarmFormation formation = cfg.swarmFollowBehind
                ? com.arrowclickfx.swarm.SwarmFormation.FOLLOW
                : (cfg.swarmFormation == null ? com.arrowclickfx.swarm.SwarmFormation.ORBIT : cfg.swarmFormation);
        if (formation == com.arrowclickfx.swarm.SwarmFormation.ADAPTIVE) {
            if (player.isTouchingWater()) formation = com.arrowclickfx.swarm.SwarmFormation.HELIX;
            else if (player.getVelocity().y < -0.12) formation = com.arrowclickfx.swarm.SwarmFormation.V_FORM;
            else if (player.isSprinting()) formation = com.arrowclickfx.swarm.SwarmFormation.LINE;
            else formation = com.arrowclickfx.swarm.SwarmFormation.ORBIT;
        }

        for (int i = 0; i < alive; i++) {
            phase[i] += 0.12f + i * 0.002f;

            double angle = t * (1.4 + Math.min(0.75, Math.max(0, alive - 1) * 0.016))
                    + i * (Math.PI * 2.0 / Math.max(1, alive));
            double layer = (i % 3) * 0.35;
            double ox = Math.cos(angle) * orbitR;
            double oy = Math.sin(angle * 1.7 + i) * 0.45 + layer * 0.25;
            double oz = Math.sin(angle) * orbitR;
            switch (formation) {
                case HELIX -> {
                    oy = -0.42 + (i % 12) * 0.075 + Math.sin(angle * 1.4) * 0.08;
                }
                case LINE -> {
                    double offset = (i - (alive - 1) * 0.5) * 0.24;
                    ox = sideX * offset;
                    oz = sideZ * offset;
                    oy = 0.12 + Math.sin(angle + i * 0.35) * 0.08;
                }
                case V_FORM -> {
                    int row = i / 2 + 1;
                    double wing = (i % 2 == 0 ? 1 : -1) * row * 0.34;
                    ox = -fx * (1.1 + row * 0.22) + sideX * wing;
                    oz = -fz * (1.1 + row * 0.22) + sideZ * wing;
                    oy = 0.18 + (i % 3) * 0.13 + Math.sin(angle * 0.6 + i) * 0.06;
                }
                case WAVE -> {
                    double offset = Math.sin(i * 0.52 + t * 2.2) * orbitR;
                    ox = sideX * offset - fx * (i % 4) * 0.12;
                    oz = sideZ * offset - fz * (i % 4) * 0.12;
                    oy = Math.sin(i * 0.48 + t * 2.8) * 0.42;
                }
                case FOLLOW -> {
                    int row = i / 6;
                    int col = (i % 6) - 2;
                    ox = -fx * (2.0 + row * 0.48) + sideX * col * 0.34;
                    oz = -fz * (2.0 + row * 0.48) + sideZ * col * 0.34;
                    oy = 0.20 + (i % 3) * 0.16 + Math.sin(angle * 0.55 + i) * 0.08;
                }
                default -> { }
            }

            // A stable subset calmly circles the target instead of snapping into
            // its hitbox. The deterministic offsets avoid per-tick random jitter.
            if (focusTarget != null && i % 3 == 0) {
                double targetAngle = i * 2.399963229728653 + t * 0.72;
                double targetRadius = 0.95 + (i % 2) * 0.22;
                ox = focusTarget.getX() - px + Math.cos(targetAngle) * targetRadius;
                oy = focusTarget.getY() + focusTarget.getHeight() * 0.56 - py
                        + Math.sin(targetAngle * 1.7) * 0.16;
                oz = focusTarget.getZ() - pz + Math.sin(targetAngle) * targetRadius;
                state[i] = 1;
                color[i] = 0xFFFF6688;
                size[i] = 0.15f;
            } else if (miningPos != null && (i % 5) == 0) {
                ox = miningPos.getX() + 0.5 - px;
                oy = miningPos.getY() + 0.5 - py;
                oz = miningPos.getZ() + 0.5 - pz;
                state[i] = 2;
                color[i] = 0xFFFFCC44;
                size[i] = 0.14f;
            } else {
                state[i] = 0;
                size[i] = 0.13f;
                color[i] = tint(cfg.accentColor, i);
            }

            double tx = px + ox;
            double ty = py + oy;
            double tz = pz + oz;

            double dx = tx - x[i];
            double dy = ty - y[i];
            double dz = tz - z[i];
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6;

            // Critically damped-ish spring motion: accelerate toward the target,
            // preserve momentum and clamp speed. This removes sharp direction
            // changes and the "teleporting cursor" look without extra objects.
            double playerSpeed = player.getVelocity().length();
            // The previous spring was deliberately slow and made the swarm lag behind
            // when the player sprinted, jumped or changed direction quickly.
            // Stronger response plus a bounded snap-back keeps the formation attached.
            if (dist > 12.0) {
                x[i] = tx;
                y[i] = ty;
                z[i] = tz;
                vx[i] = vy[i] = vz[i] = 0.0;
                continue;
            }
            double response = 0.18 + Math.min(0.12, playerSpeed * 0.035);
            double damping = 0.70 - Math.min(0.08, playerSpeed * 0.018);
            double maxSp = Math.max(0.75, Math.min(13.0, speed * 0.78 + playerSpeed * 2.4))
                    * (state[i] == 1 ? 1.18 : 1.0);
            vx[i] = (vx[i] + dx * response) * damping;
            vy[i] = (vy[i] + dy * response) * damping;
            vz[i] = (vz[i] + dz * response) * damping;
            double velocity = Math.sqrt(vx[i] * vx[i] + vy[i] * vy[i] + vz[i] * vz[i]);
            if (velocity > maxSp) {
                double scale = maxSp / velocity;
                vx[i] *= scale;
                vy[i] *= scale;
                vz[i] *= scale;
            }

            x[i] += vx[i];
            y[i] += vy[i];
            z[i] += vz[i];
        }
        if (cfg.swarmVisualForm == SwarmVisualForm.GHOUL_KAGUNE) SwarmKagunePhysics.tick(client);
        else SwarmKagunePhysics.reset();
    }

    private static int tint(int base, int i) {
        int r = (base >> 16) & 0xFF;
        int g = (base >> 8) & 0xFF;
        int b = base & 0xFF;
        r = Math.min(255, Math.max(40, r + (i * 17) % 50 - 25));
        g = Math.min(255, Math.max(40, g + (i * 13) % 50 - 25));
        b = Math.min(255, Math.max(40, b + (i * 11) % 50 - 25));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static LivingEntity findHostileTargetingPlayer(World world, PlayerEntity player, double radius) {
        Box area = player.getBoundingBox().expand(Math.max(3.0, Math.min(32.0, radius)));
        List<HostileEntity> hostiles = world.getEntitiesByClass(HostileEntity.class, area,
                entity -> entity.isAlive() && !entity.isRemoved()
                        && entity.getTarget() == player
                        && entity.squaredDistanceTo(player) <= radius * radius);
        if (hostiles.isEmpty()) return null;
        hostiles.sort((a, b) -> Double.compare(a.squaredDistanceTo(player), b.squaredDistanceTo(player)));
        return hostiles.get(0);
    }

    private static Entity findNearestHostile(World world, PlayerEntity player, double radius) {
        Box box = player.getBoundingBox().expand(radius);
        List<LivingEntity> list = world.getEntitiesByClass(LivingEntity.class, box,
                e -> e.isAlive() && e != player && (e instanceof HostileEntity
                        || (e instanceof PlayerEntity pe && pe != player)));
        Entity best = null;
        double bestD = Double.MAX_VALUE;
        for (LivingEntity e : list) {
            // Prefer hostiles over players unless attackPlayers
            if (e instanceof PlayerEntity && !ArrowClickFXClient.CONFIG.attackPlayers) continue;
            double d = e.squaredDistanceTo(player);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    private static LivingEntity findNextAttackableHostile(World world, PlayerEntity player) {
        double reach = Math.max(3.0, Math.min(32.0, ArrowClickFXClient.CONFIG.combatScanRadius));
        Box box = player.getBoundingBox().expand(reach);
        List<HostileEntity> targets = world.getEntitiesByClass(HostileEntity.class, box,
                entity -> entity.isAlive() && !entity.isRemoved()
                        && entity.squaredDistanceTo(player) <= reach * reach && player.canSee(entity));
        if (targets.isEmpty()) return null;

        targets.sort((a, b) -> Double.compare(
                a.squaredDistanceTo(player), b.squaredDistanceTo(player)));
        for (HostileEntity target : targets) {
            if (target.getId() > lastAttackEntityId) return target;
        }
        return targets.get(0);
    }

    private static void doAttack(MinecraftClient client, LivingEntity target) {
        if (client.player == null || target == null || !target.isAlive()) return;
        try {
            if (client.isInSingleplayer()) {
                // Cursor hits are executed by the integrated server, not by the
                // player's vanilla 3-block melee reach. This makes the visible
                // swarm actually damage the mob it has selected.
                double attackDamage = client.player.getAttributeValue(
                        net.minecraft.entity.attribute.EntityAttributes.ATTACK_DAMAGE);
                float cooldownScale = client.player.getAttackCooldownProgress(0.5f);
                float damage = (float) Math.max(1.0, attackDamage * Math.max(0.35f, cooldownScale));
                com.arrowclickfx.ability.ServerDamageBridge.damage(
                        client, target.getUuid(), damage, Vec3d.ZERO, 0);
            } else if (client.interactionManager != null) {
                // Remote servers retain normal server-validated vanilla combat.
                client.interactionManager.attackEntity(client.player, target);
            }
            AudioReactiveEngine.bump(0.35f);
            CustomParticleEngine.spawnBurst(target.getX(), target.getY() + target.getHeight() * 0.5,
                    target.getZ(), 6, 0xFFFF3355);
            setFocusTarget(target, 2000);
        } catch (RuntimeException ignored) {
        }
    }

    private static void tryMine(MinecraftClient client, PlayerEntity player, World world, ModConfig cfg) {
        if (client.interactionManager == null || !cfg.swarmMiningEnabled
                || client.options.attackKey.isPressed()) return;
        if (!cfg.canBreakBlocks && !cfg.autoBreak) return;

        BlockPos origin = player.getBlockPos();
        // Vanilla client interaction cannot break blocks outside normal reach.
        // Keep the search close enough that updateBlockBreakingProgress is accepted.
        int radius = Math.max(2, Math.min(4, cfg.swarmMiningRadius));
        int vertical = Math.max(1, Math.min(6, cfg.swarmMiningVerticalRange));
        if (miningPos != null) {
            BlockState current = world.getBlockState(miningPos);
            if (current.isAir()) {
                SwarmEvolutionSystem.recordBlockBreak(client);
                miningPos = null;
                manualMiningTarget = false;
            } else if (current.getHardness(world, miningPos) < 0
                    || (!manualMiningTarget && !matchesMiningFilter(current, cfg))
                    || current.getHardness(world, miningPos) > cfg.swarmMiningMaxHardness
                    || miningPos.getSquaredDistance(origin) > (double) radius * radius) {
                miningPos = null;
                manualMiningTarget = false;
            }
        }

        // Search only when a worker needs a new assignment; keep progress updates cheap.
        if (miningPos == null && !manualMiningTarget) {
            if (mineSearchCooldown > 0) {
                mineSearchCooldown--;
                return;
            }
            BlockPos best = null;
            double bestScore = -Double.MAX_VALUE;

            // Workers search a configurable work area instead of selecting the block under the player.
            for (int dy = -vertical; dy <= vertical; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (distance > radius) continue;
                    if (cfg.swarmMiningAvoidPlayer
                            && Math.sqrt(dx * dx + dz * dz) < cfg.swarmMiningPlayerClearance
                            && dy >= -1 && dy <= 2) continue;

                    BlockPos pos = origin.add(dx, dy, dz);
                    if (player.squaredDistanceTo(Vec3d.ofCenter(pos)) > 4.25 * 4.25) continue;
                    BlockState state = world.getBlockState(pos);
                    if (state.isAir() || state.getHardness(world, pos) < 0) continue;
                    if (state.isOf(Blocks.BEDROCK) || state.isOf(Blocks.BARRIER)
                            || state.isOf(Blocks.END_PORTAL) || state.isOf(Blocks.END_PORTAL_FRAME)) continue;
                    if (world.getBlockEntity(pos) != null) continue;

                    float hardness = state.getHardness(world, pos);
                    if (hardness > cfg.swarmMiningMaxHardness) continue;
                    if (!matchesMiningFilter(state, cfg)) continue;

                    boolean valuable = isValuable(state);
                    double score = (valuable ? 14.0 : 0.0) - distance - hardness * 0.18;
                    if (pos.equals(miningPos)) score += 1.5; // keep the current assignment stable
                    if (score > bestScore) {
                        bestScore = score;
                        best = pos.toImmutable();
                    }
                }
            }
            }

            if (best == null) {
                mineSearchCooldown = 8;
                return;
            }
            miningPos = best;
            mineSearchCooldown = 8;
        }

        BlockPos best = miningPos;
        try {
            // Use the actual visible face, not a hard-coded UP face. The server
            // still validates normal reach and line of sight; inaccessible blocks
            // are released so the worker can choose another candidate.
            Vec3d eye = player.getEyePos();
            Vec3d center = Vec3d.ofCenter(best);
            BlockHitResult visibleHit = world.raycast(new RaycastContext(
                    eye, center, RaycastContext.ShapeType.OUTLINE,
                    RaycastContext.FluidHandling.NONE, player));
            if (!visibleHit.getBlockPos().equals(best)) {
                miningPos = null;
                manualMiningTarget = false;
                mineSearchCooldown = 2;
                return;
            }
            ClientPlayerInteractionManager interaction = client.interactionManager;
            interaction.updateBlockBreakingProgress(best, visibleHit.getSide());
            if (world.getBlockState(best).isAir()) {
                miningPos = null;
                manualMiningTarget = false;
                CustomParticleEngine.spawnBurst(best.getX() + 0.5, best.getY() + 0.5,
                        best.getZ() + 0.5, 8, 0xFFFFCC44);
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean matchesMiningFilter(BlockState state, ModConfig cfg) {
        if (cfg.swarmMineAllBlocks) return true;
        String key = state.getBlock().getTranslationKey().toLowerCase(java.util.Locale.ROOT);
        if (cfg.swarmMineOres && key.contains("ore")) return true;
        if (cfg.swarmMineLogs && (key.contains("log") || key.contains("wood"))) return true;
        if (cfg.swarmMineStone && (key.contains("stone") || key.contains("deepslate")
                || key.contains("netherrack") || key.contains("blackstone"))) return true;
        if (cfg.swarmMineTerrain && (key.contains("dirt") || key.contains("sand")
                || key.contains("gravel") || key.contains("clay"))) return true;
        if (cfg.swarmMineCrops && (key.contains("crop") || key.contains("wheat")
                || key.contains("carrot") || key.contains("potato") || key.contains("beetroot"))) return true;
        return false;
    }

    private static boolean isValuable(BlockState st) {
        String key = st.getBlock().getTranslationKey();
        return key.contains("ore") || key.contains("chest") || key.contains("debris")
                || key.contains("log") || key.contains("crop") || st.isOf(Blocks.GLOWSTONE)
                || st.isOf(Blocks.ANCIENT_DEBRIS);
    }

    private static void tryBridge(MinecraftClient client, PlayerEntity player, World world) {
        if (client.interactionManager == null) return;
        if (placeCooldown > 0) {
            placeCooldown--;
            return;
        }

        // Falling or air below
        boolean need = player.getVelocity().y < -0.25 || (!player.isOnGround() && !player.getAbilities().flying);
        if (!need) return;

        BlockPos under = BlockPos.ofFloored(player.getX(), player.getY() - 0.2, player.getZ());
        if (!world.getBlockState(under).isAir()) return;

        // Find block in hotbar
        int slot = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BlockItem) {
                slot = i;
                break;
            }
        }
        if (slot < 0) return;

        int prev = player.getInventory().getSelectedSlot();
        try {
            player.getInventory().setSelectedSlot(slot);
            BlockPos placeOn = under.down();
            // Prefer placing against a solid neighbour
            Direction face = Direction.UP;
            BlockPos anchor = under;
            for (Direction d : Direction.values()) {
                BlockPos n = under.offset(d);
                if (!world.getBlockState(n).isAir()) {
                    anchor = n;
                    face = d.getOpposite();
                    break;
                }
            }
            // If no neighbour, try placeOn below
            if (world.getBlockState(anchor).isAir()) {
                anchor = under;
                // can't place in pure void without support in survival — still try creative
                if (!player.getAbilities().creativeMode && world.getBlockState(under.down()).isAir()) {
                    player.getInventory().setSelectedSlot(prev);
                    return;
                }
            }

            BlockHitResult hit = new BlockHitResult(
                    Vec3d.ofCenter(anchor),
                    face,
                    anchor,
                    false
            );
            client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hit);
            placeCooldown = 1; // extremely fast
            CustomParticleEngine.spawnBurst(under.getX() + 0.5, under.getY() + 0.5, under.getZ() + 0.5, 4, 0xFF66FFAA);
        } catch (Throwable ignored) {
        } finally {
            player.getInventory().setSelectedSlot(prev);
        }
    }

    private static void spawnAroundPlayer(MinecraftClient client, int count) {
        PlayerEntity p = client.player;
        if (p == null) return;
        int previousAlive = alive;
        alive = Math.min(count, MAX_AGENTS);
        // Preserve existing agent coordinates when the count changes. Only newly
        // added agents are initialized, so moving the count slider cannot teleport
        // the whole swarm back to the player.
        for (int i = previousAlive; i < alive; i++) {
            double angle = i * 2.399963229728653;
            x[i] = p.getX() + Math.cos(angle) * 1.35;
            y[i] = p.getY() + 1.05 + Math.sin(angle * 2) * 0.18;
            z[i] = p.getZ() + Math.sin(angle) * 1.35;
            vx[i] = vy[i] = vz[i] = 0;
            phase[i] = RND.nextFloat() * 6.28f;
            size[i] = 0.13f;
            color[i] = ArrowClickFXClient.CONFIG.accentColor;
            state[i] = 0;
        }
        initialized = true;
    }

    public static int getAgentCount() { return alive; }
    public static void setAgentPosition(int index, Vec3d position) {
        if (index < 0 || index >= alive || position == null) return;
        x[index] = position.x;
        y[index] = position.y;
        z[index] = position.z;
        vx[index] = vy[index] = vz[index] = 0.0;
    }
    public static boolean isMiningAgent(int i) { return i >= 0 && i < alive && state[i] == 2; }
    public static double getX(int i) { return x[i]; }
    public static double getY(int i) { return y[i]; }
    public static double getZ(int i) { return z[i]; }
    public static float getSize(int i) { return size[i] * (ArrowClickFXClient.CONFIG != null ? ArrowClickFXClient.CONFIG.swarmCursorScale : 1f); }
    public static int getColor(int i) { return color[i]; }
    public static float getPhase(int i) { return phase[i]; }
}
