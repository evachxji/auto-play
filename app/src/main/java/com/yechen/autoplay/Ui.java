package com.yechen.autoplay;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.RadioButton;
import android.widget.TextView;
import java.util.List;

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

    interface OnSelectedListener {
        void onSelected(int index);
    }

    static AlertDialog showChoicePicker(Context context, String title, List<String> options,
            int selectedIndex, OnSelectedListener listener) {
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        TextView heading = text(context, title, 22, INK);
        heading.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        heading.setPadding(dp(context, 4), dp(context, 12), dp(context, 4), dp(context, 16));
        content.addView(heading);

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        int maxHeight = Math.min(dp(context, 520),
                (int) (context.getResources().getDisplayMetrics().heightPixels * 0.58f));
        content.addView(scroll, new LinearLayout.LayoutParams(-1,
                options.size() > 7 ? maxHeight : -2));

        AlertDialog dialog = new AlertDialog.Builder(context).create();
        for (int i = 0; i < options.size(); i++) {
            int index = i;
            TextView option = text(context, options.get(i), 16,
                    i == selectedIndex ? INK : MUTED);
            option.setGravity(Gravity.CENTER_VERTICAL);
            option.setSingleLine(true);
            option.setPadding(dp(context, 18), 0, dp(context, 18), 0);
            option.setTypeface(Typeface.create("sans-serif-medium",
                    i == selectedIndex ? Typeface.BOLD : Typeface.NORMAL));
            if (i == selectedIndex) {
                option.setText("✓  " + options.get(i));
                option.setBackground(rounded(context, 0xFFEDF8D9, 15));
            }
            option.setOnClickListener(view -> {
                listener.onSelected(index);
                dialog.dismiss();
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(context, 54));
            params.setMargins(0, dp(context, 3), 0, dp(context, 3));
            list.addView(option, params);
        }
        dialog.setView(content, dp(context, 22), dp(context, 8), dp(context, 22), 0);
        dialog.setButton(AlertDialog.BUTTON_NEGATIVE, "取消", (d, which) -> d.dismiss());
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) window.setBackgroundDrawable(rounded(context, Color.WHITE, 26));
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(MUTED);
        return dialog;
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
