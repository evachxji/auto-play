package com.yechen.autoplay;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;

final class Ui {
    static final int BACKGROUND = Color.rgb(244, 243, 238);
    static final int INK = Color.rgb(23, 26, 23);
    static final int MUTED = Color.rgb(108, 112, 102);
    static final int ACCENT = Color.rgb(200, 241, 105);

    private Ui() {}

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context context, String value, int size, int color) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    static GradientDrawable rounded(Context context, int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(context, radius));
        return drawable;
    }

    static LinearLayout card(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(context, 20), dp(context, 20), dp(context, 20), dp(context, 20));
        card.setBackground(rounded(context, Color.WHITE, 26));
        return card;
    }

    static void stylePrimary(Button button) {
        button.setTextColor(INK);
        button.setTextSize(18);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setBackgroundResource(R.drawable.bg_primary_button);
        button.setStateListAnimator(null);
    }

    static void styleSecondary(Button button) {
        button.setTextColor(INK);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setBackgroundResource(R.drawable.bg_secondary_button);
        button.setStateListAnimator(null);
    }

    static void styleOption(RadioButton button) {
        button.setTextColor(INK);
        button.setTextSize(16);
        button.setLineSpacing(0, 1.15f);
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setPadding(dp(button.getContext(), 16), dp(button.getContext(), 12),
                dp(button.getContext(), 12), dp(button.getContext(), 12));
        button.setButtonTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{Color.rgb(75, 105, 30), Color.rgb(155, 160, 148)}));
        button.setBackgroundResource(R.drawable.bg_option);
    }
}
