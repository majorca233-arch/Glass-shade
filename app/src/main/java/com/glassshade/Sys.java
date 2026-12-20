package com.glassshade;

import android.bluetooth.BluetoothAdapter;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.wifi.WifiManager;
import android.nfc.NfcAdapter;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.view.KeyEvent;

import java.lang.reflect.Method;

/** Доступ к системным переключателям. Каждый вызов обёрнут, чтобы ошибка не роняла SystemUI. */
final class Sys {
    private final Context ctx;
    private final ContentResolver cr;
    private final AudioManager audio;
    private CameraManager cam;
    private String torchId;
    private boolean torchOn;
    Runnable onChange;

    Sys(Context ctx) {
        this.ctx = ctx;
        this.cr = ctx.getContentResolver();
        this.audio = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        try {
            cam = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
            for (String id : cam.getCameraIdList()) {
                CameraCharacteristics ch = cam.getCameraCharacteristics(id);
                Boolean flash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = ch.get(CameraCharacteristics.LENS_FACING);
                if (flash != null && flash && facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    torchId = id;
                    break;
                }
            }
            cam.registerTorchCallback(new CameraManager.TorchCallback() {
                @Override
                public void onTorchModeChanged(String id, boolean enabled) {
                    if (id.equals(torchId)) {
                        torchOn = enabled;
                        if (onChange != null) onChange.run();
                    }
                }
            }, new Handler(Looper.getMainLooper()));
        } catch (Throwable t) {
            L.e(t);
        }
    }

    // ---- Wi-Fi ----
    boolean wifiOn() {
        try { return ((WifiManager) ctx.getSystemService(Context.WIFI_SERVICE)).isWifiEnabled(); } catch (Throwable t) { return false; }
    }
    void setWifi(boolean on) {
        try { ((WifiManager) ctx.getSystemService(Context.WIFI_SERVICE)).setWifiEnabled(on); } catch (Throwable t) { L.e(t); }
    }

    // ---- Bluetooth ----
    boolean btOn() {
        try { BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter(); return a != null && a.isEnabled(); } catch (Throwable t) { return false; }
    }
    void setBt(boolean on) {
        try {
            BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
            if (a == null) return;
            if (on) a.enable(); else a.disable();
        } catch (Throwable t) { L.e(t); }
    }

    // ---- Авиарежим ----
    boolean airplane() {
        try { return Settings.Global.getInt(cr, Settings.Global.AIRPLANE_MODE_ON, 0) == 1; } catch (Throwable t) { return false; }
    }
    void setAirplane(boolean on) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            Method m = cm.getClass().getMethod("setAirplaneMode", boolean.class);
            m.invoke(cm, on);
        } catch (Throwable t) {
            L.e(t);
            try {
                Settings.Global.putInt(cr, Settings.Global.AIRPLANE_MODE_ON, on ? 1 : 0);
                Intent i = new Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED);
                i.putExtra("state", on);
                ctx.sendBroadcast(i);
            } catch (Throwable t2) { L.e(t2); }
        }
    }

    // ---- Мобильные данные ----
    boolean dataOn() {
        try { return ((TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE)).isDataEnabled(); } catch (Throwable t) { return false; }
    }
    void setData(boolean on) {
        try {
            TelephonyManager tm = (TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE);
            Method m = tm.getClass().getMethod("setDataEnabled", boolean.class);
            m.invoke(tm, on);
        } catch (Throwable t) { L.e(t); }
    }
    String carrier() {
        try {
            String s = ((TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE)).getNetworkOperatorName();
            return (s == null || s.isEmpty()) ? "Нет сети" : s;
        } catch (Throwable t) { return ""; }
    }

    // ---- Фонарик ----
    boolean torch() { return torchOn; }
    void setTorch(boolean on) {
        try { if (cam != null && torchId != null) cam.setTorchMode(torchId, on); } catch (Throwable t) { L.e(t); }
    }

    // ---- Поворот экрана ----
    boolean autoRotate() {
        try { return Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1) == 1; } catch (Throwable t) { return true; }
    }
    void setAutoRotate(boolean on) {
        try { Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, on ? 1 : 0); } catch (Throwable t) { L.e(t); }
    }

    // ---- Звонок ----
    boolean silent() {
        try { return audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL; } catch (Throwable t) { return false; }
    }
    void setSilent(boolean on) {
        try { audio.setRingerMode(on ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_NORMAL); } catch (Throwable t) { L.e(t); }
    }

    // ---- Не беспокоить ----
    boolean dnd() {
        try { return Settings.Global.getInt(cr, "zen_mode", 0) != 0; } catch (Throwable t) { return false; }
    }
    void setDnd(boolean on) {
        try { Settings.Global.putInt(cr, "zen_mode", on ? 1 : 0); } catch (Throwable t) { L.e(t); }
    }

    // ---- NFC ----
    boolean nfc() {
        try { NfcAdapter a = NfcAdapter.getDefaultAdapter(ctx); return a != null && a.isEnabled(); } catch (Throwable t) { return false; }
    }
    void setNfc(boolean on) {
        try {
            NfcAdapter a = NfcAdapter.getDefaultAdapter(ctx);
            if (a == null) return;
            Method m = a.getClass().getMethod(on ? "enable" : "disable");
            m.invoke(a);
        } catch (Throwable t) { L.e(t); }
    }

    // ---- Яркость и громкость ----
    float brightness() {
        try { return Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f; } catch (Throwable t) { return 0.5f; }
    }
    void setBrightness(float v) {
        try { Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, Math.max(1, Math.round(v * 255f))); } catch (Throwable t) { L.e(t); }
    }
    float volume() {
        try { return audio.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC); } catch (Throwable t) { return 0.5f; }
    }
    void setVolume(float v) {
        try {
            int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(v * max), 0);
        } catch (Throwable t) { L.e(t); }
    }

    // ---- Батарея ----
    int batteryPct() {
        try {
            Intent i = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i == null) return 100;
            int lv = i.getIntExtra("level", 100), sc = i.getIntExtra("scale", 100);
            return Math.round(lv * 100f / sc);
        } catch (Throwable t) { return 100; }
    }

    // ---- Медиа ----
    void mediaKey(int code) {
        try {
            long t = SystemClock.uptimeMillis();
            audio.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0));
            audio.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0));
        } catch (Throwable t) { L.e(t); }
    }

    // ---- Настройки ----
    void openSettings(String action) {
        try {
            Intent i = new Intent(action);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Throwable t) { L.e(t); }
    }
}
