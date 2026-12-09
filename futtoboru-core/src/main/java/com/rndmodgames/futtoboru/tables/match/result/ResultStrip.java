package com.rndmodgames.futtoboru.tables.match.result;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.CupRounds;
import com.rndmodgames.futtoboru.engine.cup.TieState;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.LeagueTableData;
import com.rndmodgames.futtoboru.tables.competitions.LeagueZones;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * REV65-09: the "what it means" strip of the match result, headless: where the club stands in its table now and the gap
 * to the places above and below (words, and the stars of the standing where the game judges, D46), what that place
 * stands for (the zones the league's data marks, {@link LeagueZones}), the next match, and the cup tie's state. Reads
 * the saved results only (ECS and Classic alike); decides nothing. The words are bundle keys, so an 1888 career reads
 * the era's own.
 */
public final class ResultStrip {

    /** D30 placeholder: the share of the table (from the top) each standing word and its stars cover, 5 to 1 stars. */
    static final double[] SHARE_CUTS = { 0.2, 0.4, 0.6, 0.8 };
    private static final String[] STANDING_KEYS = { "result_strip_standing_top", "result_strip_standing_high",
            "result_strip_standing_mid", "result_strip_standing_low", "result_strip_standing_foot" };

    private ResultStrip() {
    }

    /** The strip's lines; a line is null when the match leaves nothing to say of it. */
    public record Lines(String place, String gap, String stake, String next, String cup) {

        /** @return the lines that say something, in reading order */
        public List<String> all() {
            List<String> out = new ArrayList<>();
            for (String s : new String[] { place, gap, stake, next, cup }) {
                if (s != null && !s.isEmpty()) {
                    out.add(s);
                }
            }
            return out;
        }
    }

    /** @return the strip of {@code match} for the secretary's club {@code me} (empty lines when it is not his match) */
    public static Lines of(SaveGame save, Club me, Match match, RandomSource random) {
        if (save == null || me == null || match == null || me.getId() == null
                || !(me.getId().equals(match.getHomeClubId()) || me.getId().equals(match.getAwayClubId()))) {
            return new Lines(null, null, null, null, null);
        }
        String place = null;
        String gap = null;
        String stake = null;
        League league = Leagues.of(save, me);
        // FIX-ARGREV-07b: in a division in sections the table is the club's own zone
        com.rndmodgames.futtoboru.engine.season.LeagueSections.Zone zone = com.rndmodgames.futtoboru.engine.season.LeagueSections.zoneOf(league, me, save.getGameDate());
        List<LeagueTableData.Row> rows = league == null ? List.of()
                : LeagueTableData.rows(zone != null ? zone.view() : league, me);
        int mine = -1;
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).own()) {
                mine = i;
            }
        }
        if (mine >= 0 && rows.get(mine).played() > 0) {
            LeagueTableData.Row row = rows.get(mine);
            int clubs = rows.size();
            int whole = starsOf(row.position(), clubs);
            PerceptionStars.Rating stars = PerceptionStars.whole(whole);
            String word = LanguageModLoader.getValue(STANDING_KEYS[5 - whole]);
            place = zone == null ? LanguageModLoader.format("result_strip_place", row.position(), clubs,
                    PerceptionStars.withText(word, stars))
                    : LanguageModLoader.format("result_strip_place_zone", row.position(), clubs,
                            PerceptionStars.withText(word, stars), zone.name());
            gap = gapLine(rows, mine);
            stake = stakeLine(save, league, rows, mine);
        }
        return new Lines(place, gap, stake, nextLine(save, me, match), cupLine(save, me, match, random));
    }

    /** 5 stars for the top fifth of the table down to 1 for the bottom fifth (a place is a fact; the stars are the verdict) */
    static int starsOf(int position, int clubs) {
        double share = clubs <= 1 ? 0 : (position - 1) / (double) clubs;
        return 5 - PerceptionStars.band(share, SHARE_CUTS) + 1;
    }

    private static String gapLine(List<LeagueTableData.Row> rows, int mine) {
        LeagueTableData.Row row = rows.get(mine);
        List<String> parts = new ArrayList<>();
        if (mine > 0) {
            LeagueTableData.Row up = rows.get(mine - 1);
            int d = up.points() - row.points();
            parts.add(d == 0
                    ? LanguageModLoader.format("result_strip_gap_up_level", up.club().getName())
                    : GameFormat.plural("result_strip_gap_up", d, d, up.club().getName()));
        }
        if (mine < rows.size() - 1) {
            LeagueTableData.Row down = rows.get(mine + 1);
            int d = row.points() - down.points();
            parts.add(d == 0
                    ? LanguageModLoader.format("result_strip_gap_down_level", down.club().getName())
                    : GameFormat.plural("result_strip_gap_down", d, d, down.club().getName()));
        }
        return parts.isEmpty() ? null : String.join(" ", parts);
    }

    private static String stakeLine(SaveGame save, League league, List<LeagueTableData.Row> rows, int mine) {
        int position = rows.get(mine).position();
        Map<Integer, LeagueZones.Kind> marks = LeagueZones.marks(save, league, rows.size());
        LeagueZones.Kind kind = marks.get(position);
        if (kind != null) {
            return LanguageModLoader.format("result_strip_stake_zone", LanguageModLoader.getValue(kind.wordKey));
        }
        if (position == 1) {
            return LanguageModLoader.getValue("result_strip_stake_title");
        }
        return LanguageModLoader.getValue("result_strip_stake_none");
    }

    private static String nextLine(SaveGame save, Club me, Match match) {
        Match next = HomeDashboard.nextMatch(me, match.getMatchDateTime());
        if (next == null || next == match || (next.getId() != null && next.getId().equals(match.getId()))) {
            return LanguageModLoader.getValue("result_strip_next_none");
        }
        boolean home = me.getId().equals(next.getHomeClubId());
        Long otherId = home ? next.getAwayClubId() : next.getHomeClubId();
        Club other = otherId == null ? null : save.getClubById(otherId);
        String day = GameFormat.mediumDate(next.getMatchDateTime());
        String where = LanguageModLoader.getValue(home ? "result_strip_home" : "result_strip_away");
        return other == null ? LanguageModLoader.format("result_strip_next_tie", day)
                : LanguageModLoader.format("result_strip_next", other.getName(), day, where);
    }

    private static String cupLine(SaveGame save, Club me, Match match, RandomSource random) {
        if (match.getRound() == null || match.getCompetitionEditionId() == null || save.getAllCups() == null) {
            return null;
        }
        String cupName = null;
        CompetitionEdition edition = null;
        for (Competition cup : save.getAllCups()) {
            if (cup == null || cup.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : cup.getEditions()) {
                if (e != null && match.getCompetitionEditionId().equals(e.getId())) {
                    cupName = cup.getName();
                    edition = e;
                }
            }
        }
        if (cupName == null) {
            return null;
        }
        int inRound = 0;
        int last = 0;
        for (Match m : TieState.editionMatches(save, match.getCompetitionEditionId())) {
            if (m.getRound() == null) {
                continue;
            }
            last = Math.max(last, m.getRound());
            if (m.getRound().equals(match.getRound())) {
                inRound++;
            }
        }
        boolean isFinal = match.getRound() >= last;
        String round = CupRounds.name(edition, match.getRound(), isFinal ? 2 : 2 * Math.max(1, inRound));
        TieState tie = TieState.of(save, match, null, random);
        if (tie == null || !tie.decided() || tie.shared() || tie.winnerId() == null) {
            return LanguageModLoader.format("result_strip_cup_open", cupName, round);
        }
        boolean won = me.getId().equals(tie.winnerId());
        if (isFinal) {
            return LanguageModLoader.format(won ? "result_strip_cup_won" : "result_strip_cup_runners", cupName);
        }
        return LanguageModLoader.format(won ? "result_strip_cup_through" : "result_strip_cup_out", cupName, round);
    }
}
