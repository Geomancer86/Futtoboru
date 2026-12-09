package com.rndmodgames.futtoboru.tables.club;

import java.time.LocalDateTime;

import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.CareerRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubRecords;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * AN-02: the record book card of Club Info > History (any club's records, from the matches played) and the secretary's
 * career card on the Committee screen. Read only; the facts are kept by {@code engine.records}.
 */
public final class ClubRecordsPanel {

    private ClubRecordsPanel() {
    }

    private static String clubName(SaveGame game, Long id) {
        Club c = id != null && game != null ? game.getClubById(id) : null;
        return c != null ? c.getName() : "";
    }

    private static String day(LocalDateTime when) {
        return when != null ? GameFormat.mediumDate(when) : "";
    }

    /** @return the card of a club's records (its heading and one line per record, or a line saying there are none) */
    public static VisTable records(SaveGame game, Club club) {
        VisTable card = Cards.card();
        Cards.section(card, LanguageModLoader.format("records_heading"), 2);
        ClubRecords r = club != null ? club.getRecords() : null;
        if (r == null || r.getMatches() == 0) {
            card.add(Cards.prose(LanguageModLoader.getValue("records_none"), "text.secondary")).colspan(2).left()
                    .width(com.rndmodgames.futtoboru.ui.UiTheme.size("text.wrap")).row();
            return card;
        }
        String none = LanguageModLoader.getValue("records_not_yet");
        Cards.fact(card, LanguageModLoader.getValue("records_biggest_win"), r.getBiggestWinFor() == null ? none
                : LanguageModLoader.format("records_biggest_win_value", r.getBiggestWinFor(), r.getBiggestWinAgainst(),
                        clubName(game, r.getBiggestWinOpponentId()), day(r.getBiggestWinDate())));
        Cards.fact(card, LanguageModLoader.getValue("records_gate"), r.getRecordGate() == null ? none
                : LanguageModLoader.format("records_gate_value", GameFormat.integer(r.getRecordGate()),
                        clubName(game, r.getRecordGateOpponentId()), day(r.getRecordGateDate())));
        Cards.fact(card, LanguageModLoader.getValue("records_season_goals"), r.getBestSeasonGoals() == null ? none
                : LanguageModLoader.format("records_season_goals_value", r.getBestSeasonGoals(),
                        Season.shown(r.getBestSeasonYear())));
        String run = r.getUnbeatenBest() == null ? none
                : r.getUnbeatenNow() > 0 && r.getUnbeatenNow() >= r.getUnbeatenBest()
                        ? LanguageModLoader.format("records_unbeaten_now", r.getUnbeatenBest())
                        : LanguageModLoader.format("records_unbeaten_value", r.getUnbeatenBest(),
                                day(r.getUnbeatenBestEnd()));
        Cards.fact(card, LanguageModLoader.getValue("records_unbeaten"), run);
        return card;
    }

    /**
     * DIFF-03: @return the career's difficulty as the record states it: plain "Normal" on Normal; "Easy, made easier"
     * when it was lowered; "Custom: easier than Normal in 4 ways" for a Custom career
     */
    public static String difficultyTag(SaveGame game) {
        com.rndmodgames.futtoboru.system.newgame.Difficulty level =
                com.rndmodgames.futtoboru.system.newgame.DifficultyOptions.level(game);
        String name = LanguageModLoader.getValue(level.labelKey());
        if (level == com.rndmodgames.futtoboru.system.newgame.Difficulty.CUSTOM) {
            name = com.rndmodgames.futtoboru.system.newgame.DifficultyMods
                    .summary(com.rndmodgames.futtoboru.system.newgame.DifficultyOptions.customMods(game));
        }
        return com.rndmodgames.futtoboru.system.newgame.DifficultyOptions.madeEasier(game)
                ? LanguageModLoader.format("difficulty_tag_made_easier", name) : name;
    }

    /** @return the card of the secretary's career: seasons, cups, men signed, clubs that dismissed him */
    public static VisTable career(SaveGame game) {
        VisTable card = Cards.card();
        Cards.section(card, LanguageModLoader.getValue("career_heading"), 2);
        CareerRecord c = game != null && game.getCareerRecord() != null ? game.getCareerRecord() : new CareerRecord();
        Cards.fact(card, LanguageModLoader.getValue("career_difficulty"), difficultyTag(game)); // DIFF-03
        String aid = com.rndmodgames.futtoboru.system.newgame.RpgPicks.recordLine(
                com.rndmodgames.futtoboru.system.newgame.RpgPicks.of(game)); // DIFF-04: "Game aid: Born linguist"
        if (!aid.isEmpty()) {
            Cards.fact(card, LanguageModLoader.getValue("rpg_picks_label"), aid);
        }
        String sandbox = com.rndmodgames.futtoboru.engine.era.SandboxRules.tag(game); // W-11
        if (sandbox != null) {
            Cards.fact(card, LanguageModLoader.getValue("career_world"), sandbox);
        }
        if (c.getSeasons() > 0) { // ENGREV-14: no "Seasons served 0" line before the first annual meeting
            Cards.fact(card, LanguageModLoader.getValue("career_seasons"), GameFormat.integer(c.getSeasons()));
        }
        Cards.fact(card, LanguageModLoader.getValue("career_cups"), GameFormat.integer(c.getCups()));
        Cards.fact(card, LanguageModLoader.getValue("career_men"), GameFormat.integer(c.getMenSigned()));
        StringBuilder names = new StringBuilder();
        for (Long id : c.getDismissedBy()) {
            String name = clubName(game, id);
            if (!name.isEmpty()) {
                names.append(names.length() > 0 ? ", " : "").append(name);
            }
        }
        Cards.fact(card, LanguageModLoader.getValue("career_dismissed"),
                names.length() > 0 ? names.toString() : LanguageModLoader.getValue("career_dismissed_none"));
        if (game != null && game.getOwner() != null) { // CAREER-10: his honours and the longest-serving
            float wrap = com.rndmodgames.futtoboru.ui.UiTheme.size("text.wrap");
            com.rndmodgames.futtoboru.tables.person.LegacyCard.honours(card, game.getOwner(), wrap);
            com.rndmodgames.futtoboru.tables.person.LegacyCard.longest(card, game, game.getCurrentClub(), wrap);
        }
        return card;
    }
}
