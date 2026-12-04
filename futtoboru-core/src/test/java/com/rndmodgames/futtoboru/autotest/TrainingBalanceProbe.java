package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * TR-6a balance probe (a report first): one seeded 1888-89 season on the instant result for each {@link
 * PlayerBot.TrainingStyle}, the same seed and club, reporting the club's league points, injuries, mean fatigue (a
 * Monday sample) and what it spent on training. Written to {@code target/training-balance.txt}. The bounds are
 * placeholders (D30): no plan may win on every axis (the most points with the fewest injuries, the lowest fatigue and
 * the smallest spend at once), and every plan must play its season. Seed and club: {@code -Dautotest.seed=1888
 * -Dautotest.club=preston-north-end}.
 */
@Tag("slow")
class TrainingBalanceProbe extends BaseTest {

    /** the purse every variant keeps (a patron tops the balance up each Monday), so a week away is affordable to all */
    private static final double PURSE = Double.parseDouble(System.getProperty("autotest.purse", "400"));

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** One variant's season. */
    record Row(PlayerBot.TrainingStyle style, int points, int played, int injuries, double fatigue, double condition,
            double spentPounds, int weeksAway, String tries) {
    }

    private static Row season(PlayerBot.TrainingStyle style, long seed, String club) {
        GameplayRun.Plan p = GameplayRun.Plan.of(seed);
        p.strategy.clubDataId = club;
        p.strategy.training = style;
        p.seasons = 1;
        Club[] mine = new Club[1];
        Set<String> hurt = new HashSet<>();
        double[] sums = new double[3]; // fatigue, condition, samples
        p.afterDay = run -> {
            if (mine[0] == null) {
                mine[0] = run.bot.game().getCurrentClub();
            }
            Club c = mine[0];
            for (Player pl : c.getPlayers()) {
                if (pl.getInjury() != null) {
                    hurt.add(pl.getId() + "@" + pl.getInjury().getSince());
                }
            }
            LocalDate day = run.bot.today();
            if (PURSE > 0 && day.getDayOfWeek() == DayOfWeek.MONDAY && c.getClubBalance().doubleValue() < PURSE) {
                c.setClubBalance(java.math.BigDecimal.valueOf(PURSE)); // a patron keeps the purse so the choice is the plan's
            }
            if (day.getDayOfWeek() == DayOfWeek.MONDAY && day.getMonthValue() != 7 && day.getMonthValue() != 8) {
                sums[0] += Fatigue.mean(c);
                sums[1] += Training.meanCondition(c, run.bot.engine().trainingContext().rules());
                sums[2]++;
            }
        };
        GameplayRun run = GameplayRun.play(p);
        Club c = mine[0];
        int points = 0;
        int played = 0;
        for (Match m : c.getPlayedMatches()) {
            if (m.getMatchType() == null || m.getMatchType() != Match.LEAGUE_MATCH || m.getMatchDateTime() == null
                    || m.getMatchDateTime().toLocalDate().isBefore(LocalDate.of(1888, 7, 1))
                    || m.getMatchDateTime().toLocalDate().isAfter(LocalDate.of(1889, 6, 30))) {
                continue;
            }
            boolean home = c.getId().equals(m.getHomeClubId());
            int mine1 = home ? m.getHomeGoals() : m.getAwayGoals();
            int theirs = home ? m.getAwayGoals() : m.getHomeGoals();
            played++;
            points += mine1 > theirs ? 2 : mine1 == theirs ? 1 : 0;
        }
        double n = Math.max(1, sums[2]);
        return new Row(style, points, played, hurt.size(), sums[0] / n, sums[1] / n,
                c.getTraining() != null ? c.getTraining().getSpentPence() / 240.0 : 0, run.bot.actions.weeksAway,
                run.bot.actions.bookTries.toString());
    }

    @Test
    void noPlanWinsOnEveryAxis() throws IOException {
        long seed = Long.getLong("autotest.seed", 1888L);
        String club = System.getProperty("autotest.club", "preston-north-end");
        List<Row> rows = new ArrayList<>();
        String only = System.getProperty("autotest.styles"); // e.g. -Dautotest.styles=hard,light
        for (PlayerBot.TrainingStyle style : PlayerBot.TrainingStyle.values()) {
            if (only != null && !only.toLowerCase(Locale.ROOT).contains(style.name().toLowerCase(Locale.ROOT))) {
                continue;
            }
            rows.add(season(style, seed, club));
        }
        StringBuilder out = new StringBuilder();
        out.append(String.format(Locale.ROOT, "TR-6a/b training balance, 1888-89, seed %d, %s, instant result%n", seed, club));
        out.append(String.format(Locale.ROOT, "%-9s %6s %6s %9s %12s %10s %12s %6s  %s%n", "variant", "points",
                "played", "injuries", "mean fatigue", "mean cond.", "spent (GBP)", "weeks", "bookings"));
        for (Row r : rows) {
            out.append(String.format(Locale.ROOT, "%-9s %6d %6d %9d %12.1f %10.1f %12.2f %6d  %s%n", r.style(),
                    r.points(), r.played(), r.injuries(), r.fatigue(), r.condition(), r.spentPounds(), r.weeksAway(),
                    r.tries()));
        }
        Path file = Path.of("target", "training-balance.txt");
        Files.createDirectories(file.getParent());
        Files.writeString(file, out.toString());
        System.out.println(out);

        for (Row r : rows) {
            assertTrue(r.played() >= 10, r.style() + " played " + r.played() + " league matches");
        }
        // a dominant plan: no worse on any axis than every other, and better on at least one
        for (Row a : rows) {
            boolean dominates = true;
            boolean better = false;
            for (Row b : rows) {
                if (a == b) {
                    continue;
                }
                boolean ge = a.points() >= b.points() && a.injuries() <= b.injuries() && a.fatigue() <= b.fatigue()
                        && a.spentPounds() <= b.spentPounds();
                boolean gt = a.points() > b.points() || a.injuries() < b.injuries() || a.fatigue() < b.fatigue()
                        || a.spentPounds() < b.spentPounds();
                dominates &= ge;
                better |= gt;
            }
            assertFalse(dominates && better, a.style() + " is best on every axis (points, injuries, fatigue, spend)");
        }
    }
}
