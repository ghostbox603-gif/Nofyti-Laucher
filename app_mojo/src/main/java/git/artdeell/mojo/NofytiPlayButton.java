package git.artdeell.mojo;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.res.ResourcesCompat;

/**
 * Large glass-emerald PLAY button: pulsing glow bands, a light sweep across the body and a press-scale effect.
 * One animator drives everything and it stops while the window is hidden.
 */
public class NofytiPlayButton extends AppCompatButton {
    private static final long CYCLE_MS = 2800;
    private static final float SWEEP_PART = 0.4f;

    private final float mDensity;
    private final Paint mShinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix mShineMatrix = new Matrix();
    private final RectF mBody = new RectF();
    private final Path mClip = new Path();
    private LinearGradient mShineShader;
    private float mShineWidth;
    private float mPhase;
    private ValueAnimator mPulse;
    private Drawable mGlowOuter, mGlowMid, mGlowInner;
    private float mBaseTextSize;

    public NofytiPlayButton(Context context) {
        this(context, null);
    }

    public NofytiPlayButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        Resources res = getResources();
        mDensity = res.getDisplayMetrics().density;

        setTypeface(ResourcesCompat.getFont(context, R.font.noto_sans_bold));
        setAllCaps(true);
        setTextColor(Color.WHITE);
        mBaseTextSize = res.getDimension(R.dimen.nofyti_play_text);
        setTextSize(TypedValue.COMPLEX_UNIT_PX, mBaseTextSize);
        setMaxLines(1);
        setLetterSpacing(0.16f);
        setGravity(Gravity.CENTER);
        setPadding(0, 0, 0, 0);
        setShadowLayer(res.getDimensionPixelSize(R.dimen._6sdp), 0f, 2f * mDensity, 0xCC00351A);
        setStateListAnimator(null);

        Drawable bg = ResourcesCompat.getDrawable(res, R.drawable.nofyti_play_bg, null);
        if (bg != null) {
            bg = bg.mutate();
            setBackground(bg);
            if (bg instanceof LayerDrawable) {
                LayerDrawable layers = (LayerDrawable) bg;
                mGlowOuter = layers.findDrawableByLayerId(R.id.nofyti_glow_outer);
                mGlowMid = layers.findDrawableByLayerId(R.id.nofyti_glow_mid);
                mGlowInner = layers.findDrawableByLayerId(R.id.nofyti_glow_inner);
            }
        }
        mShinePaint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float inset = getResources().getDimension(R.dimen.nofyti_play_inset);
        float radius = getResources().getDimension(R.dimen.nofyti_play_radius);
        mBody.set(inset, inset, w - inset, h - inset);
        mClip.reset();
        mClip.addRoundRect(mBody, radius, radius, Path.Direction.CW);
        mShineWidth = Math.max(1f, mBody.width() * 0.28f);
        mShineShader = new LinearGradient(0f, 0f, mShineWidth, mShineWidth * 0.4f,
                new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
        mShinePaint.setShader(mShineShader);
        fitText();
    }

    /** Shrinks the label if it would overflow the glass body, so the text can never be clipped. */
    private void fitText() {
        if (mBaseTextSize <= 0f || mBody == null || mBody.isEmpty()) return;
        CharSequence t = getText();
        if (t == null || t.length() == 0) return;
        CharSequence shown = getTransformationMethod() != null
                ? getTransformationMethod().getTransformation(t, this) : t;
        TextPaint p = new TextPaint(getPaint());
        p.setTextSize(mBaseTextSize);
        float avail = mBody.width() - 2f * getResources().getDimension(R.dimen._8sdp);
        float need = p.measureText(shown, 0, shown.length());
        float size = need > avail ? Math.max(mBaseTextSize * 0.55f, mBaseTextSize * avail / need) : mBaseTextSize;
        if (Math.abs(size - getTextSize()) > 0.5f) setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
    }

    @Override
    protected void onTextChanged(CharSequence text, int start, int lengthBefore, int lengthAfter) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter);
        fitText();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mShineShader != null && mPhase < SWEEP_PART && !mBody.isEmpty()) {
            float p = mPhase / SWEEP_PART;
            float x = mBody.left - mShineWidth + (mBody.width() + mShineWidth) * p;
            mShineMatrix.setTranslate(x, mBody.top);
            mShineShader.setLocalMatrix(mShineMatrix);
            int save = canvas.save();
            canvas.clipPath(mClip);
            canvas.drawRect(mBody, mShinePaint);
            canvas.restoreToCount(save);
        }
        super.onDraw(canvas);
    }

    private void updateGlow() {
        double wave = 0.5 + 0.5 * Math.sin(mPhase * 2.0 * Math.PI);
        int alpha = (int) (255 * (0.5 + 0.5 * wave));
        if (mGlowOuter != null) mGlowOuter.setAlpha(alpha);
        if (mGlowMid != null) mGlowMid.setAlpha(alpha);
        if (mGlowInner != null) mGlowInner.setAlpha(alpha);
    }

    private void startPulse() {
        if (mPulse != null) return;
        mPulse = ValueAnimator.ofFloat(0f, 1f);
        mPulse.setDuration(CYCLE_MS);
        mPulse.setRepeatCount(ValueAnimator.INFINITE);
        mPulse.setInterpolator(new LinearInterpolator());
        mPulse.addUpdateListener(a -> {
            mPhase = (float) a.getAnimatedValue();
            updateGlow();
            invalidate();
        });
        mPulse.start();
    }

    private void stopPulse() {
        if (mPulse != null) {
            mPulse.cancel();
            mPulse = null;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getWindowVisibility() == View.VISIBLE) startPulse();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopPulse();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == View.VISIBLE) startPulse(); else stopPulse();
    }

    @Override
    public void setPressed(boolean pressed) {
        super.setPressed(pressed);
        updateScale();
    }

    @Override
    public void onHoverChanged(boolean hovered) {
        super.onHoverChanged(hovered);
        updateScale();
    }

    private void updateScale() {
        float s = isPressed() ? 0.96f : (isHovered() ? 1.03f : 1f);
        animate().scaleX(s).scaleY(s).setDuration(120).start();
    }
}
