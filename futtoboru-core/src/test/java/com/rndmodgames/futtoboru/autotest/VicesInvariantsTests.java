package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.discipline.DisciplineCases;
import com.rndmodgames.futtoboru.engine.discipline.DrinkHabits;
import com.rndmodgames.futtoboru.engine.injuries.Constitution;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * VH-7a: bot invariants of the vices and health systems over seeded careers on the instant engine (two or three seasons each, so
 * the 1889-90 influenza is in): no runaway influenza, the league's drink habit and constitution stay near where they
 * began, drink offences and career-ending events stay bounded. Every band is a placeholder (D30) set from the measured
 * runs with room; the table goes to {@code target/vices-invariants.txt}.
 */
@Tag("slow")
class VicesInvariantsTests extends BaseTest {

    /** the largest share of one club's men abed with influenza on one day */
    static final double MAX_ILL_SHARE = 0.5;
    /** the league's mean habit stays within this band all run, and moves less than DRIFT from the start */
    static final double HABIT_LOW = 15;
    static final double HABIT_HIGH = 50;
    static final double HABIT_DRIFT = 12;
    /** drink offences per club per football year */
    static final double OFFENCES_MAX = 12;
    /** men released for drink per football year, whole league */
    static final int RELEASES_MAX = 12;
    /** mean constitution moves less than this over the run */
    static final double CONSTITUTION_DRIFT = 8;

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** What one run measured. */
    static final class Probe {
        double peakIll;
        String peakWhere = "";
        int illDaysOver;
        double habitStart = -1;
        double habitMin = 1000;
        double habitMax = -1;
        double habitEnd;
        double conStart = -1;
        double conEnd;
        int illAtSeasonEnd;
        int illAtRunEnd;
    }

    static double[] means(SaveGame g) {
        double h = 0;
        double c = 0;
        int n = 0;
        for (Club club : ContractManager.uniqueClubs(g)) {
            if (club.getPlayers() == null) {
                continue;
            }
            for (Player p : club.getPlayers()) {
                if (p != null && p.getId() != null) {
                    h += DrinkHabits.of(p);
                    c += Constitution.of(p);
                    n++;
                }
            }
        }
        return new double[] { n == 0 ? 0 : h / n, n == 0 ? 0 : c / n };
    }

    static int ill(Club club) {
        int n = 0;
        if (club.getPlayers() == null) {
            return 0;
        }
        for (Player p : club.getPlayers()) {
            PlayerInjury i = p != null ? p.getInjury() : null;
            if (i != null && i.getKindEnum() == InjuryKind.INFLUENZA) {
                n++;
            }
        }
        return n;
    }

    static void sample(GameplayRun run, Probe pr) {
        SaveGame g = run.bot.game();
        LocalDate day = run.bot.today();
        for (Club club : ContractManager.uniqueClubs(g)) {
            if (club.getPlayers() == null || club.getPlayers().isEmpty()) {
                continue;
            }
            double share = ill(club) / (double) club.getPlayers().size();
            if (share > pr.peakIll) {
                pr.peakIll = share;
                pr.peakWhere = club.getName() + " " + day;
            }
            if (share > MAX_ILL_SHARE) {
                pr.illDaysOver++;
            }
        }
        if (day.getDayOfMonth() == 1 || pr.habitStart < 0) {
            double[] m = means(g);
            if (pr.habitStart < 0) {
                pr.habitStart = m[0];
                pr.conStart = m[1];
            }
            pr.habitMin = Math.min(pr.habitMin, m[0]);
            pr.habitMax = Math.max(pr.habitMax, m[0]);
            pr.habitEnd = m[0];
            pr.conEnd = m[1];
        }
        if (day.getMonthValue() == 4 && day.getDayOfMonth() == 30) {
            for (Club club : ContractManager.uniqueClubs(g)) {
                pr.illAtSeasonEnd += ill(club);
            }
        }
    }

    @Test
    void vicesAndHealthStayBoundedOverSeededCareers() throws IOException {
        StringBuilder t = new StringBuilder();
        t.append(String.format(Locale.ROOT, "%-5s %-8s %-8s %-22s %-6s %-7s %-7s %-7s %-6s %-8s %-6s %s%n", "seed",
                "peakIll", "ill@Apr", "habit start/min/max/end", "con", "conEnd", "offc/cl", "AI/man", "rel", "answers",
                "ill@", "wall"));
        List<String> failures = new ArrayList<>();
        for (long seed : new long[] { 1888L, 1889L }) {
            Probe pr = new Probe();
            GameplayRun.Plan p = GameplayRun.Plan.of(seed);
            p.seasons = seed == 1888L ? 3 : 2;
            p.afterDay = r -> sample(r, pr);
            GameplayRun run = GameplayRun.play(p);
            SaveGame g = run.bot.game();
            for (Club c : ContractManager.uniqueClubs(g)) {
                pr.illAtRunEnd += ill(c);
            }
            int clubs = ContractManager.uniqueClubs(g).size();
            Map<Integer, Integer> byYear = new TreeMap<>();
            Map<Integer, Integer> releases = new TreeMap<>();
            Map<String, Integer> answers = new TreeMap<>();
            int aiDrink = 0;
            int drink = 0;
            for (DisciplineCase c : g.getDisciplineCases()) {
                if (!DisciplineCases.DRINK.equals(c.getKind()) || c.getOffenceDate() == null) {
                    continue;
                }
                int y = CommitteeManager.footballYear(c.getOffenceDate());
                byYear.merge(y, 1, Integer::sum);
                drink++;
                Club club = g.getClubById(c.getClubId());
                if (club != null && !TeamSheets.isManaged(club, g)) {
                    aiDrink++;
                    answers.merge(String.valueOf(c.getAnswer()), 1, Integer::sum);
                }
                if ("RELEASE".equals(c.getAnswer())) {
                    releases.merge(y, 1, Integer::sum);
                }
            }
            int maxRel = releases.values().stream().mapToInt(Integer::intValue).max().orElse(0);
            double maxPerClub = byYear.values().stream().mapToInt(Integer::intValue).max().orElse(0) / (double) clubs;
            t.append(String.format(Locale.ROOT, "%-5d %-8.2f %-8d %-22s %-6.1f %-7.1f %-7.1f %-7d %-6d %-8s %-6d %ds%n",
                    seed, pr.peakIll, pr.illAtSeasonEnd,
                    String.format(Locale.ROOT, "%.1f/%.1f/%.1f/%.1f", pr.habitStart, pr.habitMin, pr.habitMax,
                            pr.habitEnd),
                    pr.conStart, pr.conEnd, maxPerClub, aiDrink, maxRel, answers, pr.illAtRunEnd, run.millis / 1000));
            t.append("      peak at ").append(pr.peakWhere).append("; drink cases by football year ").append(byYear)
                    .append(", releases ").append(releases).append(", total ").append(drink).append(", clubs ")
                    .append(clubs).append("\n");
            if (pr.illDaysOver > 0) {
                failures.add("seed " + seed + ": influenza over " + MAX_ILL_SHARE + " of a club on " + pr.illDaysOver
                        + " club-days, peak " + pr.peakIll + " at " + pr.peakWhere);
            }
            if (pr.illAtSeasonEnd > 0 || pr.illAtRunEnd > 0) {
                failures.add("seed " + seed + ": influenza has not ended (" + pr.illAtSeasonEnd + " abed at 30 April, "
                        + pr.illAtRunEnd + " at the end)");
            }
            if (pr.habitMin < HABIT_LOW || pr.habitMax > HABIT_HIGH
                    || Math.abs(pr.habitEnd - pr.habitStart) > HABIT_DRIFT) {
                failures.add("seed " + seed + ": mean drink habit left its band: " + pr.habitStart + " / " + pr.habitMin
                        + " / " + pr.habitMax + " / " + pr.habitEnd);
            }
            if (maxPerClub > OFFENCES_MAX) {
                failures.add("seed " + seed + ": " + maxPerClub + " drink offences per club in a year");
            }
            if (maxRel > RELEASES_MAX) {
                failures.add("seed " + seed + ": " + maxRel + " men released for drink in a year");
            }
            if (Math.abs(pr.conEnd - pr.conStart) > CONSTITUTION_DRIFT) {
                failures.add("seed " + seed + ": mean constitution moved " + pr.conStart + " -> " + pr.conEnd);
            }
        }
        Path out = Paths.get("target", "vices-invariants.txt");
        Files.createDirectories(out.getParent());
        Files.writeString(out, t.toString(), StandardCharsets.UTF_8);
        assertTrue(failures.isEmpty(), String.join("; ", failures) + "\n" + t);
    }
}
