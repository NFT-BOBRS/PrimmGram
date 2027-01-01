/* PrimmGram, GPL v2 or later. */
package com.primmgram.hidden;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.primmgram.ui.PrimmSettingsFragment;
import com.primmgram.ui.SwitchRow;

import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.FlagSecureReason;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.DialogCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.TopicsFragment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import org.telegram.tlgen.TLGen_Chat;
import org.telegram.tlgen.TLGen_Dialog;
import org.telegram.tlgen.TLGen_Dialog_dialog;
import org.telegram.tlgen.TLGen_User;

/** The hidden chats of one account, behind the PIN. */
public final class HiddenChatsActivity extends PrimmSettingsFragment implements NotificationCenter.NotificationCenterDelegate {
    private static final int ADD = 1, FINGER = 2, CHANGE = 3;
    private final Bundle target;
    private long hideAfter;
    private PinView pin;
    private FlagSecureReason secure;
    private final Map<Long, DialogCell> cells = new HashMap<>();

    public HiddenChatsActivity(int account) {
        this(account, null);
    }

    /** @param target the chat to open right after the PIN, or null for the list */
    HiddenChatsActivity(int account, Bundle target) {
        setCurrentAccount(account);
        this.target = target;
    }

    /** Hides one more chat as soon as the PIN is right, or just chosen. */
    public HiddenChatsActivity hiding(long dialogId) {
        hideAfter = dialogId;
        return this;
    }

    @Override protected CharSequence getTitle() { return getString(R.string.PgHidden); }

    @Override public boolean onFragmentCreate() {
        HiddenChats.entered(this);
        getNotificationCenter().addObserver(this, NotificationCenter.dialogsNeedReload);
        getNotificationCenter().addObserver(this, NotificationCenter.updateInterfaces);
        load();
        return super.onFragmentCreate();
    }

    /** Names of chats that are not among the loaded ones. */
    private void load() {
        final ArrayList<Long> ids = new ArrayList<>();
        for (long id : HiddenChats.all(currentAccount)) if (getMessagesController().getUserOrChat(id) == null) ids.add(id);
        if (ids.isEmpty()) return;
        getMessagesStorage().getStorageQueue().postRunnable(() -> {
            final ArrayList<TLGen_User> users = new ArrayList<>();
            final ArrayList<TLGen_Chat> chats = new ArrayList<>();
            for (long id : ids) {
                if (DialogObject.isUserDialog(id)) {
                    final TLGen_User user = getMessagesStorage().getUser(id);
                    if (user != null) users.add(user);
                } else if (DialogObject.isChatDialog(id)) {
                    final TLGen_Chat chat = getMessagesStorage().getChat(-id);
                    if (chat != null) chats.add(chat);
                }
            }
            org.telegram.messenger.AndroidUtilities.runOnUIThread(() -> {
                getMessagesController().putUsers(users, true);
                getMessagesController().putChats(chats, true);
                update(false);
            });
        });
    }

    @Override public void onFragmentDestroy() {
        getNotificationCenter().removeObserver(this, NotificationCenter.dialogsNeedReload);
        getNotificationCenter().removeObserver(this, NotificationCenter.updateInterfaces);
        if (secure != null) secure.detach();
        HiddenChats.leftScreen(this);
        super.onFragmentDestroy();
    }

    @Override public void didReceivedNotification(int id, int account, Object... args) {
        update(false);
    }

    @Override public View createView(Context context) {
        cells.clear();
        pin = null;
        final View root = super.createView(context);
        if (getParentActivity() != null) {
            if (secure != null) secure.detach();
            secure = new FlagSecureReason(getParentActivity().getWindow(), () -> true);
            secure.attach();
        }
        check();
        return root;
    }

    @Override public void onResume() {
        super.onResume();
        check();
    }

    private void check() {
        if (HiddenChats.isOpen(currentAccount) || contentView == null) return;
        if (pin == null) ask(!HiddenChats.hasPin(currentAccount));
    }

    private void ask(boolean choosing) {
        final boolean finger = !choosing && HiddenChats.finger(currentAccount) && fingerReady(getContext());
        listView.setVisibility(View.INVISIBLE);
        pin = new PinView(getContext(), currentAccount, choosing, finger ? this::askFinger : null, this::opened);
        contentView.addView(pin, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        if (finger) pin.postDelayed(() -> {
            if (pin != null && !isPaused) askFinger();
        }, 350); // after the opening animation
    }

    private void opened() {
        if (isFinished || contentView == null) return;
        if (hideAfter != 0) {
            HiddenChats.hide(currentAccount, hideAfter, true);
            hideAfter = 0;
        }
        if (target != null) {
            final BaseFragment chat = chat(target);
            presentFragment(chat, true);
            return;
        }
        if (pin != null) {
            final View old = pin;
            pin = null;
            listView.setVisibility(View.VISIBLE);
            old.animate().alpha(0).setDuration(180).withEndAction(() -> contentView.removeView(old)).start();
        }
        update(true);
    }

    private BaseFragment chat(Bundle args) {
        final TLGen_Chat chat = getMessagesController().getChat(args.getLong("chat_id", 0));
        return ChatObject.isForum(chat) && !args.containsKey("message_id") ? TopicsFragment.getTopicsOrChat(this, args) : new ChatActivity(args);
    }

    // The fingerprint

    private static boolean fingerReady(Context context) {
        try {
            return BiometricManager.from(context).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    private void askFinger() {
        finger(R.string.PgHidden, () -> {
            HiddenChats.open(currentAccount);
            opened();
        });
    }

    private void finger(int title, Runnable right) {
        if (!(getParentActivity() instanceof FragmentActivity)) return;
        try {
            new BiometricPrompt((FragmentActivity) getParentActivity(), ContextCompat.getMainExecutor(getContext()), new BiometricPrompt.AuthenticationCallback() {
                @Override public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                    if (!isFinished) right.run();
                }
            }).authenticate(new BiometricPrompt.PromptInfo.Builder().setTitle(getString(title)).setNegativeButtonText(getString(R.string.UsePIN))
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG).build());
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    static void explainForgotten(Context context) {
        new AlertDialog.Builder(context).setTitle(getString(R.string.PgHiddenForgot)).setMessage(getString(R.string.PgHiddenForgotInfo))
                .setPositiveButton(getString(R.string.OK), null).show();
    }

    // The list

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(intro(R.drawable.primm_lock, R.string.PgHiddenIntro));
        if (!HiddenChats.isOpen(currentAccount)) return;
        final ArrayList<TLGen_Dialog> dialogs = new ArrayList<>();
        for (long id : HiddenChats.all(currentAccount)) {
            TLGen_Dialog dialog = getMessagesController().dialogs_dict.get(id);
            if (dialog == null) {
                dialog = new TLGen_Dialog_dialog();
                dialog.id = id;
            }
            dialogs.add(dialog);
        }
        dialogs.sort((a, b) -> Integer.compare(b.last_message_date, a.last_message_date));
        for (TLGen_Dialog dialog : dialogs) {
            DialogCell cell = cells.get(dialog.id);
            if (cell == null) {
                cell = new DialogCell(null, getContext(), false, false, currentAccount, null);
                cell.setForeground(Theme.getSelectorDrawable(false));
                cell.setOnClickListener(v -> open(dialog.id));
                cell.setOnLongClickListener(v -> {
                    confirmReturn(dialog.id);
                    return true;
                });
                cells.put(dialog.id, cell);
            }
            cell.setDialog(dialog, DialogsActivity.DIALOGS_TYPE_DEFAULT, 0);
            items.add(UItem.asCustom((int) (dialog.id ^ dialog.id >>> 32) | 1 << 30, cell));
        }
        items.add(row(ADD, R.drawable.msg_add, getString(R.string.PgHiddenAdd), null));
        items.add(note(R.string.PgHiddenNote, R.string.PgHidden, R.string.PgHiddenInfo));
        if (fingerReady(getContext())) {
            items.add(SwitchRow.Factory.of(FINGER, R.drawable.primm_finger, getString(R.string.PgHiddenFinger), getString(R.string.PgHiddenFingerInfo)).setChecked(HiddenChats.finger(currentAccount)));
        }
        items.add(row(CHANGE, R.drawable.primm_lock, getString(R.string.PgHiddenChange), null));
        items.add(UItem.asShadow(null));
    }

    private void open(long dialogId) {
        final Bundle args = new Bundle();
        if (DialogObject.isEncryptedDialog(dialogId)) args.putInt("enc_id", DialogObject.getEncryptedChatId(dialogId));
        else if (DialogObject.isUserDialog(dialogId)) args.putLong("user_id", dialogId);
        else args.putLong("chat_id", -dialogId);
        presentFragment(chat(args));
    }

    private void confirmReturn(long dialogId) {
        showDialog(new AlertDialog.Builder(getContext()).setTitle(getString(R.string.PgHiddenReturn))
                .setMessage(formatString(R.string.PgHiddenReturnInfo, DialogObject.getName(currentAccount, dialogId)))
                .setNegativeButton(getString(R.string.Cancel), null)
                .setPositiveButton(getString(R.string.PgHiddenReturnYes), (d, which) -> {
                    HiddenChats.hide(currentAccount, dialogId, false);
                    cells.remove(dialogId);
                    update(true);
                }).create());
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ADD: choose(); break;
            case CHANGE: ask(true); break;
            case FINGER:
                // Turning it on takes the finger once, so it surely works later.
                if (HiddenChats.finger(currentAccount)) HiddenChats.setFinger(currentAccount, false);
                else finger(R.string.PgHiddenFinger, () -> {
                    HiddenChats.setFinger(currentAccount, true);
                    update(true);
                });
                update(true);
                break;
        }
    }

    private void choose() {
        final Bundle args = new Bundle();
        args.putBoolean("onlySelect", true);
        args.putBoolean("checkCanWrite", false);
        args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD);
        final DialogsActivity picker = new DialogsActivity(args);
        picker.setDelegate((fragment, chosen, message, param, notify, date, repeat, topics) -> {
            for (MessagesStorage.TopicKey key : chosen) HiddenChats.hide(currentAccount, key.dialogId, true);
            fragment.finishFragment();
            update(true);
            return true;
        });
        presentFragment(picker);
    }

    private void update(boolean animated) {
        if (listView != null && listView.adapter != null && !isFinished) listView.adapter.update(animated);
    }

    @Override public boolean onBackPressed(boolean invoked) {
        // Choosing another PIN is not a reason to leave the list.
        if (pin != null && HiddenChats.isOpen(currentAccount)) {
            if (invoked) opened();
            return false;
        }
        return super.onBackPressed(invoked);
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) { return false; }
}
