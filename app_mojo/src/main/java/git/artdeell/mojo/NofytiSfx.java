package git.artdeell.mojo;

import android.app.Activity;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.CompoundButton;
import android.widget.ImageButton;

import androidx.annotation.RawRes;

/** Short UI sounds for the launcher screens. Plays one sound per tap, chosen by the type of the tapped view. */
public final class NofytiSfx {
    public static final int POP = 0;
    public static final int TICK = 1;
    public static final int TOGGLE = 2;
    public static final int START = 3;
    public static final int EXIT = 4;
    public static final int OPEN = 5;
    public static final int TAP = 6;

    @RawRes private static final int[] RES = {
            R.raw.nofyti_sfx_pop, R.raw.nofyti_sfx_tick, R.raw.nofyti_sfx_toggle, R.raw.nofyti_sfx_start,
            R.raw.nofyti_sfx_exit, R.raw.nofyti_sfx_open, R.raw.nofyti_sfx_tap};
    private static final float[] VOLUME = {0.9f, 0.8f, 0.9f, 1f, 0.85f, 0.85f, 0.9f};
    private static final long MIN_GAP_MS = 60;
    private static final long MAX_TAP_MS = 500;

    private static SoundPool sPool;
    private static final int[] sIds = new int[RES.length];
    private static final boolean[] sReady = new boolean[RES.length];
    private static long sLastPlay;
    private static float sDownX, sDownY;
    private static long sDownTime;

    private NofytiSfx() {}

    public static synchronized void init(Context context) {
        if (sPool != null) return;
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        SoundPool pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build();
        pool.setOnLoadCompleteListener((sp, sampleId, status) -> {
            if (status != 0) return;
            for (int i = 0; i < sIds.length; i++) if (sIds[i] == sampleId) sReady[i] = true;
        });
        Context app = context.getApplicationContext();
        for (int i = 0; i < RES.length; i++) sIds[i] = pool.load(app, RES[i], 1);
        sPool = pool;
    }

    public static void play(int kind) {
        SoundPool pool = sPool;
        if (pool == null || kind < 0 || kind >= RES.length || !sReady[kind]) return;
        long now = SystemClock.uptimeMillis();
        if (now - sLastPlay < MIN_GAP_MS) return;
        sLastPlay = now;
        pool.play(sIds[kind], VOLUME[kind], VOLUME[kind], 1, 0, 1f);
    }

    /** Call from Activity.dispatchTouchEvent. Never consumes the event. */
    public static void onTouch(Activity activity, MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                sDownX = ev.getRawX();
                sDownY = ev.getRawY();
                sDownTime = ev.getEventTime();
                break;
            case MotionEvent.ACTION_UP:
                int slop = ViewConfiguration.get(activity).getScaledTouchSlop();
                if (Math.abs(ev.getRawX() - sDownX) > slop || Math.abs(ev.getRawY() - sDownY) > slop) return;
                if (ev.getEventTime() - sDownTime > MAX_TAP_MS) return;
                View target = findTarget(activity.getWindow().getDecorView(), (int) ev.getRawX(), (int) ev.getRawY());
                if (target != null && target.isEnabled()) play(kindFor(target));
                break;
            default:
                break;
        }
    }

    private static boolean contains(View v, int x, int y) {
        int[] loc = new int[2];
        v.getLocationOnScreen(loc);
        return x >= loc[0] && x < loc[0] + v.getWidth() && y >= loc[1] && y < loc[1] + v.getHeight();
    }

    private static View findTarget(View v, int x, int y) {
        if (v.getVisibility() != View.VISIBLE || !contains(v, x, y)) return null;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = g.getChildCount() - 1; i >= 0; i--) {
                View hit = findTarget(g.getChildAt(i), x, y);
                if (hit != null) return hit;
            }
            if (g instanceof AdapterView && ((AdapterView<?>) g).getOnItemClickListener() != null) return g;
        }
        return v.isClickable() ? v : null;
    }

    private static boolean hasCompound(View v, int depth) {
        if (v instanceof CompoundButton) return true;
        if (depth > 3 || !(v instanceof ViewGroup)) return false;
        ViewGroup g = (ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) if (hasCompound(g.getChildAt(i), depth + 1)) return true;
        return false;
    }

    private static int kindFor(View v) {
        if (v instanceof NofytiPlayButton) return START;
        if (v instanceof NofytiMenuButton) return POP;
        if (v instanceof CompoundButton || hasCompound(v, 0)) return TOGGLE;
        if (v instanceof AdapterView && !(v instanceof AbsListView)) return OPEN;
        if (v.getClass().getSimpleName().contains("Spinner")) return OPEN;
        if (v instanceof AbsListView) return TICK;
        if (v instanceof ImageButton) return TAP;
        return TICK;
    }
}
