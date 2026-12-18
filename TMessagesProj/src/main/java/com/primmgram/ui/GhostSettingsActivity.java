/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.LocaleController.getString;
import static com.primmgram.GhostMode.*;

import android.view.View;
import android.widget.Toast;
import com.primmgram.GhostArchive;
import java.util.ArrayList;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public final class GhostSettingsActivity extends PrimmSettingsFragment {
    private static final int ONLINE = 1, READ = 2, DELETED = 3, CLEAR = 4;
    private boolean clearing;

    public GhostSettingsActivity(int account) {
        setCurrentAccount(account);
    }

    @Override protected CharSequence getTitle() { return getString(R.string.PgGhost); }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.PgGhostAccount)));
        items.add(UItem.asSwitchNoIcon(ONLINE, getString(R.string.PgGhostOnline)).setChecked(PRESENCE.enabled(currentAccount)));
        items.add(UItem.asShadow(getString(R.string.PgGhostOnlineInfo)));
        items.add(UItem.asSwitchNoIcon(READ, getString(R.string.PgGhostRead)).setChecked(RECEIPTS.enabled(currentAccount)));
        items.add(UItem.asShadow(getString(R.string.PgGhostReadInfo)));
        boolean enabled = BIN.enabled(currentAccount);
        items.add(UItem.asSwitchNoIcon(DELETED, getString(R.string.PgGhostKeep)).setChecked(enabled).setEnabled(!clearing));
        if (enabled) items.add(UItem.asButton(CLEAR, R.drawable.msg_delete, getString(R.string.PgGhostClear)).setEnabled(!clearing));
        items.add(UItem.asShadow(getString(R.string.PgGhostKeepInfo)));
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ONLINE:
                PRESENCE.set(currentAccount, !PRESENCE.enabled(currentAccount));
                getMessagesController().ghostPresenceChanged();
                break;
            case READ:
                RECEIPTS.set(currentAccount, !RECEIPTS.enabled(currentAccount));
                if (RECEIPTS.enabled(currentAccount)) getMessagesController().discardPendingCloudReads();
                break;
            case DELETED:
                if (!BIN.enabled(currentAccount)) {
                    BIN.set(currentAccount, true);
                    break;
                }
                confirmClear(true);
                return;
            case CLEAR:
                confirmClear(false);
                return;
            default: return;
        }
        listView.adapter.update(true);
    }

    private void confirmClear(boolean disable) {
        if (clearing) return;
        AlertDialog.Builder b = new AlertDialog.Builder(getContext());
        b.setTitle(getString(disable ? R.string.PgGhostDisable : R.string.PgGhostClear));
        b.setMessage(getString(R.string.PgGhostConfirm));
        b.setNegativeButton(getString(R.string.Cancel), null);
        b.setPositiveButton(getString(R.string.Delete), (dialog, which) -> {
            final long owner = getUserConfig().getClientUserId();
            clearing = true;
            if (disable) BIN.set(currentAccount, false);
            listView.adapter.update(true);
            GhostArchive.clearAll(currentAccount, success -> {
                clearing = false;
                if (owner == 0 || owner != getUserConfig().getClientUserId()) return;
                if (!success && disable) BIN.set(currentAccount, true);
                if (isFinished || getContext() == null || listView == null) return;
                listView.adapter.update(true);
                Toast.makeText(getContext(), getString(success ? R.string.PgGhostCleared : R.string.ErrorOccurred), Toast.LENGTH_SHORT).show();
            });
        });
        showDialog(b.create());
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) { return false; }
}
