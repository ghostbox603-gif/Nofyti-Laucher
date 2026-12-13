package git.artdeell.mojo;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.DrawableRes;
import androidx.annotation.RawRes;
import androidx.annotation.StringRes;

import java.util.concurrent.CopyOnWriteArrayList;

/** The list of selectable launcher backgrounds + the saved choice. */
public final class NofytiBackgrounds {
    public interface Listener { void onBackgroundChanged(int index); }

    private static final String PREFS = "nofyti_ui";
    private static final String KEY = "background_index";

    @RawRes public static final int[] VIDEOS = {R.raw.nofyti_bg, R.raw.nofyti_bg2, R.raw.nofyti_bg3};
    @DrawableRes public static final int[] POSTERS = {R.drawable.nofyti_bg_poster, R.drawable.nofyti_bg2_poster, R.drawable.nofyti_bg3_poster};
    @StringRes public static final int[] NAMES = {R.string.nofyti_bg_name_1, R.string.nofyti_bg_name_2, R.string.nofyti_bg_name_3};

    private static final CopyOnWriteArrayList<Listener> sListeners = new CopyOnWriteArrayList<>();
    private static int sCached = -1;

    private NofytiBackgrounds() {}

    public static int get(Context context) {
        if (sCached < 0) {
            SharedPreferences sp = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            sCached = sp.getInt(KEY, 0);
        }
        return (sCached >= 0 && sCached < VIDEOS.length) ? sCached : 0;
    }

    public static void set(Context context, int index) {
        if (index < 0 || index >= VIDEOS.length || index == get(context)) return;
        sCached = index;
        context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY, index).apply();
        for (Listener l : sListeners) l.onBackgroundChanged(index);
    }

    public static void addListener(Listener l) { sListeners.addIfAbsent(l); }

    public static void removeListener(Listener l) { sListeners.remove(l); }
}
