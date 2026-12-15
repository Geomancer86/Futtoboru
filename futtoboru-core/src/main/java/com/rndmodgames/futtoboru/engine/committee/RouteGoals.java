package com.rndmodgames.futtoboru.engine.committee;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.RouteGoalState;
import com.rndmodgames.futtoboru.data.StageAimState;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.engine.cup.RouteGoal;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG67-10 (D85, D80): the board's route objective, "reach the Nacional". When the board sets its expectations it reads
 * the qualification graph ({@link RouteGoal#pick}) for the way its club can reach a higher competition, and says which
 * edge and why. When the target's entry is made ({@link #settle}) the club has qualified or missed: the board reacts
 * (confidence, a word with stars, an inbox letter for the player, a line in the paper). AI clubs hold the same objective
 * and the same judgement (D31). No country or year is named: the rows decide it all.
 */
public final class RouteGoals {

    public static final String MSG_ROUTE = "COMMITTEE_ROUTE";
    public static final String QUALIFIED = "qualified";
    public static final String MISSED = "missed";

    /** confidence moved when the club qualifies / misses (placeholder, D30) */
    static final int QUALIFIED_DELTA = 6;
    static final int MISSED_DELTA = -4;

    private RouteGoals() {
    }

    // ------------------------------------------------------------------------------------------ the objective

    /** Sets (or clears) the club's objective for {@code year}; call after the target place is set. */
    public static void assign(SaveGame game, Club club, ClubCommittee c, int year) {
        assign(game, club, c, year, Qualification.rulesAt(year));
    }

    static void assign(SaveGame game, Club club, ClubCommittee c, int year, List<Qualification.Rule> rules) {
        League league = CommitteeManager.leagueOf(game, club);
        String leagueId = league != null ? com.rndmodgames.futtoboru.engine.season.Leagues.declaredIdOf(game, league) : null;
        java.util.Set<String> entered = RouteGoal.enteredBy(rules, club.getDataId());
        com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Split split = leagueId != null
                ? com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.split(leagueId, year) : null;
        if (split != null) {
            entered.add(split.first()); // a split year's league is played as its first competition (the Metropolitano)
        }
        entered.addAll(earnedBefore(game, rules, club, year));
        RouteGoal.Goal g = rules.isEmpty() || club.getDataId() == null ? null
                : RouteGoal.pick(rules, club.getDataId(), leagueId, entered, c.getTargetPosition());
        RouteGoalState s = g == null ? null : state(g, year);
        if (s != null) {
            s.waits = waitsForFinal(game, club, g, year);
        }
        c.setRoute(s);
    }

    /**
     * ARG67-26: true when the club is the champion who waits for the final of the mini-tournament the goal reads: its
     * objective is to win that final, not to qualify for the tournament.
     */
    public static boolean waitsForFinal(SaveGame game, Club club, RouteGoal.Goal g, int year) {
        if (!Qualification.PLAYOFF.equals(g.source()) || g.via() == null || club == null || club.getId() == null) {
            return false;
        }
        com.rndmodgames.futtoboru.engine.cup.MiniTournament m = com.rndmodgames.futtoboru.engine.cup.MiniTournament
                .at(g.via(), year);
        if (m == null || !m.previousChampion()) {
            return false;
        }
        return club.getId().equals(com.rndmodgames.futtoboru.engine.season.LeagueMiniTournaments.waiting(game, m, year));
    }

    /**
     * ARG67-22: the targets the club has already earned at the season's start by a place in its league's season before
     * ({@code LEAGUE_PLACE} edges with season {@link Qualification#PREVIOUS}: that table is played), so its objective
     * is what the target leads to (the Liga Mendocina's 1966 champion plays the Regional 1967: win its group).
     */
    static java.util.Set<String> earnedBefore(SaveGame game, List<Qualification.Rule> rules, Club club, int year) {
        java.util.Set<String> out = new java.util.HashSet<>();
        if (game == null || club == null || club.getId() == null) {
            return out;
        }
        for (Qualification.Rule r : rules) {
            List<Qualification.Edge> previous = new ArrayList<>();
            for (Qualification.Edge e : r.edges(Qualification.LEAGUE_PLACE)) {
                if (Qualification.PREVIOUS.equals(e.season())) {
                    previous.add(e);
                }
            }
            if (previous.isEmpty()) {
                continue;
            }
            Qualification.Rule only = new Qualification.Rule(r.to(), r.from(), r.until(), r.qualificationDay(), previous,
                    r.constraints(), r.excludeIfIn(), r.fallback(), null, r.closed());
            if (Qualification.resolve(only, new com.rndmodgames.futtoboru.engine.cup.QualificationWorld(game, null, null,
                    null, null), year, id -> true, 0).picks().containsKey(club.getId())) {
                out.add(r.to());
            }
        }
        return out;
    }

    static RouteGoalState state(RouteGoal.Goal g, int year) {
        RouteGoalState s = new RouteGoalState();
        s.year = year;
        s.target = g.target();
        s.source = g.source();
        s.via = g.via();
        s.place = g.place();
        s.perSection = g.perSection();
        s.stage = g.stage();
        return s;
    }

    /** The objective's line and its why line (empty: no objective), in the bundle's words. */
    public static List<String> lines(SaveGame game, ClubCommittee c) {
        List<String> out = new ArrayList<>();
        RouteGoalState s = c != null ? c.getRoute() : null;
        if (c != null && c.getStageAim() != null) {
            out.add(stageAimText(game, c.getStageAim()));
        }
        if (s == null) {
            return out;
        }
        out.add(goalText(game, s));
        out.add(LanguageModLoader.format("route_goal_why", name(game, s.target), s.year));
        if (s.result != null) {
            out.add(resultText(game, s));
        }
        return out;
    }

    /**
     * ARG67-24: the history lines of the rows that name the club by a story (the year's real route: "In 1969 the Cordoba
     * place went to Talleres after a play-off with Sportivo Belgrano"), empty when no row does. Read from the rows only.
     */
    public static List<String> storyLines(Club club, int year) {
        List<String> out = new ArrayList<>();
        if (club == null || club.getDataId() == null) {
            return out;
        }
        for (String key : Qualification.stories(Qualification.rulesAt(year), club.getDataId())) {
            out.add(LanguageModLoader.format(key));
        }
        return out;
    }

    /**
     * FIX-ARGREV-07 (D31, D80): the route line of a club with no objective of its own whose league sends clubs on by
     * name (an interior club: the Liga Cordobesa's entrants to the Torneo Regional, whose group winners play the
     * Nacional): where the league's road goes and who takes it this season. Read from the season's rows only: the
     * rows naming a club of the club's league by an invitation, and the row that reads that competition onward. Empty
     * when the club has an objective, plays in no league, or no row names its league's clubs.
     */
    public static List<String> feederLines(SaveGame game, Club club, ClubCommittee c, int year) {
        return feederLines(game, club, c, Qualification.rulesAt(year));
    }

    static List<String> feederLines(SaveGame game, Club club, ClubCommittee c, List<Qualification.Rule> rules) {
        List<String> out = new ArrayList<>();
        League league = club != null ? CommitteeManager.leagueOf(game, club) : null;
        if (league == null || league.getLeagueClubs() == null || (c != null && c.getRoute() != null)
                || club.getDataId() == null) {
            return out;
        }
        java.util.Set<String> members = new java.util.HashSet<>();
        for (Club m : league.getLeagueClubs()) {
            if (m != null && m.getDataId() != null && !m.getDataId().equals(club.getDataId())) {
                members.add(m.getDataId());
            }
        }
        String leagueId = Leagues.declaredIdOf(game, league);
        for (Qualification.Rule r : rules) {
            String place = placeLine(game, league, leagueId, r, rules);
            if (place != null) {
                out.add(place);
                return out;
            }
            List<String> sent = new ArrayList<>();
            boolean us = false;
            for (Qualification.Edge e : r.edges()) {
                boolean named = Qualification.INVITATION.equals(e.source())
                        || Qualification.NOMINEE.equals(e.source());
                us |= named && e.clubs() != null && e.clubs().contains(club.getDataId());
                for (String id : named && e.clubs() != null ? e.clubs() : List.<String>of()) {
                    if (members.contains(id) && !sent.contains(id)) {
                        sent.add(id);
                    }
                }
            }
            if (sent.isEmpty() || us) {
                continue; // the club is entered itself: its own objective speaks for it
            }
            List<String> names = new ArrayList<>();
            for (String id : sent) {
                Club m = clubOf(league, id);
                names.add(m != null && m.getName() != null ? m.getName() : id);
            }
            String onward = null;
            for (Qualification.Rule next : rules) {
                for (Qualification.Edge e : next.edges()) {
                    if (r.to().equals(e.competition()) && !next.to().equals(r.to())) {
                        onward = next.to();
                    }
                }
            }
            if (onward == null) {
                continue; // an invitation that leads nowhere further (a city's place in a fairs cup) is no road
            }
            out.add(LanguageModLoader.format("route_feeder", league.getName(), name(game, r.to()),
                    name(game, onward), String.join(", ", names)));
            out.add(LanguageModLoader.format("route_feeder_not_us", club.getName(), name(game, r.to())));
            return out;
        }
        return out;
    }

    /**
     * ARG67-22: the line of a row whose place edge reads the league's table (its champion enters the row's target), or
     * null; with the competition the target feeds, if a row reads it.
     */
    private static String placeLine(SaveGame game, League league, String leagueId, Qualification.Rule r,
            List<Qualification.Rule> rules) {
        if (leagueId == null) {
            return null;
        }
        for (Qualification.Edge e : r.edges(Qualification.LEAGUE_PLACE)) {
            if (!leagueId.equals(e.competition()) || e.places() == null || e.places().isEmpty()) {
                continue;
            }
            int worst = 0;
            for (int p : e.places()) {
                worst = Math.max(worst, p);
            }
            String key = (Qualification.PREVIOUS.equals(e.season()) ? "route_feeder_place_previous"
                    : "route_feeder_place") + (worst <= 1 ? "" : "_top");
            String line = LanguageModLoader.format(key, league.getName(), name(game, r.to()), worst);
            String onward = onward(r, rules);
            return onward == null ? line
                    : line + " " + LanguageModLoader.format("route_feeder_onward", name(game, r.to()), name(game, onward));
        }
        return null;
    }

    /** the competition a row's target feeds (another row reads it), or null */
    private static String onward(Qualification.Rule r, List<Qualification.Rule> rules) {
        String onward = null;
        for (Qualification.Rule next : rules) {
            for (Qualification.Edge e : next.edges()) {
                if (r.to().equals(e.competition()) && !next.to().equals(r.to())) {
                    onward = next.to();
                }
            }
        }
        return onward;
    }

    private static Club clubOf(League league, String dataId) {
        for (Club m : league.getLeagueClubs()) {
            if (m != null && dataId.equals(m.getDataId())) {
                return m;
            }
        }
        return null;
    }

    static String goalText(SaveGame game, RouteGoalState s) {
        String target = name(game, s.target);
        String via = s.via != null ? name(game, s.via) : "";
        String key;
        if (Qualification.STAGE.equals(s.source)) {
            key = Qualification.GROUP_WINNERS.equals(s.stage)
                    ? com.rndmodgames.futtoboru.engine.season.RegionalBracket.at(s.via, s.year) != null
                            ? "route_goal_bracket" // ARG67-28: a staged knockout has no groups
                            : (com.rndmodgames.futtoboru.engine.season.SplitYear.groupsDrawn(game, s.via, s.year)
                                    ? "route_goal_group" : "route_goal_group_pending") // ARG68-01: no group before the draw
                    : "route_goal_stage";
        } else if (Qualification.PLAYOFF.equals(s.source)) {
            com.rndmodgames.futtoboru.engine.cup.MiniTournament m = s.via != null
                    ? com.rndmodgames.futtoboru.engine.cup.MiniTournament.at(s.via, s.year) : null;
            if (m != null) { // ARG67-23: the league's mini-tournament, then its final against the champion
                if (s.waits) { // ARG67-26: the champion who waits plays the final only
                    return LanguageModLoader.format("route_goal_mini_champion", target, via);
                }
                return miniText(game, target, via, m);
            }
            key = "route_goal_playoff";
        } else if (s.place <= 1) {
            key = "route_goal_win";
        } else {
            key = s.perSection ? "route_goal_zone" : "route_goal_top";
        }
        return LanguageModLoader.format(key, target, via, Qualification.STAGE.equals(s.source) ? s.stage : s.place);
    }

    /**
     * ARG67-23: the road through a league's mini-tournament: "Reach the {target}: finish in the top four of the {league}
     * at mid-season to play the {mini}; its winner meets last season's champion for the {target} place."
     */
    public static String miniText(SaveGame game, String target, String via,
            com.rndmodgames.futtoboru.engine.cup.MiniTournament m) {
        return LanguageModLoader.format(m.midSeason() ? "route_goal_mini" : "route_goal_mini_final", target, via,
                countWord(m.places()), name(game, m.league()), LanguageModLoader.format(
                        m.previousChampion() ? "mini_champion_previous" : "mini_champion_current"));
    }

    /** ARG67-23: a small count in words ("four"); the digits past the bundle's words */
    public static String countWord(int n) {
        switch (n) {
        case 2:
            return LanguageModLoader.format("mini_count_2");
        case 3:
            return LanguageModLoader.format("mini_count_3");
        case 4:
            return LanguageModLoader.format("mini_count_4");
        case 5:
            return LanguageModLoader.format("mini_count_5");
        case 6:
            return LanguageModLoader.format("mini_count_6");
        default:
            return String.valueOf(n);
        }
    }

    /** The outcome as a word with stars (D46): "Delighted ★★★★★ ...". */
    static String resultText(SaveGame game, RouteGoalState s) {
        boolean ok = QUALIFIED.equals(s.result);
        return LanguageModLoader.format(ok ? "route_result_qualified" : "route_result_missed",
                stars(ok ? 5 : 2), name(game, s.target));
    }

    static String stars(int n) {
        return "★".repeat(n) + "☆".repeat(5 - n);
    }

    // ------------------------------------------------------------------------------------------ the outcome

    /**
     * The target's entry has been made: every club whose objective is for this target and year is settled by the
     * pick the entry holds (the club's edge) or by its absence.
     */
    public static void settle(SaveGame game, String target, int year, Map<Long, Qualification.Edge> picks,
            LocalDateTime on) {
        if (game == null || target == null || game.getAllClubs() == null) {
            return;
        }
        for (Club club : game.getAllClubs()) {
            RouteGoalState s = club != null && club.getCommittee() != null ? club.getCommittee().getRoute() : null;
            if (s == null || s.result != null || s.year != year || !target.equals(s.target) || club.getId() == null) {
                continue;
            }
            Qualification.Edge e = picks.get(club.getId());
            s.result = e != null ? QUALIFIED : MISSED;
            s.resultSource = e != null ? e.source() : null;
            s.resultOn = on.toLocalDate();
        }
    }

    /** ARG67-10b: {@link #settle} for a resolved qualification row, dated by the game's day. */
    public static void settle(SaveGame game, Qualification.Rule rule, int year, Map<Long, Qualification.Edge> picks) {
        if (game == null || rule == null) {
            return;
        }
        settle(game, rule.to(), year, picks, game.getGameDate() != null ? game.getGameDate() : LocalDate.of(year, 1, 1).atStartOfDay()); // SEASON-WINDOW-OK: a calendar year, not a season
    }

    /**
     * ARG67-10b: the season turned: an objective of an earlier year still unsettled never saw its target open with the
     * club in it, so it is missed (no dangling objectives); the board reacts as for any settled one.
     */
    public static void closeSeason(SaveGame game, Club club, ClubCommittee c, int year, LocalDateTime today, boolean ours,
            MessageManager messages) {
        RouteGoalState s = c.getRoute();
        if (s == null || s.result != null || s.year >= year) {
            return;
        }
        s.result = MISSED;
        s.resultOn = today.toLocalDate();
        daily(game, club, c, today, ours, messages);
    }

    /** Each day: the board reacts to a settled objective once (confidence, and a letter for the player). */
    public static void daily(SaveGame game, Club club, ClubCommittee c, LocalDateTime today, boolean ours,
            MessageManager messages) {
        RouteGoalState s = c.getRoute();
        if (s == null || s.result == null || s.announced) {
            return;
        }
        s.announced = true;
        c.setConfidence(Math.max(0, Math.min(100,
                c.getConfidence() + (QUALIFIED.equals(s.result) ? QUALIFIED_DELTA : MISSED_DELTA))));
        if (ours && messages != null) {
            messages.deliverMessage(CommitteeManager.letter(game, club, c, MSG_ROUTE, today, "msg_route_title",
                    "msg_route_text", name(game, s.target), resultText(game, s)));
        }
    }

    // ------------------------------------------------------------------------------------------ the stage

    /** confidence moved by a stage's verdict, delighted / pleased / disappointed / displeased (placeholder, D30) */
    static final int[] STAGE_DELTA = { 5, 3, -3, -5 };

    /** The stage aim's line: "At the Nacional the board wants a place in the top 8 of 16." */
    static String stageAimText(SaveGame game, StageAimState a) {
        String line = LanguageModLoader.format("stage_aim_line", name(game, a.stage), a.place, a.size);
        return a.result == null ? line : line + " " + stageResultText(a);
    }

    /** the place judged: 0 delighted (top half of the aim), 1 pleased (met), 2 disappointed (just out), 3 displeased */
    static int stageVerdict(StageAimState a) {
        if (a.finalPlace <= Math.max(1, a.place / 2)) {
            return 0;
        }
        if (a.finalPlace <= a.place) {
            return 1;
        }
        return a.finalPlace <= a.place + Math.max(1, (a.size - a.place) / 2) ? 2 : 3;
    }

    /** the verdict as a word with stars (D46) */
    static String stageResultText(StageAimState a) {
        int v = stageVerdict(a);
        String key = v == 0 ? "stage_verdict_0" : v == 1 ? "stage_verdict_1" : v == 2 ? "stage_verdict_2" : "stage_verdict_3";
        return LanguageModLoader.format(key, stars(new int[] { 5, 4, 2, 1 }[v]),
                a.finalPlace, a.size);
    }

    /**
     * NAC67-26 (D31): a split-year stage has opened with {@code clubs} in it. A club whose route objective was this
     * stage has qualified (met, whatever the entry's pick said); every club in it now holds the board's stage aim, the
     * top half of the table (placeholder, D30), the AI clubs the same as the player's (D31).
     */
    public static void stageOpened(SaveGame game, String stageId, int year, List<Long> clubs, LocalDateTime on) {
        stageOpened(game, stageId, year, clubs, on, Math.max(1, clubs == null ? 1 : clubs.size() / 2));
    }

    /**
     * ARG68-12: the same with the worst place the board accepts given by the stage's own rule (a Reclasificatorio's
     * seats: a place among them keeps the club up or takes it up).
     */
    public static void stageOpened(SaveGame game, String stageId, int year, List<Long> clubs, LocalDateTime on,
            int aimPlace) {
        if (game == null || stageId == null || clubs == null || on == null) {
            return;
        }
        for (Long id : clubs) {
            Club club = id != null ? game.getClubById(id) : null;
            ClubCommittee c = club != null ? club.getCommittee() : null;
            if (c == null) {
                continue;
            }
            RouteGoalState s = c.getRoute();
            if (s != null && s.result == null && s.year == year && stageId.equals(s.target)) {
                s.result = QUALIFIED;
                s.resultOn = on.toLocalDate();
            }
            StageAimState a = new StageAimState();
            a.stage = stageId;
            a.year = year;
            a.size = clubs.size();
            a.place = Math.max(1, Math.min(aimPlace, clubs.size()));
            c.setStageAim(a);
        }
    }

    /**
     * ARG68-12: the verdict line of the club's judged stage aim ("... disappointed, 8th of 10"), or "" when the club
     * holds no judged aim for that stage and year.
     */
    public static String stageVerdictLine(Club club, String stageId, int year) {
        StageAimState a = club != null && club.getCommittee() != null ? club.getCommittee().getStageAim() : null;
        if (a == null || a.result == null || a.year != year || !a.stage.equals(stageId)) {
            return "";
        }
        return LanguageModLoader.format("fix_arg68c_stage_verdict", a.place, a.size, stageResultText(a));
    }

    /**
     * NAC67-29 (D31): the stage has ended with {@code places} its clubs in final order: each club holding its aim is
     * judged by its place (confidence, a verdict), and the player's club gets the board's letter with its place,
     * points, the verdict and, where {@code route} has a line, the road to next season.
     */
    public static void stageEnded(SaveGame game, String stageId, int year, List<com.rndmodgames.futtoboru.data.LeagueStandingRow> rows,
            LocalDateTime on, MessageManager messages, java.util.function.Function<Club, String> route) {
        if (game == null || stageId == null || rows == null) {
            return;
        }
        for (com.rndmodgames.futtoboru.data.LeagueStandingRow r : rows) {
            Club club = r.getClubId() != null ? game.getClubById(r.getClubId()) : null;
            ClubCommittee c = club != null ? club.getCommittee() : null;
            StageAimState a = c != null ? c.getStageAim() : null;
            if (a == null || a.result != null || a.year != year || !stageId.equals(a.stage)) {
                continue;
            }
            a.finalPlace = r.getPosition() != null ? r.getPosition() : rows.indexOf(r) + 1;
            a.result = a.finalPlace <= a.place ? "met" : MISSED;
            c.setConfidence(Math.max(0, Math.min(100, c.getConfidence() + STAGE_DELTA[stageVerdict(a)])));
            if (club == game.getCurrentClub() && messages != null) {
                String extra = route != null ? route.apply(club) : null;
                Message m = CommitteeManager.letter(game, club, c, MSG_ROUTE, on, "msg_stage_verdict_title",
                        "msg_stage_verdict_text", name(game, stageId), r.getPoints(), stageResultText(a),
                        extra != null && !extra.isBlank() ? "\n\n" + extra : "");
                m.setTitle(LanguageModLoader.format("msg_stage_verdict_title", name(game, stageId), year));
                messages.deliverMessage(m);
            }
        }
    }

    // ------------------------------------------------------------------------------------------ the paper

    /** The paper's lines for the clubs settled in [from, to): the player's club first, then by id; at most 8. */
    public static List<String> weekLines(SaveGame game, LocalDate from, LocalDate to, Function<String, String> text) {
        List<String> out = new ArrayList<>();
        if (game == null || game.getAllClubs() == null) {
            return out;
        }
        List<Club> clubs = new ArrayList<>(game.getAllClubs());
        clubs.sort((a, b) -> {
            boolean x = a == game.getCurrentClub();
            boolean y = b == game.getCurrentClub();
            return x != y ? (x ? -1 : 1) : Long.compare(a.getId() != null ? a.getId() : 0, b.getId() != null ? b.getId() : 0);
        });
        for (Club club : clubs) {
            RouteGoalState s = club != null && club.getCommittee() != null ? club.getCommittee().getRoute() : null;
            if (s == null || s.result == null || s.resultOn == null || s.resultOn.isBefore(from)
                    || !s.resultOn.isBefore(to) || out.size() >= 8) {
                continue;
            }
            String line = text.apply(QUALIFIED.equals(s.result) ? "paper_route_qualified" : "paper_route_missed");
            out.add(line.replace("{0}", club.getName()).replace("{1}", name(game, s.target)));
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------ helpers

    /** a competition's name in this save (league or cup), else its data id */
    static String name(SaveGame game, String dataId) {
        if (dataId == null) {
            return "";
        }
        League l = Leagues.byDataId(game, dataId);
        if (l != null && l.getName() != null) {
            return l.getName();
        }
        for (List<Competition> list : java.util.Arrays.asList(game.getAllCups(), game.getAllLeagues())) {
            for (Competition c : list != null ? list : List.<Competition>of()) {
                if (c != null && dataId.equals(c.getDataId()) && c.getName() != null) {
                    return c.getName();
                }
            }
        }
        // FIX-ARGREV-07: a competition the save does not hold yet (the Torneo Regional) goes by its record's name
        com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance();
        Competition data = db != null ? db.getCompetitionByDataId(dataId) : null;
        return data != null && data.getName() != null ? data.getName() : dataId;
    }
}
