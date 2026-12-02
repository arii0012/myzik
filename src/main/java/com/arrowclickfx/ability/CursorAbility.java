package com.arrowclickfx.ability;

public enum CursorAbility {
    DOMINION("Кольцо Доминиона", "Вращающаяся орбита", "✦", 0.0f),
    SKY_BRIDGE("Небесный мост", "Столб вознесения", "↑", 0.25f),
    METEOR("Метеоритный дождь", "Удар по выбранной точке", "✧", 16.0f),
    SPATIAL_DASH("Пространственный путь", "Сверхзвуковой рывок", "➤", 10.0f),
    TORNADO("Вихревой залп", "Смерч курсоров", "≋", 8.0f),
    DOME("Сфера захвата", "Купол курсоров", "◉", 18.0f),
    GOD_HAND("Рука Бога", "Удерживай R: телекинетический захват", "✥", 5.0f),
    LONG_REACH("Дальняя рука", "Наведение цели на расстоянии", "⌖", 7.0f),
    HAND_FLIGHT("Полёт на ладони", "Подъём на платформе роя", "♧", 12.0f),
    NOVA("Импульс Нова", "Кольцевой удар", "✹", 12.0f),
    GUARDIAN("Страж роя", "Усиленный защитный купол", "⛨", 15.0f);

    public final String title;
    public final String subtitle;
    public final String icon;
    public final float cost;

    CursorAbility(String title, String subtitle, String icon, float cost) {
        this.title = title;
        this.subtitle = subtitle;
        this.icon = icon;
        this.cost = cost;
    }
}
