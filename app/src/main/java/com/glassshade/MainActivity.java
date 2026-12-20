package com.glassshade;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        int p = (int) (20 * getResources().getDisplayMetrics().density);
        tv.setPadding(p, p * 2, p, p);
        tv.setTextSize(16f);
        tv.setText(
                "Glass Shade v0.3\n\n"
                + "Свой пункт управления в стиле iOS.\n\n"
                + "1. LSPosed: включить модуль, область «Интерфейс системы».\n"
                + "2. Перезапустить SystemUI (мягкая перезагрузка).\n"
                + "3. Свайп вниз из правого верхнего угла (зона подсвечена бледной полосой).\n"
                + "4. Левая и центральная часть сверху по-прежнему открывает уведомления Samsung.\n\n"
                + "Настройки лежат в Config.java.");
        ScrollView sv = new ScrollView(this);
        sv.addView(tv);
        setContentView(sv);
    }
}
