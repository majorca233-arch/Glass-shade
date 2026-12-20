package com.glassshade;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Иконки, нарисованные кодом (сетка 24×24). */
final class IconView extends View {
    static final int AIRPLANE = 0, WIFI = 1, BT = 2, CELL = 3, LINK = 4, GLOBE = 5, WAVES = 6, ROTATE = 7,
            BELL = 8, MOON = 9, SUN = 10, SPEAKER = 11, NFC = 12, WALLET = 13, TORCH = 14, BATTERY = 15,
            NOTE = 16, RECORD = 17, PLAY = 18, PAUSE = 19, PREV = 20, NEXT = 21, DOT = 22, POWER = 23, PLUS = 24;

    private final int type;
    private int color = 0xFFFFFFFF;
    private int cut = 0xFF000000;
    private int accent = 0xFF30D158;
    private boolean slash;
    private float level = 1f;
    private final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    IconView(Context c, int type) {
        super(c);
        this.type = type;
        fp.setStyle(Paint.Style.FILL);
        sp.setStyle(Paint.Style.STROKE);
        sp.setStrokeCap(Paint.Cap.ROUND);
        sp.setStrokeJoin(Paint.Join.ROUND);
        sp.setStrokeWidth(2f);
    }

    void setColor(int c) { color = c; invalidate(); }
    void setCut(int c) { cut = c; invalidate(); }
    void setAccent(int c) { accent = c; invalidate(); }
    void setSlash(boolean s) { slash = s; invalidate(); }
    void setLevel(float l) { level = Math.max(0f, Math.min(1f, l)); invalidate(); }

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight()) / 24f;
        c.save();
        c.translate((getWidth() - 24f * s) / 2f, (getHeight() - 24f * s) / 2f);
        c.scale(s, s);
        fp.setColor(color);
        sp.setColor(color);
        sp.setStrokeWidth(2f);
        switch (type) {
            case AIRPLANE: {
                float[] p = {12, 2, 13.2f, 3.5f, 13.2f, 9, 21, 14, 21, 16, 13.2f, 13.7f, 13.2f, 19, 15, 20.5f, 15, 22,
                        12, 21.2f, 9, 22, 9, 20.5f, 10.8f, 19, 10.8f, 13.7f, 3, 16, 3, 14, 10.8f, 9, 10.8f, 3.5f};
                poly(c, p, fp);
                break;
            }
            case WIFI: {
                sp.setStrokeWidth(2.2f);
                float[] rs = {5.2f, 9.2f, 13.2f};
                for (float rr : rs) {
                    r.set(12 - rr, 19 - rr, 12 + rr, 19 + rr);
                    c.drawArc(r, 225f, 90f, false, sp);
                }
                c.drawCircle(12f, 19f, 1.7f, fp);
                break;
            }
            case BT: {
                Path p = new Path();
                p.moveTo(6.5f, 7.5f);
                p.lineTo(17f, 16.5f);
                p.lineTo(12f, 21f);
                p.lineTo(12f, 3f);
                p.lineTo(17f, 7.5f);
                p.lineTo(6.5f, 16.5f);
                c.drawPath(p, sp);
                break;
            }
            case CELL: {
                for (int i = 0; i < 4; i++) {
                    float x = 3.5f + i * 4.8f;
                    float h = 5f + i * 4.3f;
                    c.drawRoundRect(x, 20f - h, x + 3.2f, 20f, 1f, 1f, fp);
                }
                break;
            }
            case LINK: {
                c.save();
                c.rotate(-45f, 12f, 12f);
                sp.setStrokeWidth(2.1f);
                c.drawRoundRect(0.8f, 9f, 12.5f, 15f, 3f, 3f, sp);
                c.drawRoundRect(11.5f, 9f, 23.2f, 15f, 3f, 3f, sp);
                c.restore();
                break;
            }
            case GLOBE: {
                sp.setStrokeWidth(1.8f);
                c.drawCircle(12f, 12f, 9f, sp);
                r.set(7.5f, 3f, 16.5f, 21f);
                c.drawOval(r, sp);
                c.drawLine(3f, 12f, 21f, 12f, sp);
                break;
            }
            case WAVES: {
                c.drawCircle(12f, 12f, 2.3f, fp);
                float[] rs = {5.5f, 9.5f};
                for (float rr : rs) {
                    r.set(12 - rr, 12 - rr, 12 + rr, 12 + rr);
                    c.drawArc(r, -45f, 90f, false, sp);
                    c.drawArc(r, 135f, 90f, false, sp);
                }
                break;
            }
            case ROTATE: {
                r.set(3.5f, 3.5f, 20.5f, 20.5f);
                c.drawArc(r, 60f, 270f, false, sp);
                poly(c, new float[]{19.96f, 8.79f, 19.59f, 4.15f, 16.13f, 6.15f}, fp);
                c.drawRoundRect(8.6f, 11f, 15.4f, 17f, 1.2f, 1.2f, fp);
                sp.setStrokeWidth(1.6f);
                r.set(9.6f, 7.4f, 14.4f, 13.2f);
                c.drawArc(r, 180f, 180f, false, sp);
                break;
            }
            case BELL: {
                Path p = new Path();
                p.moveTo(5f, 17f);
                p.lineTo(7f, 15f);
                p.lineTo(7f, 10.5f);
                r.set(7f, 4.5f, 17f, 14.5f);
                p.arcTo(r, 180f, 180f, false);
                p.lineTo(17f, 15f);
                p.lineTo(19f, 17f);
                p.close();
                c.drawPath(p, fp);
                c.drawCircle(12f, 19.5f, 1.7f, fp);
                if (slash) {
                    sp.setStrokeWidth(2.4f);
                    c.drawLine(4f, 4f, 20f, 20f, sp);
                }
                break;
            }
            case MOON: {
                Path a = new Path();
                a.addCircle(12f, 12f, 9f, Path.Direction.CW);
                Path b = new Path();
                b.addCircle(16.5f, 8.5f, 7.8f, Path.Direction.CW);
                a.op(b, Path.Op.DIFFERENCE);
                c.drawPath(a, fp);
                break;
            }
            case SUN: {
                c.drawCircle(12f, 12f, 4.2f, fp);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4.0 * i;
                    float cx = (float) Math.cos(a), cy = (float) Math.sin(a);
                    c.drawLine(12 + cx * 6.9f, 12 + cy * 6.9f, 12 + cx * 9.8f, 12 + cy * 9.8f, sp);
                }
                break;
            }
            case SPEAKER: {
                poly(c, new float[]{3, 9, 7, 9, 12, 5, 12, 19, 7, 15, 3, 15}, fp);
                float[] rs = {5f, 8.4f};
                for (float rr : rs) {
                    r.set(12 - rr + 2f, 12 - rr, 12 + rr + 2f, 12 + rr);
                    c.drawArc(r, -45f, 90f, false, sp);
                }
                break;
            }
            case NFC: {
                sp.setStrokeWidth(2.4f);
                Path p = new Path();
                p.moveTo(7f, 18f);
                p.lineTo(7f, 6f);
                p.lineTo(17f, 18f);
                p.lineTo(17f, 6f);
                c.drawPath(p, sp);
                break;
            }
            case WALLET: {
                sp.setStrokeWidth(1.9f);
                c.drawRoundRect(3f, 6f, 21f, 19f, 3f, 3f, sp);
                c.drawLine(3f, 10f, 21f, 10f, sp);
                c.drawCircle(16.5f, 14.5f, 1.4f, fp);
                break;
            }
            case TORCH: {
                poly(c, new float[]{7.5f, 2.5f, 16.5f, 2.5f, 15f, 8f, 9f, 8f}, fp);
                c.drawRoundRect(9f, 9f, 15f, 21.5f, 2f, 2f, fp);
                Paint cp = new Paint(Paint.ANTI_ALIAS_FLAG);
                cp.setColor(cut);
                c.drawCircle(12f, 14f, 1.4f, cp);
                break;
            }
            case BATTERY: {
                sp.setStrokeWidth(1.8f);
                c.drawRoundRect(2f, 7f, 19f, 17f, 3f, 3f, sp);
                c.drawRoundRect(20f, 10.3f, 22.3f, 13.7f, 1f, 1f, fp);
                fp.setColor(accent);
                c.drawRoundRect(3.8f, 8.8f, 3.8f + 13.4f * level, 15.2f, 1.2f, 1.2f, fp);
                break;
            }
            case NOTE: {
                c.drawCircle(8f, 18f, 3.5f, fp);
                c.drawRect(10.5f, 4f, 12.5f, 18f, fp);
                poly(c, new float[]{12.5f, 4f, 19f, 6.5f, 19f, 10f, 12.5f, 7.5f}, fp);
                break;
            }
            case RECORD: {
                c.drawCircle(12f, 12f, 9.5f, sp);
                c.drawCircle(12f, 12f, 5.5f, fp);
                break;
            }
            case PLAY: poly(c, new float[]{8, 5, 19, 12, 8, 19}, fp); break;
            case PAUSE: {
                c.drawRoundRect(6.5f, 5f, 10.2f, 19f, 1f, 1f, fp);
                c.drawRoundRect(13.8f, 5f, 17.5f, 19f, 1f, 1f, fp);
                break;
            }
            case PREV: {
                poly(c, new float[]{12, 5, 12, 19, 2.5f, 12}, fp);
                poly(c, new float[]{21.5f, 5, 21.5f, 19, 12, 12}, fp);
                break;
            }
            case NEXT: {
                poly(c, new float[]{12, 5, 12, 19, 21.5f, 12}, fp);
                poly(c, new float[]{2.5f, 5, 2.5f, 19, 12, 12}, fp);
                break;
            }
            case DOT: c.drawCircle(12f, 12f, 5f, fp); break;
            case POWER: {
                sp.setStrokeWidth(2.2f);
                r.set(4f, 5f, 20f, 21f);
                c.drawArc(r, -50f, 280f, false, sp);
                c.drawLine(12f, 3f, 12f, 12f, sp);
                break;
            }
            case PLUS: {
                sp.setStrokeWidth(2.4f);
                c.drawLine(12f, 5f, 12f, 19f, sp);
                c.drawLine(5f, 12f, 19f, 12f, sp);
                break;
            }
            default: break;
        }
        c.restore();
    }

    private static void poly(Canvas c, float[] pts, Paint p) {
        Path path = new Path();
        path.moveTo(pts[0], pts[1]);
        for (int i = 2; i + 1 < pts.length; i += 2) path.lineTo(pts[i], pts[i + 1]);
        path.close();
        c.drawPath(path, p);
    }
}
