package com.rndmodgames.futtoboru.engine.messages;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchRatings;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * F-09: the period newspaper that reaches the inbox each Monday of the season ("The Northern Football Gazette, Monday 10
 * September 1888"). It prints the past week's results in the player's competitions with their scorers, an extract
 * of the League table (the top four and the player's club), the leading scorers, two to four talking points drawn
 * from the stored match events and ratings, and the titles of the authority news announced that week (the circulars
 * themselves stay in the inbox). All wording comes from the language bundles ({@code paper_*}).
 *
 * <p>The text is plain: a line starting with {@link #HEADING} opens a section, so the inbox can set it as a paper
 * ({@code NewspaperView}) while it still reads as text anywhere else.
 */
public final class WeeklyPaper {

    public static final String MSG_TYPE = "NEWSPAPER";
    /** A line starting with this opens a section of the paper. */
    public static final String HEADING = "## ";
    public static final int MAX_POINTS = 4;
    public static final int MAX_RESULTS = 12;
    public static final int TABLE_TOP = 4;
    public static final int TOP_SCORERS = 3;
    /** A win by this many goals is a big win. */
    public static final int BIG_WIN = 4;

    private static final String[] MONTHS = { "january", "february", "march", "april", "may", "june", "july",
            "august", "september", "october", "november", "december" };

    private final SaveGame game;
    private final LocalDate monday;
    private final Function<String, String> text;

    private WeeklyPaper(SaveGame game, LocalDate monday, Function<String, String> text) {
        this.game = game;
        this.monday = monday;
        this.text = text;
    }

    /** @return the paper of the week ending the day before {@code monday}, null when it is not due */
    public static Message build(SaveGame game, LocalDate monday) {
        return build(game, monday, LanguageModLoader::getValue);
    }

    /**
     * @param text the language: key to template (tests pass one bundle)
     * @return the paper, or null when {@code monday} is not a Monday, is in the close season (May to August), the
     *         player has no club in a League, or no match of his competitions was played that week
     */
    public static Message build(SaveGame game, LocalDate monday, Function<String, String> text) {
        if (game == null || monday == null || monday.getDayOfWeek() != DayOfWeek.MONDAY
                || ContractCalendar.isCloseSeason(monday) || game.getCurrentClub() == null) {
            return null;
        }
        return new WeeklyPaper(game, monday, text).write();
    }

    /** Every language key the paper can use (for the bundle tests). */
    public static List<String> keys() {
        List<String> keys = new ArrayList<>(List.of("paper_masthead", "paper_title", "paper_results", "paper_result_line",
                "paper_scorers", "paper_scorer_minute", "paper_own_goal", "paper_table", "paper_table_row",
                "paper_table_gap", "paper_leading", "paper_leading_row", "paper_talk", "paper_tp_disputed_stood",
                "paper_tp_disputed_off", "paper_tp_sent_off", "paper_tp_lace", "paper_tp_heavy", "paper_tp_best",
                "paper_tp_big_win", "paper_tp_derby", "paper_gates", "paper_gate_row", "paper_gate_total",
                "paper_committee", "paper_committee_mood", "paper_committee_why", "paper_supporters", "paper_elsewhere",
                "paper_else_signing", "paper_else_dismissed", "paper_else_elected", "paper_else_out",
                "paper_else_result", "paper_authority", "paper_authority_row", "msg_date"));
        for (int d = 1; d <= 7; d++) {
            keys.add("report_weekday_" + d);
        }
        for (String m : MONTHS) {
            keys.add("msg_month_" + m);
        }
        return keys;
    }

    // ---------------------------------------------------------------------------------------------------- the paper

    private Message write() {
        Club own = game.getCurrentClub();
        List<League> leagues = leaguesOf(own);
        if (leagues.isEmpty()) {
            return null;
        }
        LocalDate from = monday.minusDays(7);
        List<Match> week = weekMatches(own, leagues, from);
        if (week.isEmpty()) {
            return null;
        }
        League league = leagues.get(0);
        List<MatchFacts> facts = new ArrayList<>();
        for (Match m : week) {
            facts.add(MatchFacts.of(game, m));
        }

        StringBuilder out = new StringBuilder();
        section(out, "paper_results");
        for (int i = 0; i < facts.size() && i < MAX_RESULTS; i++) {
            out.append(resultLine(facts.get(i))).append('\n');
        }
        table(out, league, own);
        leading(out, league);
        talkingPoints(out, week, facts);
        gates(out, week);
        committee(out, own);
        elsewhere(out, own, week, facts, from);
        authority(out, from);

        Message m = new Message();
        m.setCategory(MessageCategory.LEAGUE);
        m.setMessageType(MSG_TYPE);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(t("paper_title", t("paper_masthead"), dateLine(monday)));
        m.setPlainTextMessage(out.toString().trim());
        m.setMessageTime(monday.atStartOfDay());
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setIsMandatory(false);
        return m;
    }

    private List<League> leaguesOf(Club own) {
        List<League> leagues = new ArrayList<>();
        if (own.getId() == null || game.getMainAuthority() == null || game.getMainAuthority().getLeagues() == null) {
            return leagues;
        }
        for (League l : game.getMainAuthority().getLeagues()) {
            if (l != null && l.getLeagueClubs() != null && l.getLeagueClubs().stream()
                    .anyMatch(c -> c != null && own.getId().equals(c.getId()))) {
                leagues.add(l);
            }
        }
        return leagues;
    }

    /** The League matches of the player's Leagues and the player's own cup matches played in [from, monday). */
    private List<Match> weekMatches(Club own, List<League> leagues, LocalDate from) {
        Map<Long, Match> byId = new LinkedHashMap<>();
        List<Match> out = new ArrayList<>();
        for (League l : leagues) {
            for (Club c : l.getLeagueClubs()) {
                if (c == null || c.getPlayedMatches() == null) {
                    continue;
                }
                for (Match m : c.getPlayedMatches()) {
                    if (m == null || !Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchType() == null
                            || !inWeek(m, from)) {
                        continue;
                    }
                    boolean mine = own.getId().equals(m.getHomeClubId()) || own.getId().equals(m.getAwayClubId());
                    boolean league = m.getMatchType() == Match.LEAGUE_MATCH;
                    boolean cup = m.getMatchType() == Match.CUP_MATCH && mine;
                    if ((league || cup) && byId.putIfAbsent(m.getId(), m) == null) {
                        out.add(m);
                    }
                }
            }
        }
        out.sort(Comparator.comparing(Match::getMatchDateTime).thenComparing(Match::getId));
        return out;
    }

    private boolean inWeek(Match m, LocalDate from) {
        if (m.getMatchDateTime() == null || m.getId() == null) {
            return false;
        }
        LocalDate d = m.getMatchDateTime().toLocalDate();
        return !d.isBefore(from) && d.isBefore(monday);
    }

    private String resultLine(MatchFacts f) {
        StringBuilder sb = new StringBuilder(
                t("paper_result_line", f.home(), f.homeGoals(), f.away(), f.awayGoals()));
        List<String> names = new ArrayList<>();
        for (MatchFacts.Goal g : f.goals()) {
            String who = g.scorer() == null ? t("paper_own_goal") : g.scorer();
            names.add(g.minute() > 0 ? t("paper_scorer_minute", who, g.minute()) : who);
        }
        if (!names.isEmpty()) {
            sb.append(' ').append(t("paper_scorers", String.join(", ", names)));
        }
        return sb.toString();
    }

    private void table(StringBuilder out, League league, Club own) {
        List<Club> standings = new LeagueStandingsManager().calculateStandings(league);
        if (standings.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_table", league.getName());
        for (int i = 0; i < standings.size() && i < TABLE_TOP; i++) {
            out.append(tableRow(i + 1, standings.get(i))).append('\n');
        }
        int at = standings.indexOf(own);
        if (at >= TABLE_TOP) {
            if (at > TABLE_TOP) {
                out.append(t("paper_table_gap")).append('\n');
            }
            out.append(tableRow(at + 1, own)).append('\n');
        }
    }

    private String tableRow(int position, Club c) {
        return t("paper_table_row", position, c.getName(), c.getMatchesPlayed(), c.getPoints(),
                c.getGoalDifference());
    }

    private void leading(StringBuilder out, League league) {
        LocalDate seasonStart = LocalDate.of(monday.getMonthValue() >= 8 ? monday.getYear() : monday.getYear() - 1, 8,
                1);
        Map<Long, Integer> goals = new LinkedHashMap<>();
        Map<Long, Match> seen = new LinkedHashMap<>();
        Map<Long, Club> clubOf = new LinkedHashMap<>();
        Map<Long, String> nameOf = new LinkedHashMap<>();
        for (Club c : league.getLeagueClubs()) {
            if (c == null) {
                continue;
            }
            for (Player p : c.getPlayers()) {
                if (p != null && p.getPerson() != null && p.getPerson().getId() != null) {
                    clubOf.put(p.getPerson().getId(), c);
                    nameOf.put(p.getPerson().getId(), p.getPerson().getLastname() != null
                            ? p.getPerson().getLastname() : p.getPerson().getName());
                }
            }
        }
        for (Club c : league.getLeagueClubs()) {
            if (c == null || c.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : c.getPlayedMatches()) {
                if (m == null || m.getId() == null || m.getMatchType() == null
                        || m.getMatchType() != Match.LEAGUE_MATCH || m.getMatchDateTime() == null
                        || m.getMatchDateTime().toLocalDate().isBefore(seasonStart)
                        || !m.getMatchDateTime().toLocalDate().isBefore(monday)
                        || seen.putIfAbsent(m.getId(), m) != null) {
                    continue;
                }
                for (Long id : m.getHomeScorerIds()) {
                    goals.merge(id, 1, Integer::sum);
                }
                for (Long id : m.getAwayScorerIds()) {
                    goals.merge(id, 1, Integer::sum);
                }
            }
        }
        List<Long> ranked = new ArrayList<>(goals.keySet());
        ranked.removeIf(id -> nameOf.get(id) == null);
        ranked.sort((a, b) -> {
            int c = Integer.compare(goals.get(b), goals.get(a));
            return c != 0 ? c : nameOf.get(a).compareTo(nameOf.get(b));
        });
        if (ranked.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_leading");
        for (int i = 0; i < ranked.size() && i < TOP_SCORERS; i++) {
            Long id = ranked.get(i);
            out.append(t("paper_leading_row", nameOf.get(id), clubOf.get(id).getName(), goals.get(id))).append('\n');
        }
    }

    // ------------------------------------------------------------------------------------------- talking points

    /** Up to four points from the week's events and ratings, one of each kind, the weightiest kinds first. */
    private void talkingPoints(StringBuilder out, List<Match> week, List<MatchFacts> facts) {
        List<String> sentOff = new ArrayList<>();
        List<String> disputed = new ArrayList<>();
        List<String> lace = new ArrayList<>();
        List<String> heavy = new ArrayList<>();
        String big = null;
        String best = null;
        int bigMargin = BIG_WIN - 1;
        int bestTenths = 0;
        for (int i = 0; i < facts.size(); i++) {
            MatchFacts f = facts.get(i);
            int margin = Math.abs(f.homeGoals() - f.awayGoals());
            if (margin > bigMargin) {
                bigMargin = margin;
                boolean homeWon = f.homeGoals() > f.awayGoals();
                big = t("paper_tp_big_win", homeWon ? f.home() : f.away(), homeWon ? f.away() : f.home(),
                        Math.max(f.homeGoals(), f.awayGoals()), Math.min(f.homeGoals(), f.awayGoals()));
            }
            MatchRatings r = MatchRatings.of(week.get(i));
            if (r != null && r.motm() >= 0 && f.motm() != null && r.tenths(r.motm()) > bestTenths) {
                bestTenths = r.tenths(r.motm());
                best = t("paper_tp_best", f.motm(), r.motm() < TeamShape.SLOTS ? f.home() : f.away(),
                        String.format(java.util.Locale.ROOT, "%.1f", bestTenths / 10.0));
            }
            if (f.play() == null) {
                continue;
            }
            for (MatchFacts.Incident inc : f.play().incidents()) {
                String club = inc.home() ? f.home() : f.away();
                String other = inc.home() ? f.away() : f.home();
                if (inc.type() == MatchEventType.SENDING_OFF && inc.name() != null) {
                    sentOff.add(t("paper_tp_sent_off", inc.name(), club, inc.minute()));
                } else if (inc.type() == MatchEventType.DISPUTED_GOAL) {
                    disputed.add(t(inc.detail() == 1 ? "paper_tp_disputed_stood" : "paper_tp_disputed_off", club,
                            other, inc.minute()));
                } else if (inc.type() == MatchEventType.LACE_CUT && inc.name() != null) {
                    lace.add(t("paper_tp_lace", inc.name(), club));
                } else if (inc.type() == MatchEventType.HEAVY_BALL) {
                    heavy.add(t("paper_tp_heavy", f.home(), f.away(), inc.detail()));
                }
            }
        }
        List<String> points = new ArrayList<>();
        for (int i = 0; i < week.size(); i++) {
            if (com.rndmodgames.futtoboru.engine.fans.Derbies.isDerby(game, week.get(i))) {
                MatchFacts f = facts.get(i);
                points.add(t("paper_tp_derby", f.home(), f.away(), f.homeGoals(), f.awayGoals()));
                break;
            }
        }
        for (List<String> kind : List.of(sentOff, disputed)) {
            if (!kind.isEmpty()) {
                points.add(kind.get(0));
            }
        }
        if (big != null) {
            points.add(big);
        }
        if (best != null) {
            points.add(best);
        }
        for (List<String> kind : List.of(lace, heavy)) {
            if (!kind.isEmpty()) {
                points.add(kind.get(0));
            }
        }
        if (points.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_talk");
        for (int i = 0; i < points.size() && i < MAX_POINTS; i++) {
            out.append(points.get(i)).append('\n');
        }
    }

    // ------------------------------------------------------------------------- gates, committee, another club (NP-01s)

    /** The three biggest League gates of the week and the week's total, from the stored matches. */
    private void gates(StringBuilder out, List<Match> week) {
        List<Match> paid = new ArrayList<>();
        int total = 0;
        java.math.BigDecimal takings = java.math.BigDecimal.ZERO;
        for (Match m : week) {
            if (m.getMatchType() == Match.LEAGUE_MATCH && m.getAttendance() != null && m.getAttendance() > 0) {
                paid.add(m);
                total += m.getAttendance();
                takings = takings.add(m.getMatchRevenue());
            }
        }
        if (paid.isEmpty()) {
            return;
        }
        paid.sort(Comparator.comparing((Match m) -> m.getAttendance()).reversed().thenComparing(Match::getId));
        out.append('\n');
        section(out, "paper_gates");
        for (int i = 0; i < paid.size() && i < 3; i++) {
            Match m = paid.get(i);
            out.append(t("paper_gate_row", clubName(m.getHomeClubId()), clubName(m.getAwayClubId()),
                    GameFormat.integer(m.getAttendance()), Money.format(m.getMatchRevenue()))).append('\n');
        }
        out.append(t("paper_gate_total", paid.size(), GameFormat.integer(total), Money.format(takings))).append('\n');
    }

    /** The player's committee in a period word and its newest mover (WHY-01a); nothing without a committee. */
    private void committee(StringBuilder out, Club own) {
        ClubCommittee c = own.getCommittee();
        if (c == null) {
            return;
        }
        out.append('\n');
        section(out, "paper_committee");
        String mood = t(Committee.confidenceKey(c.getConfidence())).toLowerCase(java.util.Locale.ROOT);
        out.append(t("paper_committee_mood", own.getName(), mood)).append('\n');
        if (!c.getMovers().isEmpty()) {
            CommitteeMover mover = c.getMovers().get(0);
            out.append(t("paper_committee_why", t("committee_mover_" + mover.getCause(), mover.args(moverMatch(own, mover)))))
                    .append('\n');
        }
        if (own.getSupporters() != null) { // FAN-01
            out.append(t("paper_supporters",
                    com.rndmodgames.futtoboru.engine.fans.Supporters.line(own.getSupporters(), 2))).append('\n');
        }
    }

    private String moverMatch(Club own, CommitteeMover mover) {
        if (mover.getMatchId() == null) {
            return "";
        }
        for (Match m : own.getPlayedMatches()) {
            if (m != null && mover.getMatchId().equals(m.getId()) && m.getHomeGoals() != null
                    && m.getAwayGoals() != null) {
                boolean home = own.getId().equals(m.getHomeClubId());
                return t(home ? "committee_why_against" : "committee_why_at",
                        GameFormat.integer(home ? m.getHomeGoals() : m.getAwayGoals()),
                        GameFormat.integer(home ? m.getAwayGoals() : m.getHomeGoals()),
                        clubName(home ? m.getAwayClubId() : m.getHomeClubId()));
            }
        }
        return t("committee_why_a_match");
    }

    /**
     * One line about a club that is not the player's, the first of these that happened in the week: a signing, a
     * meeting's outcome (a secretary not kept, a vote), else the widest League result between two other clubs.
     */
    private void elsewhere(StringBuilder out, Club own, List<Match> week, List<MatchFacts> facts, LocalDate from) {
        String line = signingLine(own, from);
        if (line == null) {
            line = meetingLine(own, from);
        }
        if (line == null) {
            line = otherResult(own, week, facts);
        }
        if (line == null) {
            return;
        }
        out.append('\n');
        section(out, "paper_elsewhere");
        out.append(line).append('\n');
    }

    private boolean inWeek(LocalDateTime when, LocalDate from) {
        return when != null && !when.toLocalDate().isBefore(from) && when.toLocalDate().isBefore(monday);
    }

    /** The earliest signing of the week at another club (lowest player id on a tie). */
    private String signingLine(Club own, LocalDate from) {
        if (game.getRegistrations() == null) {
            return null;
        }
        Registration best = null;
        for (Registration r : game.getRegistrations()) {
            if (r == null || r.getClub() == null || r.getPlayer() == null || r.getClub().equals(own.getId())
                    || !inWeek(r.getSigned(), from) || game.getClubById(r.getClub()) == null
                    || playerName(r.getPlayer()) == null) {
                continue;
            }
            if (best == null || r.getSigned().isBefore(best.getSigned())
                    || r.getSigned().equals(best.getSigned()) && r.getPlayer() < best.getPlayer()) {
                best = r;
            }
        }
        return best == null ? null : t("paper_else_signing", clubName(best.getClub()), playerName(best.getPlayer()));
    }

    private String playerName(Long playerId) {
        for (Club c : game.getAllClubs()) {
            for (Player p : c.getPlayers()) {
                if (p != null && p.getPerson() != null && p.getId() != null && p.getId().equals(playerId)) {
                    Person person = p.getPerson();
                    return person.getLastname() != null ? person.getLastname() : person.getName();
                }
            }
        }
        return null;
    }

    /** The meeting outcome of the week at another club (lowest club id on a tie). */
    private String meetingLine(Club own, LocalDate from) {
        if (game.getAnnualMeetings() == null) {
            return null;
        }
        AnnualMeetingRecord pick = null;
        String key = null;
        for (AnnualMeetingRecord r : game.getAnnualMeetings()) {
            if (r == null || r.getClubId() == null || r.getClubId().equals(own.getId()) || !inWeek(r.getHeld(), from)
                    || game.getClubById(r.getClubId()) == null) {
                continue;
            }
            String k = AnnualMeetingRecord.VOTE_OUT.equals(r.getVote()) ? "paper_else_out"
                    : AnnualMeetingRecord.VOTE_ELECTED.equals(r.getVote()) ? "paper_else_elected"
                            : r.getSecretaryId() != null && !r.isReengaged() ? "paper_else_dismissed" : null;
            if (k != null && (pick == null || r.getClubId() < pick.getClubId())) {
                pick = r;
                key = k;
            }
        }
        return pick == null ? null : t(key, clubName(pick.getClubId()));
    }

    /** The widest League result of the week between two other clubs, the first on a tie. */
    private String otherResult(Club own, List<Match> week, List<MatchFacts> facts) {
        MatchFacts pick = null;
        int margin = -1;
        for (int i = 0; i < week.size(); i++) {
            Match m = week.get(i);
            if (m.getMatchType() != Match.LEAGUE_MATCH || own.getId().equals(m.getHomeClubId())
                    || own.getId().equals(m.getAwayClubId())) {
                continue;
            }
            MatchFacts f = facts.get(i);
            int d = Math.abs(f.homeGoals() - f.awayGoals());
            if (d > margin) {
                margin = d;
                pick = f;
            }
        }
        return pick == null ? null
                : t("paper_else_result", pick.home(), pick.away(), pick.homeGoals(), pick.awayGoals());
    }

    private String clubName(Long id) {
        Club c = id != null ? game.getClubById(id) : null;
        return c != null ? c.getName() : "";
    }

    // --------------------------------------------------------------------------------------------- authority news

    /** The titles of the AUTHORITY messages that reached the inbox in the week (the circulars are not repeated). */
    private void authority(StringBuilder out, LocalDate from) {
        if (game.getAllMessages() == null) {
            return;
        }
        List<String> titles = new ArrayList<>();
        for (Message m : game.getAllMessages()) {
            if (m != null && m.getCategory() == MessageCategory.AUTHORITY && m.getTitle() != null
                    && !Boolean.TRUE.equals(m.getIsDeleted()) && m.getMessageTime() != null) {
                LocalDateTime t = m.getMessageTime();
                if (!t.toLocalDate().isBefore(from) && !t.toLocalDate().isAfter(monday)) {
                    titles.add(m.getTitle());
                }
            }
        }
        if (titles.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_authority");
        for (String t : titles) {
            out.append(t("paper_authority_row", t)).append('\n');
        }
    }

    // --------------------------------------------------------------------------------------------------- wording

    private void section(StringBuilder out, String key, Object... args) {
        out.append(HEADING).append(t(key, args)).append('\n');
    }

    /** "Monday 10 September 1888" */
    private String dateLine(LocalDate d) {
        String weekday = t("report_weekday_" + d.getDayOfWeek().getValue());
        String day = t("msg_date", d.getDayOfMonth(), t("msg_month_" + MONTHS[d.getMonthValue() - 1]),
                d.getYear());
        return weekday + " " + day;
    }

    private String t(String key) {
        return text.apply(key);
    }

    private String t(String key, Object... args) {
        String result = text.apply(key);
        for (int i = 0; i < args.length; i++) {
            result = result.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return result;
    }
}
