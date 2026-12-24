/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.AvatarDrawable;

/** The person's own photo and a few initials in the shape that is being chosen. */
final class AvatarPreview extends View {
    private final ImageReceiver own = new ImageReceiver(this);
    private final AvatarDrawable ownLetters = new AvatarDrawable();
    private final AvatarDrawable[] others = new AvatarDrawable[3];

    AvatarPreview(Context context, int account) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        TLRPC.User user = UserConfig.getInstance(account).getCurrentUser();
        if (user != null) ownLetters.setInfo(account, user);
        own.setCurrentAccount(account);
        own.setRoundRadius(dp(28));
        own.setForUserOrChat(user, ownLetters);
        String[] names = {"Prism", "Mint", "Luna"};
        for (int i = 0; i < others.length; i++) {
            others[i] = new AvatarDrawable();
            others[i].setInfo(i + 2, names[i], null);
        }
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        own.onAttachedToWindow();
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        own.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        final int size = dp(56), count = others.length + 1;
        final int gap = Math.min(dp(24), (getWidth() - count * size) / (count + 1));
        int x = (getWidth() - count * size - (count - 1) * gap) / 2;
        final int y = (getHeight() - size) / 2;
        own.setImageCoords(x, y, size, size);
        own.draw(canvas);
        for (AvatarDrawable other : others) {
            x += size + gap;
            other.setBounds(x, y, x + size, y + size);
            other.draw(canvas);
        }
    }
}
