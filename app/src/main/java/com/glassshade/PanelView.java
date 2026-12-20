package com.glassshade;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Сам пункт управления: сетка 4 колонки, как на вашем скриншоте. */
final class PanelView extends FrameLayout {
    private final ControlCenter host;
    private final Sys sys;
    private final int sw;
    private final FrameLayout content;
    private final View scrim;
    private final float cell, gap, margin, gridTop;
    private final int slop;

    private Tile air, data, wifi, bt, sigS, linkS, globeS, rot, silent, focus, nfc, noise, wallet, torch, battery, dns, music, rec;
    private SliderView bright, vol;
    private TextView carrierTv;
    private IconView playIcon;

    private float downY;
    private boolean dragging;
    private VelocityTracker vt;

    PanelView(Context c, ControlCenter host, Sys sys, int sw, int sh, int statusH) {
        super(c);
        this.host = host;
        this.sys = sys;
        this.sw = sw;
        this.slop = ViewConfiguration.get(c).getScaledTouchSlop();
        margin = sw * 0.111f;
        gap = sw * 0.028f;
        cell = (sw - 2f * margin - 3f * gap) / 4f;
        gridTop = statusH + sw * 0.25f;

        scrim = new View(c);
        scrim.setBackgroundColor(Color.BLACK);
        scrim.setAlpha(0f);
        addView(scrim, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        content = new FrameLayout(c);
        content.setClipChildren(false);
        addView(content, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        content.setPivotX(sw - margin);
        content.setPivotY(0f);
        content.setAlpha(0f);

        build(c, statusH);
        applyProgress(0f);
        sys.onChange = new Runnable() {
            @Override public void run() { refresh(); }
        };
    }

    // ---------- построение ----------
    private static LayoutParams flp(float x, float y, float w, float h) {
        LayoutParams p = new LayoutParams(Math.round(w), Math.round(h));
        p.gravity = Gravity.TOP | Gravity.LEFT;
        p.leftMargin = Math.round(x);
        p.topMargin = Math.round(y);
        return p;
    }

    private Tile tile(int shape, int col, int row, int cs, int rs) {
        float x = margin + col * (cell + gap), y = gridTop + row * (cell + gap);
        float w = cs * cell + (cs - 1) * gap, h = rs * cell + (rs - 1) * gap;
        Tile t = new Tile(getContext(), shape, Math.round(w), Math.round(h));
        content.addView(t, flp(x, y, w, h));
        return t;
    }

    private Tile circleAt(float cx, float cy, float d) {
        Tile t = new Tile(getContext(), GlassDrawable.CIRCLE, Math.round(d), Math.round(d));
        content.addView(t, flp(cx - d / 2f, cy - d / 2f, d, d));
        return t;
    }

    private TextView text(String s, float px, boolean bold, int color) {
        TextView tv = new TextView(getContext());
        tv.setText(s);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
        tv.setTextColor(color);
        tv.setIncludeFontPadding(false);
        if (bold) tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        return tv;
    }

    private void build(Context c, int statusH) {
        final int BLUE = 0xFF0A84FF, ORANGE = 0xFFFF9F0A, RED = 0xFFFF453A, WHITE = 0xFFFFFFFF;

        // --- верхний ряд: «+» и питание ---
        float hd = sw * 0.075f;
        float hy = statusH + sw * 0.045f;
        Tile plus = circleAt(sw * 0.13f, hy + hd / 2f, hd);
        plus.centerIcon(IconView.PLUS, 0.5f);
        plus.setClick(new Runnable() { @Override public void run() { toast("Редактор плиток будет на следующем этапе"); } });
        Tile power = circleAt(sw * 0.87f, hy + hd / 2f, hd);
        power.centerIcon(IconView.POWER, 0.5f);
        power.setClick(new Runnable() { @Override public void run() { toast("Меню питания: зажмите кнопку питания"); } });

        // --- строка статуса ---
        float sy = gridTop - sw * 0.085f;
        IconView sig = new IconView(c, IconView.CELL);
        content.addView(sig, flp(margin * 0.95f, sy, sw * 0.05f, sw * 0.05f));
        carrierTv = text("", sw * 0.044f, true, WHITE);
        FrameLayout.LayoutParams clp = flp(margin * 0.95f + sw * 0.065f, sy + sw * 0.004f, sw * 0.4f, sw * 0.05f);
        content.addView(carrierTv, clp);

        // --- блок связи 2x2 ---
        float bw = 2f * cell + gap, q = bw / 2f;
        float bx = margin, by = gridTop;
        View block = new View(c);
        block.setBackground(new GlassDrawable(GlassDrawable.BLOCK));
        content.addView(block, flp(bx, by, bw, bw));
        float d = q * 0.78f;
        air = circleAt(bx + q * 0.5f, by + q * 0.5f, d);
        air.centerIcon(IconView.AIRPLANE, 0.5f);
        air.style(ORANGE, WHITE, WHITE);
        data = circleAt(bx + q * 1.5f, by + q * 0.5f, d);
        data.centerIcon(IconView.WAVES, 0.55f);
        data.style(BLUE, WHITE, WHITE);
        wifi = circleAt(bx + q * 0.5f, by + q * 1.5f, d);
        wifi.centerIcon(IconView.WIFI, 0.55f);
        wifi.style(BLUE, WHITE, WHITE);
        float ds = q * 0.36f, off = q * 0.215f, ccx = bx + q * 1.5f, ccy = by + q * 1.5f;
        sigS = circleAt(ccx - off, ccy - off, ds);
        sigS.centerIcon(IconView.CELL, 0.55f);
        bt = circleAt(ccx + off, ccy - off, ds);
        bt.centerIcon(IconView.BT, 0.6f);
        bt.style(BLUE, WHITE, WHITE);
        linkS = circleAt(ccx - off, ccy + off, ds);
        linkS.centerIcon(IconView.LINK, 0.55f);
        globeS = circleAt(ccx + off, ccy + off, ds);
        globeS.centerIcon(IconView.GLOBE, 0.55f);

        // --- карточка медиа 2x2 ---
        float mx = margin + 2f * (cell + gap), my = gridTop;
        View media = new View(c);
        media.setBackground(new GlassDrawable(GlassDrawable.BLOCK));
        content.addView(media, flp(mx, my, bw, bw));
        View art = new View(c);
        art.setBackground(new GlassDrawable(GlassDrawable.BLOCK));
        content.addView(art, flp(mx + q * 0.2f, my + q * 0.2f, q * 0.72f, q * 0.72f));
        Tile outp = circleAt(mx + bw - q * 0.2f - q * 0.25f, my + q * 0.2f + q * 0.25f, q * 0.5f);
        outp.centerIcon(IconView.SPEAKER, 0.55f);
        TextView noAudio = text("Нет аудио", cell * 0.2f, true, WHITE);
        content.addView(noAudio, flp(mx + q * 0.2f, my + q * 1.12f, bw - q * 0.4f, cell * 0.25f));
        float cy2 = my + bw - q * 0.36f, isz = q * 0.3f;
        IconView prev = new IconView(c, IconView.PREV);
        content.addView(prev, flp(mx + bw * 0.23f - isz / 2f, cy2 - isz / 2f, isz, isz));
        prev.setOnClickListener(new OnClickListener() { @Override public void onClick(View v) { sys.mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS); } });
        playIcon = new IconView(c, IconView.PLAY);
        content.addView(playIcon, flp(mx + bw * 0.5f - isz * 0.6f, cy2 - isz * 0.6f, isz * 1.2f, isz * 1.2f));
        playIcon.setOnClickListener(new OnClickListener() { @Override public void onClick(View v) { sys.mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); } });
        IconView next = new IconView(c, IconView.NEXT);
        content.addView(next, flp(mx + bw * 0.77f - isz / 2f, cy2 - isz / 2f, isz, isz));
        next.setOnClickListener(new OnClickListener() { @Override public void onClick(View v) { sys.mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT); } });

        // --- ряд 2: поворот, звук, слайдеры ---
        rot = tile(GlassDrawable.CIRCLE, 0, 2, 1, 1);
        rot.centerIcon(IconView.ROTATE, 0.5f);
        rot.style(0xF5F5F5F7, RED, WHITE);
        silent = tile(GlassDrawable.CIRCLE, 1, 2, 1, 1);
        IconView bell = silent.centerIcon(IconView.BELL, 0.5f);
        bell.setSlash(true);
        silent.style(0xF5F5F5F7, RED, WHITE);

        int sliderW = Math.round(cell), sliderH = Math.round(2f * cell + gap);
        bright = new SliderView(c, sliderW, sliderH, IconView.SUN);
        content.addView(bright, flp(margin + 2f * (cell + gap), gridTop + 2f * (cell + gap), sliderW, sliderH));
        bright.setCb(new SliderView.Cb() { @Override public void onValue(float v) { sys.setBrightness(v); } });
        vol = new SliderView(c, sliderW, sliderH, IconView.SPEAKER);
        content.addView(vol, flp(margin + 3f * (cell + gap), gridTop + 2f * (cell + gap), sliderW, sliderH));
        vol.setCb(new SliderView.Cb() { @Override public void onValue(float v) { sys.setVolume(v); } });

        // --- остальные ---
        focus = tile(GlassDrawable.PILL, 0, 3, 2, 1);
        focus.labeled(IconView.MOON, "Фокусирование", null);
        focus.style(0xF5F5F5F7, 0xFF5E5CE6, 0xFF8E8CFF);

        nfc = tile(GlassDrawable.PILL, 0, 4, 2, 1);
        nfc.labeled(IconView.NFC, "NFC", "Вкл.");
        nfc.style(0xF5F5F5F7, BLUE, BLUE);
        noise = tile(GlassDrawable.PILL, 2, 4, 2, 1);
        noise.labeled(IconView.DOT, "Шумоподавление", "Выкл");

        wallet = tile(GlassDrawable.PILL, 0, 5, 2, 1);
        wallet.labeled(IconView.WALLET, "Google Кошелёк", null);
        torch = tile(GlassDrawable.CIRCLE, 2, 5, 1, 1);
        IconView ti = torch.centerIcon(IconView.TORCH, 0.5f);
        ti.setCut(0xFF303036);
        torch.style(0xF5F5F5F7, 0xFF1C1C1E, WHITE);
        battery = tile(GlassDrawable.CIRCLE, 3, 5, 1, 1);
        battery.centerIcon(IconView.BATTERY, 0.55f);
        battery.style(0xF5F5F5F7, 0xFF1C1C1E, 0xFF1C1C1E);
        battery.setOn(true);

        dns = tile(GlassDrawable.PILL, 0, 6, 2, 1);
        dns.labeled(IconView.DOT, "Частный DNS", "Вкл");
        dns.style(0xF5F5F5F7, 0xFF4DA3FF, 0xFF4DA3FF);
        dns.setOn(true);
        music = tile(GlassDrawable.CIRCLE, 2, 6, 1, 1);
        music.centerIcon(IconView.NOTE, 0.5f);
        rec = tile(GlassDrawable.CIRCLE, 3, 6, 1, 1);
        rec.centerIcon(IconView.RECORD, 0.55f);

        // --- действия ---
        air.setClick(toggle(air, new Runnable() { @Override public void run() { sys.setAirplane(!sys.airplane()); } }));
        data.setClick(toggle(data, new Runnable() { @Override public void run() { sys.setData(!sys.dataOn()); } }));
        wifi.setClick(toggle(wifi, new Runnable() { @Override public void run() { sys.setWifi(!sys.wifiOn()); } }));
        bt.setClick(toggle(bt, new Runnable() { @Override public void run() { sys.setBt(!sys.btOn()); } }));
        rot.setClick(toggle(rot, new Runnable() { @Override public void run() { sys.setAutoRotate(!sys.autoRotate()); } }));
        silent.setClick(toggle(silent, new Runnable() { @Override public void run() { sys.setSilent(!sys.silent()); } }));
        focus.setClick(toggle(focus, new Runnable() { @Override public void run() { sys.setDnd(!sys.dnd()); } }));
        nfc.setClick(toggle(nfc, new Runnable() { @Override public void run() { sys.setNfc(!sys.nfc()); } }));
        torch.setClick(toggle(torch, new Runnable() { @Override public void run() { sys.setTorch(!sys.torch()); } }));
        sigS.setClick(settings("android.settings.DATA_ROAMING_SETTINGS"));
        linkS.setClick(settings("android.settings.TETHER_SETTINGS"));
        globeS.setClick(settings("android.settings.WIRELESS_SETTINGS"));
        dns.setClick(settings("android.settings.WIRELESS_SETTINGS"));
        battery.setClick(settings("android.intent.action.POWER_USAGE_SUMMARY"));
        noise.setClick(new Runnable() { @Override public void run() { toast("Нужны подключённые наушники"); } });
        wallet.setClick(new Runnable() {
            @Override public void run() {
                host.closeSoon();
                try {
                    Intent i = getContext().getPackageManager().getLaunchIntentForPackage("com.google.android.apps.walletnfcrel");
                    if (i != null) { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); getContext().startActivity(i); }
                } catch (Throwable t) { L.e(t); }
            }
        });
        music.setClick(settings("android.settings.SOUND_SETTINGS"));
        rec.setClick(new Runnable() { @Override public void run() { toast("Запись экрана будет на следующем этапе"); } });
    }

    private Runnable toggle(final Tile t, final Runnable action) {
        return new Runnable() {
            @Override public void run() {
                t.setOn(!t.isOn());
                action.run();
                postDelayed(new Runnable() { @Override public void run() { refresh(); } }, 700);
            }
        };
    }

    private Runnable settings(final String action) {
        return new Runnable() {
            @Override public void run() {
                host.closeSoon();
                sys.openSettings(action);
            }
        };
    }

    private void toast(String s) {
        try { android.widget.Toast.makeText(getContext(), s, android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable t) { L.e(t); }
    }

    // ---------- состояние ----------
    void refresh() {
        try {
            air.setOn(sys.airplane());
            data.setOn(sys.dataOn());
            wifi.setOn(sys.wifiOn());
            bt.setOn(sys.btOn());
            sigS.setOn(false);
            rot.setOn(!sys.autoRotate());
            silent.setOn(sys.silent());
            focus.setOn(sys.dnd());
            boolean n = sys.nfc();
            nfc.setOn(n);
            nfc.setTexts("NFC", n ? "Вкл." : "Выкл");
            torch.setOn(sys.torch());
            int pct = sys.batteryPct();
            IconView bi = battery.icon();
            if (bi != null) {
                bi.setLevel(pct / 100f);
                bi.setAccent(pct <= 20 ? 0xFFFFCC00 : 0xFF30D158);
            }
            bright.setValue(sys.brightness());
            vol.setValue(sys.volume());
            carrierTv.setText(sys.carrier());
        } catch (Throwable t) {
            L.e(t);
        }
    }

    // ---------- анимация появления ----------
    void applyProgress(float p) {
        float q = Math.max(0f, Math.min(1f, p));
        scrim.setAlpha(q * 0.30f);
        content.setAlpha(Math.min(1f, q * 1.7f));
        float sc = 0.55f + 0.45f * Math.max(0f, p);
        content.setScaleX(sc);
        content.setScaleY(sc);
        content.setTranslationY(-(1f - q) * sw * 0.05f);
    }

    // ---------- жесты закрытия (по пустому месту) ----------
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downY = e.getRawY();
                dragging = false;
                if (vt != null) vt.recycle();
                vt = VelocityTracker.obtain();
                vt.addMovement(e);
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (vt == null) return true;
                vt.addMovement(e);
                float dy = e.getRawY() - downY;
                if (!dragging && dy < -slop * 2) dragging = true;
                if (dragging) host.onPanelDrag(dy);
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                float vy = 0f;
                if (vt != null) {
                    vt.addMovement(e);
                    vt.computeCurrentVelocity(1000);
                    vy = vt.getYVelocity();
                    vt.recycle();
                    vt = null;
                }
                if (dragging) host.onPanelRelease(vy);
                else if (e.getActionMasked() == MotionEvent.ACTION_UP) host.close();
                dragging = false;
                return true;
            }
            default:
                return true;
        }
    }
}
