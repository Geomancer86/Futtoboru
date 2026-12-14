package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.CupRounds;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.MoveWhy;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.authority.AuthorityDirectory;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-23: where the player's club stands in each competition of the Competitions screen, as words (D46): the stake line
 * of the primary action ("third, 2 points off the top: the League"), the line under each competition (place or round,
 * the next date) and why the club is, or is not, in a competition abroad or a continental one. No UI, no country named.
 */
public final class CompetitionStand {

    private CompetitionStand() {
    }

    /** the club's table row in {@code league}, or null when it is not in it */
    static LeagueTableData.Row rowOf(SaveGame game, League league, Club own) {
        List<LeagueTableData.Row> stage = LeagueTableData.stageRows(game, league, own); // FIX-NAC67-G
        if (stage != null) {
            return stage.stream().filter(LeagueTableData.Row::own).findFirst().orElse(null);
        }
        if (league == null || own == null || league.getLeagueClubs() == null || !league.getLeagueClubs().contains(own)) {
            return null;
        }
        for (LeagueTableData.Row r : LeagueTableData.rows(zoneView(game, league, own), own, Leagues.competitionIdOf(game, league))) {
            if (r.own()) {
                return r;
            }
        }
        return null;
    }

    /** REV-NAC67: a division in sections counts the club's place in its own section (the Metropolitano's zone of 11, not 22) */
    static League zoneView(SaveGame game, League league, Club own) {
        com.rndmodgames.futtoboru.engine.season.LeagueSections.Zone zone =
                com.rndmodgames.futtoboru.engine.season.LeagueSections.zoneOf(league, own, game.getGameDate());
        return zone == null ? league : zone.view();
    }

    /** "1 point", "2 points" */
    static String points(int n) {
        return n == 1 ? LanguageModLoader.getValue("uxp23_point_one") : LanguageModLoader.format("uxp23_points", n);
    }

    /** REV-NAC67-B: true when some club of the table has played: the season is under way, not "not begun" */
    static boolean othersPlayed(List<LeagueTableData.Row> table) {
        for (LeagueTableData.Row r : table) {
            if (r.played() > 0) {
                return true;
            }
        }
        return false;
    }

    /** the stake of the league race: "third, 2 points off the top: the League" (the stake of a league not begun says so) */
    public static String leagueStake(SaveGame game, League league, Club own) {
        String name = Leagues.shownTitle(game, league);
        List<LeagueTableData.Row> table = LeagueTableData.rows(zoneView(game, league, own), own, Leagues.competitionIdOf(game, league));
        LeagueTableData.Row mine = null;
        for (LeagueTableData.Row r : table) {
            if (r.own()) {
                mine = r;
            }
        }
        if (mine == null || mine.played() == 0) {
            if (othersPlayed(table)) { // REV-NAC67-B: the stage is running and the club is not in it (missed the Nacional)
                return LanguageModLoader.format("rev67b_stake_out", name);
            }
            return LanguageModLoader.format("uxp23_stake_begin", name, table.size());
        }
        String place = MoveWhy.ordinal(mine.position());
        if (mine.position() == 1) {
            int clear = table.size() > 1 ? mine.points() - table.get(1).points() : 0;
            return clear <= 0 ? LanguageModLoader.format("uxp23_stake_level", name)
                    : LanguageModLoader.format("uxp23_stake_top", points(clear), name);
        }
        return LanguageModLoader.format("uxp23_stake_gap", place, points(table.get(0).points() - mine.points()), name);
    }

    /** the stake of a cup the club is in: "in the third round, next on 8 Jan: the FA Cup", or null when it is not in it */
    public static String cupStake(SaveGame game, Competition cup, Club own, DateTimeFormatter fmt) {
        CompetitionEdition edition = editionOf(cup, game.getGameDate());
        Match next = nextTie(edition, own, game.getGameDate());
        if (next == null) {
            return null;
        }
        return LanguageModLoader.format("uxp23_stake_cup", roundOf(edition, next), next.getMatchDateTime().format(fmt),
                cup.getName());
    }

    /** the club's next unplayed league match of {@code league} on or after {@code today} (null: none) */
    public static Match nextLeagueMatch(SaveGame game, League league, Club own, LocalDateTime today) {
        Match byId = nextLeagueMatch(game, league, own, today, Leagues.competitionIdOf(game, league));
        // REV-NAC67: a division whose year has two competition ids (Metropolitano, Nacional) carries the sibling's id
        return byId != null ? byId : nextLeagueMatch(game, league, own, today, null);
    }

    private static Match nextLeagueMatch(SaveGame game, League league, Club own, LocalDateTime today, Long id) {
        Match next = null;
        for (Match m : own.getScheduledMatches() == null ? List.<Match>of() : own.getScheduledMatches()) {
            if (m == null || m.getMatchDateTime() == null || Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchType() == null || m.getMatchType() != Match.LEAGUE_MATCH
                    || (today != null && m.getMatchDateTime().toLocalDate().isBefore(today.toLocalDate()))
                    || (id != null && m.getCompetitionId() != null && !id.equals(m.getCompetitionId()))) {
                continue;
            }
            if (next == null || m.getMatchDateTime().isBefore(next.getMatchDateTime())) {
                next = m;
            }
        }
        return next;
    }

    /** the line under a league: the club's place and next date, or why it is not in the division */
    public static String leagueLine(SaveGame game, League league, Club own, DateTimeFormatter fmt, Country leagueCountry) {
        LeagueTableData.Row mine = rowOf(game, league, own);
        if (mine != null) {
            List<LeagueTableData.Row> stage = LeagueTableData.stageRows(game, league, own); // FIX-NAC67-G
            int clubs = stage != null ? stage.size() : zoneView(game, league, own).getLeagueClubs().size();
            String place = LanguageModLoader.format("uxp23_place", MoveWhy.ordinal(mine.position()), clubs, mine.points());
            Match next = nextLeagueMatch(game, league, own, game.getGameDate());
            return next == null ? place + " " + LanguageModLoader.getValue("uxp23_season_done")
                    : place + " " + LanguageModLoader.format("uxp23_next_on", next.getMatchDateTime().format(fmt));
        }
        return abroadLine(own, leagueCountry);
    }

    /** why a competition of another country has no place for the club: it plays in its own country's (null: same country) */
    static String abroadLine(Club own, Country where) {
        if (own == null || where == null || own.getCountry() == null
                || CompetitionListing.sameCountry(where, own.getCountry())) {
            return null;
        }
        return LanguageModLoader.format("uxp23_why_abroad", AuthorityDirectory.countryName(where),
                AuthorityDirectory.countryName(own.getCountry()));
    }

    /** the line under a cup: the round the club is in and its next date, how it went out, or why it is not in */
    public static String cupLine(SaveGame game, Competition cup, Club own, DateTimeFormatter fmt, Country cupCountry) {
        CompetitionEdition edition = editionOf(cup, game.getGameDate());
        if (edition == null || own == null) {
            return cup.isContinental() ? LanguageModLoader.getValue("uxp23_why_continental") : abroadLine(own, cupCountry);
        }
        Match next = nextTie(edition, own, game.getGameDate());
        if (next != null) {
            if (com.rndmodgames.futtoboru.engine.cup.CupGroupStage.isSectionMatch(next)) { // FIX-SCO65-B: a section, not "Round ?"
                return LanguageModLoader.format("uxp23_cup_section_next", sectionName(edition, own),
                        next.getMatchDateTime().format(fmt));
            }
            return LanguageModLoader.format("uxp23_cup_next", roundOf(edition, next), next.getMatchDateTime().format(fmt));
        }
        Match last = null;
        for (Match m : own.getPlayedMatches() == null ? List.<Match>of() : own.getPlayedMatches()) {
            if (m != null && edition.getId() != null && edition.getId().equals(m.getCompetitionEditionId())
                    && (last == null || (m.getRound() != null && last.getRound() != null && m.getRound() > last.getRound()))) {
                last = m;
            }
        }
        if (last != null && com.rndmodgames.futtoboru.engine.cup.CupGroupStage.isSectionMatch(last)) {
            if (!com.rndmodgames.futtoboru.engine.cup.CupGroupStage.complete(edition)) {
                return LanguageModLoader.format("uxp23_cup_section_wait", sectionName(edition, own));
            }
            boolean on = com.rndmodgames.futtoboru.engine.cup.CupGroupStage.qualifiers(edition).contains(own.getId());
            return LanguageModLoader.getValue(on ? "uxp23_cup_sections_through" : "uxp23_cup_sections_out");
        }
        if (last != null) {
            Long winner = CupDetailScreenTable.winnerId(last);
            boolean through = own.getId() != null && own.getId().equals(winner);
            return LanguageModLoader.format(through ? "uxp23_cup_through" : "uxp23_cup_out", roundOf(edition, last));
        }
        String why = CupDetailScreenTable.whyNotEntered(game, cup, edition, own);
        if (why != null) {
            return why;
        }
        if (cup.isContinental()) {
            return LanguageModLoader.getValue("uxp23_why_continental");
        }
        String abroad = abroadLine(own, cupCountry);
        return abroad != null ? abroad : LanguageModLoader.getValue("uxp23_cup_waiting");
    }

    /** the edition on the day, else the last */
    static CompetitionEdition editionOf(Competition cup, LocalDateTime now) {
        if (cup == null || cup.getEditions() == null || cup.getEditions().isEmpty()) {
            return null;
        }
        for (CompetitionEdition e : cup.getEditions()) {
            if (now != null && e.getStartDate() != null && e.getEndDate() != null && !now.isBefore(e.getStartDate())
                    && !now.isAfter(e.getEndDate())) {
                return e;
            }
        }
        return cup.getEditions().get(cup.getEditions().size() - 1);
    }

    private static Match nextTie(CompetitionEdition edition, Club own, LocalDateTime today) {
        if (edition == null || edition.getId() == null || own == null || own.getScheduledMatches() == null) {
            return null;
        }
        Match next = null;
        for (Match m : own.getScheduledMatches()) {
            if (m == null || m.getMatchDateTime() == null || Boolean.TRUE.equals(m.getIsPlayed())
                    || !edition.getId().equals(m.getCompetitionEditionId())
                    || (today != null && m.getMatchDateTime().toLocalDate().isBefore(today.toLocalDate()))
                    || !(own.getId() != null && (own.getId().equals(m.getHomeClubId()) || own.getId().equals(m.getAwayClubId())))) {
                continue;
            }
            if (next == null || m.getMatchDateTime().isBefore(next.getMatchDateTime())) {
                next = m;
            }
        }
        return next;
    }

    private static String sectionName(CompetitionEdition edition, Club own) {
        com.rndmodgames.futtoboru.data.CupSection sec = com.rndmodgames.futtoboru.engine.cup.CupGroupStage
                .sectionOf(edition, own.getId());
        return sec != null ? LanguageModLoader.format("cup_section_n", sec.getNumber())
                : LanguageModLoader.getValue("cup_sections");
    }

    private static String roundOf(CompetitionEdition edition, Match m) {
        return CupRounds.name(edition, m.getRound(), 0);
    }
}
