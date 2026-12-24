package com.arya.clip;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * صفحهی سادهی برنامه: فقط وضعیت سرویس و یک دکمه برای رفتن به تنظیمات دسترسیپذیری.
 * هیچ پنجرهای بعد از بستن برنامه باز نمیماند؛ کار اصلی در AryaAccessibilityService است.
 */
public class MainActivity extends Activity {

    private TextView status;
    private Button toggle;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(60, 120, 60, 60);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = new TextView(this);
        title.setText("AryaClip");
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        status = new TextView(this);
        status.setTextSize(16);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 40, 0, 40);
        root.addView(status);

        toggle = new Button(this);
        toggle.setTextSize(18);
        toggle.setOnClickListener(v -> onToggleClick());
        root.addView(toggle);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh(); // وقتی از تنظیمات برگشتیم، وضعیت را بهروز کن
    }

    /** بررسی میکند که آیا سرویس دسترسیپذیری در تنظیمات گوشی روشن است یا نه */
    private boolean isEnabled() {
        String list = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (TextUtils.isEmpty(list)) return false;
        ComponentName me = new ComponentName(this, AryaAccessibilityService.class);
        String full = me.flattenToString();
        String shortName = me.flattenToShortString();
        return list.contains(full) || list.contains(shortName);
    }

    private void refresh() {
        boolean on = isEnabled();
        if (on) {
            status.setText("وضعیت: روشن ✅\nحالا هرجا arya را کپی کنید، arya123 میشود.");
            status.setTextColor(Color.parseColor("#1B5E20"));
            toggle.setText("خاموش کردن");
        } else {
            status.setText("وضعیت: خاموش ❌\nبرای روشن کردن، دکمه را بزنید و AryaClip را در لیست روشن کنید.");
            status.setTextColor(Color.parseColor("#B71C1C"));
            toggle.setText("روشن کردن");
        }
    }

    private void onToggleClick() {
        if (isEnabled()) {
            // خاموش کردن: کاربر را به صفحهی تنظیمات دسترسیپذیری میبریم
            // (اندروید اجازه نمیدهد اپ خودش سرویس دسترسیپذیری را خاموش کند)
            Toast.makeText(this, "در صفحه بعد AryaClip را خاموش کنید", Toast.LENGTH_SHORT).show();
        }
        Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "تنظیمات دسترسیپذیری باز نشد", Toast.LENGTH_SHORT).show();
        }
    }
}
