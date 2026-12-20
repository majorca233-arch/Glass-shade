package com.glassshade;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.FrameLayout;

/** Вертикальный слайдер-«таблетка» как яркость/громкость в iOS. */
final class SliderView extends FrameLayout {
    interface Cb { void onValue(float v); }

    private final int w, h;
    private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();
    private final IconView icon;
    private final float iconCenterFromBottom;
    private float value;
    private Cb cb;
    private long lastCb;

    SliderView(Context c, int w, int h, int iconType) {
        super(c);
        this.w = w;
        this.h = h;
        setBackground(new GlassDrawable(GlassDrawable.PILL));
        setWillNotDraw(false);
        fillP.setColor(0xF5F5F5F7);
        int is = Math.round(w * 0.46f);
        icon = new IconView(c, iconType);
        LayoutParams lp = new LayoutParams(is, is, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = Math.round(w * 0.3f);
        addView(icon, lp);
        iconCenterFromBottom = w * 0.3f + is / 2f;
        clip.addRoundRect(new RectF(0, 0, w, h), w / 2f, w / 2f, Path.Direction.CW);
        updateIconColor();
    }

    void setCb(Cb cb) { this.cb = cb; }

    void setValue(float v) {
        value = Math.max(0f, Math.min(1f, v));
        updateIconColor();
        invalidate();
    }

    private void updateIconColor() {
        icon.setColor(value * h > iconCenterFromBottom ? 0xFF1C1C1E : 0xFFFFFFFF);
    }

    @Override
    protected void onDraw(Canvas c) {
        c.save();
        c.clipPath(clip);
        c.drawRect(0, h * (1f - value), w, h, fillP);
        c.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE || a == MotionEvent.ACTION_UP) {
            setValue(1f - e.getY() / (float) h);
            long now = System.currentTimeMillis();
            if (cb != null && (now - lastCb > 40 || a == MotionEvent.ACTION_UP)) {
                lastCb = now;
                try {
                    cb.onValue(value);
                } catch (Throwable t) {
                    L.e(t);
                }
            }
        }
        return true;
    }
}
