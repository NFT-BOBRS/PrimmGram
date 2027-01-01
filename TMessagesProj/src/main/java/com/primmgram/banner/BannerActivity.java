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
import android.text.TextPaint;
import android.text.TextUtils;
import android.net.Uri;
import android.view.View;

import com.primmgram.ui.Luxe;
import com.primmgram.ui.PixelArt;
import com.primmgram.ui.PrimmSettingsFragment;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionIntroActivity;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.UserInfoActivity;

import java.util.ArrayList;
import org.telegram.tlgen.TLGen_Chat;
import org.telegram.tlgen.TLGen_User;
import org.telegram.tlgen.TLGen_UserFull;

/** The picture behind the own profile photo. */
public final class BannerActivity extends PrimmSettingsFragment {
    private static final int PICTURE = 1, SHIFT = 2, SHARE = 3, REMOVE = 4, OTHERS = 5, PICK = 7403;
    private Preview preview;
    private boolean busy;

    private long me() { return getUserConfig().getClientUserId(); }

    @Override protected CharSequence getTitle() { return getString(R.string.PgBanner); }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        final boolean own = Banners.hasOwn(me());
        if (!own) items.add(intro(R.drawable.msg_photos, R.string.PgBannerIntro));
        if (own) {
            if (preview == null || preview.getContext() != getContext()) preview = new Preview(getContext());
            preview.crop(Banners.shift(me()));
            items.add(UItem.asCustomShadow(preview, previewHeight(Math.round(AndroidUtilities.displaySize.x / AndroidUtilities.density))).setId(20));
        }
        items.add(row(PICTURE, R.drawable.msg_photos, getString(own ? R.string.PgBannerChange : R.string.PgBannerChoose), null));
        if (own) {
            items.add(slider(SHIFT, getString(R.string.PgBannerShift), BannerCrop.STEPS, Banners.shift(me()), step -> step * 100 / (BannerCrop.STEPS - 1) + "%",
                    step -> preview.crop(step), step -> {
                        Banners.setShift(me(), step);
                        listView.adapter.update(true);
                    }));
            items.add(row(SHARE, R.drawable.msg_share, getString(R.string.PgBannerShare),
                    getString(Banners.shared(me()) ? R.string.PgBannerShared : R.string.PgBannerPrivate)));
        }
        final TLGen_UserFull full = getMessagesController().getUserFull(me());
        if (own || full != null && full.personal_channel_id != 0) items.add(danger(REMOVE, R.drawable.msg_delete, getString(R.string.PgBannerRemove)));
        items.add(note(R.string.PgBannerNote, R.string.PgBanner, R.string.PgBannerInfo));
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
            final ArrayList<TLGen_Chat> mine = new ArrayList<>();
            for (TLGen_Chat chat : channels.chats) if (ChatObject.isChannelAndNotMegaGroup(chat) && ChatObject.canPost(chat)) mine.add(chat);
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

    private void confirm(TLGen_Chat channel) {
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

    private static int previewHeight(int widthDp) {
        return (widthDp - 24) * BannerCrop.HEIGHT / BannerCrop.WIDTH + 12 + 76;
    }

    /** The part of the picture that will be seen, with the photo and the name in their places. */
    private final class Preview extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF place = new RectF();
        private final Rect part = new Rect();
        private final Path round = new Path();
        private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final ImageReceiver photo = new ImageReceiver(this);
        private final String name;
        private Bitmap picture;
        private int shift;

        Preview(Context context) {
            super(context);
            setContentDescription(getString(R.string.PgBanner));
            final TLGen_User self = getUserConfig().getCurrentUser();
            name = UserObject.getUserName(self);
            photo.setForUserOrChat(self, new AvatarDrawable(self));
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

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            photo.onAttachedToWindow();
        }

        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            photo.onDetachedFromWindow();
        }

        /** The head of the profile as others see it: the banner, the photo over its edge, the name. */
        @Override protected void onDraw(Canvas canvas) {
            final float left = dp(12), top = dp(6), right = getWidth() - dp(12), bottom = getHeight() - dp(6);
            place.set(left, top, right, top + (right - left) * BannerCrop.HEIGHT / BannerCrop.WIDTH);
            final int card = getThemedColor(Theme.key_windowBackgroundWhite);
            Luxe.outline(round, left, top, right, bottom, Luxe.radius(26));
            paint.setColor(card);
            canvas.drawPath(round, paint);
            paint.setColor(0xffffffff);
            if (picture != null) {
                final int[] window = BannerCrop.window(picture.getWidth(), picture.getHeight(), BannerCrop.WIDTH, BannerCrop.HEIGHT, shift);
                part.set(window[0], window[1], window[2], window[3]);
                canvas.save();
                canvas.clipPath(round);
                canvas.drawBitmap(picture, part, place, paint);
                canvas.restore();
            }
            final float x = getWidth() / 2f, y = place.bottom - dp(10), side = dp(76);
            paint.setColor(card);
            canvas.drawCircle(x, y, side / 2 + dp(4), paint);
            photo.setImageCoords(x - side / 2, y - side / 2, side, side);
            photo.setRoundRadius((int) (side / 2));
            photo.draw(canvas);
            text.setTypeface(PixelArt.heading());
            text.setTextSize(dp(18));
            text.setTextAlign(Paint.Align.CENTER);
            text.setColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            canvas.drawText(TextUtils.ellipsize(name, text, right - left - dp(40), TextUtils.TruncateAt.END).toString(), x, bottom - dp(18), text);
        }
    }
}
