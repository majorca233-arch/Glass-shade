package com.glassshade;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Плитка: стеклянная подложка, иконка, подписи, состояние вкл/выкл, пружинное нажатие. */
final class Tile extends FrameLayout {
    private final GlassDrawable bg;
    private final int w, h;
    private boolean on;
    private int onFill = 0xF5F5F5F7;
    private int onIcon = 0xFF1C1C1E;
    private int offIcon = 0xFFFFFFFF;
    private IconView icon;
    private TextView title, sub;
    private Runnable onClick;

    Tile(Context c, int shape, int w, int h) {
        super(c);
        this.w = w;
        this.h = h;
        bg = new GlassDrawable(shape);
        setBackground(bg);
        bg.setOn(false, onFill);
    }

    boolean isOn() { return on; }
    void setClick(Runnable r) { onClick = r; }

    /** Цвета включённого состояния. */
    void style(int onFill, int onIconColor, int offIconColor) {
        this.onFill = onFill;
        this.onIcon = onIconColor;
        this.offIcon = offIconColor;
        setOn(on);
    }

    IconView centerIcon(int type, float frac) {
        icon = new IconView(getContext(), type);
        int s = Math.round(Math.min(w, h) * frac);
        LayoutParams lp = new LayoutParams(s, s, Gravity.CENTER);
        addView(icon, lp);
        applyColors();
        return icon;
    }

    void labeled(int iconType, String t, String s) {
        icon = new IconView(getContext(), iconType);
        int is = Math.round(h * 0.46f);
        LayoutParams ilp = new LayoutParams(is, is, Gravity.CENTER_VERTICAL | Gravity.LEFT);
        ilp.leftMargin = Math.round(h * 0.27f);
        addView(icon, ilp);

        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        title = new TextView(getContext());
        title.setTextSize(TypedValue.COMPLEX_UNIT_PX, h * 0.185f);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setIncludeFontPadding(false);
        title.setMaxLines(2);
        title.setText(t);
        box.addView(title);
        if (s != null) {
            sub = new TextView(getContext());
            sub.setTextSize(TypedValue.COMPLEX_UNIT_PX, h * 0.17f);
            sub.setIncludeFontPadding(false);
            sub.setText(s);
            box.addView(sub);
        }
        LayoutParams blp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_VERTICAL | Gravity.LEFT);
        blp.leftMargin = Math.round(h * 0.27f + is + h * 0.14f);
        blp.rightMargin = Math.round(h * 0.1f);
        addView(box, blp);
        applyColors();
    }

    void setTexts(String t, String s) {
        if (title != null && t != null) title.setText(t);
        if (sub != null && s != null) sub.setText(s);
    }

    IconView icon() { return icon; }

    void setOn(boolean v) {
        on = v;
        bg.setOn(v, onFill);
        applyColors();
    }

    private void applyColors() {
        if (icon != null) icon.setColor(on ? onIcon : offIcon);
        if (title != null) title.setTextColor(on ? 0xFF1C1C1E : 0xFFFFFFFF);
        if (sub != null) sub.setTextColor(on ? 0xFF6E6E73 : 0xFFAEAEB2);
    }

    private void release() {
        animate().cancel();
        animate().scaleX(1f).scaleY(1f).setDuration(300).setInterpolator(new OvershootInterpolator(2.4f)).start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (onClick == null) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                animate().cancel();
                animate().scaleX(0.93f).scaleY(0.93f).setDuration(110).start();
                return true;
            case MotionEvent.ACTION_UP: {
                release();
                boolean inside = e.getX() >= 0 && e.getX() <= getWidth() && e.getY() >= 0 && e.getY() <= getHeight();
                if (inside) {
                    try {
                        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                        onClick.run();
                    } catch (Throwable t) {
                        L.e(t);
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                release();
                return true;
            default:
                return true;
        }
    }
}
