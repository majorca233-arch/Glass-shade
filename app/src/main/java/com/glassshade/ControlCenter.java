package com.glassshade;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;

/** Окна и жесты: зона свайпа справа вверху + панель пункта управления с пружинной анимацией. */
final class ControlCenter {
    private static ControlCenter inst;

    private final Context app;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Context winCtx;
    private WindowManager wm;
    private int type;
    private int sw, sh, statusH;
    private View strip;
    private WindowManager.LayoutParams stripLp;
    private PanelView panel;
    private WindowManager.LayoutParams panelLp;
    private Sys sys;
    private boolean attached, open, blurOk, stripTouchable = true;
    private float progress;
    private ValueAnimator anim;
    private int lastBlur = -1;
    private float dragDist;
    private int touchSlop;
    private VelocityTracker vt;
    private float downX, downY;
    private boolean dragging;
    private KeyguardManager km;

    private ControlCenter(Context app) {
        this.app = app;
    }

    static void init(Context app) {
        try {
            if (inst != null) return;
            SharedPreferences sp = app.createDeviceProtectedStorageContext()
                    .getSharedPreferences("glassshade", Context.MODE_PRIVATE);
            if (sp.getInt("disabled_ver", -1) == Config.VERSION_CODE) {
                L.w("control center disabled after repeated crashes (this version)");
                return;
            }
            int n = sp.getInt("attempts", 0) + 1;
            sp.edit().putInt("attempts", n).commit();
            if (n >= 4) {
                sp.edit().putInt("disabled_ver", Config.VERSION_CODE).putInt("attempts", 0).commit();
                L.w("SystemUI restarted 4 times in a row, disabling control center");
                return;
            }
            ControlCenter c = new ControlCenter(app);
            if (c.start()) {
                inst = c;
                final SharedPreferences fsp = sp;
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override public void run() { fsp.edit().putInt("attempts", 0).apply(); }
                }, 40000);
            }
        } catch (Throwable t) {
            L.e(t);
        }
    }

    private int dp(float v) {
        return Math.round(v * app.getResources().getDisplayMetrics().density);
    }

    private Context windowContext(int t) {
        DisplayManager dm = (DisplayManager) app.getSystemService(Context.DISPLAY_SERVICE);
        Display d = dm.getDisplay(Display.DEFAULT_DISPLAY);
        Context dc = app.createDisplayContext(d);
        return dc.createWindowContext(t, null);
    }

    private boolean start() {
        touchSlop = ViewConfiguration.get(app).getScaledTouchSlop();
        dragDist = dp(230);
        km = (KeyguardManager) app.getSystemService(Context.KEYGUARD_SERVICE);
        for (int t : Config.WINDOW_TYPES) {
            try {
                Context wc = windowContext(t);
                WindowManager w = (WindowManager) wc.getSystemService(Context.WINDOW_SERVICE);
                Rect b = w.getCurrentWindowMetrics().getBounds();
                sw = Math.min(b.width(), b.height());
                sh = Math.max(b.width(), b.height());
                int id = Resources.getSystem().getIdentifier("status_bar_height", "dimen", "android");
                statusH = id > 0 ? Resources.getSystem().getDimensionPixelSize(id) : dp(28);

                View s = new View(wc);
                if (Config.DEBUG_STRIP) s.setBackgroundColor(0x22FFFFFF);
                s.setOnTouchListener(new View.OnTouchListener() {
                    @Override public boolean onTouch(View v, MotionEvent ev) { return onStripTouch(ev); }
                });
                WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                        Math.round(sw * Config.STRIP_WIDTH_FRACTION), statusH + dp(4), t,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                        PixelFormat.TRANSLUCENT);
                lp.gravity = Gravity.TOP | Gravity.RIGHT;
                lp.setTitle("GlassCC-strip");
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
                w.addView(s, lp);

                winCtx = wc;
                wm = w;
                type = t;
                strip = s;
                stripLp = lp;
                L.i("strip window added, type=" + t + ", screen=" + sw + "x" + sh + ", statusH=" + statusH);
                break;
            } catch (Throwable e) {
                L.w("window type " + t + " failed: " + e);
            }
        }
        if (strip == null) return false;
        blurOk = false;
        try { blurOk = wm.isCrossWindowBlurEnabled(); } catch (Throwable ignored) {}
        L.i("cross-window blur: " + blurOk);

        sys = new Sys(app);
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_USER_PRESENT);
        f.addAction(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
        f.addAction(Intent.ACTION_CONFIGURATION_CHANGED);
        BroadcastReceiver r = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                try {
                    String a = i.getAction();
                    if (Intent.ACTION_SCREEN_OFF.equals(a) || Intent.ACTION_CLOSE_SYSTEM_DIALOGS.equals(a)) closeNow();
                    updateStrip();
                } catch (Throwable t) { L.e(t); }
            }
        };
        try {
            app.registerReceiver(r, f, Context.RECEIVER_EXPORTED);
        } catch (Throwable t) {
            L.e(t);
        }
        updateStrip();
        return true;
    }

    // ---------- зона жеста ----------
    private void updateStrip() {
        boolean locked = km != null && km.isKeyguardLocked();
        Rect b = wm.getCurrentWindowMetrics().getBounds();
        boolean portrait = b.height() > b.width();
        boolean ok = !locked && portrait && !attached;
        setStripTouchable(ok);
    }

    private void setStripTouchable(boolean t) {
        if (t == stripTouchable) return;
        stripTouchable = t;
        try {
            if (t) stripLp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            else stripLp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            wm.updateViewLayout(strip, stripLp);
        } catch (Throwable e) { L.e(e); }
    }

    private boolean onStripTouch(MotionEvent ev) {
        try {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getRawX();
                    downY = ev.getRawY();
                    dragging = false;
                    if (vt != null) vt.recycle();
                    vt = VelocityTracker.obtain();
                    vt.addMovement(ev);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    if (vt == null) return true;
                    vt.addMovement(ev);
                    float dy = ev.getRawY() - downY;
                    if (!dragging && dy > touchSlop * 2 && dy > Math.abs(ev.getRawX() - downX)) {
                        dragging = true;
                        beginDrag();
                    }
                    if (dragging) setProgress(dy / dragDist);
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    float vy = 0f;
                    if (vt != null) {
                        vt.addMovement(ev);
                        vt.computeCurrentVelocity(1000);
                        vy = vt.getYVelocity();
                        vt.recycle();
                        vt = null;
                    }
                    if (dragging) {
                        dragging = false;
                        boolean o = ev.getActionMasked() == MotionEvent.ACTION_UP
                                && (progress > 0.4f || vy > 900f) && vy > -900f;
                        animateTo(o ? 1f : 0f);
                    }
                    return true;
                }
                default:
                    return true;
            }
        } catch (Throwable t) {
            L.e(t);
            return true;
        }
    }

    // ---------- панель ----------
    private void beginDrag() {
        attachPanel();
        if (panel != null) panel.refresh();
    }

    private void attachPanel() {
        if (attached) return;
        if (panel == null) panel = new PanelView(winCtx, this, sys, sw, sh, statusH);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        lp.setTitle("GlassCC-panel");
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        if (blurOk) {
            lp.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
            lp.setBlurBehindRadius(0);
        }
        lastBlur = 0;
        panelLp = lp;
        wm.addView(panel, lp);
        attached = true;
        panel.applyProgress(0f);
    }

    private void setPanelTouchable(boolean t) {
        if (!attached) return;
        try {
            if (t) panelLp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            else panelLp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            wm.updateViewLayout(panel, panelLp);
        } catch (Throwable e) { L.e(e); }
    }

    private void setProgress(float p) {
        float c = Math.max(0f, Math.min(1.08f, p));
        progress = c;
        if (!attached) return;
        panel.applyProgress(c);
        if (blurOk) {
            int r = Math.round(Math.min(1f, c) * Config.BLUR_RADIUS);
            if (Math.abs(r - lastBlur) >= 2 || r == 0 || r == Config.BLUR_RADIUS) {
                if (r != lastBlur) {
                    lastBlur = r;
                    try {
                        panelLp.setBlurBehindRadius(r);
                        wm.updateViewLayout(panel, panelLp);
                    } catch (Throwable e) { L.e(e); }
                }
            }
        }
    }

    private void animateTo(final float target) {
        if (anim != null) anim.cancel();
        final float from = progress;
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        boolean opening = target > from;
        a.setDuration(opening ? 650 : 420);
        a.setInterpolator(opening ? new Spring(14f, 0.72f) : new Spring(16f, 0.95f));
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator v) {
                float f = (Float) v.getAnimatedValue();
                setProgress(from + (target - from) * f);
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            private boolean canceled;
            @Override public void onAnimationCancel(Animator an) { canceled = true; }
            @Override public void onAnimationEnd(Animator an) { if (!canceled) onSettled(target > 0.5f); }
        });
        anim = a;
        a.start();
    }

    private void onSettled(boolean isOpen) {
        try {
            if (isOpen) {
                open = true;
                setProgress(1f);
                setPanelTouchable(true);
                setStripTouchable(false);
            } else {
                open = false;
                setProgress(0f);
                if (attached) {
                    wm.removeView(panel);
                    attached = false;
                }
                updateStrip();
            }
        } catch (Throwable t) {
            L.e(t);
        }
    }

    // ---------- вызовы из панели ----------
    void onPanelDrag(float dy) {
        if (anim != null) anim.cancel();
        setProgress(1f + dy / dragDist);
    }

    void onPanelRelease(float vy) {
        animateTo(progress > 0.6f && vy > -900f ? 1f : 0f);
    }

    void close() {
        if (!attached) return;
        animateTo(0f);
    }

    void closeSoon() {
        h.postDelayed(new Runnable() { @Override public void run() { close(); } }, 80);
    }

    private void closeNow() {
        if (anim != null) anim.cancel();
        if (attached) onSettled(false);
    }
}
