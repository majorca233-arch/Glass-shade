package com.glassshade;

/** Настройки. Меняются здесь и пересобираются. */
final class Config {
    private Config() {}

    static final int VERSION_CODE = 3;

    /** Свой пункт управления в стиле iOS. */
    static final boolean ENABLE_CONTROL_CENTER = true;

    /** Подсвечивать зону жеста (правый верх экрана) едва заметной белой полосой. Для проверки, потом выключить. */
    static final boolean DEBUG_STRIP = true;

    /** Ширина зоны жеста справа вверху, доля ширины экрана. */
    static final float STRIP_WIDTH_FRACTION = 0.38f;

    /** Радиус размытия фона за шторкой (пиксели). */
    static final int BLUR_RADIUS = 90;

    /** Типы окон, которые пробуем по очереди (TYPE_SCREENSHOT, TYPE_SYSTEM_ERROR, TYPE_NOTIFICATION_SHADE, TYPE_NAVIGATION_BAR_PANEL). */
    static final int[] WINDOW_TYPES = {2036, 2010, 2040, 2024};

    // ---- старые хуки этапа 1 ----
    static final boolean BLUR_ANIMATOR_INTERPOLATOR = false;
    static final boolean BLUR_EASE_DOBLUR = false;
    static final boolean PROBE = false;
    static final int PROBE_MAX_PER_METHOD = 25;
    static final String[] PROBE_CLASSES = {
            "com.android.systemui.blur.SecQpBlurController",
            "com.android.systemui.shade.SecNotificationPanelViewController",
    };
}
