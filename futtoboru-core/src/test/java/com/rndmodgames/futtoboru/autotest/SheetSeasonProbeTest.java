package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * SHEET-SEASON (D31): where a hands-off player's club falls behind its AI self over a full season. The same world and
 * seed is played twice: the club is the player's (nothing touched, letters read), then another club is and this one is an
 * AI club. At the end of each month one {@code PROBE} line a run gives its League place and what could part the two:
 * squad size, hurt men, mean condition and fatigue, the mean ability of its best eleven, money. The first month and column that
 * part name the cause. Advisory: a gap never fails it, only a broken career does. Jenkins long tier only, never
 * locally; {@code python tools/ci_results.py show --tier long} prints the lines. {@code -Dsheet.probe.days=5} (a
 * local check that the probe itself works) stops each run after that many days.
 */
@Tag("long")
class SheetSeasonProbeTest {

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void kilmarnock1965() {
        both("1965-66", "scotland", List.of("scotland"), "kilmarnock", "hibernian", "scotland",
                LocalDate.of(1965, 8, 1), LocalDate.of(1966, 5, 15));
    }

    @Test
    void racing1967() {
        both("1967", "argentina", List.of("argentina"), "racing-club-avellaneda", "boca-juniors", "argentina",
                LocalDate.of(1967, 1, 1), LocalDate.of(1967, 12, 20));
    }

    private static void both(String season, String country, List<String> countries, String club, String otherClub,
            String otherCountry, LocalDate from, LocalDate last) {
        List<String> problems = new ArrayList<>();
        problems.addAll(run("hands-off", club, Career1965.start(season, country, club, countries, true), from, last));
        problems.addAll(run("as AI", club, Career1965.start(season, otherCountry, otherClub, countries, true), from, last));
        assertTrue(problems.isEmpty(), problems.toString());
    }

    private static List<String> run(String who, String clubId, Career1965 career, LocalDate from, LocalDate last) {
        LocalDate end = last;
        Integer days = Integer.getInteger("sheet.probe.days");
        if (days != null) {
            end = career.today().plusDays(days);
        }
        Club club = DatabaseLoader.getInstance().getClubByDataId(clubId);
        line(who, career, club, from);
        while (career.problems.isEmpty() && career.today().isBefore(end)) {
            LocalDate month = career.today().withDayOfMonth(career.today().lengthOfMonth());
            career.playTo(month.isAfter(end) ? end : month);
            line(who, career, club, from);
        }
        return career.problems;
    }

    private static void line(String who, Career1965 career, Club club, LocalDate from) {
        LocalDate day = career.today();
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        List<Player> men = new ArrayList<>(club.getPlayers());
        men.sort(Comparator.comparingDouble((Player p) -> -ContractTerms.ability(p)));
        double best = men.stream().limit(11).mapToDouble(ContractTerms::ability).average().orElse(0);
        long hurt = men.stream().filter(p -> p.getInjury() != null).count();
        System.out.println(String.format(Locale.ROOT, "PROBE %s %s %s: %s, men %d, hurt %d, condition %.1f, fatigue %.1f, "
                + "best XI %.3f, debt level %s, balance %s", club.getDataId(), who, day, place(career, club, from), men.size(), hurt,
                Training.meanCondition(club, rules), Fatigue.mean(club), best, BudgetManager.debtLevel(club),
                club.getClubBalance() == null ? "?" : club.getClubBalance().toBigInteger()));
    }

    /** its place from the League matches played since {@code from}: points (two a win), then goal difference */
    private static String place(Career1965 career, Club club, LocalDate from) {
        for (League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(career.game)) {
            if (league.getLeagueClubs() == null || !league.getLeagueClubs().contains(club)) {
                continue;
            }
            Map<Long, int[]> table = new HashMap<>(); // points, goal difference, played
            for (Club c : league.getLeagueClubs()) {
                int[] row = table.computeIfAbsent(c.getId(), k -> new int[3]);
                for (Match m : c.getPlayedMatches()) {
                    if (m.getMatchType() == null || m.getMatchType() != Match.LEAGUE_MATCH || m.getMatchDateTime() == null
                            || m.getMatchDateTime().toLocalDate().isBefore(from) || m.getHomeGoals() == null
                            || m.getAwayGoals() == null) {
                        continue;
                    }
                    int diff = (c.getId().equals(m.getHomeClubId()) ? 1 : -1) * (m.getHomeGoals() - m.getAwayGoals());
                    row[0] += diff > 0 ? 2 : diff == 0 ? 1 : 0;
                    row[1] += diff;
                    row[2]++;
                }
            }
            int[] mine = table.get(club.getId());
            long above = table.values().stream().filter(r -> r[0] > mine[0] || r[0] == mine[0] && r[1] > mine[1]).count();
            return String.format(Locale.ROOT, "place %d of %d (%d pts, %+d, %d played)", above + 1, table.size(), mine[0],
                    mine[1], mine[2]);
        }
        return "no league";
    }
}
