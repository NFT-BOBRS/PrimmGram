/* PrimmGram, GPL v2 or later. */
package com.primmgram.pet;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewTreeObserver;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.primmgram.hidden.HiddenChats;
import com.primmgram.ui.MotionPolicy;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;

/**
 * The pet over the main window. Only the pet itself takes touches, everything else goes to the screen below.
 * Between its short movements nothing is redrawn.
 */
@SuppressLint("ViewConstructor")
public final class PetLayer extends FrameLayout implements NotificationCenter.NotificationCenterDelegate {
    private static final long QUIET = 150_000;

    private final FrameLayout pet;
    private final ImageView body;
    private final TextView bubble;
    private final Runnable idle = this::idle, hush = this::hush, longPress = this::openMenu;
    private final ViewTreeObserver.OnGlobalLayoutListener layoutChanged = this::settle;
    private final int slop;
    private Pets.Kind kind;
    private long pictureTime, lastWords;
    private boolean registered, dragging, menuOpened;
    private float downX, downY, startX, startY;
    private int level, request, keyboard;
    private boolean asleep;
    /** When the person last touched it: at night it falls asleep a little later. */
    private long touched, glad;
    private static final long BEFORE_SLEEP = 90_000, BETWEEN_JOYS = 20_000;
    private Animator move;

    public PetLayer(Context context) {
        super(context);
        setClipChildren(false);
        setClipToPadding(false);
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        pet = new FrameLayout(context) {
            @Override public boolean performClick() {
                super.performClick();
                stroke();
                return true;
            }
        };
        pet.setClipChildren(false);
        body = new ImageView(context) {
            private final RectF place = new RectF();

            @Override protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                if (kind == null || getDrawable() == null) return;
                place.set(0, 0, getDrawable().getIntrinsicWidth(), getDrawable().getIntrinsicHeight());
                getImageMatrix().mapRect(place);
                PetWear.draw(canvas, kind, place, asleep);
            }
        };
        body.setScaleType(ImageView.ScaleType.FIT_END);
        pet.addView(body, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        pet.setOnTouchListener(this::onPetTouch);
        pet.setVisibility(GONE);
        addView(pet, new LayoutParams(dp(84), dp(84), Gravity.TOP | Gravity.LEFT));
        bubble = new TextView(context);
        bubble.setTextSize(14);
        bubble.setMaxWidth(dp(210));
        bubble.setPadding(dp(12), dp(8), dp(12), dp(8));
        bubble.setVisibility(GONE);
        addView(bubble, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT));
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        registered = true;
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.primmPetChanged);
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) NotificationCenter.getInstance(a).addObserver(this, NotificationCenter.didReceiveNewMessages);
        getViewTreeObserver().addOnGlobalLayoutListener(layoutChanged);
        refresh();
    }

    @Override protected void onDetachedFromWindow() {
        registered = false;
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.primmPetChanged);
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) NotificationCenter.getInstance(a).removeObserver(this, NotificationCenter.didReceiveNewMessages);
        getViewTreeObserver().removeOnGlobalLayoutListener(layoutChanged);
        removeCallbacks(idle);
        removeCallbacks(hush);
        removeCallbacks(longPress);
        super.onDetachedFromWindow();
    }

    @Override @SuppressWarnings("unchecked") public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.didReceiveNewMessages) {
            if (!(Boolean) args[2]) news(account, (Long) args[0], (ArrayList<MessageObject>) args[1]);
            return;
        }
        refresh();
    }

    /** Glad when a person writes. It never says who: the screen may be seen by others. */
    private void news(int account, long dialogId, ArrayList<MessageObject> messages) {
        if (!registered || !Pets.shown() || !DialogObject.isUserDialog(dialogId) || HiddenChats.isHidden(account, dialogId)
                || MessagesController.getInstance(account).isDialogMuted(dialogId, 0)) return;
        boolean incoming = false;
        for (MessageObject message : messages) incoming |= !message.isOut() && message.messageOwner != null && message.messageOwner.action == null;
        final long now = SystemClock.elapsedRealtime();
        if (!incoming || glad != 0 && now - glad < BETWEEN_JOYS) return;
        glad = now;
        final PetLife life = Pets.life();
        life.received();
        Pets.save();
        if (asleep || dragging || !hasWindowFocus() || !isShown()) return;
        hop(2, 20);
        fly("💌", 2);
        if (Utilities.fastRandom.nextInt(3) == 0) say(getString(R.string.PgPetNews), 2400);
    }

    /** Follows the real state; at night it dozes off by itself, even when it is not tired. */
    private void doze() {
        final PetLife life = Pets.life();
        if (!life.asleep() && Pets.night() && SystemClock.elapsedRealtime() - touched > BEFORE_SLEEP) {
            life.sleep(true);
            if (life.asleep()) Pets.save();
            setAsleep(true);
        } else {
            setAsleep(life.asleep());
        }
    }

    private void setAsleep(boolean on) {
        if (asleep == on) return;
        asleep = on;
        body.invalidate();
    }

    private void refresh() {
        removeCallbacks(idle);
        if (!registered) return;
        if (!Pets.shown()) {
            pet.setVisibility(GONE);
            hush();
            return;
        }
        final int side = dp(Pets.sizeDp(Pets.size()));
        final LayoutParams params = (LayoutParams) pet.getLayoutParams();
        if (params.width != side) {
            params.width = params.height = side;
            pet.setLayoutParams(params);
        }
        final Pets.Kind chosen = Pets.kind();
        final long time = chosen == Pets.Kind.OWN ? Pets.ownPicture().lastModified() : 0;
        pet.setContentDescription(formatString(R.string.PgPetHint, Pets.name()));
        level = Pets.life().level();
        setAsleep(Pets.life().asleep());
        body.invalidate();
        if (chosen != kind || time != pictureTime) {
            kind = chosen;
            pictureTime = time;
            final int now = ++request;
            Utilities.globalQueue.postRunnable(() -> {
                final Bitmap picture = Pets.picture(chosen);
                AndroidUtilities.runOnUIThread(() -> {
                    if (now != request) return;
                    body.setImageBitmap(picture);
                    if (picture != null) appear();
                });
            });
        }
        pet.setVisibility(VISIBLE);
        settle();
        idleLater();
    }

    private void appear() {
        still();
        if (MotionPolicy.animationsEnabled()) {
            body.setScaleX(.2f);
            body.setScaleY(.2f);
            body.animate().scaleX(1).scaleY(1).setDuration(420).setInterpolator(new OvershootInterpolator(2.4f)).start();
        }
        if (Pets.firstMeeting()) say(getString(R.string.PgPetHello), 9000);
    }

    // Place

    private float[] room() {
        final WindowInsetsCompat all = ViewCompat.getRootWindowInsets(this);
        final Insets bars = all == null ? Insets.NONE : all.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
        keyboard = all == null ? 0 : all.getInsets(WindowInsetsCompat.Type.ime()).bottom;
        final int side = pet.getLayoutParams().width;
        final float left = bars.left, top = bars.top;
        return new float[]{left, top, Math.max(1, getWidth() - bars.right - side - left), Math.max(1, getHeight() - bars.bottom - side - top)};
    }

    /** Puts the pet to its place, but above the keyboard while that is open. */
    private void settle() {
        if (dragging || getWidth() == 0 || pet.getVisibility() != VISIBLE) return;
        final float[] room = room();
        final float x = room[0] + room[2] * Pets.x();
        float y = room[1] + room[3] * Pets.y();
        if (keyboard > 0) y = Math.max(room[1], Math.min(y, getHeight() - keyboard - pet.getLayoutParams().height - dp(60)));
        if (Math.abs(pet.getX() - x) < 1 && Math.abs(pet.getY() - y) < 1) return;
        pet.setX(x);
        pet.setY(y);
        placeBubble();
    }

    private boolean onPetTouch(View view, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touched = SystemClock.elapsedRealtime();
                downX = event.getRawX();
                downY = event.getRawY();
                startX = pet.getX();
                startY = pet.getY();
                dragging = menuOpened = false;
                postDelayed(longPress, ViewConfiguration.getLongPressTimeout());
                still();
                if (MotionPolicy.animationsEnabled()) body.animate().scaleX(1.06f).scaleY(.94f).setDuration(120).start();
                return true;
            case MotionEvent.ACTION_MOVE: {
                final float dx = event.getRawX() - downX, dy = event.getRawY() - downY;
                if (menuOpened) return true;
                if (!dragging && Math.hypot(dx, dy) > slop) {
                    dragging = true;
                    removeCallbacks(longPress);
                    hush();
                    body.animate().scaleX(.97f).scaleY(1.07f).setDuration(140).start();
                }
                if (dragging) {
                    final float[] room = room();
                    final float x = Math.max(room[0], Math.min(room[0] + room[2], startX + dx));
                    // It hangs from the finger and lags behind it.
                    body.setPivotY(0);
                    body.setRotation(body.getRotation() * .8f + Math.max(-28, Math.min(28, (pet.getX() - x) * 1.6f)) * .2f);
                    pet.setX(x);
                    pet.setY(Math.max(room[1], Math.min(room[1] + room[3], startY + dy)));
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPress);
                if (dragging) {
                    final float[] room = room();
                    Pets.place((pet.getX() - room[0]) / room[2], (pet.getY() - room[1]) / room[3]);
                    dragging = false;
                }
                body.animate().rotation(0).scaleX(1).scaleY(1).setDuration(360).setInterpolator(new OvershootInterpolator(3)).start();
                if (event.getActionMasked() == MotionEvent.ACTION_UP && !menuOpened && Math.hypot(event.getRawX() - downX, event.getRawY() - downY) <= slop) pet.performClick();
                idleLater();
                return true;
        }
        return false;
    }

    private void openMenu() {
        menuOpened = true;
        pet.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        PetMenu.show(getContext(), this);
    }

    // What it does

    private void stroke() {
        final PetLife life = Pets.life();
        if (life.asleep() || asleep) {
            wake();
            return;
        }
        life.stroke();
        changed(life);
        pet.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        fly("💜", 3);
        hop(1, 16);
        if (Utilities.fastRandom.nextInt(3) == 0) say(phrase(life.mood()), 2600);
    }

    void feed() {
        final PetLife life = Pets.life();
        if (life.asleep()) life.sleep(false);
        awake();
        if (!life.feed()) {
            say(getString(R.string.PgPetFull), 2600);
            shake();
            return;
        }
        final TextView treat = sign(kind.treat, 30);
        final float x = pet.getX() + pet.getWidth() / 2f - dp(18);
        treat.setX(x + (pet.getX() < getWidth() / 2f ? dp(90) : -dp(90)));
        treat.setY(pet.getY() - dp(50));
        treat.animate().x(x).y(pet.getY() + pet.getHeight() * .35f).scaleX(.3f).scaleY(.3f).rotation(200).setDuration(MotionPolicy.animationsEnabled() ? 620 : 0)
                .withEndAction(() -> {
                    removeView(treat);
                    chew();
                    fly("✨", 3);
                }).start();
        changed(life);
    }

    void play() {
        final PetLife life = Pets.life();
        awake();
        if (life.asleep() || !life.play()) {
            say(getString(R.string.PgPetTired), 2600);
            return;
        }
        final TextView ball = sign("🧶", 28);
        final float y = pet.getY() + pet.getHeight() - dp(34), near = pet.getX() + pet.getWidth() / 2f - dp(16);
        final float far = near + (pet.getX() < getWidth() / 2f ? dp(110) : -dp(110));
        ball.setX(far);
        ball.setY(y);
        ball.animate().x(near).rotation(-540).setDuration(MotionPolicy.animationsEnabled() ? 480 : 0).withEndAction(() ->
                ball.animate().x(far).rotation(0).alpha(0).setDuration(MotionPolicy.animationsEnabled() ? 520 : 0).withEndAction(() -> removeView(ball)).start()).start();
        hop(3, 34);
        fly("⭐", 3);
        changed(life);
    }

    void sleepOrWake() {
        final PetLife life = Pets.life();
        if (life.asleep() || asleep) {
            wake();
            return;
        }
        life.sleep(true);
        Pets.save();
        setAsleep(life.asleep());
        if (life.asleep()) {
            say(getString(R.string.PgPetSleep), 2400);
            fly("💤", 2);
        } else {
            say(getString(R.string.PgPetNotTired), 2600);
        }
        idleLater();
    }

    private void awake() {
        touched = SystemClock.elapsedRealtime();
        setAsleep(Pets.life().asleep());
    }

    boolean sleeping() {
        return asleep;
    }

    private void wake() {
        Pets.life().sleep(false);
        awake();
        Pets.save();
        say(getString(R.string.PgPetWoken), 2400);
        hop(1, 22);
    }

    private void changed(PetLife life) {
        Pets.save();
        if (life.level() > level) {
            level = life.level();
            String news = formatString(R.string.PgPetLevelUp, level);
            for (PetWear wear : PetWear.values()) {
                if (wear.level == level && level > 1) news += " " + formatString(R.string.PgPetGift, getString(wear.title));
            }
            say(news, 5000);
            fly("🎉", 5);
        }
    }

    private String phrase(PetLife.Mood mood) {
        final int[] happy = {R.string.PgPetHappy1, R.string.PgPetHappy2, R.string.PgPetHappy3, R.string.PgPetHappy4};
        switch (mood) {
            case HUNGRY: return getString(R.string.PgPetHungry);
            case TIRED: return getString(R.string.PgPetSleepy);
            case SAD: return getString(R.string.PgPetBored);
            default: return getString(happy[Utilities.fastRandom.nextInt(happy.length)]);
        }
    }

    /** A short movement every few seconds; in between the pet is a still picture. */
    private void idle() {
        if (registered && Pets.shown() && !dragging && hasWindowFocus() && isShown()) {
            final PetLife life = Pets.life();
            doze();
            final PetLife.Mood mood = asleep ? PetLife.Mood.ASLEEP : life.mood();
            if (life.level() > level) changed(life);
            final long now = SystemClock.elapsedRealtime();
            if (mood.ordinal() >= PetLife.Mood.HUNGRY.ordinal() && mood.ordinal() <= PetLife.Mood.SAD.ordinal() && (lastWords == 0 || now - lastWords > QUIET)) {
                say(phrase(mood), 3200);
            }
            if (MotionPolicy.ambientMotionEnabled()) {
                if (mood == PetLife.Mood.ASLEEP) {
                    breathe(.05f, 1900);
                    fly("💤", 1);
                } else {
                    switch (Utilities.fastRandom.nextInt(mood == PetLife.Mood.HAPPY ? 4 : 2)) {
                        case 0: breathe(.035f, 1300); break;
                        case 1: lean(); break;
                        case 2: hop(1, 10); break;
                        default: hop(2, 14);
                    }
                }
            }
        }
        idleLater();
    }

    private void idleLater() {
        removeCallbacks(idle);
        if (registered && Pets.shown()) postDelayed(idle, 4000 + Utilities.fastRandom.nextInt(4500));
    }

    // How it moves

    private void still() {
        if (move != null) move.cancel();
        move = null;
        body.animate().cancel();
        body.setTranslationY(0);
        body.setRotation(0);
        body.setScaleX(1);
        body.setScaleY(1);
        body.setPivotX(pet.getLayoutParams().width / 2f);
        body.setPivotY(pet.getLayoutParams().height);
    }

    private void play(long duration, PropertyValuesHolder... values) {
        if (dragging) return;
        still();
        if (!MotionPolicy.animationsEnabled()) return;
        final ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(body, values);
        animator.setDuration(duration);
        animator.setInterpolator(null);
        move = animator;
        animator.start();
    }

    private void breathe(float depth, long duration) {
        play(duration * 2, wave(View.SCALE_Y, 1, depth, 2), wave(View.SCALE_X, 1, -depth * .6f, 2));
    }

    private void lean() {
        play(1500, wave(View.ROTATION, 0, Utilities.fastRandom.nextBoolean() ? 7 : -7, 1));
    }

    private void shake() {
        play(520, PropertyValuesHolder.ofFloat(View.ROTATION, 0, -8, 8, -6, 6, -3, 0));
    }

    private void chew() {
        play(900, PropertyValuesHolder.ofFloat(View.SCALE_Y, 1, .9f, 1.04f, .9f, 1.04f, .92f, 1),
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1, 1.07f, .98f, 1.07f, .98f, 1.05f, 1));
    }

    private void hop(int times, float height) {
        final int steps = 12;
        final float[] y = new float[times * steps + 1], tall = new float[y.length], wide = new float[y.length];
        for (int i = 0; i < y.length; i++) {
            final double phase = i % steps / (double) steps;
            final float air = (float) Math.sin(Math.PI * phase);
            y[i] = -dp(height) * air;
            tall[i] = i == y.length - 1 ? 1 : .9f + .15f * air;
            wide[i] = i == y.length - 1 ? 1 : 1.08f - .12f * air;
        }
        tall[0] = wide[0] = 1;
        play(430L * times, PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, y), PropertyValuesHolder.ofFloat(View.SCALE_Y, tall), PropertyValuesHolder.ofFloat(View.SCALE_X, wide));
    }

    /** From a resting value away and softly back, some times over. */
    private static PropertyValuesHolder wave(android.util.Property<View, Float> property, float rest, float size, int times) {
        final float[] values = new float[times * 16 + 1];
        for (int i = 0; i < values.length; i++) values[i] = rest + size * (float) (1 - Math.cos(2 * Math.PI * i / 16)) / 2;
        return PropertyValuesHolder.ofFloat(property, values);
    }

    // Signs and words

    private TextView sign(String text, int size) {
        final TextView sign = new TextView(getContext());
        sign.setText(text);
        sign.setTextSize(size);
        sign.setTextColor(0xff000000);
        sign.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(sign, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT));
        return sign;
    }

    private void fly(String text, int count) {
        if (!MotionPolicy.animationsEnabled()) return;
        for (int i = 0; i < count; i++) {
            final TextView sign = sign(text, 14 + Utilities.fastRandom.nextInt(7));
            sign.setX(pet.getX() + pet.getWidth() * (.2f + .5f * Utilities.fastRandom.nextFloat()));
            sign.setY(pet.getY() + pet.getHeight() * .1f);
            sign.setAlpha(0);
            sign.animate().alpha(1).setStartDelay(i * 140L).setDuration(140).withEndAction(() -> sign.animate().alpha(0)
                    .translationYBy(-dp(52)).translationXBy(dp(Utilities.fastRandom.nextInt(36) - 18)).setStartDelay(0).setDuration(1100)
                    .setInterpolator(new DecelerateInterpolator()).withEndAction(() -> removeView(sign)).start()).start();
        }
    }

    void say(String text, long time) {
        lastWords = SystemClock.elapsedRealtime();
        final GradientDrawable back = new GradientDrawable();
        back.setCornerRadius(dp(16));
        back.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        back.setStroke(Math.max(1, dp(1)), Theme.getColor(Theme.key_divider));
        bubble.setBackground(back);
        bubble.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        bubble.setText(text);
        bubble.animate().cancel();
        bubble.setAlpha(0);
        bubble.setVisibility(VISIBLE);
        placeBubble();
        bubble.animate().alpha(1).setDuration(160).setListener(null).start();
        removeCallbacks(hush);
        postDelayed(hush, time);
    }

    /** Beside the pet, on the side with more room. */
    private void placeBubble() {
        if (bubble.getVisibility() != VISIBLE) return;
        bubble.measure(MeasureSpec.makeMeasureSpec(getWidth(), MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(getHeight(), MeasureSpec.AT_MOST));
        final int width = bubble.getMeasuredWidth(), side = pet.getLayoutParams().width;
        final boolean right = pet.getX() + side / 2f < getWidth() / 2f;
        final float x = right ? pet.getX() + side + dp(4) : pet.getX() - width - dp(4);
        bubble.setX(Math.max(dp(8), Math.min(getWidth() - width - dp(8), x)));
        bubble.setY(Math.max(dp(8), pet.getY() + dp(4)));
    }

    private void hush() {
        removeCallbacks(hush);
        if (bubble.getVisibility() == VISIBLE) bubble.animate().alpha(0).setDuration(160).withEndAction(() -> bubble.setVisibility(GONE)).start();
    }
}
