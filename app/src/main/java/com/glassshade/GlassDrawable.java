package com.glassshade;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** «Стеклянная» подложка: полупрозрачная заливка, блик сверху, градиентная кромка. */
final class GlassDrawable extends Drawable {
    static final int CIRCLE = 0, PILL = 1, BLOCK = 2;

    private final int shape;
    private boolean on;
    private int onFill = 0xF5F5F5F7;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hi = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float radius;

    GlassDrawable(int shape) {
        this.shape = shape;
        stroke.setStyle(Paint.Style.STROKE);
    }

    void setOn(boolean on, int onFill) {
        this.on = on;
        this.onFill = onFill;
        invalidateSelf();
    }

    @Override
    protected void onBoundsChange(Rect b) {
        float w = b.width(), h = b.height();
        float sw = Math.max(1.5f, Math.min(w, h) * 0.012f);
        stroke.setStrokeWidth(sw);
        rect.set(b.left + sw / 2f, b.top + sw / 2f, b.right - sw / 2f, b.bottom - sw / 2f);
        if (shape == BLOCK) radius = Math.min(w, h) * 0.2f;
        else radius = Math.min(w, h) / 2f;
        hi.setShader(new LinearGradient(0, b.top, 0, b.bottom, 0x30FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        stroke.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom,
                new int[]{0x90FFFFFF, 0x14FFFFFF, 0x14FFFFFF, 0x60FFFFFF},
                new float[]{0f, 0.35f, 0.65f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    public void draw(Canvas c) {
        fill.setColor(on ? onFill : 0x70303036);
        c.drawRoundRect(rect, radius, radius, fill);
        if (!on) c.drawRoundRect(rect, radius, radius, hi);
        c.drawRoundRect(rect, radius, radius, stroke);
    }

    @Override public void setAlpha(int alpha) {}
    @Override public void setColorFilter(ColorFilter cf) {}
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
