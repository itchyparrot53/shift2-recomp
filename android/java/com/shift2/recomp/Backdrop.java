package com.shift2.recomp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;
import android.widget.FrameLayout;

/**
 * What every screen stands on: a race track at night with a car of our own, painted by scripts/draw-launcher.py. The main
 * screen has a black bar with a strip of dimpled rubber at its foot. The other screens stand on the same night out of focus.
 */
final class Backdrop extends FrameLayout {
    /** The height of the bar with its strip at the foot of the main screen, of the whole. */
    static final float FOOT = 0.14f;
    /** The rubber's part of it. */
    static final float RUBBER = 0.3f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    /** The time between two frames of the moving picture, a little under a 60th of a second: more is not worth the battery. */
    private static final int FRAME = 15;
    private static final int[] LOADING = {R.drawable.loading_1, R.drawable.loading_2, R.drawable.loading_3, R.drawable.loading_4};
    /** How long each of the loading pictures stands, and how long one takes to become the next. */
    private static final int STANDS = 14000;
    private static final int FADES = 1200;

    /** The bar at the foot of a page, where there is one (Ui.showPage). */
    View foot;
    private final boolean isScene;
    private Bitmap picture;
    private Scene scene;
    private boolean isMoving;
    private long drawn;
    private int loading = -1;
    private boolean isLoadingWanted;
    private Bitmap last;
    private long turned;

    /** @param isScene With the car and the bar. */
    Backdrop(Context context, boolean isScene) {
        super(context);
        this.isScene = isScene;
        picture = read(isScene ? R.drawable.night : R.drawable.night_page);
        setWillNotDraw(false);
    }

    private Bitmap read(int what) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false;
        return BitmapFactory.decodeResource(getResources(), what, options);
    }

    // The moving picture of the main screen

    /** Lets the picture move or stand still. Still while nobody looks, and while the device has harder work to do. */
    void setMoving(boolean moving, boolean isWanted) {
        if (moving && scene == null) {
            scene = Scene.open(getResources(), picture, isWanted);
        } else if (!isWanted) {
            scene = null;
        }
        isMoving = moving && scene != null;
        removeCallbacks(next);
        invalidate();
    }

    void brake() {
        if (isMoving) {
            scene.brake();
        }
    }

    private final Runnable next = this::invalidate;

    // The loading pictures

    /** Shows the loading pictures in turn, or the page's own again. */
    void showLoading(boolean isShown) {
        isLoadingWanted = isShown;
        // A page is often built anew with the same pictures, first without them. Only what it wants in the end counts.
        removeCallbacks(settle);
        post(settle);
    }

    private final Runnable settle = this::settle;

    private void settle() {
        boolean isShown = isLoadingWanted;
        removeCallbacks(turn);
        if (isShown == loading >= 0) {
            if (isShown) {
                postDelayed(turn, STANDS);
            }
            return;
        }
        if (isShown) {
            loading = (int) (System.currentTimeMillis() / 1000 % LOADING.length);
            change(read(LOADING[loading]));
            postDelayed(turn, STANDS);
        } else {
            loading = -1;
            change(read(R.drawable.night_page));
        }
    }

    private void change(Bitmap to) {
        last = picture;
        picture = to;
        turned = SystemClock.uptimeMillis();
        invalidate();
    }

    private final Runnable turn = this::turn;

    private void turn() {
        if (loading >= 0 && isAttachedToWindow()) {
            loading = (loading + 1) % LOADING.length;
            change(read(LOADING[loading]));
            postDelayed(turn, STANDS);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(turn);
        removeCallbacks(next);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int width = getWidth();
        int height = getHeight();
        // Some devices draw 120 times a second, or draw this again because a button changed.
        if (isMoving && canvas.isHardwareAccelerated()) {
            scene.draw(canvas, width, height);
            drawFoot(canvas, width, height);
            long now = SystemClock.uptimeMillis();
            postOnAnimationDelayed(next, Math.max(0, FRAME - (now - drawn)));
            drawn = now;
            return;
        }
        drawPicture(canvas, picture, width, height);
        if (last != null) {
            float gone = (SystemClock.uptimeMillis() - turned) / (float) FADES;
            if (gone < 1) {
                paint.setAlpha(Math.round(255 * (1 - gone)));
                drawPicture(canvas, last, width, height);
                paint.setAlpha(255);
                postInvalidateOnAnimation();
            } else {
                last = null;
            }
        }
        if (isScene) {
            drawFoot(canvas, width, height);
        }
    }

    private void drawPicture(Canvas canvas, Bitmap picture, int width, int height) {
        // Fills the screen whatever its shape. What does not fit is cut off at the top and at the left, away from the car.
        float scale = Math.max(width / (float) picture.getWidth(), height / (float) picture.getHeight());
        int across = Math.round(width / scale);
        int down = Math.round(height / scale);
        Rect from = new Rect(picture.getWidth() - across, picture.getHeight() - down, picture.getWidth(), picture.getHeight());
        canvas.drawBitmap(picture, from, new RectF(0, 0, width, height), paint);
    }

    private void drawFoot(Canvas canvas, int width, int height) {
        float top = height * (1 - FOOT);
        float rubber = height * (1 - FOOT * RUBBER);
        float line = Math.max(1, height / 720f);
        paint.setShader(new LinearGradient(0, top, 0, rubber, new int[] {0xFF24282C, 0xFF111417, 0xFF030405}, new float[] {0, 0.45f, 1}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, top, width, rubber, paint);
        paint.setShader(null);
        paint.setColor(0xFF6A7075);
        canvas.drawRect(0, top, width, top + line, paint);
        paint.setColor(0xFF010101);
        canvas.drawRect(0, rubber, width, height, paint);
        paint.setColor(0xFF2A2D30);
        canvas.drawRect(0, rubber, width, rubber + line, paint);
        // Dimples: a dark hollow with light on its lower edge.
        float step = height * FOOT * RUBBER / 3.4f;
        for (int row = 0; row < 3; row++) {
            float y = rubber + step * (row + 0.75f);
            for (float x = row % 2 == 0 ? step * 0.5f : step * 1.15f; x < width; x += step * 1.3f) {
                paint.setColor(0xFF23272A);
                canvas.drawCircle(x, y + step * 0.07f, step * 0.27f, paint);
                paint.setColor(0xFF030404);
                canvas.drawCircle(x, y - step * 0.05f, step * 0.27f, paint);
            }
        }
    }
}
