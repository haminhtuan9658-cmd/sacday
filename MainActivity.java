package com.sacday;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(48, 48, 48, 48);
        TextView tv = new TextView(this);
        tv.setTextSize(18);
        tv.setGravity(Gravity.CENTER);
        tv.setText("Đang theo dõi pin.\nSạc đủ 100% sẽ đổ chuông 10 giây.");
        Button stop = new Button(this);
        stop.setText("Tắt chuông");
        stop.setOnClickListener(v -> startForegroundService(
                new Intent(this, PinService.class).setAction(PinService.TAT)));
        root.addView(tv);
        root.addView(stop);
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        startForegroundService(new Intent(this, PinService.class));
    }
}
