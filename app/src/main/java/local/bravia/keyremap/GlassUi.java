package local.bravia.keyremap;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;

final class GlassUi {
    static final int INK = 0xFFF5F5F7;
    static final int MUTED = 0xFFB1B2BA;
    static final int FAINT = 0xFF8D8F98;
    static final int MINT = 0xFF83D8A8;
    static final int AMBER = 0xFFF2CD8A;
    static final int LINE = 0x24F1F1F8;

    enum Glyph { REMOTE, ACCESS, GLOBE, BACK }

    final Context context;
    final float scale;

    GlassUi(Context context, float scale) {
        this.context = context;
        this.scale = scale;
    }

    int px(float value) {
        return Math.round(value * scale);
    }

    void place(FrameLayout parent, View view, int x, int y, int width, int height) {
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(px(width), px(height));
        params.leftMargin = px(x);
        params.topMargin = px(y);
        parent.addView(view, params);
    }

    FrameLayout frame() {
        FrameLayout frame = new FrameLayout(context);
        frame.setClipChildren(false);
        frame.setClipToPadding(false);
        frame.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        return frame;
    }

    GradientDrawable shape(int radius, int top, int bottom, int stroke, float strokeWidth) {
        GradientDrawable drawable = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{top, bottom});
        drawable.setCornerRadius(px(radius));
        if (strokeWidth > 0) drawable.setStroke(Math.max(1, px(strokeWidth)), stroke);
        return drawable;
    }

    FrameLayout panel(FrameLayout parent, int x, int y, int width, int height) {
        FrameLayout panel = frame();
        panel.setBackground(shape(36, 0x24F0F0F8, 0x0FC7C8D4, LINE, 1));
        panel.setElevation(px(10));
        place(parent, panel, x, y, width, height);
        return panel;
    }

    TextView text(CharSequence value, int size, int color, boolean strong, int gravity, int lines) {
        TextView text = new TextView(context);
        styleText(text, value, size, color, strong, gravity, lines);
        return text;
    }

    private void styleText(TextView text, CharSequence value, int size, int color,
                           boolean strong, int gravity, int lines) {
        text.setText(value);
        text.setTextColor(color);
        text.setGravity(gravity);
        text.setIncludeFontPadding(false);
        text.setTypeface(Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        text.setMaxLines(lines);
        text.setEllipsize(TextUtils.TruncateAt.END);
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(size));
        text.setAutoSizeTextTypeUniformWithConfiguration(Math.max(1, px(size * .72f)),
                Math.max(2, px(size)), 1, TypedValue.COMPLEX_UNIT_PX);
    }

    TextView label(FrameLayout parent, CharSequence value, int size, int color, boolean strong,
                   int gravity, int lines, int x, int y, int width, int height) {
        TextView text = text(value, size, color, strong, gravity, lines);
        place(parent, text, x, y, width, height);
        return text;
    }

    Button button(FrameLayout parent, CharSequence value, boolean primary, int x, int y,
                  int width, int height, Runnable action) {
        Button button = new Button(context);
        button.setAllCaps(false);
        button.setStateListAnimator(null);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(px(18), px(6), px(18), px(6));
        button.setBackgroundTintList(null);
        styleText(button, value, 27, primary ? 0xFF17181B : INK, true, Gravity.CENTER, 2);
        focusable(button, 25, primary, false, action);
        place(parent, button, x, y, width, height);
        return button;
    }

    void focusable(View view, int radius, boolean primary, boolean tile, Runnable action) {
        int top = primary ? 0xFFECECF1 : tile ? 0x1DF0F0F8 : 0x26EBEBF3;
        int bottom = primary ? 0xFFC7C8D0 : tile ? 0x0AA9A9B5 : 0x15ACADB8;
        int focusedTop = primary ? 0xFFFFFFFF : 0x38F2F2F9;
        int focusedBottom = primary ? 0xFFE0E0E7 : 0x1CB1B2C0;

        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_focused},
                shape(radius, focusedTop, focusedBottom, INK, 3));
        background.addState(new int[]{android.R.attr.state_pressed},
                shape(radius, focusedTop, focusedBottom, INK, 3));
        background.addState(new int[]{}, shape(radius, top, bottom, 0x2BF2F2F8, 1));
        view.setBackground(background);
        view.setDefaultFocusHighlightEnabled(false);
        view.setFocusable(true);
        view.setClickable(true);
        view.setId(View.generateViewId());
        view.setOnClickListener(v -> action.run());
        view.setOnFocusChangeListener((v, focused) -> {
            float zoom = focused ? (tile ? 1.045f : 1.018f) : 1f;
            v.animate().scaleX(zoom).scaleY(zoom).setDuration(160).start();
            v.setTranslationZ(focused ? px(14) : 0);
        });
    }

    void glyph(FrameLayout parent, Glyph kind, int x, int y, int size, boolean framed) {
        View glyph = new GlyphView(context, kind);
        if (framed) glyph.setBackground(shape(21, 0x29ECEDF3, 0x0F9698A4, 0x3BF0F0F8, 1));
        glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        place(parent, glyph, x, y, size, size);
    }

    static final class Backdrop extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Shader base;
        private Shader top;
        private Shader bottom;

        Backdrop(Context context) {
            super(context);
        }

        @Override
        protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            if (width == 0 || height == 0) return;
            base = new LinearGradient(0, 0, width, height,
                    new int[]{0xFF16171B, 0xFF0C0D10, 0xFF090A0D},
                    new float[]{0, .5f, 1}, Shader.TileMode.CLAMP);
            top = ellipse(width * .13f, 0, width * .62f, height * .58f, 0x268C8F9D);
            bottom = ellipse(width * .98f, height * .9f, width * .52f, height * .6f, 0x1C4F5463);
        }

        private Shader ellipse(float x, float y, float width, float height, int color) {
            RadialGradient shader = new RadialGradient(0, 0, 1,
                    color, Color.TRANSPARENT, Shader.TileMode.CLAMP);
            Matrix matrix = new Matrix();
            matrix.setScale(width, height);
            matrix.postTranslate(x, y);
            shader.setLocalMatrix(matrix);
            return shader;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (base == null) return;
            paint.setShader(base);
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
            paint.setShader(top);
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
            paint.setShader(bottom);
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
        }
    }

    private static final class GlyphView extends View {
        private final Glyph kind;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        GlyphView(Context context, Glyph kind) {
            super(context);
            this.kind = kind;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.save();
            canvas.scale(getWidth() / 68f, getHeight() / 68f);
            paint.setColor(0xFFE7E7EE);
            paint.setStrokeWidth(2.5f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStyle(Paint.Style.STROKE);
            switch (kind) {
                case REMOTE:
                    canvas.drawRoundRect(22, 13, 46, 55, 9, 9, paint);
                    canvas.drawCircle(34, 26, 5, paint);
                    canvas.drawLine(29, 38, 39, 38, paint);
                    canvas.drawLine(29, 45, 39, 45, paint);
                    break;
                case ACCESS:
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(34, 19, 5, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(3.2f);
                    canvas.drawLine(21, 30, 47, 30, paint);
                    canvas.drawLine(34, 29, 34, 43, paint);
                    canvas.drawLine(34, 43, 26, 53, paint);
                    canvas.drawLine(34, 43, 42, 53, paint);
                    break;
                case GLOBE:
                    canvas.drawCircle(34, 34, 14, paint);
                    canvas.drawOval(28, 20, 40, 48, paint);
                    canvas.drawLine(20, 34, 48, 34, paint);
                    break;
                case BACK:
                    canvas.drawLine(40, 24, 30, 34, paint);
                    canvas.drawLine(30, 34, 40, 44, paint);
                    break;
            }
            canvas.restore();
        }
    }

    static final class SwitchMark extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean checked;
        private float position;
        private ValueAnimator animator;

        SwitchMark(Context context) {
            super(context);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void setChecked(boolean checked) {
            if (this.checked == checked) return;
            this.checked = checked;
            if (animator != null) animator.cancel();
            float destination = checked ? 1f : 0f;
            if (!isLaidOut()) {
                position = destination;
                invalidate();
                return;
            }
            animator = ValueAnimator.ofFloat(position, destination);
            animator.setDuration(180);
            animator.addUpdateListener(animation -> {
                position = (float) animation.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.save();
            canvas.scale(getWidth() / 78f, getHeight() / 44f);
            paint.setColor(checked ? 0xFF5A9E77 : 0xFF494B53);
            canvas.drawRoundRect(0, 0, 78, 44, 22, 22, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1);
            paint.setColor(0x55F5F5FA);
            canvas.drawRoundRect(.5f, .5f, 77.5f, 43.5f, 22, 22, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(checked ? 0xFFF5F7F6 : 0xFFE6E6ED);
            canvas.drawCircle(22 + 34 * position, 22, 17, paint);
            canvas.restore();
        }
    }
}
