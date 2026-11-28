package com.rndmodgames.futtoboru.dialogs;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveSlotsData;
import com.rndmodgames.futtoboru.system.save.SaveSummary;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.gfx.PortraitArt;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/** F-22: the info part of a save slot (portrait with the club's kit, manager, club, dates), shared by Load and Save. */
final class SaveSlotRow {

    private SaveSlotRow() {
    }

    /** @return the slot's info block: portrait on the left, name and two lines on the right */
    static VisTable info(SaveSlotsData.Slot slot) {
        SaveSummary s = slot.summary();
        VisTable t = new VisTable();
        if (s.isLoadable() && s.getManager() != null) {
            t.add(PortraitArt.image(s.getManagerId(), s.getManagerDataId(), s.getClubDataId(), 1))
                    .size(PortraitArt.W, PortraitArt.H).pad(UiTheme.space("xs"));
        }
        VisTable text = new VisTable();
        VisLabel title = s.isAutosave() ? new VisLabel(s.getName(), UiTheme.color("text.heading"))
                : new VisLabel(s.getName());
        text.add(title).left();
        text.row();
        if (!s.isLoadable()) {
            text.add(new VisLabel(reason(s.getStatus()), UiTheme.color("state.negative"))).left();
        } else {
            text.add(new VisLabel(who(slot))).left();
            text.row();
            text.add(new VisLabel(when(slot), UiTheme.color("text.muted"))).left();
        }
        t.add(text).left().growX();
        return t;
    }

    private static String who(SaveSlotsData.Slot slot) {
        SaveSummary s = slot.summary();
        String club = s.getClub() != null ? s.getClub()
                : slot.unemployed() ? LanguageModLoader.getValue("unemployed") : null;
        return join(s.getManager(), club);
    }

    private static String when(SaveSlotsData.Slot slot) {
        SaveSummary s = slot.summary();
        String date = s.getGameDate() != null ? GameFormat.mediumDate(s.getGameDate()) : null;
        String position = s.getPosition() != null
                ? LanguageModLoader.getValue("save_position").replace("{0}", String.valueOf(s.getPosition())) : null;
        String saved = s.getSavedAt() != null
                ? LanguageModLoader.getValue("save_saved_at")
                        .replace("{0}", GameFormat.mediumDate(s.getSavedAt()) + " " + GameFormat.time(s.getSavedAt()))
                : null;
        String line = join(date, position, s.getSeason(), saved);
        return slot.olderSave() ? join(LanguageModLoader.getValue("save_older_header"), line) : line;
    }

    private static String join(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p != null && !p.isEmpty()) {
                sb.append(sb.length() > 0 ? "  |  " : "").append(p);
            }
        }
        return sb.toString();
    }

    static String reason(LoadResult.Status status) {
        switch (status) {
        case OLDER_VERSION:
            return LanguageModLoader.getValue("save_older_version");
        case NEWER_VERSION:
            return LanguageModLoader.getValue("save_newer_version");
        default:
            return LanguageModLoader.getValue("save_unreadable");
        }
    }
}
