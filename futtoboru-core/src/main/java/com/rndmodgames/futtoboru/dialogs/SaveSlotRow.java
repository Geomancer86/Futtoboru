package com.rndmodgames.futtoboru.dialogs;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveList;
import com.rndmodgames.futtoboru.system.save.SaveSlotsData;
import com.rndmodgames.futtoboru.system.save.SaveSummary;
import com.rndmodgames.futtoboru.ui.gfx.PortraitArt;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * F-22: what a save slot tells about itself (portrait with the club's kit, club, date, league position, season, saved
 * time), shared by Load and Save. The U-20 dialogs draw it in the front-end theme; this class only gives the words and
 * the portrait.
 */
final class SaveSlotRow {

    private SaveSlotRow() {
    }

    /** @return the manager's portrait in the club's kit, or null when the save has no manager to draw */
    static Image portrait(SaveSummary s, int scale) {
        if (!s.isLoadable() || s.getManager() == null) {
            return null;
        }
        return PortraitArt.image(s.getManagerId(), s.getManagerDataId(), s.getClubDataId(), scale);
    }

    /** @return the club, "Unemployed" for a manager without one, else null */
    static String club(SaveSlotsData.Slot slot) {
        SaveSummary s = slot.summary();
        if (s.getClub() != null && !s.getClub().isEmpty()) {
            return s.getClub();
        }
        return slot.unemployed() ? LanguageModLoader.getValue("unemployed") : null;
    }

    /** @return the compact line of a list row: club · in-game date · position ("Older save" first for old headers) */
    static String compact(SaveSlotsData.Slot slot) {
        SaveSummary s = slot.summary();
        String club = club(slot);
        String line = join(club != null ? club : s.getManager(),
                s.getGameDate() != null ? GameFormat.mediumDate(s.getGameDate()) : null, position(s));
        return slot.olderSave() ? join(LanguageModLoader.getValue("save_older_header"), line) : line;
    }

    /** @return "Position 3", or null when the save does not know it */
    static String position(SaveSummary s) {
        return s.getPosition() != null ? LanguageModLoader.format("save_position", s.getPosition()) : null;
    }

    /** @return "3 of 12" (or "3" without the league size), or null */
    static String positionOf(SaveSummary s) {
        if (s.getPosition() == null) {
            return null;
        }
        if (s.getPlayed() != null && s.getPlayed() == 0) {
            return LanguageModLoader.getValue("league_season_not_started"); // QOL2-U3
        }
        return s.getLeagueSize() != null ? LanguageModLoader.format("load_position_value", s.getPosition(),
                s.getLeagueSize()) : String.valueOf(s.getPosition());
    }

    /** @return the season label from the header, else worked out from the in-game date */
    static String season(SaveSummary s) {
        return s.getSeason() != null ? s.getSeason() : SaveList.season(s.getGameDate());
    }

    /** POLISH-01: @return the world seed, "1234 (chosen seed)" when typed at New Career, or null */
    static String seed(SaveSummary s) {
        if (s.getSeed() == null) {
            return null;
        }
        String seed = Long.toString(s.getSeed());
        return s.isSeedTyped() ? LanguageModLoader.format("load_seed_chosen", seed) : seed;
    }

    /** DIFF-03: @return "Normal", "Hard", "Easy, made easier"...: the difficulty of a save, Normal plain */
    public static String difficulty(SaveSummary s) {
        String name = LanguageModLoader.getValue(
                com.rndmodgames.futtoboru.system.newgame.Difficulty.parse(s.getDifficulty()).labelKey());
        return s.isMadeEasier() ? LanguageModLoader.format("difficulty_tag_made_easier", name) : name;
    }

    /** DIFF-04: @return "Game aid: Born linguist", or null when the save has no pick */
    public static String gameAid(SaveSummary s) {
        if (s.getRpgPicks() == null) {
            return null;
        }
        return com.rndmodgames.futtoboru.system.newgame.RpgPicks.recordLine(java.util.List.of(s.getRpgPicks().split(",")));
    }

    /** W-11: @return "Sandbox: the penalty kick from 1888", or null when the career is not a Sandbox one */
    public static String sandbox(SaveSummary s) {
        return s.getSandboxTag();
    }

    /** @return the real date and time it was saved, or null */
    static String savedAt(SaveSummary s) {
        return s.getSavedAt() != null ? GameFormat.mediumDate(s.getSavedAt()) + " " + GameFormat.time(s.getSavedAt())
                : null;
    }

    /** @return "Saved 28 Nov 2026 14:00", or null */
    static String savedLine(SaveSummary s) {
        String at = savedAt(s);
        return at != null ? LanguageModLoader.format("save_saved_at", at) : null;
    }

    static String join(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p != null && !p.isEmpty()) {
                sb.append(sb.length() > 0 ? " · " : "").append(p);
            }
        }
        return sb.toString();
    }

    /** MOD-01b: why a save could not be loaded, naming the missing data packs when that is why */
    static String reason(LoadResult result) {
        if (result.getStatus() == LoadResult.Status.MISSING_PACK && !result.getMissingPacks().isEmpty()) {
            return LanguageModLoader.format("save_missing_pack", String.join(", ", result.getMissingPacks()));
        }
        return reason(result.getStatus());
    }

    static String reason(LoadResult.Status status) {
        switch (status) {
        case OLDER_VERSION:
            return LanguageModLoader.getValue("save_older_version");
        case NEWER_VERSION:
            return LanguageModLoader.getValue("save_newer_version");
        case MISSING_PACK:
            return LanguageModLoader.format("save_missing_pack", "?");
        default:
            return LanguageModLoader.getValue("save_unreadable");
        }
    }
}
