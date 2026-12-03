package com.suisuisui.moboxnative;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String value, float size, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(0xFFEAF0FF);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private void section(LinearLayout parent, String title, String description) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackgroundColor(0xFF182235);
        TextView heading = text(title, 17, true);
        TextView detail = text(description, 13, false);
        detail.setAlpha(0.78f);
        card.addView(heading);
        LinearLayout.LayoutParams detailParams =
            new LinearLayout.LayoutParams(-1, -2);
        detailParams.topMargin = dp(6);
        card.addView(detail, detailParams);
        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(12);
        parent.addView(card, params);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF101827);
        getWindow().setNavigationBarColor(0xFF101827);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(28), dp(20), dp(20));
        content.setBackgroundColor(0xFF101827);

        TextView title = text("Mobox Native", 27, true);
        content.addView(title);
        TextView subtitle = text("Windows compatibility environment for Android", 13, false);
        subtitle.setAlpha(0.75f);
        LinearLayout.LayoutParams subtitleParams =
            new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(5);
        subtitleParams.bottomMargin = dp(24);
        content.addView(subtitle, subtitleParams);

        section(content, "Game Library", "Your Windows games will appear here after the compatibility engine is integrated.");
        section(content, "Containers", "Create and manage isolated Windows prefixes. Container execution is not available in this scaffold yet.");
        section(content, "Runtime Manager", "Runtime catalog and verified installation workflow are being prepared.");
        section(content, "Graphics & Input", "GPU backend, resolution, touch controls, keyboard, and mouse settings are planned.");

        TextView status = text("DEVELOPMENT BUILD  •  ENGINE NOT YET INTEGRATED", 11, true);
        status.setGravity(Gravity.CENTER);
        status.setAlpha(0.7f);
        LinearLayout.LayoutParams statusParams =
            new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(12);
        content.addView(status, statusParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(content);
        setContentView(scroll);
    }
}
