package com.yechen.autoplay;

import android.animation.ValueAnimator;
import android.accessibilityservice.AccessibilityService;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

final class AutomationOverlay {
    private static final int[] BEAM_COLORS = {
            0xFFC8F169, 0xFF62E6DA, 0xFF67A7FF, 0xFFA97CFF,
            0xFFFF7AA2, 0xFFFFC868, 0xFFC8F169
    };
    private final AccessibilityService service;
    private final WindowManager windows;
    private CapsuleLayout bubble;
    private TextView status;
    private View ring;
    private EdgeBeamView edge;
    private ValueAnimator breathing;
    private boolean completing;
    private final Runnable collapseRunnable = this::collapse;

    AutomationOverlay(AccessibilityService service) {
        this.service = service;
        windows = service.getSystemService(WindowManager.class);
    }

    void show(String message) {
        if (message == null || message.trim().isEmpty()) return;
        resetCompletion();
        if (bubble == null) attach();
        if (bubble == null || message.contentEquals(status.getText())) return;
        status.setText(message);
    }

    void complete() {
        show("任务完成~");
        if (bubble == null) return;
        completing = true;
        bubble.postDelayed(collapseRunnable, 2_000);
    }

    void hide() {
        completing = false;
        if (breathing != null) {
            breathing.cancel();
            breathing = null;
        }
        if (bubble != null) {
            bubble.removeCallbacks(collapseRunnable);
            bubble.animate().cancel();
        }
        if (edge != null) edge.animate().cancel();
        if (bubble != null && bubble.isAttachedToWindow()) windows.removeView(bubble);
        if (edge != null && edge.isAttachedToWindow()) windows.removeView(edge);
        bubble = null;
        status = null;
        ring = null;
        edge = null;
    }

    private void resetCompletion() {
        if (!completing) return;
        completing = false;
        if (bubble != null) {
            bubble.removeCallbacks(collapseRunnable);
            bubble.animate().cancel();
            bubble.setAlpha(1f);
            bubble.setScaleX(1f);
            bubble.setScaleY(1f);
            bubble.setTranslationY(0f);
        }
        if (edge != null) {
            edge.animate().cancel();
            edge.setAlpha(1f);
        }
    }

    private void collapse() {
        if (!completing || bubble == null) return;
        DecelerateInterpolator interpolator = new DecelerateInterpolator();
        bubble.animate()
                .scaleX(0.2f)
                .scaleY(0.65f)
                .alpha(0f)
                .translationY(-dp(8))
                .setDuration(380)
                .setInterpolator(interpolator)
                .withEndAction(this::hide)
                .start();
        if (edge != null) {
            edge.animate().alpha(0f).setDuration(380).setInterpolator(interpolator).start();
        }
    }

    private void attach() {
        edge = new EdgeBeamView(service);
        WindowManager.LayoutParams edgeParams = new WindowManager.LayoutParams(-1, -1,
                windowType(), edgeWindowFlags(), PixelFormat.TRANSLUCENT);
        edgeParams.gravity = Gravity.TOP | Gravity.START;
        edgeParams.setTitle("自动播放屏幕轮廓");
        if (Build.VERSION.SDK_INT >= 28) {
            edgeParams.layoutInDisplayCutoutMode = Build.VERSION.SDK_INT >= 30
                    ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        if (Build.VERSION.SDK_INT >= 30) edgeParams.setFitInsetsTypes(0);
        windows.addView(edge, edgeParams);

        bubble = new CapsuleLayout(service);
        bubble.setOrientation(LinearLayout.HORIZONTAL);
        bubble.setGravity(Gravity.CENTER_VERTICAL);
        bubble.setPadding(dp(15), dp(11), dp(17), dp(11));
        bubble.setElevation(dp(10));
        bubble.setClipToOutline(true);
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF24262D, 0xFF14151A});
        background.setCornerRadius(dp(24));
        bubble.setBackground(background);

        FrameLayout mark = new FrameLayout(service);
        ring = new View(service);
        GradientDrawable ringBackground = new GradientDrawable();
        ringBackground.setColor(Color.TRANSPARENT);
        ringBackground.setStroke(dp(2), 0xFFC8F169);
        ringBackground.setCornerRadius(dp(12));
        ring.setBackground(ringBackground);
        mark.addView(ring, new FrameLayout.LayoutParams(dp(24), dp(24)));
        View dot = new View(service);
        GradientDrawable dotBackground = new GradientDrawable();
        dotBackground.setColor(0xFFC8F169);
        dotBackground.setCornerRadius(dp(3));
        dot.setBackground(dotBackground);
        FrameLayout.LayoutParams dotParams = new FrameLayout.LayoutParams(dp(6), dp(6));
        dotParams.gravity = Gravity.CENTER;
        mark.addView(dot, dotParams);
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(dp(24), dp(24));
        markParams.setMargins(0, 0, dp(11), 0);
        bubble.addView(mark, markParams);

        status = new TextView(service);
        status.setTextColor(0xFFF4F5F8);
        status.setTextSize(14);
        status.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        status.setSingleLine(true);
        status.setEllipsize(TextUtils.TruncateAt.END);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setMaxWidth(service.getResources().getDisplayMetrics().widthPixels - dp(112));
        bubble.addView(status, new LinearLayout.LayoutParams(-2, -2));

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(-2, -2,
                windowType(), windowFlags(), PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        params.y = dp(12);
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING;
        params.setTitle("自动播放当前步骤");
        if (Build.VERSION.SDK_INT >= 30) params.setFitInsetsTypes(0);
        windows.addView(bubble, params);

        breathing = ValueAnimator.ofFloat(0f, 1f);
        breathing.setDuration(3600);
        breathing.setRepeatCount(ValueAnimator.INFINITE);
        breathing.setInterpolator(new LinearInterpolator());
        breathing.addUpdateListener(animation -> {
            float phase = (float) animation.getAnimatedValue();
            float wave = (float) (Math.sin(phase * Math.PI * 2) + 1) / 2;
            ring.setAlpha(0.3f + 0.7f * wave);
            edge.setPhase(phase);
            bubble.setPhase(phase);
        });
        breathing.start();
    }

    private int dp(int value) { return Ui.dp(service, value); }

    static int windowType() { return WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY; }

    static int windowFlags() {
        return WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
    }

    static int edgeWindowFlags() { return windowFlags() | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS; }

    private static final class CapsuleLayout extends LinearLayout {
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bounds = new RectF();
        private final Matrix shaderMatrix = new Matrix();
        private SweepGradient gradient;
        private float phase;

        CapsuleLayout(android.content.Context context) {
            super(context);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(Ui.dp(context, 2));
            stroke.setAlpha(245);
        }

        void setPhase(float value) {
            phase = value;
            invalidate();
        }

        @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            super.onSizeChanged(width, height, oldWidth, oldHeight);
            gradient = new SweepGradient(width / 2f, height / 2f, BEAM_COLORS, null);
        }

        @Override protected void dispatchDraw(Canvas canvas) {
            super.dispatchDraw(canvas);
            if (gradient == null) return;
            shaderMatrix.setRotate(phase * 360, getWidth() / 2f, getHeight() / 2f);
            gradient.setLocalMatrix(shaderMatrix);
            stroke.setShader(gradient);
            float inset = Ui.dp(getContext(), 1);
            float radius = Ui.dp(getContext(), 24);
            bounds.set(inset, inset, getWidth() - inset, getHeight() - inset);
            canvas.drawRoundRect(bounds, radius, radius, stroke);
        }
    }

    private static final class EdgeBeamView extends View {
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bounds = new RectF();
        private final Matrix shaderMatrix = new Matrix();
        private SweepGradient gradient;
        private float phase;

        EdgeBeamView(android.content.Context context) {
            super(context);
            glow.setStyle(Paint.Style.STROKE);
            glow.setStrokeWidth(Ui.dp(context, 8));
            glow.setAlpha(38);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(Ui.dp(context, 2));
            stroke.setAlpha(235);
        }

        void setPhase(float value) {
            phase = value;
            invalidate();
        }

        @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            super.onSizeChanged(width, height, oldWidth, oldHeight);
            gradient = new SweepGradient(width / 2f, height / 2f, BEAM_COLORS, null);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (gradient == null) return;
            shaderMatrix.setRotate(phase * 360, getWidth() / 2f, getHeight() / 2f);
            gradient.setLocalMatrix(shaderMatrix);
            glow.setShader(gradient);
            stroke.setShader(gradient);
            float inset = Ui.dp(getContext(), 2);
            float radius = Ui.dp(getContext(), 32);
            bounds.set(inset, inset, getWidth() - inset, getHeight() - inset);
            canvas.drawRoundRect(bounds, radius, radius, glow);
            canvas.drawRoundRect(bounds, radius, radius, stroke);
        }
    }
}
