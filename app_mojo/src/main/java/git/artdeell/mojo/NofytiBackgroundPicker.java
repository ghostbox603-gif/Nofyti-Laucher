package git.artdeell.mojo;

import android.app.Dialog;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

/**
 * Glass dialog for choosing the launcher background. Call {@link #show(Context)} from anywhere
 * (e.g. a click on the "Background" row of the Settings screen). The change applies live.
 */
public final class NofytiBackgroundPicker {
    private NofytiBackgroundPicker() {}

    public static Dialog show(Context context) {
        final Resources res = context.getResources();
        final Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        final int gap = res.getDimensionPixelSize(R.dimen.nofyti_gap);
        final int thumbW = res.getDimensionPixelSize(R.dimen._110sdp);
        final int thumbH = thumbW * 9 / 16;
        final float radius = res.getDimension(R.dimen.nofyti_r_card);
        final float density = res.getDisplayMetrics().density;
        final Typeface bold = ResourcesCompat.getFont(context, R.font.noto_sans_bold);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(gap + gap / 2, gap + gap / 2, gap + gap / 2, gap + gap / 2);
        root.setBackgroundResource(R.drawable.nofyti_glass_popup);

        TextView title = new TextView(context);
        title.setText(R.string.nofyti_bg_title);
        title.setTypeface(bold);
        title.setTextColor(ContextCompat.getColor(context, R.color.nofyti_text));
        title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, res.getDimension(R.dimen._14sdp));
        root.addView(title, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = gap;
        HorizontalScrollView scroll = new HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.addView(row);
        root.addView(scroll, rowLp);

        final int count = NofytiBackgrounds.VIDEOS.length;
        final ImageView[] thumbs = new ImageView[count];
        final TextView[] labels = new TextView[count];
        final int accent = ContextCompat.getColor(context, R.color.nofyti_accent);

        for (int i = 0; i < count; i++) {
            final int index = i;
            LinearLayout item = new LinearLayout(context);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);

            ImageView img = new ImageView(context);
            img.setImageResource(NofytiBackgrounds.POSTERS[i]);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setClipToOutline(true);
            img.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius * 0.75f);
                }
            });
            thumbs[i] = img;
            item.addView(img, new LinearLayout.LayoutParams(thumbW, thumbH));

            TextView label = new TextView(context);
            label.setText(NofytiBackgrounds.NAMES[i]);
            label.setTypeface(bold);
            label.setSingleLine(true);
            label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, res.getDimension(R.dimen.nofyti_desc_size));
            label.setGravity(Gravity.CENTER);
            labels[i] = label;
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(thumbW, ViewGroup.LayoutParams.WRAP_CONTENT);
            llp.topMargin = gap / 2;
            item.addView(label, llp);

            item.setOnClickListener(v -> {
                NofytiBackgrounds.set(context, index);
                refresh(context, thumbs, labels, radius, density, accent);
            });
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) ilp.leftMargin = gap;
            row.addView(item, ilp);
        }
        refresh(context, thumbs, labels, radius, density, accent);

        dialog.setContentView(root);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setDimAmount(0.25f); // keep the live background visible while choosing
            window.setLayout(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
        return dialog;
    }

    private static void refresh(Context context, ImageView[] thumbs, TextView[] labels,
                                float radius, float density, int accent) {
        int selected = NofytiBackgrounds.get(context);
        int text = ContextCompat.getColor(context, R.color.nofyti_text);
        int dim = ContextCompat.getColor(context, R.color.nofyti_text_dim);
        for (int i = 0; i < thumbs.length; i++) {
            boolean on = i == selected;
            GradientDrawable ring = new GradientDrawable();
            ring.setCornerRadius(radius * 0.75f);
            ring.setStroke(Math.round(on ? 2.5f * density : density), on ? accent : 0x59FFFFFF);
            if (Build.VERSION.SDK_INT >= 23) thumbs[i].setForeground(ring);
            else thumbs[i].setBackground(ring);
            labels[i].setTextColor(on ? accent : (i == selected ? text : dim));
        }
    }
}
