package com.glassshade;

import android.animation.TimeInterpolator;

/** Затухающая пружина: значение может чуть превышать 1 (как «отскок» в iOS). */
final class Spring implements TimeInterpolator {
    private final double w, z, wd;

    Spring(float w, float zeta) {
        this.w = w;
        this.z = zeta;
        this.wd = w * Math.sqrt(1.0 - zeta * zeta);
    }

    @Override
    public float getInterpolation(float t) {
        if (t >= 1f) return 1f;
        double e = Math.exp(-z * w * t);
        return (float) (1.0 - e * (Math.cos(wd * t) + (z * w / wd) * Math.sin(wd * t)));
    }
}
