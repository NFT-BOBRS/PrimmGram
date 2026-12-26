/* PrimmGram, GPL v2 or later. */
package com.primmgram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.primmgram.EditHistory;
import com.primmgram.GhostMode;
import com.primmgram.LiveWords;
import com.primmgram.PrimmGramSettings;
import com.primmgram.VoiceMask;
import com.primmgram.design.DesignEngine;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

/** Voice masks, live words and the history of edits. */
public final class TricksActivity extends PrimmSettingsFragment {
    private static final int VOICE = 10, WORDS = 30, SHOW = 31, ADD = 32, EDITS = 40, PAIR = 100;
    private boolean clearing;

    public TricksActivity(int account) {
        setCurrentAccount(account);
    }

    @Override protected CharSequence getTitle() { return getString(R.string.PgTricks); }

    @Override protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(intro(R.drawable.primm_tricks, R.string.PgTricksIntro));
        items.add(UItem.asHeader(getString(R.string.PgVoice)));
        final VoiceMask.Voice[] voices = VoiceMask.Voice.values();
        final String[] names = new String[voices.length];
        for (int i = 0; i < names.length; i++) names[i] = VoiceMask.title(voices[i]);
        items.add(choice(VOICE, 4, names, PrimmGramSettings.voice().ordinal(), TricksActivity::drawVoice,
                voice -> PrimmGramSettings.setVoice(VoiceMask.Voice.values()[voice])));
        items.add(note(R.string.PgVoiceShort, R.string.PgVoice, R.string.PgVoiceInfo));

        items.add(UItem.asHeader(getString(R.string.PgWords)));
        items.add(UItem.asSwitchNoIcon(WORDS, getString(R.string.PgWordsOn)).setChecked(PrimmGramSettings.liveWords()));
        if (PrimmGramSettings.liveWords()) {
            items.add(UItem.asButton(SHOW, getString(R.string.PgWordsShow)));
            final ArrayList<LiveWords.Pair> pairs = PrimmGramSettings.ownWords();
            for (int i = 0; i < pairs.size(); i++) items.add(UItem.asButton(PAIR + i, pairs.get(i).word, pairs.get(i).sign));
            if (pairs.size() < LiveWords.MAX_PAIRS) items.add(UItem.asButton(ADD, getString(R.string.PgWordsAdd)).accent());
        }
        items.add(MotionPolicy.ambientMotionEnabled() ? note(R.string.PgWordsShort, R.string.PgWords, R.string.PgWordsInfo) : UItem.asShadow(getString(R.string.PgWordsPaused)));

        items.add(UItem.asHeader(getString(R.string.PgEdits)));
        items.add(UItem.asSwitchNoIcon(EDITS, getString(R.string.PgEditsOn)).setChecked(GhostMode.EDITS.enabled(currentAccount)).setEnabled(!clearing));
        items.add(note(R.string.PgEditsShort, R.string.PgEdits, R.string.PgEditsInfo));
    }

    /** Each voice by the look of its sound. */
    private static void drawVoice(Canvas canvas, RectF place, int index, int color, Paint paint) {
        final int bars = 9;
        final float step = dp(6), middle = place.centerY(), from = place.centerX() - step * (bars - 1) / 2;
        paint.setColor(color);
        for (int i = 0; i < bars; i++) {
            final float t = i / (bars - 1f), hill = (float) Math.sin(Math.PI * t);
            final float tall;
            switch (VoiceMask.Voice.values()[index]) {
                case DEEP: tall = .3f + .7f * (float) Math.pow(Math.sin(Math.PI * t), 2); break;
                case CHIPMUNK: tall = (i % 2 == 0 ? .25f : .75f) * (.6f + .4f * hill); break;
                case ROBOT: tall = i / 2 % 2 == 0 ? .8f : .35f; break;
                case ALIEN: tall = .2f + .8f * (float) Math.abs(Math.sin(t * 9 + 1)) * (1 - t * .5f); break;
                case RADIO: tall = i == 0 || i == bars - 1 ? .15f : i % 3 == 0 ? .3f : .6f; break;
                case ECHO: tall = .95f * (float) Math.pow(.78, i) + .06f; break;
                default: tall = .2f + .55f * hill * (i % 2 == 0 ? 1 : .62f);
            }
            final float half = Math.max(dp(2), dp(17) * tall), x = from + i * step, r = DesignEngine.isPixel() ? 0 : dp(1.5f);
            canvas.drawRoundRect(x - dp(1.5f), middle - half, x + dp(1.5f), middle + half, r, r, paint);
        }
    }

    @Override protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id >= PAIR) {
            removePair(item.id - PAIR);
            return;
        } else if (item.id == WORDS) {
            PrimmGramSettings.setLiveWords(!PrimmGramSettings.liveWords());
        } else if (item.id == SHOW) {
            LiveWordsView.play((ViewGroup) fragmentView, LiveWords.find("с новым годом", new ArrayList<>()));
            return;
        } else if (item.id == ADD) {
            addPair();
            return;
        } else if (item.id == EDITS) {
            if (GhostMode.EDITS.enabled(currentAccount)) {
                stopEdits();
                return;
            }
            GhostMode.EDITS.set(currentAccount, true);
        } else {
            return;
        }
        listView.adapter.update(true);
    }

    private void addPair() {
        final Context context = getContext();
        final LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        final EditText word = field(context, R.string.PgWordsWord), sign = field(context, R.string.PgWordsSign);
        box.addView(word, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 24, 0, 24, 0));
        box.addView(sign, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 24, 4, 24, 8));
        final AlertDialog.Builder dialog = new AlertDialog.Builder(context, getResourceProvider());
        dialog.setTitle(getString(R.string.PgWordsAdd));
        dialog.setView(box);
        dialog.setNegativeButton(getString(R.string.Cancel), null);
        dialog.setPositiveButton(getString(R.string.Add), (d, which) -> {
            final LiveWords.Pair pair = LiveWords.pair(word.getText().toString(), sign.getText().toString());
            if (pair == null) {
                BulletinFactory.of(this).createErrorBulletin(getString(R.string.PgWordsWrong)).show();
                return;
            }
            final ArrayList<LiveWords.Pair> pairs = PrimmGramSettings.ownWords();
            pairs.add(pair);
            PrimmGramSettings.setOwnWords(pairs);
            listView.adapter.update(true);
            LiveWordsView.play((ViewGroup) fragmentView, LiveWords.find(pair.word, pairs));
        });
        showDialog(dialog.create());
    }

    private EditText field(Context context, int hint) {
        final EditTextBoldCursor field = new EditTextBoldCursor(context);
        field.setHint(getString(hint));
        field.setTextSize(17);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
        field.setHintTextColor(getThemedColor(Theme.key_dialogTextHint));
        field.setCursorColor(getThemedColor(Theme.key_dialogTextBlack));
        field.setBackground(null);
        field.setPadding(0, dp(6), 0, dp(6));
        return field;
    }

    private void removePair(int index) {
        final ArrayList<LiveWords.Pair> pairs = PrimmGramSettings.ownWords();
        if (index >= pairs.size()) return;
        showDialog(new AlertDialog.Builder(getContext(), getResourceProvider())
                .setTitle(getString(R.string.PgWords))
                .setMessage(formatString(R.string.PgWordsRemove, pairs.get(index).word))
                .setNegativeButton(getString(R.string.Cancel), null)
                .setPositiveButton(getString(R.string.Delete), (d, which) -> {
                    pairs.remove(index);
                    PrimmGramSettings.setOwnWords(pairs);
                    listView.adapter.update(true);
                }).create());
    }

    private void stopEdits() {
        showDialog(new AlertDialog.Builder(getContext(), getResourceProvider())
                .setTitle(getString(R.string.PgEdits))
                .setMessage(getString(R.string.PgEditsStop))
                .setNegativeButton(getString(R.string.Cancel), null)
                .setPositiveButton(getString(R.string.Delete), (d, which) -> {
                    clearing = true;
                    GhostMode.EDITS.set(currentAccount, false);
                    listView.adapter.update(true);
                    EditHistory.clearAll(currentAccount, success -> {
                        clearing = false;
                        if (!success) GhostMode.EDITS.set(currentAccount, true);
                        if (isFinished || listView == null) return;
                        listView.adapter.update(true);
                        if (!success) BulletinFactory.of(this).createErrorBulletin(getString(R.string.ErrorOccurred)).show();
                    });
                }).create());
    }

    @Override protected boolean onLongClick(UItem item, View view, int position, float x, float y) { return false; }

    /** The voice for the next recordings, from a chat. */
    public static void chooseVoice(BaseFragment fragment) {
        if (fragment.getParentActivity() == null) return;
        final VoiceMask.Voice[] voices = VoiceMask.Voice.values();
        final CharSequence[] names = new CharSequence[voices.length];
        for (int i = 0; i < voices.length; i++) {
            names[i] = (voices[i] == PrimmGramSettings.voice() ? "✓  " : "") + VoiceMask.title(voices[i]);
        }
        fragment.showDialog(new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider())
                .setTitle(getString(R.string.PgVoice))
                .setItems(names, (d, which) -> PrimmGramSettings.setVoice(voices[which]))
                .setNegativeButton(getString(R.string.Cancel), null).create());
    }

    public static void showEdits(BaseFragment fragment, MessageObject message) {
        EditHistory.load(message.currentAccount, message.getDialogId(), message.getId(), versions -> {
            if (fragment.getParentActivity() == null) return;
            final SpannableStringBuilder text = new SpannableStringBuilder();
            if (versions == null || versions.isEmpty()) {
                text.append(getString(versions == null ? R.string.ErrorOccurred : R.string.PgEditsNone));
            } else {
                for (EditHistory.Version version : versions) {
                    if (text.length() > 0) text.append("\n\n");
                    final int start = text.length();
                    text.append(LocaleController.formatDateTime(version.date, true));
                    text.setSpan(new ForegroundColorSpan(fragment.getThemedColor(Theme.key_windowBackgroundWhiteBlueText)),
                            start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    text.append("\n").append(version.text);
                }
            }
            fragment.showDialog(new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider())
                    .setTitle(getString(R.string.PgEdits)).setMessage(text)
                    .setPositiveButton(getString(R.string.Close), null).create());
        });
    }
}
