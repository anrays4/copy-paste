package com.arya.clip;

import android.accessibilityservice.AccessibilityService;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/**
 * سرویس اصلی برنامه.
 *
 * چرا از «سرویس دسترسیپذیری» استفاده میکنیم؟
 * اندروید ۱۰ به بعد اجازه نمیدهد یک اپ معمولی در پسزمینه کلیپبورد را بخواند.
 * اما اگر همین اپ یک «سرویس دسترسیپذیری» فعال داشته باشد و یک پنجرهی نامرئی
 * (TYPE_ACCESSIBILITY_OVERLAY) لحظهای باز کند، گوشی به آن اجازهی خواندن کلیپبورد را میدهد.
 * مزیت دیگر: این سرویس هیچ اعلان دائمی ندارد و واقعاً مخفی در پسزمینه کار میکند.
 */
public class AryaAccessibilityService extends AccessibilityService {

    // وضعیت روشن/خاموش بودن سرویس (MainActivity از این متغیر برای نمایش وضعیت استفاده میکند)
    public static volatile boolean running = false;

    // نمونهی زندهی سرویس تا MainActivity بتواند آن را خاموش کند
    public static AryaAccessibilityService instance;

    private static final String TARGET = "arya";         // متنی که باید کپی شود
    private static final String REPLACEMENT = "arya123"; // متنی که جای آن گذاشته میشود

    private ClipboardManager cm;   // مدیر کلیپبورد
    private WindowManager wm;      // برای ساختن پنجرهی نامرئی موقت
    private View overlay;          // همان پنجرهی نامرئی (اندازه ۰×۰، غیرقابل لمس)
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastCheck = 0;    // زمان آخرین بررسی (برای جلوگیری از بررسیهای پشتسرهم)

    /** وقتی کاربر سرویس را از تنظیمات گوشی روشن کند، این تابع صدا زده میشود */
    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        running = true;
        instance = this;
        cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    /**
     * هر رویداد سیستم به اینجا میآید. ما فقط به رویدادهایی گوش میدهیم
     * که معمولاً بعد از «کپی کردن» رخ میدهند:
     *  - TYPE_VIEW_TEXT_SELECTION_CHANGED : انتخاب متن تغییر کرد (بیشتر اپها هنگام کپی)
     *  - TYPE_NOTIFICATION_STATE_CHANGED  : توست «کپی شد» نمایش داده شد
     *  - TYPE_WINDOW_STATE_CHANGED        : کاربر بین اپها جابهجا شد
     */
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;

        switch (event.getEventType()) {
            case AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED:
            case AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED:
            case AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED:
                break; // اینها را بررسی میکنیم
            default:
                return; // بقیه را نادیده بگیر (مصرف باتری کمتر)
        }

        // حداکثر هر ۳۰۰ میلیثانیه یک بار بررسی کن تا سیستم کند نشود
        long now = System.currentTimeMillis();
        if (now - lastCheck < 300) return;
        lastCheck = now;

        checkAndReplace();
    }

    /** کلیپبورد را میخواند؛ اگر «arya» بود، «arya123» میگذارد */
    private void checkAndReplace() {
        try {
            addOverlay(); // پنجرهی نامرئی را باز کن تا اجازهی خواندن کلیپبورد بگیریم

            ClipData clip = cm.getPrimaryClip();
            if (clip != null && clip.getItemCount() > 0) {
                CharSequence cs = clip.getItemAt(0).coerceToText(this);
                if (cs != null && cs.toString().trim().equals(TARGET)) {
                    // جایگزینی متن در کلیپبورد (نوشتن همیشه مجاز است)
                    cm.setPrimaryClip(ClipData.newPlainText("text", REPLACEMENT));
                }
            }
        } catch (Throwable ignored) {
            // اگر گوشی اجازه نداد، برنامه کرش نکند و بیصدا رد شود
        } finally {
            // پنجرهی نامرئی را کمی بعد بردار (کمی صبر لازم است تا خواندن کامل شود)
            handler.postDelayed(this::removeOverlay, 50);
        }
    }

    /** ساختن پنجرهی نامرئی ۰×۰ که نه دیده میشود و نه لمس را میگیرد */
    private void addOverlay() {
        if (overlay != null || wm == null) return;

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                0, 0, // اندازه صفر
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, // نوع مخصوص سرویس دسترسی
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;

        overlay = new View(this);
        wm.addView(overlay, p);
    }

    /** برداشتن پنجرهی نامرئی */
    private void removeOverlay() {
        if (overlay == null || wm == null) return;
        try {
            wm.removeView(overlay);
        } catch (Throwable ignored) {
        }
        overlay = null;
    }

    /** اگر کاربر سرویس را از تنظیمات خاموش کند */
    @Override
    public void onInterrupt() {
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        running = false;
        instance = null;
        removeOverlay();
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        running = false;
        instance = null;
        removeOverlay();
        super.onDestroy();
    }
}
