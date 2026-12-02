package com.arrowclickfx.gui;

import java.util.Map;

/** Central Russian UI strings and concise explanations for every setting. */
public final class RussianLocalization {
    private RussianLocalization() {}

    private static final Map<String, String> LABELS = Map.ofEntries(
        Map.entry("Mod  ", "Мод  "), Map.entry("Visuals  ", "Графика  "),
        Map.entry("Cinematic", "Кинорежим"), Map.entry("Theme  ", "Тема  "),
        Map.entry("Click FX", "Эффекты клика"), Map.entry("UI Motion", "Анимация меню"),
        Map.entry("Glow  ", "Свечение  "), Map.entry("Trail  ", "След  "),
        Map.entry("Clear All FX", "Очистить эффекты"), Map.entry("Swarm  ", "Рой  "),
        Map.entry("Behavior  ", "Поведение  "), Map.entry("Aggression  ", "Режим  "),
        Map.entry("Difficulty  ", "Сложность  "), Map.entry("Cursors  ", "Курсоры  "),
        Map.entry("Style  ", "Стиль  "), Map.entry("Ribbons  ", "Ленты  "),
        Map.entry("Banking  ", "Наклон  "), Map.entry("Laser Web  ", "Лазерная сеть  "),
        Map.entry("Magnet  ", "Магнит  "), Map.entry("Deflector  ", "Защита  "),
        Map.entry("Echo Ghost  ", "Эхо-призрак  "), Map.entry("Replay Echo", "Повторить эхо"),
        Map.entry("Combat  ", "Боевой модуль  "), Map.entry("Priority  ", "Приоритет  "),
        Map.entry("Scan Radius  ", "Радиус обзора  "), Map.entry("Execute  ", "Исполнение  "),
        Map.entry("Chain Kill  ", "Цепочка  "), Map.entry("3D Combo  ", "3D-комбо  "),
        Map.entry("Damage Numbers  ", "Числа урона  "), Map.entry("Radar Pulse", "Импульс радара"),
        Map.entry("Particles  ", "Частицы  "), Map.entry("Shape  ", "Форма  "),
        Map.entry("Physics  ", "Физика  "), Map.entry("Amount  ", "Количество  "),
        Map.entry("Color  ", "Цвет  "), Map.entry("On Click  ", "При клике  "),
        Map.entry("Run Aura  ", "Аура движения  "), Map.entry("On Kill  ", "При событии  "),
        Map.entry("Clear Particles", "Очистить частицы"), Map.entry("Ripple  ", "Рябь  "),
        Map.entry("Ghost Echo  ", "Призрачное эхо  "), Map.entry("Combo System  ", "Комбо-система  "),
        Map.entry("HUD  ", "Интерфейс  "), Map.entry("Max Arrows  ", "Лимит эффектов  "),
        Map.entry("Low FPS Reduce  ", "Снижение нагрузки  "), Map.entry("Audio Reactive  ", "Реакция на звук  "),
        Map.entry("Blueprint Assist  ", "Помощник схем  "), Map.entry("Auto-save  ", "Автосохранение  "),
        Map.entry("Threat alerts  ", "Предупреждения  "), Map.entry("Threat radius  ", "Радиус угрозы  "),
        Map.entry("Custom", "Своя тема"), Map.entry("Preset:", "Тема:"),
        Map.entry("Save interval  ", "Интервал сохранения  "),
        Map.entry("toggle", "переключатель"), Map.entry("cycle", "выбор"), Map.entry("scroll", "регулировка"), Map.entry("run", "действие"),
        Map.entry("Passive", "Пассивный"), Map.entry("Neutral", "Нейтральный"), Map.entry("Defensive", "Защитный"),
        Map.entry("Berserk", "Неистовый"), Map.entry("PvP Hunter", "Охотник PvP"), Map.entry("Aggressive", "Агрессивный"),
        Map.entry("Curious", "Любопытный"), Map.entry("Loyal", "Верный"), Map.entry("Lazy", "Спокойный"),
        Map.entry("Hyperactive", "Активный"), Map.entry("Tactical", "Тактический"),
        Map.entry("Arcade", "Аркадный"), Map.entry("Stamina", "Выносливость"), Map.entry("Hardcore", "Сложный"),
        Map.entry("Celestial Angel", "Небесный ангел"), Map.entry("Neon Cyberpunk", "Неон-киберпанк"),
        Map.entry("Abyssal Void", "Бездна"), Map.entry("Sakura Anime", "Аниме сакура"),
        Map.entry("Retro Arcade", "Ретро-аркада"),
        Map.entry("Shockwave Ripple", "Ударная волна"), Map.entry("Starburst", "Вспышка звезды"),
        Map.entry("Vortex Spiral", "Спираль вихря"), Map.entry("Cyber Lock", "Кибер-замок"),
        Map.entry("Sakura Petals", "Лепестки сакуры"), Map.entry("Lightning", "Молния"),
        Map.entry("Liquid Splash", "Всплеск"), Map.entry("Sacred Geometry", "Священная геометрия"),
        Map.entry("Classic Arrow", "Классическая стрелка"),
        Map.entry("Apple Spring", "Пружина"), Map.entry("Cyber Glitch", "Кибер-сбой"),
        Map.entry("Liquid Morph", "Жидкая трансформация"), Map.entry("Origami Fold", "Оригами"),
        Map.entry("Zen Silk", "Шёлк дзен"),
        Map.entry("Crystal", "Кристалл"), Map.entry("3D Crystal", "3D-кристалл"),
        Map.entry("Anime Cel", "Аниме"), Map.entry("Cyber Wire", "Кибер-сетка"),
        Map.entry("Retro 8-Bit", "Ретро 8-бит"), Map.entry("Spirit Blades", "Клинки духа"),
        Map.entry("Spirit", "Дух"),
        Map.entry("Gravity FX", "Гравитационная аномалия"),
        Map.entry("Tier", "Стадия"),
        Map.entry("Environmental Resonance", "Реакция на окружение")
    );

    public static String translate(String source) {
        if (source == null) return "";
        String result = source;
        for (var entry : LABELS.entrySet()) result = result.replace(entry.getKey(), entry.getValue());
        return result;
    }

    public static String info(String id) {
        return switch (id) {
            case "enabled" -> "Включает или полностью отключает функции мода.";
            case "visuals" -> "Показывает или скрывает визуальные эффекты курсоров.";
            case "cinematic" -> "Включает более плавную кинематографичную подачу эффектов.";
            case "theme" -> "Переключает цветовую тему интерфейса.";
            case "clickfx" -> "Выбирает анимацию, которая появляется при клике.";
            case "uianim" -> "Меняет характер анимации открытия и наведения в меню.";
            case "glow" -> "Добавляет мягкое свечение вокруг визуальных элементов.";
            case "trail" -> "Оставляет за курсорами светящийся след.";
            case "ripple" -> "Включает расходящиеся круговые волны вокруг кликов.";
            case "ghost" -> "Добавляет полупрозрачное эхо предыдущих визуальных движений.";
            case "combo" -> "Считает последовательные клики и включает визуальные эффекты серии.";
            case "maxarr" -> "Ограничивает число одновременно отображаемых эффектов, чтобы контролировать нагрузку.";
            case "swarm" -> "Включает или выключает летающих курсорных помощников.";
            case "behavior" -> "Выбирает характер движения курсорных помощников.";
            case "aggr" -> "Настройка поведения помощников. Не меняет их визуальную модель.";
            case "diff" -> "Меняет интенсивность игровых параметров режима роя.";
            case "count" -> "Задаёт число одновременно отображаемых помощников.";
            case "vstyle" -> "Переключает внешний вид 3D-модели курсора.";
            case "ribbons" -> "Рисует цветные ленты за движущимися курсорами.";
            case "banking" -> "Добавляет наклон модели при поворотах.";
            case "laser" -> "Включает декоративные соединения между помощниками.";
            case "magnet" -> "Включает притяжение предметов и сфер опыта к игроку в одиночном мире.";
            case "deflect" -> "Показывает защитный визуальный импульс рядом с игроком.";
            case "echo" -> "Записывает визуальный след движения для последующего повтора.";
            case "echoplay" -> "Воспроизводит сохранённый визуальный след.";
            case "parts" -> "Включает систему частиц.";
            case "singularityfx" -> "Декоративная фиолетовая аномалия перед игроком. Не притягивает сущности и предметы, не наносит урон.";
            case "environmentfx" -> "Добавляет небольшие цветные частицы рядом с водой, листвой и во время дождя.";
            case "stepaura" -> "Оставляет короткие неоновые следы у ног во время движения.";
            case "riftfx" -> "Добавляет короткий светящийся след при быстром беге. Только визуальный эффект.";
            case "ascension" -> "Выбирает одну из пяти визуальных стадий роя: повышает яркость и выразительность свечения.";
            case "letterbox" -> "Показывает кинематографические полосы сверху и снизу экрана при включённом F8.";
            case "shape" -> "Выбирает геометрию частиц.";
            case "phys" -> "Выбирает поведение частиц в полёте.";
            case "amount" -> "Меняет количество создаваемых частиц.";
            case "pcolor" -> "Выбирает способ окраски частиц.";
            case "pclick" -> "Создаёт частицы при клике мышью.";
            case "paura" -> "Добавляет частицы вокруг активного курсора.";
            case "pkill" -> "Включает частицы для игровых событий.";
            case "hud" -> "Показывает компактную панель состояния мода.";
            case "lowfps" -> "Снижает количество частиц при падении FPS.";
            case "audio" -> "Синхронизирует интенсивность свечения с аудио-реактивным эффектом.";
            case "bridge" -> "Показывает вспомогательные визуальные подсказки для схем.";
            case "autosave" -> "Автоматически сохраняет настройки и точки действий.";
            case "saveinterval" -> "Задаёт интервал автосохранения от 5 до 600 секунд.";
            case "threatwarn" -> "Показывает предупреждение, если враждебный моб находится перед игроком в секторе обзора. Сам радар только предупреждает и не запускает атаку.";
            case "threatdistance" -> "Задаёт дальность поиска предупреждений от 6 до 100 блоков. Проверка выполняется несколько раз в секунду и не управляет персонажем.";
            case "prio", "radius" -> "Определяет приоритет и дальность обнаружения целей. Фактическая дальность удара остаётся обычной для Minecraft.";
            case "combat" -> "В одиночной игре рой по очереди выбирает ближайших враждебных мобов в обычной дистанции удара. Взмах руки игрока не проигрывается.";
            case "chain", "exec", "combo3d", "dmgnum" -> "Настраивает переключение цели и визуальную обратную связь боевого режима.";
            case "pulse" -> "Запускает визуальный импульс радара. Не выполняет действий над игровыми сущностями.";
            case "lift" -> "Разрешает временный подъём с помощью роя. Работает в одиночном мире и не включает творческий полёт.";
            case "liftactivate" -> "Запускает подъём на заданное время, затем автоматически переводит игрока в медленное снижение. СКМ или Shift + ЛКМ назначает клавишу.";
            case "liftduration" -> "Длительность подъёма курсорами.";
            case "glideduration" -> "Время контролируемого снижения после подъёма.";
            case "liftpower" -> "Регулирует скорость подъёма.";
            case "liftcooldown" -> "Пауза перед повторным использованием полёта.";
            case "clutchwater", "clutchweb" -> "Автоклатч срабатывает при падении и использует предмет из хотбара. Для паутины нужна подходящая поверхность для размещения.";
            case "magnetitems", "magnetxp", "magnetradius", "magnetstrength", "magnetnear" -> "Настройки притяжения предметов и сфер опыта в одиночном мире.";
            case "clear", "pclear" -> "Удаляет временные эффекты с экрана.";
            default -> "Настройка меняет соответствующую функцию мода. Наведи курсор и проверь состояние после переключения.";
        };
    }
}
