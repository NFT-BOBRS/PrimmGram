/* PrimmGram, GPL v2 or later. */
package com.primmgram.banner;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;
import android.view.View;

import com.primmgram.ui.PrimmSettingsFragment;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionIntroActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.UserInfoActivity;

import java.util.ArrayList;

/** The picture behind the own profile photo. */
public final class BannerActivity extends PrimmSettingsFragment {
    private static final int PICTURE = 1, SHIFT = 2, SHARE = 3, REMOVE = 4, OTHERS = 5, PICK = 7403;
    private Preview preview;
    private boolean busy;

    private long me() { return getUserConfig().getClientUserId(); }

    @Override protected CharSequence getTitle() { return getString(R.string.PgBanner); }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        final boolean own = Banners.hasOwn(me());
        if (own) {
            if (preview == null || preview.getContext() != getContext()) preview = new Preview(getContext());
            preview.crop(Banners.shift(me()));
            items.add(UItem.asCustom(preview, 176));
        }
        items.add(UItem.asButton(PICTURE, R.drawable.msg_photos, getString(own ? R.string.PgBannerChange : R.string.PgBannerChoose)));
        if (own) {
            items.add(slider(SHIFT, getString(R.string.PgBannerShift), BannerCrop.STEPS, Banners.shift(me()), step -> step * 100 / (BannerCrop.STEPS - 1) + "%",
                    step -> preview.crop(step), step -> {
                        Banners.setShift(me(), step);
                        listView.adapter.update(true);
                    }));
            items.add(UItem.asButton(SHARE, R.drawable.msg_share, getString(R.string.PgBannerShare),
                    getString(Banners.shared(me()) ? R.string.PgBannerShared : R.string.PgBannerPrivate)));
        }
        final TLRPC.UserFull full = getMessagesController().getUserFull(me());
        if (own || full != null && full.personal_channel_id != 0) items.add(UItem.asButton(REMOVE, R.drawable.msg_delete, getString(R.string.PgBannerRemove)).red());
        items.add(UItem.asShadow(getString(R.string.PgBannerInfo)));
        items.add(UItem.asSwitchNoIcon(OTHERS, getString(R.string.PgBannerOthers)).setChecked(Banners.showOthers()));
        items.add(UItem.asShadow(getString(R.string.PgBannerOthersInfo)));
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == OTHERS) {
            Banners.setShowOthers(!Banners.showOthers());
            listView.adapter.update(true);
        } else if (busy) {
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(R.string.PgBannerBusy)).show();
        } else if (item.id == PICTURE) {
            try {
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK);
            } catch (Exception e) {
                FileLog.e(e);
                failed(R.string.PgPetPictureFailed);
            }
        } else if (item.id == SHARE) {
            chooseChannel();
        } else if (item.id == REMOVE) {
            ask(R.string.PgBannerRemove, getString(R.string.PgBannerRemoveAsk), R.string.Remove, () -> {
                busy = true;
                Banners.remove(currentAccount, removed -> finished(removed, R.string.PgBannerRemoved));
            });
        }
    }

    @Override public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != PICK || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        final long user = me();
        Utilities.globalQueue.postRunnable(() -> {
            final boolean ready = Banners.importPicture(user, uri);
            AndroidUtilities.runOnUIThread(() -> {
                if (ready) Banners.imported(user);
                if (isFinished || listView == null) return;
                preview = null;
                listView.adapter.update(true);
                if (!ready) failed(R.string.PgPetPictureFailed);
            });
        });
    }

    private void chooseChannel() {
        busy = true;
        final UserInfoActivity.AdminedChannelsFetcher channels = new UserInfoActivity.AdminedChannelsFetcher(currentAccount, true);
        channels.fetch();
        channels.subscribe(() -> {
            busy = false;
            if (isFinished || getParentActivity() == null) return;
            final ArrayList<TLRPC.Chat> mine = new ArrayList<>();
            for (TLRPC.Chat chat : channels.chats) if (ChatObject.isChannelAndNotMegaGroup(chat) && ChatObject.canPost(chat)) mine.add(chat);
            if (mine.isEmpty()) {
                ask(R.string.PgBannerShare, getString(R.string.PgBannerNoChannel), R.string.PgBannerNewChannel,
                        () -> presentFragment(new ActionIntroActivity(ActionIntroActivity.ACTION_TYPE_CHANNEL_CREATE)));
                return;
            }
            final CharSequence[] names = new CharSequence[mine.size()];
            for (int i = 0; i < names.length; i++) names[i] = mine.get(i).title;
            showDialog(new AlertDialog.Builder(getParentActivity(), getResourceProvider()).setTitle(getString(R.string.PgBannerWhere))
                    .setItems(names, (dialog, which) -> AndroidUtilities.runOnUIThread(() -> confirm(mine.get(which)), 180)).create());
        });
    }

    private void confirm(TLRPC.Chat channel) {
        ask(R.string.PgBannerShare, formatString(R.string.PgBannerShareAsk, channel.title), R.string.PgBannerPost, () -> {
            busy = true;
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(R.string.PgBannerBusy)).show();
            Banners.share(currentAccount, channel, sent -> finished(sent, R.string.PgBannerSent));
        });
    }

    private void ask(int title, CharSequence text, int yes, Runnable action) {
        if (getParentActivity() == null) return;
        showDialog(new AlertDialog.Builder(getParentActivity(), getResourceProvider()).setTitle(getString(title)).setMessage(text)
                .setNegativeButton(getString(R.string.Cancel), null).setPositiveButton(getString(yes), (dialog, which) -> action.run()).create());
    }

    private void finished(boolean good, int text) {
        busy = false;
        if (isFinished || listView == null) return;
        listView.adapter.update(true);
        if (good) BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, getString(text)).show();
        else failed(R.string.PgBannerFailed);
    }

    private void failed(int text) {
        BulletinFactory.of(this).createErrorBulletin(getString(text)).show();
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) { return false; }

    /** The part of the picture that will be seen, with a circle where the photo is. */
    private final class Preview extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF place = new RectF();
        private final Rect part = new Rect();
        private final Path round = new Path();
        private Bitmap picture;
        private int shift;

        Preview(Context context) {
            super(context);
            setContentDescription(getString(R.string.PgBanner));
            final long user = me();
            Utilities.globalQueue.postRunnable(() -> {
                final Bitmap own = Banners.own(user);
                AndroidUtilities.runOnUIThread(() -> {
                    picture = own;
                    invalidate();
                });
            });
        }

        void crop(int step) {
            shift = step;
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            if (picture == null) return;
            float width = getWidth() - dp(32), height = getHeight() - dp(24);
            if (width * BannerCrop.HEIGHT > height * BannerCrop.WIDTH) width = height * BannerCrop.WIDTH / BannerCrop.HEIGHT;
            else height = width * BannerCrop.HEIGHT / BannerCrop.WIDTH;
            place.set((getWidth() - width) / 2, (getHeight() - height) / 2, (getWidth() + width) / 2, (getHeight() + height) / 2);
            final int[] window = BannerCrop.window(picture.getWidth(), picture.getHeight(), BannerCrop.WIDTH, BannerCrop.HEIGHT, shift);
            part.set(window[0], window[1], window[2], window[3]);
            round.rewind();
            round.addRoundRect(place, dp(18), dp(18), Path.Direction.CW);
            canvas.save();
            canvas.clipPath(round);
            canvas.drawBitmap(picture, part, place, paint);
            paint.setColor(Theme.multAlpha(getThemedColor(Theme.key_windowBackgroundWhite), .8f));
            canvas.drawCircle(place.centerX(), place.bottom - height * .2f, height * .3f, paint);
            canvas.restore();
            paint.setColor(0xff000000);
        }
    }
}
