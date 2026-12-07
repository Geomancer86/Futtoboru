package com.rndmodgames.futtoboru.engine.holiday;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * S2-HOLIDAY: what the committee did while the secretary was away, gathered day by day (results as they are played,
 * the league table while it has games, the men who came and went, the balance) and told in one letter at the end.
 */
public final class HolidaySummary {

    public static final String MSG_HOLIDAY = "COMMITTEE_HOLIDAY_SUMMARY";

    private final LocalDate from;
    private final Long club;
    private final BigDecimal balance;
    private final Map<Long, String> squad;
    private final Set<Long> played = new HashSet<>();
    /** one line per result, in the order played */
    final List<String> results = new ArrayList<>();
    /** the latest table line seen while the table had games (the final place survives the rollover's reset) */
    String table;
    int rollovers;
    /** ARG-PLAY-8b: the milestone a MILESTONE jump ran to (null for every other holiday) */
    Milestones.Milestone milestone;

    /** editions already closed (final table written) when the holiday began */
    private final Set<CompetitionEdition> closedAtStart = new HashSet<>();

    HolidaySummary(SaveGame game) {
        this.from = game.getGameDate().toLocalDate();
        Club c = game.getCurrentClub();
        League atStart = c != null ? Leagues.of(game, c) : null;
        if (atStart != null && atStart.getEditions() != null) {
            for (CompetitionEdition e : atStart.getEditions()) {
                if (e != null && e.getFinalStandings() != null && !e.getFinalStandings().isEmpty()) {
                    closedAtStart.add(e);
                }
            }
        }
        this.club = c != null ? c.getId() : null;
        this.balance = c != null ? c.getClubBalance() : null;
        this.squad = squadOf(c);
        if (c != null && c.getPlayedMatches() != null) {
            for (Match m : c.getPlayedMatches()) {
                if (m != null && m.getId() != null) {
                    played.add(m.getId());
                }
            }
        }
        note(game);
    }

    private static Map<Long, String> squadOf(Club c) {
        Map<Long, String> out = new LinkedHashMap<>();
        if (c != null && c.getPlayers() != null) {
            for (Player p : c.getPlayers()) {
                Long id = ContractManager.idOf(p);
                if (id != null) {
                    out.put(id, ContractManager.nameOf(p));
                }
            }
        }
        return out;
    }

    /** After each day: the new results and the table. */
    void note(SaveGame game) {
        Club c = game.getCurrentClub();
        if (c == null || club == null || !club.equals(c.getId())) {
            return;
        }
        boolean fresh = table == null;
        if (c.getPlayedMatches() != null) {
            for (Match m : c.getPlayedMatches()) {
                if (m != null && m.getId() != null && played.add(m.getId())) {
                    results.add(result(game, m));
                    fresh = true;
                }
            }
        }
        League league = fresh ? Leagues.of(game, c) : null;
        if (league != null && c.getMatchesPlayed() != null && c.getMatchesPlayed() > 0) {
            List<Club> standings = new LeagueStandingsManager().calculateStandings(league);
            for (int i = 0; i < standings.size(); i++) {
                if (standings.get(i) != null && club.equals(standings.get(i).getId())) {
                    table = LanguageModLoader.format("holiday_summary_table", league.getName(),
                            String.valueOf(i + 1), String.valueOf(standings.size()),
                            String.valueOf(c.getPoints() != null ? c.getPoints() : 0),
                            String.valueOf(c.getMatchesPlayed()));
                }
            }
        }
        if (c.getMatchesPlayed() == null || c.getMatchesPlayed() == 0) {
            finalTable(Leagues.of(game, c));
        }
    }

    /**
     * A season that closed while he was away: its final table, not the last live reading (the live counters reset on
     * the day of the last match, so the snapshot missed that match: sitting-3 save, "33 points from 21 games").
     */
    private void finalTable(League league) {
        if (league == null || league.getEditions() == null) {
            return;
        }
        for (CompetitionEdition e : league.getEditions()) {
            if (e == null || closedAtStart.contains(e) || e.getFinalStandings() == null) {
                continue;
            }
            for (LeagueStandingRow row : e.getFinalStandings()) {
                if (row != null && club.equals(row.getClubId())) {
                    table = LanguageModLoader.format("holiday_summary_table", league.getName(),
                            String.valueOf(row.getPosition() != null ? row.getPosition() : 0),
                            String.valueOf(e.getFinalStandings().size()),
                            String.valueOf(row.getPoints() != null ? row.getPoints() : 0),
                            String.valueOf(row.getPlayed() != null ? row.getPlayed() : 0));
                }
            }
        }
    }

    private static String result(SaveGame game, Match m) {
        Club home = game.getClubById(m.getHomeClubId());
        Club away = game.getClubById(m.getAwayClubId());
        String date = m.getMatchDateTime() != null ? GameFormat.mediumDate(m.getMatchDateTime()) : "";
        return LanguageModLoader.format("holiday_summary_result", date, home != null ? home.getName() : "?",
                String.valueOf(m.getHomeGoals() != null ? m.getHomeGoals() : 0),
                String.valueOf(m.getAwayGoals() != null ? m.getAwayGoals() : 0), away != null ? away.getName() : "?");
    }

    /** The letter's lines; {@code end} says why the holiday ended. */
    List<String> lines(SaveGame game, CommitteeHoliday.End end) {
        List<String> out = new ArrayList<>();
        LocalDate to = game.getGameDate().toLocalDate();
        out.add(LanguageModLoader.format("holiday_summary_days", String.valueOf(to.toEpochDay() - from.toEpochDay()),
                GameFormat.mediumDate(from), GameFormat.mediumDate(to)));
        out.add(LanguageModLoader.getValue(switch (end) {
            case REACHED -> "holiday_end_reached";
            case STOPPED -> "holiday_end_stopped";
            case DISMISSED -> "holiday_end_dismissed";
            case STUCK -> "holiday_end_stuck";
            default -> "holiday_end_day_cap";
        }));
        if (milestone != null && end == CommitteeHoliday.End.REACHED) {
            out.add(milestoneLine(game));
        }
        out.add("");
        out.add(LanguageModLoader.getValue("holiday_summary_results"));
        if (results.isEmpty()) {
            out.add(LanguageModLoader.getValue("holiday_summary_no_results"));
        } else {
            out.addAll(results);
        }
        if (table != null) {
            out.add("");
            out.add(table);
        }
        if (rollovers > 0) {
            out.add(LanguageModLoader.format("holiday_summary_rollovers", String.valueOf(rollovers)));
        }
        Club c = game.getCurrentClub();
        boolean same = c != null && club != null && club.equals(c.getId());
        if (same) {
            Map<Long, String> now = squadOf(c);
            List<String> joined = new ArrayList<>();
            for (Map.Entry<Long, String> e : now.entrySet()) {
                if (!squad.containsKey(e.getKey())) {
                    joined.add(e.getValue());
                }
            }
            List<String> left = new ArrayList<>();
            for (Map.Entry<Long, String> e : squad.entrySet()) {
                if (!now.containsKey(e.getKey())) {
                    left.add(e.getValue());
                }
            }
            String none = LanguageModLoader.getValue("holiday_summary_none");
            out.add("");
            out.add(LanguageModLoader.format("holiday_summary_signed", joined.isEmpty() ? none : String.join(", ", joined)));
            out.add(LanguageModLoader.format("holiday_summary_left", left.isEmpty() ? none : String.join(", ", left)));
            BigDecimal b = c.getClubBalance();
            if (b != null && balance != null) {
                BigDecimal change = b.subtract(balance);
                String key = change.signum() > 0 ? "holiday_summary_balance_up"
                        : change.signum() < 0 ? "holiday_summary_balance_down" : "holiday_summary_balance_same";
                out.add(LanguageModLoader.format(key, com.rndmodgames.futtoboru.engine.finances.BookMoney.text(c, change.abs()), com.rndmodgames.futtoboru.engine.finances.BookMoney.text(c, b)));
            }
        }
        return out;
    }

    /** ARG-PLAY-8b: the line naming the milestone reached, from the Milestones result alone (no results read, D17). */
    private String milestoneLine(SaveGame game) {
        Club c = game.getCurrentClub();
        String club = c != null ? c.getName() : "";
        String name = milestone.name() != null ? milestone.name() : "";
        return LanguageModLoader.format(milestone.kind() == Milestones.Kind.LEAGUE_FOUNDED
                ? "holiday_summary_milestone_founded" : "holiday_summary_milestone_match",
                GameFormat.longDate(milestone.day()), name, club);
    }

    /** The letter itself (not yet delivered). */
    Message letter(SaveGame game, CommitteeHoliday.End end) {
        Message m = new Message();
        m.setCategory(MessageCategory.SYSTEM);
        m.setMessageType(MSG_HOLIDAY);
        m.setPriority(MessagePriority.NORMAL);
        // the dates in the title: MessageManager drops a second letter of the same type and title (a later holiday)
        m.setTitle(LanguageModLoader.getValue("holiday_summary_title") + " (" + GameFormat.mediumDate(from) + " - "
                + GameFormat.mediumDate(game.getGameDate().toLocalDate()) + ")");
        m.setPlainTextMessage(String.join("\n", lines(game, end)));
        m.setActionData(club);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
