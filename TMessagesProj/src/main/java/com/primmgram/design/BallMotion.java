/* PrimmGram, GPL v2 or later. */
package com.primmgram.design;

/**
 * The ball of a switch or slider: a mass on a spring that grows under the finger, stretches with its
 * speed and gives like rubber past the end of the track. Positions are in track units, 0 to 1.
 */
public final class BallMotion {
    /** Numbers of the two looks: spring force, damping ratio, growth under the finger and glass. */
    public enum Look {
        IPHONE(380, .8f, 1.5f, true), ANDROID(800, .6f, 28 / 24f, false),
        /** The selection of the tab bar: quick, with hardly any bounce. */
        TAB(700, .84f, 1, true),
        /** Water: heavier, and it runs past its place before it comes to rest. */
        WATER(300, .58f, 1, true);

        public final float force, soft, pressed;
        public final boolean glass;

        Look(float force, float soft, float pressed, boolean glass) {
            this.force = force;
            this.soft = soft;
            this.pressed = pressed;
            this.glass = glass;
        }
    }

    private static final float STEP = 1 / 240f, MAX_FRAME = .064f, MAX_STRETCH = .22f;

    private float x, speed, to;
    private float hold, holdSpeed, holdTo;
    private long last;

    public BallMotion(float x) {
        jump(x);
    }

    public void jump(float position) {
        x = to = position;
        speed = 0;
    }

    public void moveTo(float position) {
        to = position;
    }

    public void press(boolean pressed) {
        holdTo = pressed ? 1 : 0;
    }

    /** Ends every movement at once, for people who turned animations off. */
    public void settle() {
        x = to;
        hold = holdTo;
        speed = holdSpeed = 0;
    }

    public void update(long now, Look look, float tempo) {
        float left = last == 0 || !running() ? STEP : Math.min(MAX_FRAME, (now - last) / 1000f);
        last = now;
        left *= tempo;
        float brake = 2 * look.soft * (float) Math.sqrt(look.force);
        while (left > 0) {
            float dt = Math.min(STEP, left);
            left -= dt;
            speed += ((to - x) * look.force - speed * brake) * dt;
            x += speed * dt;
            holdSpeed += ((holdTo - hold) * look.force - holdSpeed * brake) * dt;
            hold += holdSpeed * dt;
        }
        if (Math.abs(to - x) < .001f && Math.abs(speed) < .01f) {
            x = to;
            speed = 0;
        }
        if (Math.abs(holdTo - hold) < .002f && Math.abs(holdSpeed) < .02f) {
            hold = holdTo;
            holdSpeed = 0;
        }
        if (!running()) last = 0;
    }

    public boolean running() {
        return x != to || speed != 0 || hold != holdTo || holdSpeed != 0;
    }

    public float position() {
        return x;
    }

    public float target() {
        return to;
    }

    /** Places per second. */
    public float speed() {
        return speed;
    }

    /** 0 at rest, 1 under the finger; may pass both slightly while the spring settles. */
    public float hold() {
        return hold;
    }

    public float size(Look look) {
        return 1 + (look.pressed - 1) * hold;
    }

    /** The faster the ball, the longer and thinner. {@code travel} is the track length in ball widths. */
    public float stretch(float travel) {
        return Math.min(MAX_STRETCH, Math.abs(speed) * travel * .02f);
    }

    /** Position of a ball dragged past an end: it follows less and less, and never leaves {@code limit}. */
    public static float rubber(float position, float limit) {
        if (position < 0) return -limit * (1 - 1 / (1 - position / limit));
        if (position > 1) return 1 + limit * (1 - 1 / (1 + (position - 1) / limit));
        return position;
    }
}
