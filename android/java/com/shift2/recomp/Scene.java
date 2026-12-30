package com.shift2.recomp;

import android.animation.ValueAnimator;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.Log;
import java.util.Random;

/**
 * The moving picture of the main screen: the same shot of the car with its lights on, off and braking, faded into each
 * other, with smoke, rain and a wet road that shimmers. The graphics chip does all of it in one pass over the screen.
 * The pictures are made by scripts/make-motion.py, where the numbers of the cut-outs come from.
 */
final class Scene {
    /** How long the car takes to appear on the empty track, once each time the app starts. */
    private static final float ENTRY = 2.2f;
    private static boolean isEntered;

    private static final String CODE = ""
            + "uniform shader night; uniform shader off; uniform shader brake; uniform shader bare; uniform shader smoke; uniform shader rain;"
            + "uniform float2 size; uniform float time; uniform float glow; uniform float braking; uniform float flame; uniform float present;"
            + "uniform float2 drift; uniform float2 fallNear; uniform float2 fallFar;"
            + "half4 main(float2 at) {"
            // The same cut as the still picture: what does not fit is lost at the top and left. Then a slow breath of the camera.
            + "  float scale = max(size.x / 1920.0, size.y / 1080.0);"
            + "  float2 p = float2(1920.0, 1080.0) - (size - at) / scale;"
            + "  float2 mid = float2(1330.0, 560.0);"
            + "  p = mid + (p - mid) / (1.014 + 0.010 * sin(time * 0.23)) + float2(3.0 * sin(time * 0.17), 1.5 * sin(time * 0.29));"
            // The road below the car is wet: its reflections sway.
            + "  float wet = smoothstep(730.0, 810.0, p.y) * smoothstep(620.0, 900.0, p.x);"
            + "  float2 q = p;"
            + "  q.x += wet * (2.4 * sin(p.y * 0.10 - time * 2.9) + 1.5 * sin(p.y * 0.23 + time * 4.1 + p.x * 0.012));"
            + "  half3 c = night.eval(q).rgb;"
            + "  float2 r = q - float2(600.0, 176.0);"
            + "  float within = smoothstep(4.0, 60.0, r.x) * smoothstep(4.0, 40.0, r.y) * smoothstep(4.0, 40.0, 768.0 - r.y);"
            + "  c = mix(c, off.eval(r).rgb, half(within * (1.0 - glow)));"
            // The flames come and go apart from the brake lights.
            + "  float pipes = 1.0 - smoothstep(90.0, 150.0, distance(p * float2(1.0, 1.35), float2(1190.0, 885.0)));"
            + "  c = mix(c, brake.eval(r).rgb, half(within * mix(braking, flame, pipes)));"
            + "  if (present < 1.0) { c = mix(c, bare.eval(r).rgb, half(within * (1.0 - present))); }"
            // Two layers of smoke low behind the car, red where the lights reach it.
            + "  float2 s = float2(p.x * 0.62, (p.y - 640.0) * 0.70 + 128.0 + 9.0 * sin(p.x * 0.006 + time * 0.45));"
            + "  float2 t = float2(p.x * 0.41 + 500.0, (p.y - 600.0) * 0.50 + 128.0 + 12.0 * sin(p.x * 0.004 - time * 0.31));"
            + "  float haze = smoke.eval(s + float2(drift.x, 0.0)).r * 0.75 + smoke.eval(t + float2(drift.y, 0.0)).r * 0.65;"
            + "  haze *= smoothstep(560.0, 860.0, p.x) * (1.0 - 0.85 * smoothstep(960.0, 1500.0, p.x)) * (0.25 + 0.75 * present);"
            + "  float lit = (1.0 - smoothstep(80.0, 460.0, distance(p, float2(960.0, 590.0)))) * glow * present;"
            + "  half3 tint = mix(half3(0.42, 0.50, 0.58), half3(1.0, 0.13, 0.15) * half(1.0 + 0.7 * braking), half(lit));"
            + "  c += half(haze) * tint * (half3(1.0) - c) * 0.8;"
            // Rain near and far, seen where the lamps light it.
            + "  float lamps = exp(-distance(p, float2(1583.0, 72.0)) / 330.0) + 0.7 * exp(-distance(p, float2(1766.0, 177.0)) / 240.0) + 0.4 * exp(-distance(p, float2(1865.0, 233.0)) / 160.0);"
            + "  float drops = rain.eval(p * 0.667 + fallNear).r * 0.9 + rain.eval(p * 1.15 + fallFar).r * 0.7;"
            + "  c += half(drops * (0.22 + 1.1 * lamps) * smoothstep(700.0, 1150.0, p.x)) * half3(0.80, 0.90, 1.0);"
            + "  return half4(clamp(c, half3(0.0), half3(1.0)), 1.0);"
            + "}";

    private final Paint paint = new Paint();
    private final RuntimeShader shader;
    private final Random random = new Random();
    /** Set by the first drawing, and a little later still when the car has an entry, as the system fades its start screen away over that. */
    private long started;
    private final boolean isEntering = !isEntered;
    /** When the driver next brakes, and when they last did. */
    private float brakesAt = 9;
    private float brakedAt = -100;
    private float brakesFor = 0.4f;
    private float flickersAt = 5;

    private Scene(Resources resources, Bitmap night) {
        shader = new RuntimeShader(CODE);
        set("night", night, false);
        set("off", read(resources, R.drawable.night_off), false);
        set("brake", read(resources, R.drawable.night_brake), false);
        set("bare", read(resources, R.drawable.night_bare), false);
        set("smoke", read(resources, R.drawable.smoke), true);
        set("rain", read(resources, R.drawable.rain), true);
        paint.setShader(shader);
        isEntered = true;
    }

    /** Null when the player or the system wants no motion, or when this device can't do it. The still picture is there then. */
    static Scene open(Resources resources, Bitmap night, boolean isWanted) {
        if (!isWanted || !ValueAnimator.areAnimatorsEnabled()) {
            return null;
        }
        try {
            return new Scene(resources, night);
        } catch (RuntimeException e) {
            Log.w("shift2", "no moving picture", e);
            return null;
        }
    }

    private static Bitmap read(Resources resources, int what) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false;
        return BitmapFactory.decodeResource(resources, what, options);
    }

    private void set(String name, Bitmap picture, boolean repeats) {
        Shader.TileMode mode = repeats ? Shader.TileMode.REPEAT : Shader.TileMode.CLAMP;
        // The smoke repeats to its sides only. Above and below it is black.
        BitmapShader input = new BitmapShader(picture, mode, name.equals("smoke") ? Shader.TileMode.DECAL : mode);
        input.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
        shader.setInputShader(name, input);
    }

    /** The driver brakes now: lights and flames. */
    void brake() {
        brakedAt = now();
        brakesFor = 0.5f;
        brakesAt = brakedAt + 9 + random.nextFloat() * 8;
    }

    private float now() {
        if (started == 0) {
            started = SystemClock.uptimeMillis() + (isEntering ? 350 : 0);
        }
        return Math.max(0, SystemClock.uptimeMillis() - started) / 1000f;
    }

    void draw(Canvas canvas, int width, int height) {
        float time = now();
        if (time > brakesAt) {
            brake();
            brakesFor = 0.25f + random.nextFloat() * 0.5f;
        }
        float since = time - brakedAt;
        float braking = smooth(since / 0.06f) * (1 - smooth((since - brakesFor) / 0.3f));
        // Two pops as the driver lifts, the second one smaller.
        float flame = Math.max(pop(since - 0.10f, 0.10f), 0.8f * pop(since - 0.30f, 0.07f)) * (0.8f + 0.2f * random.nextFloat());
        // The lights tremble a little always, and drop out for a blink now and then.
        float glow = 0.96f + 0.04f * (float) Math.sin(time * 31) * (float) Math.sin(time * 7.3);
        if (time > flickersAt + 0.24f) {
            flickersAt = time + 6 + random.nextFloat() * 9;
        }
        float blink = time - flickersAt;
        if (blink > 0 && (blink < 0.05f || blink > 0.11f && blink < 0.17f)) {
            glow *= 0.45f;
        }
        float present = 1;
        if (isEntering && time < ENTRY) {
            // An empty track, the dark car, then its lights with a stutter.
            present = smooth((time - 0.35f) / 0.7f);
            float on = time - 1.25f;
            glow *= on < 0 ? 0 : on < 0.07f ? 0.8f : on < 0.16f ? 0.1f : on < 0.22f ? 0.9f : on < 0.30f ? 0.3f : 1;
        }
        shader.setFloatUniform("size", width, height);
        shader.setFloatUniform("time", time);
        shader.setFloatUniform("glow", glow);
        shader.setFloatUniform("braking", braking);
        shader.setFloatUniform("flame", flame);
        shader.setFloatUniform("present", present);
        // Kept within one length of the pictures that repeat, so that nothing gets coarse after hours.
        shader.setFloatUniform("drift", time * 46f % 1280, time * 27f % 1280);
        shader.setFloatUniform("fallNear", time * 215f % 1280, -(time * 1000f) % 720);
        shader.setFloatUniform("fallFar", time * 172f % 1280, -(time * 800f) % 720);
        canvas.drawRect(0, 0, width, height, paint);
    }

    private static float smooth(float t) {
        float x = Math.max(0, Math.min(1, t));
        return x * x * (3 - 2 * x);
    }

    private static float pop(float since, float length) {
        return since < 0 || since > length ? 0 : (float) Math.sin(Math.PI * Math.sqrt(since / length));
    }
}
