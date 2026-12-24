package com.arya.clip;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

public class ClipService extends Service {

    public static volatile boolean running = false;

    private static final String CHANNEL = "arya";
    private static final String TARGET = "arya";
    private static final String REPLACEMENT = "arya123";

    private ClipboardManager cm;
    private boolean busy = false;

    private final ClipboardManager.OnPrimaryClipChangedListener listener =
            new ClipboardManager.OnPrimaryClipChangedListener() {
                @Override
                public void onPrimaryClipChanged() {
                    if (busy) return;
                    try {
                        ClipData clip = cm.getPrimaryClip();
                        if (clip == null || clip.getItemCount() == 0) return;
                        CharSequence cs = clip.getItemAt(0).coerceToText(ClipService.this);
                        if (cs == null) return;
                        String text = cs.toString().trim();
                        if (text.equals(TARGET)) {
                            busy = true;
                            cm.setPrimaryClip(ClipData.newPlainText("text", REPLACEMENT));
                            busy = false;
                        }
                    } catch (Throwable ignored) {
                        // Android 10+ may block background clipboard access; nothing to do.
                    }
                }
            };

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            NotificationChannel ch = new NotificationChannel(CHANNEL, "AryaClip", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
            Notification n = new Notification.Builder(this, CHANNEL)
                    .setContentTitle("AryaClip فعال است")
                    .setContentText("هر بار «arya» کپی شود به «arya123» تبدیل میشود")
                    .setSmallIcon(android.R.drawable.ic_menu_edit)
                    .build();
            startForeground(1, n);
        } else {
            Notification n = new Notification.Builder(this)
                    .setContentTitle("AryaClip فعال است")
                    .setSmallIcon(android.R.drawable.ic_menu_edit)
                    .build();
            startForeground(1, n);
        }

        cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        cm.addPrimaryClipChangedListener(listener);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (cm != null) cm.removePrimaryClipChangedListener(listener);
        running = false;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
