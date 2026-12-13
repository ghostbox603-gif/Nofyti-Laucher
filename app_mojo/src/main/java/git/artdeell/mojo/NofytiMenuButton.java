package git.artdeell.mojo;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.kdt.mcgui.LauncherMenuButton;

/**
 * Premium glass menu card: a glowing icon chip on the left, then the title and a short description
 * (nofytiDesc) drawn as ONE block that is centered vertically together with the icon.
 * The TextView text itself is kept (for accessibility / click handling) but painted transparent;
 * the visible title is drawn here so title + description can be centered as a group and never overflow.
 */
public class NofytiMenuButton extends LauncherMenuButton {
    private static final long GLOW_MS = 160;
    private static final int RING_IDLE = 0x47FFFFFF;
    private static final int RING_GLOW = 0xE639FF9A;

    private final TextPaint mTitlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mDescPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mChipFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mChipRing = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint.FontMetrics mTitleFm = new Paint.FontMetrics();
    private final Paint.FontMetrics mDescFm = new Paint.FontMetrics();
    private final RectF mChipRect = new RectF();
    private final ArgbEvaluator mArgb = new ArgbEvaluator();
    private final float mIconSize, mChipSize, mChipRadius, mTextGap;
    private final String mDesc;

    private float mGlow, mGlowTarget;
    private ValueAnimator mGlowAnim;
    private String mTitleSrc, mTitleFit, mDescFit;
    private int mFitWidth = -1;

    public NofytiMenuButton(@NonNull Context context) {
        this(context, null);
    }

    public NofytiMenuButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        Resources res = getResources();

        TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.NofytiMenuButton);
        mDesc = ta.getString(R.styleable.NofytiMenuButton_nofytiDesc);
        ta.recycle();

        mIconSize = res.getDimension(R.dimen.nofyti_chip_icon);
        mChipSize = res.getDimension(R.dimen.nofyti_chip);
        mChipRadius = res.getDimension(R.dimen.nofyti_chip_radius);
        mTextGap = res.getDimension(R.dimen.nofyti_text_gap);

        Typeface bold = ResourcesCompat.getFont(context, R.font.noto_sans_bold);
        mTitlePaint.setTypeface(bold);
        mTitlePaint.setTextSize(res.getDimension(R.dimen.nofyti_title_size));
        mTitlePaint.setColor(ContextCompat.getColor(context, R.color.nofyti_text));
        mDescPaint.setTextSize(res.getDimension(R.dimen.nofyti_desc_size));
        mDescPaint.setColor(ContextCompat.getColor(context, R.color.nofyti_text_dim));

        mChipFill.setShader(new LinearGradient(0f, 0f, 0f, mChipSize,
                0x5239FF9A, 0x2E38A0FF, Shader.TileMode.CLAMP));
        mChipRing.setStyle(Paint.Style.STROKE);
        mChipRing.setStrokeWidth(res.getDisplayMetrics().density);
        mChipRing.setColor(RING_IDLE);

        // The real TextView text is invisible: the title is painted in onDraw (see class doc).
        setAllCaps(false);
        setTypeface(bold);
        setSingleLine(true);
        setEllipsize(TextUtils.TruncateAt.END);
        setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        setTextColor(0x00000000);

        // Symmetric vertical padding => the icon is centered exactly. The icon sits in the middle of the chip.
        float chipInset = (mChipSize - mIconSize) / 2f;
        float cardPad = res.getDimension(R.dimen.nofyti_card_pad);
        setCompoundDrawablePadding(Math.round(chipInset + cardPad));
        setPaddingRelative(Math.round(cardPad + chipInset), 0, Math.round(cardPad), 0);

        int[] sizes = getExtendedViewData().getSizeCompounds();
        sizes[0] = Math.round(mIconSize);
        getExtendedViewData().setSizeCompounds(sizes);
        postProcessDrawables();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final int w = getWidth(), h = getHeight();
        final boolean rtl = getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;

        // 1) glowing icon chip, behind the icon
        float cx = rtl ? w - getPaddingRight() - mIconSize / 2f : getPaddingLeft() + mIconSize / 2f;
        mChipRect.set(cx - mChipSize / 2f, h / 2f - mChipSize / 2f, cx + mChipSize / 2f, h / 2f + mChipSize / 2f);
        int save = canvas.save();
        canvas.translate(mChipRect.left, mChipRect.top);
        canvas.drawRoundRect(0f, 0f, mChipSize, mChipSize, mChipRadius, mChipRadius, mChipFill);
        canvas.restoreToCount(save);
        mChipRing.setColor((Integer) mArgb.evaluate(mGlow, RING_IDLE, RING_GLOW));
        mChipRect.inset(0.5f, 0.5f);
        canvas.drawRoundRect(mChipRect, mChipRadius, mChipRadius, mChipRing);

        // 2) icon (compound drawable) + the invisible TextView text
        super.onDraw(canvas);

        // 3) title + description as one vertically centered block
        int left = getCompoundPaddingLeft();
        int avail = w - left - getCompoundPaddingRight();
        if (avail <= 0) return;
        CharSequence title = getText();
        String titleStr = title == null ? "" : title.toString();
        if (avail != mFitWidth || !titleStr.equals(mTitleSrc)) {
            mFitWidth = avail;
            mTitleSrc = titleStr;
            mTitleFit = TextUtils.ellipsize(titleStr, mTitlePaint, avail, TextUtils.TruncateAt.END).toString();
            mDescFit = mDesc == null ? null
                    : TextUtils.ellipsize(mDesc, mDescPaint, avail, TextUtils.TruncateAt.END).toString();
        }
        mTitlePaint.getFontMetrics(mTitleFm);
        float titleH = mTitleFm.descent - mTitleFm.ascent;
        float titleBaseline;
        float descBaseline = 0f;
        if (mDescFit != null) {
            mDescPaint.getFontMetrics(mDescFm);
            float descH = mDescFm.descent - mDescFm.ascent;
            float top = (h - (titleH + mTextGap + descH)) / 2f;
            titleBaseline = top - mTitleFm.ascent;
            descBaseline = top + titleH + mTextGap - mDescFm.ascent;
        } else {
            titleBaseline = (h - titleH) / 2f - mTitleFm.ascent;
        }
        float tx = rtl ? w - getCompoundPaddingRight() - mTitlePaint.measureText(mTitleFit) : left;
        canvas.drawText(mTitleFit, tx, titleBaseline, mTitlePaint);
        if (mDescFit != null) {
            float dx = rtl ? w - getCompoundPaddingRight() - mDescPaint.measureText(mDescFit) : left;
            canvas.drawText(mDescFit, dx, descBaseline, mDescPaint);
        }
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (mChipFill == null) return; // called from the super constructor before fields exist
        float target = (isPressed() || isHovered() || isFocused()) ? 1f : 0f;
        if (target == mGlowTarget) return;
        mGlowTarget = target;
        if (mGlowAnim != null) mGlowAnim.cancel();
        mGlowAnim = ValueAnimator.ofFloat(mGlow, target);
        mGlowAnim.setDuration(GLOW_MS);
        mGlowAnim.addUpdateListener(a -> {
            mGlow = (float) a.getAnimatedValue();
            invalidate();
        });
        mGlowAnim.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (mGlowAnim != null) mGlowAnim.cancel();
        super.onDetachedFromWindow();
    }
}
