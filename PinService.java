package com.sacday;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

public class PinService extends Service {
    static final String TAT = "tat";
    private MediaPlayer chuong;
    private boolean daBao = false;   // saved, re-armed only when unplugged and below 100%
    private final Handler hen = new Handler(Looper.getMainLooper());
    private final Runnable dung = this::tatChuong;

    private final BroadcastReceiver pin = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            int muc = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100
                    / Math.max(1, i.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
            boolean cam = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            if (!cam) tatChuong();
            if (!cam && muc < 100) {   // re-arm only after unplugging
                luu(false);
            } else if (cam && muc >= 100 && !daBao) {
                luu(true);
                batChuong();
            }
        }
    };

    private void luu(boolean v) {
        if (daBao == v) return;
        daBao = v;
        getSharedPreferences("pin", MODE_PRIVATE).edit().putBoolean("daBao", v).apply();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        daBao = getSharedPreferences("pin", MODE_PRIVATE).getBoolean("daBao", false);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("pin", "Theo dõi pin",
                NotificationManager.IMPORTANCE_LOW));
        Notification n = thongBao("Đang theo dõi pin", false);
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
        registerReceiver(pin, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    private Notification thongBao(String chu, boolean dangKeu) {
        Notification.Builder b = new Notification.Builder(this, "pin")
                .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
                .setContentTitle(chu)
                .setOngoing(true)
                .setContentIntent(PendingIntent.getActivity(this, 0,
                        new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        if (dangKeu) {
            PendingIntent tat = PendingIntent.getService(this, 1,
                    new Intent(this, PinService.class).setAction(TAT), PendingIntent.FLAG_IMMUTABLE);
            b.addAction(new Notification.Action.Builder(null, "Tắt chuông", tat).build());
        }
        return b.build();
    }

    private void capNhat(String chu, boolean dangKeu) {
        getSystemService(NotificationManager.class).notify(1, thongBao(chu, dangKeu));
    }

    private void batChuong() {
        capNhat("Pin đã đầy 100% - hãy rút sạc", true);
        try {
            MediaPlayer m = new MediaPlayer();
            m.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM).build());
            m.setDataSource(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
            m.setLooping(true);
            m.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
            m.prepare();
            m.start();
            chuong = m;
            hen.postDelayed(dung, 10000);   // ring for 10 seconds
        } catch (Exception e) {
            capNhat("Pin đã đầy - không phát được chuông", false);
        }
    }

    private void tatChuong() {
        hen.removeCallbacks(dung);
        if (chuong == null) return;
        chuong.release();
        chuong = null;
        capNhat("Đang theo dõi pin", false);
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && TAT.equals(i.getAction())) tatChuong();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        unregisterReceiver(pin);
        tatChuong();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }
}
