package git.artdeell.mojo;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.os.PowerManager;
import android.util.AttributeSet;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.NonNull;

/**
 * Full-screen looping video background. A static poster frame sits under the video,
 * so the screen is never black before the first frame or after an error.
 */
public class NofytiVideoView extends FrameLayout implements TextureView.SurfaceTextureListener, NofytiBackgrounds.Listener {
    private final TextureView mTexture;
    private final ImageView mPoster;
    private MediaPlayer mPlayer;
    private Surface mSurface;
    private boolean mPrepared;
    private int mVideoW, mVideoH;

    public NofytiVideoView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false);
        setFocusable(false);

        mPoster = new ImageView(context);
        mPoster.setImageResource(NofytiBackgrounds.POSTERS[NofytiBackgrounds.get(context)]);
        mPoster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        addView(mPoster, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        mTexture = new TextureView(context);
        mTexture.setAlpha(0f);
        mTexture.setOpaque(false);
        mTexture.setSurfaceTextureListener(this);
        addView(mTexture, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    private void startPlayer(SurfaceTexture texture) {
        releasePlayer();
        PowerManager pm = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
        if (pm != null && pm.isPowerSaveMode()) return;
        try {
            mSurface = new Surface(texture);
            MediaPlayer mp = new MediaPlayer();
            mPlayer = mp;
            AssetFileDescriptor afd = getResources().openRawResourceFd(NofytiBackgrounds.VIDEOS[NofytiBackgrounds.get(getContext())]);
            mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            mp.setSurface(mSurface);
            mp.setVolume(0f, 0f);
            mp.setLooping(true);
            mp.setOnVideoSizeChangedListener((p, w, h) -> {
                mVideoW = w;
                mVideoH = h;
                applyCenterCrop();
            });
            mp.setOnInfoListener((p, what, extra) -> {
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    mTexture.animate().alpha(1f).setDuration(300).start();
                    return true;
                }
                return false;
            });
            mp.setOnErrorListener((p, what, extra) -> {
                releasePlayer();
                return true;
            });
            mp.setOnPreparedListener(p -> {
                if (mPlayer != p) return;
                mPrepared = true;
                if (getWindowVisibility() == VISIBLE) p.start();
            });
            mp.prepareAsync();
        } catch (Exception e) {
            releasePlayer();
        }
    }

    private void releasePlayer() {
        mPrepared = false;
        if (mPlayer != null) {
            try { mPlayer.release(); } catch (Exception ignored) {}
            mPlayer = null;
        }
        if (mSurface != null) {
            mSurface.release();
            mSurface = null;
        }
        mTexture.animate().cancel();
        mTexture.setAlpha(0f);
    }

    private void applyCenterCrop() {
        int vw = getWidth(), vh = getHeight();
        if (vw == 0 || vh == 0 || mVideoW == 0 || mVideoH == 0) return;
        float scale = Math.max((float) vw / mVideoW, (float) vh / mVideoH);
        Matrix m = new Matrix();
        m.setScale(mVideoW * scale / vw, mVideoH * scale / vh, vw / 2f, vh / 2f);
        mTexture.setTransform(m);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        applyCenterCrop();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (mPlayer == null || !mPrepared) return;
        try {
            if (visibility == View.VISIBLE) {
                if (!mPlayer.isPlaying()) mPlayer.start();
            } else if (mPlayer.isPlaying()) {
                mPlayer.pause();
            }
        } catch (IllegalStateException e) {
            releasePlayer();
        }
    }

    @Override
    public void onBackgroundChanged(int index) {
        mPoster.setImageResource(NofytiBackgrounds.POSTERS[index]);
        SurfaceTexture st = mTexture.getSurfaceTexture();
        if (st != null && mTexture.isAvailable()) startPlayer(st); // restarts with the new video
        else releasePlayer();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        NofytiBackgrounds.addListener(this);
        // Long-press on the settings gear opens the background picker (also callable from Settings).
        View root = getRootView();
        View gear = root == null ? null : root.findViewById(R.id.setting_button);
        if (gear != null && !gear.isLongClickable()) {
            gear.setOnLongClickListener(v -> {
                NofytiBackgroundPicker.show(v.getContext());
                return true;
            });
        }
        // The saved choice may have changed while this view was detached
        mPoster.setImageResource(NofytiBackgrounds.POSTERS[NofytiBackgrounds.get(getContext())]);
    }

    @Override
    protected void onDetachedFromWindow() {
        NofytiBackgrounds.removeListener(this);
        super.onDetachedFromWindow();
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture st, int width, int height) {
        startPlayer(st);
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture st, int width, int height) {
        applyCenterCrop();
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
        releasePlayer();
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture st) {}
}
