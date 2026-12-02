package com.arrowclickfx.ability;

/** Complete, stable identifier set for the five-by-eight ability system. */
public enum SwarmAbility {
    HEAVENLY_BLADE_JUDGMENT("Суд Небесных Клинков","Золотой круг и падающие клинки","⚔",18f),
    CRIMSON_WALTZ("Багровый Вальс","Цепь рывков между врагами","✦",24f),
    HYPER_RAILGUN_LANCE("Копьё Лонгина","Пробивной энергетический выстрел","➤",30f),
    BLADE_TORNADO_BARRAGE("Вихрь Тысячи Порезов","Удерживающий смерч клинков","≋",22f),
    EXECUTIONERS_GUILLOTINE("Режим Палача","Казнь ослабленной цели","♜",28f),
    ARC_CHAIN_LIGHTNING("Цепная Молния Роя","Цепь разрядов по врагам","ϟ",26f),
    ORBITING_PHANTOM_BLADES("Танец Призрачных Клинков","Орбитальные клинки на 8 секунд","✧",25f),
    SWARM_SUPERNOVA("Сверхновая","Взрывная сфера вокруг игрока","✹",35f),

    TELEKINETIC_GIANT_HANDS("Захват Руками Роя","Удерживай R для захвата","✥",5f),
    TELEKINETIC_PALM_FLIGHT("Полёт на Руке Курсоров","Подъём на светящейся ладони","♧",12f),
    HYPER_CUBE_COMPRESSION("Гравитационный Куб","Сжатие области в куб","▣",28f),
    BLOCK_RIP_AND_THROW("Метеоритный Снаряд","Поднять и бросить блок","◆",18f),
    GRAVITY_SLAM("Гравитационный Пресс","Прижать врагов к земле","⬇",20f),
    ZERO_G_FIELD("Нулевая Гравитация","Поле невесомости","◎",24f),
    GRAVITY_SINGULARITY("Гравитационная Сингулярность","Притяжение к точке","◉",32f),
    FORCE_PUSH_WAVE("Отталкивающая Волна","Мощный конусный импульс","➤",16f),

    LONG_REACH_LINK("Пространственный Манипулятор","Дальнее взаимодействие","⌖",7f),
    ORBITAL_ANNIHILATOR_BEAM("Орбитальный Аннигилятор","Непрерывный луч","☼",30f),
    SWARM_DOPPELGANGER("Двойник Роя","Голографический помощник","♙",24f),
    LASER_GRID_CAGE("Лазерная Клетка","Октаэдрическая ловушка","◇",22f),
    CYBER_SKY_BRIDGE("Небесная Тропа","Голографический мост","▤",14f),
    VEIN_DRILL_SWARM("Карьерный Бур","Бур 5 на 5","✣",26f),
    LASER_TRIPWIRE_MINES("Лазерные Растяжки","Парные маяки-ловушки","⌁",20f),
    ECHO_GHOST_REPLAY("Призрачный Повтор","Запись и повтор действий","◌",24f),

    ABSOLUTE_ZERO_STASIS("Абсолютный Нуль","Ледяной стазис","❄",24f),
    CURSOR_METEOR_STRIKE("Метеоритный Дождь","Пятнадцать метеоритов","☄",30f),
    THUNDERSTORM_SMITE("Гнев Перуна","Шесть грозовых разрядов","ϟ",28f),
    SAKURA_PETAL_STORM("Вихрь Сакуры","Лепестковая буря и лечение","❀",20f),
    EARTH_SHATTER_SPIKES("Земляной Вал","Последовательность каменных шипов","♢",22f),
    HORNET_SWARM("Рой Шершней","Облако жалящих курсоров","✺",22f),
    SOLAR_FLARE_PILLAR("Солнечное Затмение","Столб солнечного света","☀",26f),
    THORNY_VINE_SNARE("Корни Природы","Терновый плен","❧",18f),

    DEFLECTOR_AEGIS_DOME("Отражающий Купол","Полусфера защиты","⬡",22f),
    QUANTUM_MIRAGE_SWAP("Квантовый Двойник","Подмена и отвлечение","◇",20f),
    FEATHER_CUSHION("Воздушная Подушка","Безопасное приземление","羽",12f),
    SHADOW_VEIL_STEALTH("Стелс-Сжатие","Теневой режим","◐",18f),
    REPULSION_PULSE("Круговой Отброс","Расширяющееся кольцо","◎",18f),
    VITALITY_COCOON("Регенерирующий Кокон","Восстановление здоровья","♡",24f),
    EMERGENCY_BLINK("Аварийный Телепорт","Мгновенный пространственный сдвиг","✧",20f),
    MIRROR_COUNTER_STRIKE("Контратака Зеркального Щита","Отражение входящего удара","◈",26f);

    public final String title;
    public final String subtitle;
    public final String icon;
    public final float cost;

    SwarmAbility(String title, String subtitle, String icon, float cost) {
        this.title = title;
        this.subtitle = subtitle;
        this.icon = icon;
        this.cost = cost;
    }
}