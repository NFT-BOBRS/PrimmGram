/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import com.primmgram.design.PixelLandscape;
import static org.telegram.messenger.AndroidUtilities.dp;

final class PixelWallpaper {
    private final Rect dst = new Rect();
    private final Paint paint = new Paint(0);
    private Bitmap sprite;
    private boolean night;

    PixelWallpaper() {
        // Android Q and newer default to bilinear filtering, even for a Paint with no flags.
        paint.setFilterBitmap(false);
    }

    void draw(Canvas canvas, int x, int y, int width, int height, boolean dark) {
        int unit = Math.max(1, dp(height <= dp(150) ? 2 : 3));
        int w = Math.max(32, Math.min(256, width / unit));
        int h = Math.max(32, Math.min(384, height / unit));
        if (sprite == null || night != dark || sprite.getWidth() != w || sprite.getHeight() != h) {
            night = dark;
            sprite = Bitmap.createBitmap(PixelLandscape.render(w,h,dark), w,h, Bitmap.Config.ARGB_8888);
        }
        dst.set(x,y,x+width,y+height);
        canvas.drawBitmap(sprite,null,dst,paint);
    }
}
