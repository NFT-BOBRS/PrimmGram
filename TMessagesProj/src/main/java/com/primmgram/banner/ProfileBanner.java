/* PrimmGram, GPL v2 or later. */
package com.primmgram.banner;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.AnimatedFloat;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.tlgen.TLGen_UserFull;

/**
 * Draws a banner in the header of a profile. It fades out behind the lower half of the photo, so the name below stays
 * on the usual background. The faded picture is prepared once: a frame only draws a bitmap.
 */
public final class ProfileBanner {
    /** Below the action bar: to the middle and to the lower edge of the photo. */
    private static final int FADE_FROM = 24, FADE_TO = 82;
    private static final float DETAIL = .75f;

    private final View host;
    private final int account;
    private final long user;
    private final AnimatedFloat appear;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG), shade = new Paint();
    private final RectF place = new RectF();
    private ImageReceiver receiver;
    private Bitmap source, ready;
    private int shift = BannerCrop.STEPS / 2, request, shadeHeight;
    private boolean shadeLight, waiting;

    public ProfileBanner(View host, int account, long user) {
        this.host = host;
        this.account = account;
        this.user = user;
        appear = new AnimatedFloat(host, 0, 320, CubicBezierInterpolator.EASE_OUT_QUINT);
    }

    /** Looks for the banner again; cheap when nothing has changed. */
    public void update(TLGen_UserFull full) {
        final int now = ++request;
        if (user == UserConfig.getInstance(account).getClientUserId() && Banners.hasOwn(user)) {
            final int crop = Banners.shift(user);
            Utilities.globalQueue.postRunnable(() -> {
                final Bitmap own = Banners.own(user);
                AndroidUtilities.runOnUIThread(() -> {
                    if (now == request) set(own, crop);
                });
            });
        } else if (user != UserConfig.getInstance(account).getClientUserId() && !Banners.showOthers()) {
            set(null, 0);
        } else {
            Banners.find(account, user, full, post -> {
                if (now == request) load(post);
            });
        }
    }

    private void load(MessageObject post) {
        final TLRPC.Photo photo = post == null ? null : post.messageOwner.media.photo;
        final TLRPC.PhotoSize size = photo == null ? null : FileLoader.getClosestPhotoSizeWithSize(photo.sizes, 1280);
        if (size == null) {
            set(null, 0);
            return;
        }
        if (receiver == null) {
            receiver = new ImageReceiver();
            receiver.setCurrentAccount(account);
            receiver.setDelegate((image, set, thumb, memCache) -> {
                if (set && !thumb && waiting && image.getBitmap() != null) {
                    waiting = false;
                    // The receiver may recycle its own bitmap.
                    set(image.getBitmap().copy(Bitmap.Config.ARGB_8888, false), BannerCrop.STEPS / 2);
                }
            });
        }
        waiting = true;
        receiver.setImage(ImageLocation.getForPhoto(size, photo), null, null, null, post, 0);
    }

    private void set(Bitmap bitmap, int crop) {
        if (bitmap == null) waiting = false;
        if (bitmap == null && source == null) return;
        source = bitmap;
        shift = crop;
        ready = null;
        host.invalidate();
    }

    public void clear() {
        request++;
        waiting = false;
        source = ready = null;
        if (receiver != null) receiver.setImageBitmap((Bitmap) null);
        receiver = null;
    }

    /**
     * @param top the height of the status bar and the action bar
     * @param open 1 for the whole header, 0 when it is scrolled away
     * @param light whether the icons of the status bar are dark
     */
    public void draw(Canvas canvas, int width, int top, float open, float alpha, boolean light) {
        final float strength = appear.set(source != null ? 1 : 0) * alpha * open;
        if (source == null || width <= 0 || strength <= 0) return;
        final int height = top + dp(FADE_TO);
        if (ready == null || Math.abs(ready.getWidth() - width * DETAIL) > 2 || Math.abs(ready.getHeight() - height * DETAIL) > 2) {
            ready = prepare(source, Math.round(width * DETAIL), Math.round(height * DETAIL), (top + dp(FADE_FROM)) / (float) height, shift);
        }
        final float up = (1 - open) * dp(36);
        place.set(0, -up, width, height - up);
        paint.setAlpha(Math.round(255 * strength));
        canvas.drawBitmap(ready, null, place, paint);
        if (shadeHeight != top || shadeLight != light) {
            shadeHeight = top;
            shadeLight = light;
            shade.setShader(new LinearGradient(0, 0, 0, top, light ? 0x99ffffff : 0x73000000, light ? 0x00ffffff : 0, Shader.TileMode.CLAMP));
        }
        shade.setAlpha(Math.round(255 * strength));
        canvas.drawRect(0, 0, width, top, shade);
    }

    static Bitmap prepare(Bitmap source, int width, int height, float fadeFrom, int shift) {
        final Bitmap result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(result);
        final int[] part = BannerCrop.window(source.getWidth(), source.getHeight(), width, height, shift);
        canvas.drawBitmap(source, new Rect(part[0], part[1], part[2], part[3]), new Rect(0, 0, width, height), new Paint(Paint.FILTER_BITMAP_FLAG));
        final Paint fade = new Paint();
        fade.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        fade.setShader(new LinearGradient(0, height * fadeFrom, 0, height, new int[]{0xff000000, 0x99000000, 0}, new float[]{0, .5f, 1}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, fade);
        return result;
    }
}
