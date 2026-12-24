package com.arya.clip;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private TextView status;
    private Button toggle;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 96, 48, 48);

        status = new TextView(this);
        status.setTextSize(18);
        status.setText("وضعیت: خاموش");

        toggle = new Button(this);
        toggle.setText("روشن کردن");
        toggle.setOnClickListener(v -> {
            if (ClipService.running) {
                stopService(new Intent(this, ClipService.class));
                setUi(false);
            } else {
                askNotificationPermission();
                Intent i = new Intent(this, ClipService.class);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
                else startService(i);
                setUi(true);
            }
        });

        root.addView(status);
        root.addView(toggle);
        setContentView(root);

        setUi(ClipService.running);
    }

    private void setUi(boolean on) {
        status.setText(on ? "وضعیت: روشن ✅  (هر بار «arya» کپی شود → «arya123»)" : "وضعیت: خاموش");
        toggle.setText(on ? "خاموش کردن" : "روشن کردن");
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        setUi(ClipService.running);
    }
}
