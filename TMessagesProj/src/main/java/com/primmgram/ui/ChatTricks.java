/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.InputFilter;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.primmgram.EmojiCipher;
import com.primmgram.LiveMessage;
import com.primmgram.LiveText;

import com.primmgram.hidden.HiddenChats;
import com.primmgram.hidden.HiddenChatsActivity;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;

import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/** The "Tricks" item in the menu of a chat. */
public final class ChatTricks {
    /** What the chat lets the tricks do with its input field. */
    public interface Composer {
        CharSequence text();
        void put(String text);
        void send(String text);
    }

    /** Passwords that worked, by account and chat, until the app is closed. Never written anywhere. */
    private static final Map<String, String> PASSWORDS = new HashMap<>();

    private ChatTricks() {}

    /** @param composer null when nothing can be written here now */
    public static void show(BaseFragment fragment, int account, long dialogId, boolean voice, Composer composer) {
        if (fragment.getParentActivity() == null) return;
        final ArrayList<CharSequence> names = new ArrayList<>();
        final ArrayList<Integer> icons = new ArrayList<>();
        final ArrayList<Runnable> actions = new ArrayList<>();
        if (composer != null) {
            // Every paid message would ask for a confirmation in the middle of the trick.
            if (MessagesController.getInstance(account).getSendPaidMessagesStars(dialogId) <= 0) {
                add(names, icons, actions, R.string.PgLive, R.drawable.primm_timer, () -> live(fragment, account, dialogId, composer));
            }
            add(names, icons, actions, R.string.PgCipher, R.drawable.msg_secret, () -> lock(fragment, account, dialogId, composer));
        }
        if (voice) add(names, icons, actions, R.string.PgVoice, R.drawable.primm_record, () -> TricksActivity.chooseVoice(fragment));
        if (PortraitActivity.available(account, dialogId)) {
            add(names, icons, actions, R.string.PgPortrait, R.drawable.primm_wrapped, () -> fragment.presentFragment(new PortraitActivity(account, dialogId)));
        }
        if (!HiddenChats.isHidden(account, dialogId)) {
            add(names, icons, actions, R.string.PgHideChat, R.drawable.primm_lock,
                    () -> fragment.presentFragment(new HiddenChatsActivity(account).hiding(dialogId), true));
        }
        add(names, icons, actions, R.string.PgTricksMore, R.drawable.primm_tricks, () -> fragment.presentFragment(new TricksActivity(account)));
        final int[] pictures = new int[icons.size()];
        for (int i = 0; i < pictures.length; i++) pictures[i] = icons.get(i);
        fragment.showDialog(new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider())
                .setTitle(getString(R.string.PgTricks))
                // The next dialog opens after this one has closed.
                .setItems(names.toArray(new CharSequence[0]), pictures, (d, which) -> AndroidUtilities.runOnUIThread(actions.get(which)))
                .create());
    }

    private static void add(ArrayList<CharSequence> names, ArrayList<Integer> icons, ArrayList<Runnable> actions, int name, int icon, Runnable action) {
        names.add(getString(name));
        icons.add(icon);
        actions.add(action);
    }

    private static void live(BaseFragment fragment, int account, long dialogId, Composer composer) {
        if (fragment.getParentActivity() == null) return;
        final LinearLayout box = box(fragment);
        final EditText text = field(fragment, box, R.string.PgLiveText, LiveText.MAX_TEXT);
        text.setText(shorter(composer.text(), LiveText.MAX_TEXT));
        final int[] names = {R.string.PgLiveTyping, R.string.PgLiveDecoding, R.string.PgLiveCountdown, R.string.PgLiveHearts};
        final AlertDialog[] dialog = new AlertDialog[1];
        for (LiveText.Style style : LiveText.Style.values()) {
            final android.widget.TextView button = new android.widget.TextView(fragment.getParentActivity());
            button.setText(getString(names[style.ordinal()]));
            button.setTextSize(16);
            button.setGravity(android.view.Gravity.CENTER_VERTICAL);
            button.setPadding(dp(24), 0, dp(24), 0);
            button.setTextColor(fragment.getThemedColor(Theme.key_dialogTextBlue2));
            button.setBackground(Theme.createSelectorDrawable(fragment.getThemedColor(Theme.key_dialogButtonSelector), Theme.RIPPLE_MASK_ALL));
            button.setOnClickListener(v -> {
                final ArrayList<String> frames = LiveText.frames(text.getText().toString(), style);
                if (frames.isEmpty()) {
                    AndroidUtilities.shakeViewSpring(text, 3);
                    return;
                }
                dialog[0].dismiss();
                if (LiveMessage.busy()) {
                    BulletinFactory.of(fragment).createErrorBulletin(getString(R.string.PgLiveBusy)).show();
                    return;
                }
                LiveMessage.play(account, dialogId, frames);
                composer.send(frames.get(0));
            });
            box.addView(button, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 46));
        }
        dialog[0] = new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider())
                .setTitle(getString(R.string.PgLive)).setMessage(getString(R.string.PgLiveInfo)).setView(box)
                .setNegativeButton(getString(R.string.Cancel), null).create();
        fragment.showDialog(dialog[0]);
    }

    private static void lock(BaseFragment fragment, int account, long dialogId, Composer composer) {
        if (fragment.getParentActivity() == null) return;
        final LinearLayout box = box(fragment);
        final EditText text = field(fragment, box, R.string.PgCipherText, EmojiCipher.MAX_TEXT);
        text.setText(shorter(composer.text(), EmojiCipher.MAX_TEXT));
        final EditText password = password(fragment, box, account, dialogId);
        fragment.showDialog(new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider())
                .setTitle(getString(R.string.PgCipher)).setMessage(getString(R.string.PgCipherInfo)).setView(box)
                .setNegativeButton(getString(R.string.Cancel), null)
                .setPositiveButton(getString(R.string.PgCipherLock), (d, which) -> {
                    final String open = text.getText().toString().trim(), key = password.getText().toString().trim();
                    if (open.isEmpty() || key.length() < EmojiCipher.MIN_PASSWORD) {
                        BulletinFactory.of(fragment).createErrorBulletin(getString(R.string.PgCipherEmpty)).show();
                        return;
                    }
                    Utilities.globalQueue.postRunnable(() -> {
                        String locked = null;
                        try {
                            locked = EmojiCipher.lock(open, key);
                        } catch (GeneralSecurityException e) {
                            FileLog.e(e);
                        }
                        final String result = locked;
                        AndroidUtilities.runOnUIThread(() -> {
                            if (fragment.getParentActivity() == null) return;
                            if (result == null) {
                                BulletinFactory.of(fragment).createErrorBulletin(getString(R.string.ErrorOccurred)).show();
                                return;
                            }
                            PASSWORDS.put(place(account, dialogId), key);
                            composer.put(result);
                        });
                    });
                }).create());
    }

    public static void unlock(BaseFragment fragment, int account, long dialogId, String locked) {
        final String known = PASSWORDS.get(place(account, dialogId));
        if (known == null) askToUnlock(fragment, account, dialogId, locked, false);
        else unlock(fragment, account, dialogId, locked, known);
    }

    private static void askToUnlock(BaseFragment fragment, int account, long dialogId, String locked, boolean wrong) {
        if (fragment.getParentActivity() == null) return;
        final LinearLayout box = box(fragment);
        final EditText password = password(fragment, box, account, dialogId);
        fragment.showDialog(new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider())
                .setTitle(getString(R.string.PgCipherOpen))
                .setMessage(getString(wrong ? R.string.PgCipherWrong : R.string.PgCipherAsk)).setView(box)
                .setNegativeButton(getString(R.string.Cancel), null)
                .setPositiveButton(getString(R.string.Open), (d, which) ->
                        unlock(fragment, account, dialogId, locked, password.getText().toString().trim())).create());
    }

    private static void unlock(BaseFragment fragment, int account, long dialogId, String locked, String password) {
        Utilities.globalQueue.postRunnable(() -> {
            final String open = password.isEmpty() ? null : EmojiCipher.unlock(locked, password);
            AndroidUtilities.runOnUIThread(() -> {
                if (fragment.getParentActivity() == null) return;
                if (open == null) {
                    askToUnlock(fragment, account, dialogId, locked, true);
                    return;
                }
                PASSWORDS.put(place(account, dialogId), password);
                fragment.showDialog(new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider())
                        .setTitle(getString(R.string.PgCipherOpened)).setMessage(open)
                        .setPositiveButton(getString(R.string.Close), null)
                        .setNeutralButton(getString(R.string.Copy), (d, which) -> AndroidUtilities.addToClipboard(open)).create());
            });
        });
    }

    private static String place(int account, long dialogId) {
        return UserConfig.getInstance(account).getClientUserId() + "_" + dialogId;
    }

    private static CharSequence shorter(CharSequence text, int limit) {
        return text == null ? "" : text.length() <= limit ? text.toString() : "";
    }

    private static LinearLayout box(BaseFragment fragment) {
        final LinearLayout box = new LinearLayout(fragment.getParentActivity());
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }

    private static EditText password(BaseFragment fragment, LinearLayout box, int account, long dialogId) {
        final EditText field = field(fragment, box, R.string.PgCipherPassword, 64);
        field.setSingleLine(true);
        // Shown as it is typed, but the keyboard must not learn it.
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        field.setText(PASSWORDS.get(place(account, dialogId)));
        return field;
    }

    private static EditText field(BaseFragment fragment, LinearLayout box, int hint, int limit) {
        final Context context = fragment.getParentActivity();
        final EditTextBoldCursor field = new EditTextBoldCursor(context);
        field.setHint(getString(hint));
        field.setTextSize(17);
        field.setMaxLines(4);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        field.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});
        field.setTextColor(fragment.getThemedColor(Theme.key_dialogTextBlack));
        field.setHintTextColor(fragment.getThemedColor(Theme.key_dialogTextHint));
        field.setCursorColor(fragment.getThemedColor(Theme.key_dialogTextBlack));
        field.setBackground(null);
        field.setPadding(0, dp(8), 0, dp(8));
        box.addView(field, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 24, 0, 24, 4));
        return field;
    }
}
