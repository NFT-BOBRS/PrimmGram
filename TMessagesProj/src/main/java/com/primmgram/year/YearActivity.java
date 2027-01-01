/* PrimmGram, GPL v2 or later. */
package com.primmgram.year;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.core.content.FileProvider;

import com.primmgram.awards.Awards;
import com.primmgram.hidden.HiddenChats;
import com.primmgram.ui.ExpressiveButton;
import com.primmgram.ui.MotionPolicy;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Set;
import java.util.TreeSet;
import org.telegram.tlgen.TLGen_User;

/** The year as a few full-screen cards: tap to go on, tap the left side to go back, hold to stay. */
public final class YearActivity extends BaseFragment {
    private static final int SHOW = 6500, APPEAR = 900, PEOPLE = 3;
    private YearCards cards;
    private Pages pages;
    private ExpressiveButton share;
    private boolean sharing;

    @Override public boolean onFragmentCreate() {
        load(YearStats.yearFor(Calendar.getInstance()));
        return super.onFragmentCreate();
    }

    private void load(int year) {
        final Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, Calendar.JANUARY, 1);
        final long from = calendar.getTimeInMillis() / 1000;
        calendar.add(Calendar.YEAR, 1);
        final long to = calendar.getTimeInMillis() / 1000, self = getUserConfig().getClientUserId();
        final Set<Long> hidden = new TreeSet<>(HiddenChats.all(currentAccount));
        final MessagesStorage storage = getMessagesStorage();
        storage.getStorageQueue().postRunnable(() -> {
            final YearStats stats = new YearStats(year);
            final ArrayList<TLGen_User> users = new ArrayList<>();
            boolean ok = false;
            SQLiteCursor cursor = null;
            // Private chats only. Bits 61 and 62 mark folders and secret chats.
            final String where = " FROM messages_v2 WHERE uid>0 AND uid<0x2000000000000000 AND uid!=" + self
                    + " AND mid>0 AND send_state=0 AND date>=" + from + " AND date<" + to;
            try {
                cursor = storage.getDatabase().queryFinalized("SELECT CAST(strftime('%m',date,'unixepoch','localtime') AS INTEGER), "
                        + "CAST(strftime('%j',date,'unixepoch','localtime') AS INTEGER), CAST(strftime('%H',date,'unixepoch','localtime') AS INTEGER), out, COUNT(*)"
                        + where + " GROUP BY 1,2,3,4");
                while (cursor.next()) stats.add(cursor.intValue(0) - 1, cursor.intValue(1), cursor.intValue(2), cursor.intValue(3) != 0, cursor.intValue(4));
                cursor.dispose();
                cursor = storage.getDatabase().queryFinalized("SELECT uid, COUNT(*)" + where + " GROUP BY uid ORDER BY 2 DESC");
                while (cursor.next()) {
                    stats.chats++;
                    final long id = cursor.longValue(0);
                    if (stats.people.size() >= PEOPLE || hidden.contains(id) || !DialogObject.isUserDialog(id)) continue;
                    final TLGen_User user = storage.getUser(id);
                    if (user == null || user.bot || user.deleted) continue;
                    users.add(user);
                    stats.people.add(new long[]{id, cursor.intValue(1)});
                }
                ok = true;
            } catch (Exception e) {
                FileLog.e(e);
            } finally {
                if (cursor != null) cursor.dispose();
            }
            final boolean ready = ok;
            AndroidUtilities.runOnUIThread(() -> {
                if (isFinished || getUserConfig().getClientUserId() != self) return;
                getMessagesController().putUsers(users, true);
                final String[] names = new String[users.size()];
                for (int i = 0; i < names.length; i++) names[i] = DialogObject.getName(currentAccount, users.get(i).id);
                cards = new YearCards(ready ? stats : new YearStats(year), names, Awards.earned(currentAccount));
                if (pages != null) pages.restart();
            });
        });
    }

    @Override public View createView(Context context) {
        actionBar.setAddToContainer(false);
        final FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(0xff0c0c0f);
        pages = new Pages(context);
        root.addView(pages, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        final ImageView close = new ImageView(context);
        close.setImageResource(R.drawable.ic_close_white);
        close.setScaleType(ImageView.ScaleType.CENTER);
        close.setContentDescription(getString(R.string.Close));
        close.setOnClickListener(v -> finishFragment());
        root.addView(close, LayoutHelper.createFrame(48, 48, Gravity.TOP | Gravity.RIGHT, 0, 16, 8, 0));
        share = new ExpressiveButton(context, ExpressiveButton.Style.FILLED);
        share.setText(getString(R.string.ShareFile));
        share.setOnClickListener(v -> share());
        share.setVisibility(View.GONE);
        root.addView(share, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 50, Gravity.BOTTOM, 24, 0, 24, 24));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            root.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
            return insets;
        });
        root.setFitsSystemWindows(true);
        return fragmentView = root;
    }

    @Override public boolean isLightStatusBar() { return false; }

    @Override public int getNavigationBarColor() { return 0xff0c0c0f; }

    @Override public void onResume() {
        super.onResume();
        if (pages != null) pages.hold(false);
    }

    @Override public void onPause() {
        super.onPause();
        if (pages != null) pages.hold(true);
    }

    private void share() {
        if (cards == null || sharing) return;
        sharing = true;
        final Bitmap bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888);
        cards.drawSummary(new Canvas(bitmap), 1080, 1920);
        Utilities.globalQueue.postRunnable(() -> {
            File saved = new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), "primm_year.png");
            try (FileOutputStream out = new FileOutputStream(saved)) {
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) saved = null;
            } catch (Exception e) {
                FileLog.e(e);
                saved = null;
            }
            final File file = saved;
            AndroidUtilities.runOnUIThread(() -> {
                sharing = false;
                if (isFinished || getParentActivity() == null) return;
                try {
                    final Uri uri = FileProvider.getUriForFile(getParentActivity(), ApplicationLoader.getApplicationId() + ".provider", file);
                    final Intent intent = new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    intent.setClipData(android.content.ClipData.newRawUri(null, uri));
                    getParentActivity().startActivity(Intent.createChooser(intent, getString(R.string.ShareFile)));
                } catch (Exception e) {
                    FileLog.e(e);
                    BulletinFactory.of(this).createErrorBulletin(getString(R.string.ErrorOccurred)).show();
                }
            });
        });
    }

    /** Shows one card at a time. Redraws while something moves: the numbers at first, then only the thin bar on top. */
    private final class Pages extends View {
        private int page;
        private long started, spent;
        private boolean held;
        private float downX;
        private long downTime;

        Pages(Context context) {
            super(context);
            setFocusable(true);
        }

        void restart() {
            show(0);
        }

        private void show(int next) {
            if (cards == null) return;
            page = Math.max(0, Math.min(cards.count() - 1, next));
            spent = 0;
            started = SystemClock.uptimeMillis();
            final boolean last = page == cards.count() - 1 && cards.count() > 1;
            share.setVisibility(last ? VISIBLE : GONE);
            setContentDescription(cards.describe(page));
            if (isAccessibilityFocused()) announceForAccessibility(cards.describe(page));
            invalidate();
        }

        void hold(boolean on) {
            if (held == on) return;
            held = on;
            final long now = SystemClock.uptimeMillis();
            if (on) spent += now - started;
            else started = now;
            invalidate();
        }

        private long time() {
            return held ? spent : spent + SystemClock.uptimeMillis() - started;
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getX();
                    downTime = SystemClock.uptimeMillis();
                    hold(true);
                    return true;
                case MotionEvent.ACTION_UP:
                    hold(false);
                    if (SystemClock.uptimeMillis() - downTime < 350 && Math.abs(event.getX() - downX) < dp(20)) {
                        if (event.getX() < getWidth() * .3f) show(page - 1);
                        else performClick();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    hold(false);
                    return true;
            }
            return false;
        }

        @Override public boolean performClick() {
            super.performClick();
            show(page + 1);
            return true;
        }

        @Override protected void onDraw(Canvas canvas) {
            if (cards == null) return;
            final boolean moving = MotionPolicy.animationsEnabled(), last = page == cards.count() - 1;
            final long time = time();
            final float appear = moving ? Math.min(1, time / (float) APPEAR) : 1;
            cards.draw(canvas, page, getWidth(), getHeight(), appear, last ? 1 : Math.min(1, time / (float) SHOW));
            // Without animations nothing goes on by itself.
            if (!moving || held) return;
            if (!last && time >= SHOW) {
                post(() -> show(page + 1));
            } else if (appear < 1) {
                postInvalidateOnAnimation();
            } else if (!last) {
                postInvalidateDelayed(32);
            }
        }
    }
}
