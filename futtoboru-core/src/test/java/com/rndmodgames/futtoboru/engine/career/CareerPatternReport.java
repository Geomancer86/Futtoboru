package com.rndmodgames.futtoboru.engine.career;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.career.CareerBots.Kind;
import com.rndmodgames.futtoboru.engine.career.CareerBots.Pattern;
import com.rndmodgames.futtoboru.engine.career.CareerBots.Run;

/**
 * CAL-CAREER, advisory (no early calibration): runs the five career patterns for 15 seasons and prints, per pattern and
 * season, every skill's level and word, then how far each is from the DIFFICULTY.md 2.4 bands. It never fails on a
 * number and never tunes one; the table goes to docs/data/CAL_CAREER.md when that folder is found.
 */
@Tag("slow")
class CareerPatternReport {

    private static final int SEASONS = 15;
    private static final String[] WORD = { "", "green", "learning", "able", "practised", "master" };
    private static final String ADMIN = CraftLearning.ADMINISTRATION;

    private static String word(int level) {
        return level < 0 ? "-" : WORD[CraftLearning.band(level)];
    }

    /** first season (1-based) a level reached the target, or 0 when never */
    private static int seasonsTo(Run run, double target, boolean judging) {
        for (int s = 0; s < run.seasonEnd.size(); s++) {
            double v = judging ? (run.level(s, CraftLearning.PHYSICAL) + run.level(s, CraftLearning.TECHNICAL)
                    + run.level(s, CraftLearning.MENTAL)) / 3.0 : run.level(s, ADMIN);
            if (v >= target) {
                return s + 1;
            }
        }
        return 0;
    }

    private static double gain(Run run, int season, boolean judging) {
        Run base = run;
        double now = judging ? (base.level(season, CraftLearning.PHYSICAL) + base.level(season, CraftLearning.TECHNICAL)
                + base.level(season, CraftLearning.MENTAL)) / 3.0 : base.level(season, ADMIN);
        return now - (judging ? 6 : 8);
    }

    /** CAL-CAREER2: the points of judging (four groups) and tactics a run gained by a season's end */
    static int judgingTactics(Run run, int season) {
        int sum = 0;
        for (String s : List.of(CraftLearning.PHYSICAL, CraftLearning.TECHNICAL, CraftLearning.MENTAL,
                CraftLearning.KEEPER, CraftLearning.TACTICS)) {
            sum += run.level(season, s) - 6;
        }
        return sum;
    }

    private static String pct(double a, double base) {
        return base <= 0 ? "n/a" : String.format("%+.0f%%", 100 * (a / base - 1));
    }

    @Test
    void report() throws IOException {
        Run a = CareerBots.run(new Pattern("(a) clerk, middling club, own desk", Kind.HONEST,
                CareerBots.middlingStaff()), SEASONS);
        Run b = CareerBots.run(new Pattern("(b) same man, default DeskPreset", Kind.DESK_PRESET,
                CareerBots.middlingStaff()), SEASONS);
        Run c = CareerBots.run(new Pattern("(c) leading club, strong staff", Kind.HONEST, CareerBots.strongStaff()),
                SEASONS);
        Run d = CareerBots.run(new Pattern("(d) farm bot", Kind.FARM, CareerBots.middlingStaff()), SEASONS);
        Run f = CareerBots.run(new Pattern("(d2) farm bot + flood of 10 distinct trivial letters a week", Kind.FLOOD,
                CareerBots.middlingStaff()), SEASONS);
        Run e = CareerBots.run(new Pattern("(e) AI secretary, middling club, middling staff", Kind.AI,
                CareerBots.middlingStaff(), "middling"), SEASONS);
        Run eTop = CareerBots.run(new Pattern("(e2) AI secretary, leading club, strong staff", Kind.AI,
                CareerBots.strongStaff(), "leading"), SEASONS);
        Run eVillage = CareerBots.run(new Pattern("(e3) AI secretary, small club, village staff", Kind.AI,
                CareerBots.villageStaff(), "small"), SEASONS);

        StringBuilder out = new StringBuilder();
        out.append("# CAL-CAREER: career-pattern bots (advisory)\n\n");
        out.append("Headless, Normal, deterministic (`CareerBots`, `CareerPatternReport`); generated, not a spec. Levels at the end of "
                + "each season, word in brackets (green < 7, learning 7-10, able 11-14, practised 15-18, master 19+). "
                + "Bands are DIFFICULTY.md 2.4; nothing here fails or tunes a number. Only `FarmBotGuardTest` is hard.\n\n");
        for (Run run : List.of(a, b, c, d, f, e, eTop, eVillage)) {
            out.append("## ").append(run.name).append("\n\n| season |");
            for (String s : CareerBots.SKILLS) {
                out.append(' ').append(s).append(" |");
            }
            out.append("\n|---|").append("---|".repeat(CareerBots.SKILLS.size())).append('\n');
            for (int s = 0; s < SEASONS; s++) {
                if (s > 5 && s != 8 && s != 11 && s != SEASONS - 1) {
                    continue; // keep the file short: 1-6, 9, 12, 15
                }
                out.append("| ").append(s + 1).append(" |");
                for (String skill : CareerBots.SKILLS) {
                    int level = run.level(s, skill);
                    out.append(' ').append(level).append(" (").append(word(level)).append(") |");
                }
                out.append('\n');
            }
            out.append('\n');
        }

        out.append("## Distance from the 2.4 bands\n\n| check | target | bot | note |\n|---|---|---|---|\n");
        out.append(row("(a) administration *able* (11)", "2 seasons", seasonsTo(a, 11, false)));
        out.append(row("(a) judging *able* (11, mean of three)", "3-4 seasons", seasonsTo(a, 11, true)));
        out.append(row("(a) administration *practised* (15)", "7-9 seasons", seasonsTo(a, 15, false)));
        out.append(row("(a) administration *master* (19)", "15+ seasons", seasonsTo(a, 19, false)));
        for (int s : new int[] { 2, 4, 6 }) {
            double ga = gain(a, s, false);
            out.append("| (b) admin gain vs (a), season ").append(s + 1).append(" | desk skills ~25% slower | ")
                    .append(pct(gain(b, s, false), ga)).append(" admin, ").append(pct(gain(b, s, true), gain(a, s, true)))
                    .append(" judging | the preset hands over invitations, trials, petitions |\n");
        }
        for (int s : new int[] { 2, 4, 6 }) {
            out.append("| (c) gain vs (a), season ").append(s + 1).append(" | 30-40% faster | ")
                    .append(pct(gain(c, s, false), gain(a, s, false))).append(" admin, ")
                    .append(pct(gain(c, s, true), gain(a, s, true))).append(" judging | |\n");
        }
        int worst = 0;
        for (int s = 0; s < SEASONS; s++) {
            for (String skill : CareerBots.SKILLS) {
                worst = Math.max(worst, d.level(s, skill) - a.level(s, skill));
            }
        }
        out.append("| (d) farm vs (a), largest lead of any skill | never above | ").append(worst)
                .append(" levels | hard guard, `FarmBotGuardTest` |\n");
        int flood = 0;
        for (int s = 0; s < SEASONS; s++) {
            flood = Math.max(flood, f.level(s, ADMIN) - a.level(s, ADMIN));
        }
        out.append("| (d2) flood vs (a), administration lead | not reachable in play | ").append(flood)
                .append(" levels | the game sends no such flood; 6 a week per kind is by design (2.5 rule 2) |\n");
        int stars = 0;
        for (int s = 0; s < SEASONS; s++) {
            for (String skill : CareerBots.SKILLS) {
                stars = Math.max(stars, Math.abs(CraftLearning.band(e.level(s, skill)) - CraftLearning.band(a.level(s, skill))));
            }
        }
        out.append("| (e) AI vs (a), largest gap in words | within one star | ").append(stars)
                .append(" | same staff as (a); default desk preset (CAL-CAREER2) |\n");
        int last = SEASONS - 1;
        out.append("| (e)/(e2)/(e3) judging + tactics gain over ").append(SEASONS).append(" seasons vs (a) | not above (a) on average | ")
                .append(judgingTactics(e, last)).append(" / ").append(judgingTactics(eTop, last)).append(" / ")
                .append(judgingTactics(eVillage, last)).append(" vs ").append(judgingTactics(a, last))
                .append(" | the busier club's man learns faster |\n");

        String text = out.toString();
        System.out.println(text);
        Path docs = Path.of("..", "docs", "data");
        if (Files.isDirectory(docs)) {
            Files.writeString(docs.resolve("CAL_CAREER.md"), text, StandardCharsets.UTF_8);
        }
    }

    private static String row(String what, String target, int seasons) {
        return "| " + what + " | " + target + " | " + (seasons == 0 ? "never" : seasons + " seasons") + " | |\n";
    }
}
