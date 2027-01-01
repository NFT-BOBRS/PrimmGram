/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.tlgen.TLGen_User;

/** The person's own photo and a few initials in the shape that is being chosen. */
final class AvatarPreview extends View {
    private final ImageReceiver own = new ImageReceiver(this);
    private final AvatarDrawable ownLetters = new AvatarDrawable();
    private final AvatarDrawable[] others = new AvatarDrawable[3];

    static final int STAGE = 188;
    private static final int LARGE = 112, SMALL = 44;
    private final Luxe.Stage stage;

    AvatarPreview(Context context, int account) {
        this(context, account, false);
    }

    /** @param large one large avatar on a card, with the others beside it */
    AvatarPreview(Context context, int account, boolean large) {
        super(context);
        stage = large ? new Luxe.Stage() : null;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        TLGen_User user = UserConfig.getInstance(account).getCurrentUser();
        if (user != null) ownLetters.setInfo(account, user);
        own.setCurrentAccount(account);
        own.setRoundRadius(dp(large ? LARGE / 2 : 28));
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

    private void drawStage(Canvas canvas) {
        final int w = getWidth(), h = getHeight(), side = dp(LARGE), small = dp(SMALL);
        stage.draw(canvas, w, h, h + 1);
        own.setImageCoords((w - side) / 2f, (h - side) / 2f, side, side);
        own.draw(canvas);
        // the empty half of the card on each side, less its margin
        final int room = (w - side) / 2 - dp(12);
        final int[] x = {dp(12) + (room - small) / 2, w - dp(12) - (room + small) / 2, w - dp(12) - (room + small) / 2};
        final int[] y = {(h - small) / 2, h / 2 - small - dp(8), h / 2 + dp(8)};
        for (int i = 0; i < others.length; i++) {
            others[i].setBounds(x[i], y[i], x[i] + small, y[i] + small);
            others[i].draw(canvas);
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        if (stage != null) {
            drawStage(canvas);
            return;
        }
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
