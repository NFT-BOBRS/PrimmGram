/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;
import com.primmgram.GhostArchive;
import java.util.ArrayList;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/** Read-only local text. These rows have no server message actions. */
public final class GhostHistoryActivity extends PrimmSettingsFragment implements NotificationCenter.NotificationCenterDelegate {
    private final long peer;
    private ArrayList<GhostArchive.Entry> entries;
    private boolean failed;
    private int revision;

    public GhostHistoryActivity(int account, long peer) {
        setCurrentAccount(account);
        this.peer = peer;
    }

    @Override protected CharSequence getTitle() { return getString(R.string.PgGhostBin); }

    @Override public boolean onFragmentCreate() {
        if (!super.onFragmentCreate() || !GhostArchive.available(currentAccount, peer)) return false;
        getNotificationCenter().addObserver(this, NotificationCenter.primmBinChanged);
        load();
        return true;
    }

    @Override public void onFragmentDestroy() {
        getNotificationCenter().removeObserver(this, NotificationCenter.primmBinChanged);
        super.onFragmentDestroy();
    }

    @Override public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.primmBinChanged && (long) args[0] == peer) load();
    }

    private void load() {
        final int request = ++revision;
        GhostArchive.load(currentAccount, peer, false, rows -> {
            if (isFinished || request != revision) return;
            entries = rows;
            failed = rows == null;
            if (rows != null && !rows.isEmpty()) GhostArchive.seen(currentAccount, rows.get(0));
            if (listView != null) listView.adapter.update(false);
        });
    }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (entries == null) {
            items.add(UItem.asShadow(failed ? getString(R.string.ErrorOccurred) : "…"));
            return;
        }
        if (entries.isEmpty()) {
            items.add(UItem.asShadow(getString(R.string.PgGhostEmpty)));
            return;
        }
        items.add(UItem.asHeader(getString(R.string.PgGhostLocal)));
        for (GhostArchive.Entry entry : entries) {
            TextView cell = new TextView(getContext());
            cell.setPadding(dp(18), dp(14), dp(18), dp(14));
            cell.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            SpannableStringBuilder body = new SpannableStringBuilder("🗑  ");
            body.append(LocaleController.formatDateTime(entry.date, true));
            body.setSpan(new RelativeSizeSpan(.82f), 0, body.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            body.setSpan(new ForegroundColorSpan(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText)),
                    0, body.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            body.append("\n").append(entry.text);
            cell.setText(body);
            items.add(UItem.asCustom(cell, LayoutHelper.WRAP_CONTENT).setId(entry.mid));
        }
        items.add(UItem.asShadow(null));
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {}
    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) { return false; }
}
