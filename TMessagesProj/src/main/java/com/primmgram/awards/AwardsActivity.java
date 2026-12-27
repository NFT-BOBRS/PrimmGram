/* PrimmGram, GPL v2 or later. */
package com.primmgram.awards;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.ColorUtils;

import com.primmgram.ui.Luxe;
import com.primmgram.ui.PixelArt;
import com.primmgram.ui.PrimmSettingsFragment;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/** All achievements on one graphite card. */
public final class AwardsActivity extends PrimmSettingsFragment {
    private Wall wall;

    public AwardsActivity(int account) {
        setCurrentAccount(account);
    }

    @Override protected CharSequence getTitle() { return getString(R.string.PgAwards); }

    @Override public boolean onFragmentCreate() {
        Awards.recount(currentAccount, () -> {
            if (!isFinished && listView != null) listView.adapter.update(false);
        });
        return super.onFragmentCreate();
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (wall == null || wall.getContext() != getContext()) wall = new Wall(getContext());
        wall.refresh();
        items.add(UItem.asCustomShadow(wall, Wall.HEIGHT).setId(1));
        items.add(note(R.string.PgAwardsNote, R.string.PgAwards, R.string.PgAwardsInfo));
    }

    private void explain(Award award) {
        final int value = Math.min(award.target, Awards.value(currentAccount, award.count));
        final String state = Awards.earned(currentAccount, award)
                ? formatString(R.string.PgAwardSince, DateFormat.getDateInstance(DateFormat.LONG).format(new Date(Awards.since(currentAccount, award))))
                : formatString(R.string.PgAwardProgress, number(value), number(award.target));
        showDialog(new AlertDialog.Builder(getContext(), getResourceProvider()).setTitle(getString(award.title))
                .setMessage(formatString(award.about, number(award.target)) + "\n\n" + state).setPositiveButton(getString(R.string.OK), null).create());
    }

    private static String number(int value) {
        return String.format(Locale.getDefault(), "%,d", value);
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {}
    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) { return false; }

    private final class Wall extends ViewGroup {
        private static final int COLUMNS = 3, HEAD = 92, CELL = 126;
        static final int HEIGHT = HEAD + CELL * 5 + 18;
        private final Luxe.Stage stage = new Luxe.Stage();
        private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private int earned;

        Wall(Context context) {
            super(context);
            setWillNotDraw(false);
            for (Award award : Award.values()) {
                final Badge badge = new Badge(context, award);
                badge.setOnClickListener(v -> explain(award));
                addView(badge);
            }
        }

        void refresh() {
            earned = Awards.earned(currentAccount);
            for (int i = 0; i < getChildCount(); i++) ((Badge) getChildAt(i)).refresh();
            invalidate();
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            final int width = MeasureSpec.getSize(widthSpec), side = (width - dp(40)) / COLUMNS;
            for (int i = 0; i < getChildCount(); i++) {
                getChildAt(i).measure(MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(dp(CELL), MeasureSpec.EXACTLY));
            }
            setMeasuredDimension(width, dp(HEIGHT));
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            for (int i = 0; i < getChildCount(); i++) {
                final View child = getChildAt(i);
                final int x = dp(20) + i % COLUMNS * child.getMeasuredWidth(), y = dp(HEAD) + i / COLUMNS * dp(CELL);
                child.layout(x, y, x + child.getMeasuredWidth(), y + child.getMeasuredHeight());
            }
        }

        @Override protected void onDraw(Canvas canvas) {
            stage.draw(canvas, getWidth(), getHeight(), getHeight() + dp(40));
            text.setTextAlign(Paint.Align.CENTER);
            text.setTypeface(PixelArt.heading());
            text.setTextSize(dp(30));
            text.setColor(Luxe.metal());
            canvas.drawText(formatString(R.string.PgAwardsCount, earned, Award.values().length), getWidth() / 2f, dp(50), text);
            text.setTypeface(PixelArt.body());
            text.setTextSize(dp(13));
            text.setColor(0x99f7f5f1);
            canvas.drawText(getString(R.string.PgAwardsEarned), getWidth() / 2f, dp(70), text);
        }
    }

    /** A metal coin when earned; before that a thin ring that fills up. */
    private final class Badge extends View {
        private final Award award;
        private final Drawable icon;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private StaticLayout label;
        private Shader coin;
        private int metal;
        private boolean earned;
        private float progress;

        Badge(Context context, Award award) {
            super(context);
            this.award = award;
            icon = context.getResources().getDrawable(award.icon).mutate();
            setFocusable(true);
            ScaleStateListAnimator.apply(this, .06f, 1.2f);
        }

        @Override public CharSequence getAccessibilityClassName() { return android.widget.Button.class.getName(); }

        void refresh() {
            earned = Awards.earned(currentAccount, award);
            progress = award.progress(Awards.value(currentAccount, award.count));
            setContentDescription(getString(award.title) + ", " + (earned ? 100 : (int) (progress * 100)) + "%");
            invalidate();
        }

        @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            label = null;
        }

        @Override protected void onDraw(Canvas canvas) {
            final float x = getWidth() / 2f, y = dp(38), r = dp(30);
            if (coin == null || metal != Luxe.metal()) {
                metal = Luxe.metal();
                coin = new LinearGradient(x - r, y - r, x + r, y + r, ColorUtils.blendARGB(metal, 0xffffffff, .45f), ColorUtils.blendARGB(metal, 0xff000000, .25f), Shader.TileMode.CLAMP);
            }
            if (earned) {
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(coin);
                canvas.drawCircle(x, y, r, paint);
                paint.setShader(null);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dpf2(1.2f));
                paint.setColor(0x4d17171b);
                canvas.drawCircle(x, y, r - dp(4), paint);
            } else {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0x0fffffff);
                canvas.drawCircle(x, y, r, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(3));
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setColor(0x1fffffff);
                canvas.drawCircle(x, y, r, paint);
                paint.setColor(metal);
                if (progress > 0) canvas.drawArc(x - r, y - r, x + r, y + r, -90, Math.max(4, 360 * progress), false, paint);
            }
            icon.setColorFilter(new PorterDuffColorFilter(earned ? 0xff1b1a1e : 0x73f7f5f1, PorterDuff.Mode.SRC_IN));
            icon.setBounds((int) x - dp(14), (int) y - dp(14), (int) x + dp(14), (int) y + dp(14));
            icon.draw(canvas);
            if (label == null) {
                text.setTypeface(PixelArt.body());
                text.setTextSize(dp(12.5f));
                label = StaticLayout.Builder.obtain(getString(award.title), 0, getString(award.title).length(), text, getWidth() - dp(8))
                        .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).build();
            }
            text.setColor(earned ? 0xfff7f5f1 : 0x8cf7f5f1);
            canvas.save();
            canvas.translate(dp(4), dp(78));
            label.draw(canvas);
            canvas.restore();
        }
    }
}
