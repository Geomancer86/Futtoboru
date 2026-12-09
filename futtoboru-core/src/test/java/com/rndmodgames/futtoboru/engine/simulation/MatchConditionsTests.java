package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchReport;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.engine.simulation.MatchToss.Choice;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather.Wind;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;

/**
 * MATCH-04: the toss and the ground in the instant result. The toss is recorded and the same for the same seed; a wind
 * down the ground favours the side with it in each half, a wind across it changes nothing; mud lowers the goals and
 * frost widens the spread; the feed and the report say who won the toss and whether the wind told.
 */
class MatchConditionsTests {

    private static final int SEEDS = 2000;

    private static final Club HOME = MatchEngineContractTests.club(1, 100, 13);
    private static final Club AWAY = MatchEngineContractTests.club(2, 200, 13);
    private static final com.rndmodgames.futtoboru.data.TeamSheet HOME_SHEET = MatchEngineContractTests.sheet(HOME);
    private static final com.rndmodgames.futtoboru.data.TeamSheet AWAY_SHEET = MatchEngineContractTests.sheet(AWAY);

    private static MatchFixture fixture(String key, MatchWeather weather) {
        return new MatchFixture(key, HOME, AWAY, LocalDateTime.of(1888, 12, 8, 15, 0), weather, false, HOME_SHEET,
                AWAY_SHEET, List.of(), List.of(), InjuryRules.current());
    }

    private static RandomSource stream(int seed) {
        return RandomSource.seeded(seed).fork("match:m" + seed);
    }

    @Test
    void theTossIsRecordedAndTheSameForTheSameSeed() {
        InstantMatchEngine engine = new InstantMatchEngine();
        MatchWeather gale = new MatchWeather(Surface.DRY, PitchConditions.DRY, Wind.GALE, false);
        int homeWon = 0;
        Set<Choice> seen = new HashSet<>();
        for (int seed = 0; seed < 400; seed++) {
            MatchOutcome a = engine.play(fixture("m" + seed, gale), stream(seed));
            MatchOutcome b = engine.play(fixture("m" + seed, gale), stream(seed));
            assertNotNull(a.toss());
            assertEquals(a, b, "same seed, same match and toss");
            assertEquals(Wind.GALE, a.toss().wind());
            homeWon += a.toss().homeWon() ? 1 : 0;
            seen.add(a.toss().choice());
        }
        assertTrue(homeWon > 150 && homeWon < 250, "a fair coin: " + homeWon);
        assertEquals(Set.of(Choice.WIND_FIRST, Choice.WIND_LATER), seen, "with a gale the winner chooses by it");
        // still: the end is chosen by the sun or the slope
        MatchToss still = engine.play(fixture("s", MatchWeather.DRY), stream(1)).toss();
        assertTrue(still.choice() == Choice.SUN || still.choice() == Choice.SLOPE, still.toString());
        assertEquals(0, still.windWith(1));
    }

    @Test
    void theTossIsSavedAndReadBack() {
        MatchToss t = new MatchToss(false, Choice.WIND_LATER, Wind.STRONG, false);
        assertEquals(t, MatchToss.decode(t.encode()));
        assertEquals("A:WIND_LATER:STRONG:0", t.encode());
        assertNull(MatchToss.decode(null));
        assertNull(MatchToss.decode("rubbish"));
        assertNull(MatchToss.decode("H:NOPE:GALE:0"));
        // the away captain won and faced the wind first: the home side had it in the first half, the away in the second
        assertEquals(1, t.windWith(1));
        assertEquals(-1, t.windWith(2));
        MatchToss first = new MatchToss(true, Choice.WIND_FIRST, Wind.GALE, false);
        assertEquals(1, first.windWith(1));
        assertEquals(-1, first.windWith(2));
        assertEquals(1.2, InstantMatchEngine.wind(first, 1, true), 1e-9);
        assertEquals(0.8, InstantMatchEngine.wind(first, 1, false), 1e-9);
        assertEquals(1.0, InstantMatchEngine.wind(new MatchToss(true, Choice.SUN, Wind.CALM, false), 2, true));
    }

    @Test
    void aGaleFavoursTheSideWithItInEachHalf() {
        InstantMatchEngine engine = new InstantMatchEngine();
        MatchWeather gale = new MatchWeather(Surface.DRY, PitchConditions.DRY, Wind.GALE, false);
        int with = 0;
        int against = 0;
        for (int seed = 0; seed < SEEDS; seed++) {
            MatchOutcome o = engine.play(fixture("m" + seed, gale), stream(seed));
            int[] home = { o.halfTime().homeGoals(), o.homeGoals() - o.halfTime().homeGoals() };
            int[] away = { o.halfTime().awayGoals(), o.awayGoals() - o.halfTime().awayGoals() };
            for (int half = 1; half <= 2; half++) {
                boolean homeWith = o.toss().windWith(half) > 0;
                with += homeWith ? home[half - 1] : away[half - 1];
                against += homeWith ? away[half - 1] : home[half - 1];
            }
        }
        assertTrue(with > against * 1.25, "with the gale " + with + ", into it " + against);
    }

    @Test
    void aWindAcrossTheGroundChangesNothing() {
        InstantMatchEngine engine = new InstantMatchEngine();
        MatchWeather across = new MatchWeather(Surface.DRY, PitchConditions.DRY, Wind.GALE, true);
        for (int seed = 0; seed < 200; seed++) {
            MatchOutcome windy = engine.play(fixture("m" + seed, across), stream(seed));
            MatchOutcome still = engine.play(fixture("m" + seed, MatchWeather.DRY), stream(seed));
            assertEquals(still.homeGoals(), windy.homeGoals());
            assertEquals(still.awayGoals(), windy.awayGoals());
            assertEquals(still.homeScorerIds(), windy.homeScorerIds());
            assertEquals(still.halfTime(), windy.halfTime());
            assertFalse(windy.toss().windMatters());
        }
    }

    @Test
    void mudLowersTheGoals() {
        InstantMatchEngine engine = new InstantMatchEngine();
        MatchWeather mud = new MatchWeather(Surface.MUDDY, PitchConditions.WATERLOGGED);
        long dry = 0;
        long muddy = 0;
        for (int seed = 0; seed < SEEDS; seed++) {
            MatchOutcome d = engine.play(fixture("m" + seed, MatchWeather.DRY), stream(seed));
            MatchOutcome m = engine.play(fixture("m" + seed, mud), stream(seed));
            dry += d.homeGoals() + d.awayGoals();
            muddy += m.homeGoals() + m.awayGoals();
        }
        assertTrue(muddy < dry * 0.93, "mud " + muddy + " against dry " + dry);
    }

    @Test
    void frostWidensTheSpread() {
        InstantMatchEngine engine = new InstantMatchEngine();
        MatchWeather frost = new MatchWeather(Surface.FROZEN, PitchConditions.DRY);
        double dry = marginVariance(engine, MatchWeather.DRY);
        double frozen = marginVariance(engine, frost);
        assertTrue(frozen > dry * 1.15, "the margin's variance on frost " + frozen + ", dry " + dry);
    }

    private static double marginVariance(InstantMatchEngine engine, MatchWeather weather) {
        double sum = 0;
        double squares = 0;
        for (int seed = 0; seed < SEEDS; seed++) {
            MatchOutcome o = engine.play(fixture("m" + seed, weather), stream(seed));
            int margin = o.homeGoals() - o.awayGoals();
            sum += margin;
            squares += margin * margin;
        }
        double mean = sum / SEEDS;
        return squares / SEEDS - mean * mean;
    }

    @Test
    void theWeatherOfADayHasAWindOnItsOwnStream() {
        RandomSource root = RandomSource.seeded(1888);
        Set<Wind> seen = new HashSet<>();
        for (int d = 0; d < 300; d++) {
            MatchWeather w = MatchWeather.of(root, LocalDate.of(1888, 10, 1).plusDays(d % 150), "ground-" + d);
            assertEquals(w, MatchWeather.of(RandomSource.seeded(1888), LocalDate.of(1888, 10, 1).plusDays(d % 150),
                    "ground-" + d));
            seen.add(w.wind());
            if (w.wind() == Wind.CALM) {
                assertFalse(w.windAcross());
            }
        }
        assertEquals(Set.of(Wind.values()), seen);
    }

    /** The feed: the wind, who won the toss, who has the wind after the change of ends, and whether it told. */
    @Test
    void theFeedTellsTheTossAndWhetherTheWindTold() {
        MatchToss toss = new MatchToss(true, Choice.WIND_FIRST, Wind.GALE, false);
        List<MatchVoices.Goal> goals = List.of(new MatchVoices.Goal(10, true, "Ross", -1),
                new MatchVoices.Goal(30, true, "Goodall", -1), new MatchVoices.Goal(70, false, "Brady", -1));
        MatchVoices.Input in = new MatchVoices.Input("k", "Accrington", "Everton", goals, 90, Surface.DRY.ordinal(),
                0, 0, 0, false).withToss(toss);
        Properties en = bundle("BaseBundle_en_uk");
        List<MatchVoices.Line> lines = MatchVoices.lines(in, en::getProperty);
        List<String> text = lines.stream().map(MatchVoices.Line::text).toList();
        assertTrue(text.stream().anyMatch(l -> l.contains("Accrington") && l.contains("toss")), text.toString());
        assertTrue(text.stream().anyMatch(l -> l.contains("Everton") && l.contains("wind") && !l.contains("toss")),
                "the change of ends gives Everton the wind: " + text);
        assertTrue(text.stream().anyMatch(l -> l.contains("3 goals to 0")),
                "all three goals came with the wind: " + text);
        MatchVoices.Line tossLine = lines.stream().filter(l -> l.text().contains("toss")).findFirst().orElseThrow();
        assertEquals(0, tossLine.minute());
        assertTrue(tossLine.key(), "the toss is a key event");
        // no toss recorded: no such lines
        List<MatchVoices.Line> old = MatchVoices.lines(in.withToss(null), en::getProperty);
        assertTrue(old.stream().noneMatch(l -> l.text().contains("toss")));
        for (MatchVoices.Line l : lines) {
            assertFalse(l.text().contains("voices_"), "raw key: " + l.text());
        }
    }

    /** The report: who won the toss and why it mattered, in every language. */
    @Test
    void theReportSaysWhoWonTheTossAndWhyItMattered() {
        List<MatchFacts.Goal> goals = List.of(new MatchFacts.Goal(10, true, "Ross"),
                new MatchFacts.Goal(30, true, "Goodall"), new MatchFacts.Goal(70, false, "Brady"));
        MatchFacts facts = new MatchFacts("k", 1888L, "Accrington", "Everton", 2, 1, goals, true, Match.LEAGUE_MATCH,
                "Football League", 0, 0, false, false, "Thorneyholme Road", 4000, LocalDate.of(1888, 12, 8), null,
                null);
        MatchToss toss = new MatchToss(true, Choice.WIND_FIRST, Wind.GALE, false);
        String en = MatchReport.write(facts, toss, bundle("BaseBundle_en_uk")::getProperty).getParagraph();
        assertTrue(en.contains("Accrington") && en.contains("toss") && en.contains("gale"), en);
        assertTrue(en.contains("wind") && en.contains("three"), "the wind told, three goals to none: " + en);
        for (String name : List.of("BaseBundle_en_us", "BaseBundle_sp_sp", "BaseBundle_sp_la")) {
            String p = MatchReport.write(facts, toss, bundle(name)::getProperty).getParagraph();
            assertFalse(p.contains("report_") || p.contains("{"), name + ": " + p);
        }
        // the report without a toss reads exactly as before
        assertEquals(MatchReport.write(facts, bundle("BaseBundle_en_uk")::getProperty).getParagraph(),
                MatchReport.write(facts, null, bundle("BaseBundle_en_uk")::getProperty).getParagraph());
    }

    private static Properties bundle(String name) {
        Properties p = new Properties();
        try (InputStream in = MatchConditionsTests.class.getResourceAsStream("/mods/language/" + name + ".properties")) {
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        return p;
    }
}
