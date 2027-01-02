/*
 * This file is part of PrimmGram, an unofficial Telegram client based on Telegram for Android.
 * It is licensed under GNU GPL v. 2 or later. You should have received a copy of the license
 * in this archive (see LICENSE).
 */

package com.primmgram.design;

import static com.primmgram.design.ColorRole.*;
import static org.telegram.ui.ActionBar.Theme.*;

import org.telegram.ui.ActionBar.ThemeColors;

import java.util.Arrays;

/**
 * Which Material role each Telegram colour key takes. Built once from the theme's key table.
 */
final class TelegramThemeKeys {

    /** Key-name prefixes whose colours carry meaning or artwork of their own and are never remapped. */
    private static final String[] EXCLUDED_PREFIXES = {
        "avatar_", "statisticChart", "premium", "code_", "color_", "chat_wallpaper", "chat_service",
        "chat_attach", "voipgroup_", "calls_", "gift_", "stories_", "wallet_", "stars", "table_",
        "telegram_", "sessions_", "passport_", "iv_", "login_", "chat_mediaMenu", "groupcreate_",
        "topics_", "reactions", "location_sendLive", "chat_TextSelectionCursor"
    };

    final int[] roleLight;
    final int[] roleDark;
    final boolean[] excluded;
    final boolean[] accentFamily;

    /** What the Nothing style marks with its single red: what is on, new, running or being recorded. */
    final int[] signalFill = {key_chats_unreadCounter, key_chats_tabUnreadActiveBackground, key_switchTrackChecked, key_switchTrackBlueChecked,
            key_chat_messagePanelSend, key_chat_messagePanelVoiceBackground, key_featuredStickers_unread, key_profile_tabSelectedLine, key_dialogLineProgress,
            key_radioBackgroundChecked, key_dialogRadioBackgroundChecked, key_chat_goDownButtonCounterBackground};
    final int[] signalText = {key_windowBackgroundWhiteBlueHeader, key_progressCircle, key_chat_messagePanelCursor,
            key_windowBackgroundWhiteInputFieldActivated, key_chat_topPanelLine, key_chats_sentReadCheck, key_chat_outSentCheckRead,
            key_chat_outSentCheckReadSelected};
    final int[] onSignal = {key_chats_unreadCounterText, key_chat_messagePanelVoicePressed, key_chat_goDownButtonCounter};
    /** The outgoing bubble is one colour in the Nothing and Water palettes; the gradients come from the accent colour of the theme. */
    final int[] flat = {key_chat_outBubbleGradient1, key_chat_outBubbleGradient2, key_chat_outBubbleGradient3, key_chat_outBubbleGradientAnimated};
    /** Text, icons and lines on the outgoing bubble. */
    final int[] outContents;
    final int[] outSelected = {key_chat_outBubbleSelected};
    /** What the themes paint green stays black or white there. */
    final int[] signalInk = {key_chats_onlineCircle, key_chats_sentCheck};

    /** Time, views and ticks of a message, and the time of an unread chat: faint in the themes, they get a full colour on water. */
    final int[] smallIn = {key_chat_inTimeText, key_chat_inTimeSelectedText, key_chat_inViews, key_chat_inViewsSelected,
            key_chat_inAudioDurationText, key_chat_inAudioDurationSelectedText};
    final int[] smallOut = {key_chat_outTimeText, key_chat_outTimeSelectedText, key_chat_outViews, key_chat_outViewsSelected, key_chat_outSentCheck,
            key_chat_outSentCheckSelected, key_chat_outSentCheckRead, key_chat_outSentCheckReadSelected, key_chat_outSentClock, key_chat_outSentClockSelected,
            key_chat_outAudioDurationText, key_chat_outAudioDurationSelectedText};
    final int[] smallAccent = {key_telegram_color_text};
    final int[] voiceIn = {key_chat_inVoiceSeekbar, key_chat_inVoiceSeekbarSelected};
    final int[] voiceOut = {key_chat_outVoiceSeekbar, key_chat_outVoiceSeekbarSelected};
    final int[] voicePlayed = {key_chat_inVoiceSeekbarFill, key_chat_outVoiceSeekbarFill};

    private static TelegramThemeKeys instance;

    static synchronized TelegramThemeKeys get() {
        if (instance == null || instance.excluded.length != colorsCount) {
            instance = new TelegramThemeKeys(colorsCount);
        }
        return instance;
    }

    private TelegramThemeKeys(int count) {
        roleLight = new int[count];
        roleDark = new int[count];
        excluded = new boolean[count];
        accentFamily = new boolean[count];
        Arrays.fill(roleLight, ThemeColorMapper.NO_ROLE);
        Arrays.fill(roleDark, ThemeColorMapper.NO_ROLE);
        for (int key = 0; key < count; key++) {
            final String name = ThemeColors.getStringName(key);
            if (name == null) {
                continue;
            }
            for (String prefix : EXCLUDED_PREFIXES) {
                if (name.startsWith(prefix)) {
                    excluded[key] = true;
                    break;
                }
            }
            // the outgoing bubble's contents follow the bubble (Telegram's light theme draws them green)
            accentFamily[key] = name.startsWith("chat_out");
        }

        // List rows are lighter than the space between sections in both modes (as in Telegram's themes).
        both(key_windowBackgroundWhite, SURFACE_CONTAINER_LOWEST, SURFACE_CONTAINER);
        both(key_windowBackgroundGray, SURFACE_CONTAINER, SURFACE_CONTAINER_LOWEST);
        both(key_actionBarDefault, SURFACE_CONTAINER_LOWEST, SURFACE_CONTAINER);
        role(key_actionBarDefaultIcon, ON_SURFACE);
        role(key_actionBarDefaultTitle, ON_SURFACE);
        role(key_actionBarDefaultSubtitle, ON_SURFACE_VARIANT);
        role(key_actionBarDefaultSearch, ON_SURFACE);
        role(key_actionBarDefaultSearchPlaceholder, ON_SURFACE_VARIANT);
        role(key_actionBarDefaultSubmenuBackground, SURFACE_CONTAINER);
        role(key_actionBarDefaultSubmenuItem, ON_SURFACE);
        role(key_actionBarDefaultSubmenuItemIcon, ON_SURFACE_VARIANT);
        role(key_actionBarDefaultSubmenuSeparator, OUTLINE_VARIANT);

        role(key_windowBackgroundWhiteBlackText, ON_SURFACE);
        role(key_windowBackgroundWhiteGrayText, ON_SURFACE_VARIANT);
        role(key_windowBackgroundWhiteGrayText2, ON_SURFACE_VARIANT);
        for (int key : new int[]{key_windowBackgroundWhiteGrayText3, key_windowBackgroundWhiteGrayText4, key_windowBackgroundWhiteGrayText5,
                key_windowBackgroundWhiteGrayText6, key_windowBackgroundWhiteGrayText7, key_windowBackgroundWhiteGrayText8}) {
            role(key, ON_SURFACE_VARIANT);
        }
        role(key_windowBackgroundWhiteHintText, ON_SURFACE_VARIANT);
        role(key_windowBackgroundWhiteGrayIcon, ON_SURFACE_VARIANT);
        role(key_windowBackgroundWhiteBlueText, ACCENT);
        role(key_windowBackgroundWhiteBlueText2, ACCENT);
        role(key_windowBackgroundWhiteBlueText4, ACCENT);
        role(key_windowBackgroundWhiteBlueHeader, ACCENT);
        role(key_windowBackgroundWhiteBlueButton, ACCENT);
        role(key_windowBackgroundWhiteBlueIcon, ACCENT);
        role(key_windowBackgroundWhiteLinkText, ACCENT);
        role(key_windowBackgroundWhiteValueText, ACCENT);
        role(key_windowBackgroundWhiteInputField, OUTLINE);
        role(key_windowBackgroundWhiteInputFieldActivated, PRIMARY);
        role(key_windowBackgroundChecked, PRIMARY);
        role(key_windowBackgroundCheckText, ON_PRIMARY);
        role(key_divider, OUTLINE_VARIANT);
        both(key_graySection, SURFACE_CONTAINER, SURFACE_CONTAINER_LOW);
        role(key_graySectionText, ON_SURFACE_VARIANT);
        role(key_progressCircle, ACCENT);
        role(key_text_RedRegular, ERROR);
        role(key_text_RedBold, ERROR);

        role(key_switchTrack, OUTLINE);
        role(key_switchTrackChecked, PRIMARY);
        role(key_switchTrackBlue, OUTLINE);
        role(key_switchTrackBlueChecked, PRIMARY);
        role(key_checkbox, PRIMARY);
        role(key_checkboxCheck, ON_PRIMARY);
        role(key_checkboxSquareBackground, PRIMARY);
        role(key_checkboxSquareCheck, ON_PRIMARY);
        role(key_checkboxSquareUnchecked, ON_SURFACE_VARIANT);
        role(key_radioBackground, ON_SURFACE_VARIANT);
        role(key_radioBackgroundChecked, PRIMARY);
        role(key_featuredStickers_addButton, PRIMARY);
        role(key_featuredStickers_buttonText, ON_PRIMARY);
        role(key_featuredStickers_unread, PRIMARY);

        role(key_dialogBackground, SURFACE_CONTAINER_HIGH);
        role(key_dialogBackgroundGray, SURFACE_CONTAINER);
        role(key_dialogTextBlack, ON_SURFACE);
        role(key_dialogTextGray, ON_SURFACE_VARIANT);
        role(key_dialogTextGray2, ON_SURFACE_VARIANT);
        role(key_dialogTextGray3, ON_SURFACE_VARIANT);
        role(key_dialogTextBlue, ACCENT);
        role(key_dialogTextBlue2, ACCENT);
        role(key_dialogTextBlue4, ACCENT);
        role(key_dialogButton, ACCENT);
        role(key_dialogIcon, ON_SURFACE_VARIANT);
        role(key_dialogInputField, OUTLINE);
        role(key_dialogInputFieldActivated, PRIMARY);
        role(key_dialogCheckboxSquareBackground, PRIMARY);
        role(key_dialogCheckboxSquareCheck, ON_PRIMARY);
        role(key_dialogCheckboxSquareUnchecked, ON_SURFACE_VARIANT);
        role(key_dialogRadioBackground, ON_SURFACE_VARIANT);
        role(key_dialogRadioBackgroundChecked, PRIMARY);
        role(key_dialogLineProgress, PRIMARY);
        role(key_dialogLineProgressBackground, SECONDARY_CONTAINER);
        role(key_dialogFloatingButton, PRIMARY_CONTAINER);
        role(key_dialogSearchBackground, SURFACE_CONTAINER_HIGHEST);

        role(key_chats_name, ON_SURFACE);
        role(key_chats_secretName, TERTIARY);
        role(key_chats_message, ON_SURFACE_VARIANT);
        role(key_chats_date, ON_SURFACE_VARIANT);
        role(key_chats_pinnedIcon, ON_SURFACE_VARIANT);
        role(key_chats_muteIcon, OUTLINE);
        role(key_chats_unreadCounter, PRIMARY);
        role(key_chats_unreadCounterText, ON_PRIMARY);
        role(key_chats_unreadCounterMuted, OUTLINE);
        role(key_chats_sentCheck, ACCENT);
        role(key_chats_actionBackground, PRIMARY_CONTAINER);
        role(key_chats_actionIcon, ON_PRIMARY_CONTAINER);
        role(key_chats_menuBackground, SURFACE_CONTAINER_LOW);
        role(key_chats_menuItemText, ON_SURFACE);
        role(key_chats_menuItemIcon, ON_SURFACE_VARIANT);
        role(key_chats_tabUnreadActiveBackground, PRIMARY);

        role(key_chat_outBubble, PRIMARY_CONTAINER);
        role(key_chat_messageTextOut, ON_PRIMARY_CONTAINER);
        both(key_chat_inBubble, SURFACE_CONTAINER_LOWEST, SURFACE_CONTAINER_HIGH);
        role(key_chat_messageTextIn, ON_SURFACE);
        role(key_chat_messagePanelBackground, SURFACE_CONTAINER);
        role(key_chat_messagePanelText, ON_SURFACE);
        role(key_chat_messagePanelHint, ON_SURFACE_VARIANT);
        role(key_chat_messagePanelIcons, ON_SURFACE_VARIANT);
        role(key_chat_messagePanelSend, PRIMARY);
        role(key_chat_messagePanelVoicePressed, ON_PRIMARY);
        role(key_chat_messagePanelCursor, ACCENT);
        role(key_chat_messagePanelVoiceBackground, PRIMARY);
        role(key_chat_emojiPanelBackground, SURFACE_CONTAINER_LOW);
        role(key_chat_emojiPanelIconSelected, ACCENT);
        role(key_chat_emojiPanelIcon, ON_SURFACE_VARIANT);
        role(key_chat_replyPanelName, ACCENT);
        role(key_chat_replyPanelLine, ACCENT);
        role(key_chat_topPanelLine, ACCENT);

        role(key_profile_actionBackground, PRIMARY_CONTAINER);
        role(key_profile_actionIcon, ON_PRIMARY_CONTAINER);
        role(key_profile_tabSelectedText, ACCENT);
        role(key_profile_tabSelectedLine, ACCENT);

        role(key_glass_tabSelected, ON_PRIMARY_CONTAINER);
        role(key_glass_tabSelectedText, ACCENT);
        role(key_glass_tabUnselected, ON_SURFACE_VARIANT);

        role(key_undo_background, INVERSE_SURFACE);
        role(key_undo_infoColor, INVERSE_ON_SURFACE);
        role(key_undo_cancelColor, INVERSE_PRIMARY);

        final int[] found = new int[count];
        int n = 0;
        for (int key = 0; key < count; key++) {
            final String name = ThemeColors.getStringName(key);
            if (key == key_chat_messageLinkOut || accentFamily[key] && !excluded[key] && roleLight[key] == ThemeColorMapper.NO_ROLE
                    && !name.contains("Bubble") && !name.contains("Article")) {
                found[n++] = key;
            }
        }
        outContents = Arrays.copyOf(found, n);
    }

    private void role(int key, ColorRole role) {
        both(key, role, role);
    }

    private void both(int key, ColorRole light, ColorRole dark) {
        if (key >= 0 && key < roleLight.length) {
            roleLight[key] = light.ordinal();
            roleDark[key] = dark.ordinal();
            excluded[key] = false;
        }
    }
}
