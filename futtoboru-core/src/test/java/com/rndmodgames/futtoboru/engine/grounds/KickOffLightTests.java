package com.rndmodgames.futtoboru.engine.grounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.DarkParams;
import com.rndmodgames.futtoboru.engine.simulation.DarkStops;
import com.rndmodgames.futtoboru.engine.temporal.FixtureOffers;
import com.rndmodgames.futtoboru.match.ecs.view.AtmosphereEra;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-KICKOFF-LIGHT: the risk line of a kick-off is DarkStops' own chance (words and stars, D46), an earlier kick-off
 * costs gate, and an AI host sets its friendly's kick-off by the same rule so it never schedules into the dark (D31).
 */
class KickOffLightTests extends BaseTest {

    /** A Saturday of December 1890, after the law of 1889; one of December 1888, before it; one of October 1890. */
    private static final LocalDate DEC_1890 = LocalDate.of(1890, 12, 20);
    private static final LocalDate DEC_1888 = LocalDate.of(1888, 12, 15);
    private static final LocalDate OCT_1890 = LocalDate.of(1890, 10, 11);

    private static AtmosphereEra era() {
        AtmosphereEra era = application.getDatabase().getGameData().atmosphere();
        assertNotNull(era, "the shipped atmosphere table");
        return era;
    }

    @Test
    void theRiskIsDarkStopsOwnChance() {
        LocalDateTime kickOff = DEC_1890.atTime(15, 30);
        double chance = DarkStops.stopChance(kickOff, 0, Double.NaN, Double.NaN, params());
        RandomSource root = RandomSource.seeded(7);
        int n = 4000;
        int stops = 0;
        for (int i = 0; i < n; i++) {
            stops += DarkStops.stopMinute(kickOff, 0, Double.NaN, Double.NaN, root.fork("k" + i), params()) > 0 ? 1 : 0;
        }
        assertEquals(chance, stops / (double) n, 0.03, "the line's chance is the referee's own draw");
        assertEquals(0, DarkStops.stopChance(DEC_1890.atTime(19, 30), 0, Double.NaN, Double.NaN, params()), 0,
                "kicked off in the dark: an evening under lamps");
        assertEquals(0, DarkStops.stopChance(OCT_1890.atTime(15, 30), 0, Double.NaN, Double.NaN, params()), 0,
                "October: light to the end");
        assertTrue(DarkStops.stopChance(DEC_1890.atTime(15, 0), 30, Double.NaN, Double.NaN, params()) > chance * 0.9,
                "a side half an hour late (TRAVEL-01) runs as far into the dark as a 3:30 kick-off");
    }

    @Test
    void halfPastThreeInDecember1890MayFail() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        KickOffLight.Reading r = KickOffLight.read(era(), home, DEC_1890.atTime(15, 30));
        assertNotNull(r);
        assertTrue(r.law(), "the 1889 law is in force");
        assertTrue(r.sunset().isAfter(LocalTime.of(15, 45)) && r.sunset().isBefore(LocalTime.of(15, 58)),
                "a Lancashire sunset in December: " + r.sunset());
        assertEquals(4, r.band(), "the light may fail: " + r.chance());
        assertEquals("kickoff_light_word_4", r.wordKey());
        assertEquals(LanguageModLoader.format("kickoff_light_line", GameFormat.time(r.sunset()),
                LanguageModLoader.getValue("kickoff_light_word_4")), KickOffLight.line(r));
        assertEquals(8, KickOffLight.stars(r).lo(), "four stars");
        assertTrue(KickOffLight.letterLine(r, DEC_1890.atTime(15, 30)).contains(GameFormat.time(r.sunset())),
                "the invitation letter names the sunset");

        KickOffLight.Reading early = KickOffLight.read(era(), home, DEC_1890.atTime(14, 0));
        assertEquals(1, early.band(), "two o'clock: the light will hold");
        assertFalse(KickOffLight.lateLight(early), "no late-light mark at two");
        assertTrue(KickOffLight.lateLight(r), "the month view marks the 3:30 kick-off");

        KickOffLight.Reading before = KickOffLight.read(era(), home, DEC_1888.atTime(15, 30));
        assertFalse(before.law(), "before the law play goes on in the gloom");
        assertEquals(LanguageModLoader.format("kickoff_light_no_law", GameFormat.time(before.sunset())),
                KickOffLight.line(before));
        assertEquals(null, KickOffLight.read(era(), home, DEC_1890.atTime(19, 30)), "an evening: nothing to say");
    }

    @Test
    void anEarlierKickOffCostsGate() {
        assertEquals(0.8, KickOffLight.gateFactor(LocalTime.of(14, 0), params()), 1e-9);
        assertEquals(0.9, KickOffLight.gateFactor(LocalTime.of(14, 30), params()), 1e-9);
        assertEquals(1.0, KickOffLight.gateFactor(KickOffLight.USUAL, params()), 1e-9);
        assertEquals(1.05, KickOffLight.gateFactor(LocalTime.of(15, 30), params()), 1e-9);

        Match friendly = new Match();
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        friendly.setMatchDateTime(DEC_1890.atTime(14, 30));
        assertEquals(0.9, KickOffLight.crowdFactor(friendly), 1e-9);
        Match league = new Match();
        league.setMatchType(Match.LEAGUE_MATCH);
        league.setMatchDateTime(DEC_1890.atTime(14, 30));
        assertEquals(1.0, KickOffLight.crowdFactor(league), 1e-9, "a League kick-off is the League's");
        friendly.setExhibition(new ExhibitionPlan("x", 4, 10));
        assertEquals(1.0, KickOffLight.crowdFactor(friendly), 1e-9, "a night under lamps has its own gate");

        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.game.setGameDate(DEC_1890.minusDays(10).atTime(9, 0));
        ExpectedGate usual = GateBook.forecastFriendly(world.game, world.club(0), DEC_1890, KickOffLight.USUAL);
        ExpectedGate early = GateBook.forecastFriendly(world.game, world.club(0), DEC_1890, LocalTime.of(14, 0));
        assertNotNull(usual);
        assertTrue(early.getHigh().compareTo(usual.getHigh()) < 0,
                "two o'clock sells fewer tickets: " + early.getHigh() + " < " + usual.getHigh());
    }

    @Test
    void anAiHostNeverSchedulesIntoTheDark() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club host = world.club(0);
        assertEquals(LocalTime.of(15, 30), KickOffLight.aiKickOff(era(), host, OCT_1890).toLocalTime(),
                "October: the later kick-off's bigger gate, the light holds");
        assertEquals(KickOffLight.USUAL, KickOffLight.aiKickOff(era(), host, DEC_1890).toLocalTime(),
                "December: back to the usual hour, 3:30 would run into the dark");
        for (LocalDate day = LocalDate.of(1890, 11, 1); day.isBefore(LocalDate.of(1891, 3, 1)); day = day
                .plusDays(1)) {
            LocalDateTime k = KickOffLight.aiKickOff(era(), host, day);
            assertTrue(KickOffLight.read(era(), host, k).band() <= params().aiMaxBand(),
                    "the AI's kick-off on " + day + " holds the light: " + k);
        }

        // the AI's offer letter (D31): FixtureOffers sets the host's time by the same rule
        world.game.setGameDate(DEC_1890.minusDays(12).atTime(9, 0));
        Match offer = FixtureOffers.send(world.game, RandomSource.seeded(3), host, world.club(1), DEC_1890, true);
        assertEquals(KickOffLight.aiKickOff(era(), host, DEC_1890), offer.getMatchDateTime());
        world.game.setGameDate(OCT_1890.minusDays(12).atTime(9, 0));
        Match autumn = FixtureOffers.send(world.game, RandomSource.seeded(3), host, world.club(1), OCT_1890, true);
        assertEquals(OCT_1890.atTime(15, 30), autumn.getMatchDateTime());
    }

    private static DarkParams params() {
        return DarkParams.on(DEC_1890, null);
    }

    private static DarkParams changed(String param, double value) {
        return DarkParams.of(com.rndmodgames.futtoboru.engine.era.EraRules.on(DEC_1890, null)
                .with(java.util.Map.of(param, value), "test"));
    }

    /** DATA-DARKPARAMS: the kick-off numbers are era data; a changed param changes the gate, the words and the choices. */
    @Test
    void theNumbersAreEraDataAndAChangedParamChangesTheKickOff() {
        DarkParams p = params();
        assertEquals(java.util.List.of(LocalTime.of(14, 0), LocalTime.of(14, 30), LocalTime.of(15, 0),
                LocalTime.of(15, 30)), p.choices());
        assertEquals(2, p.aiMaxBand());
        assertEquals(0.6, p.cuts()[3], 0);
        assertEquals(0.6, KickOffLight.gateFactor(LocalTime.of(14, 0), changed(DarkParams.EARLY_GATE, 0.2)), 1e-9);
        assertEquals(1.1, KickOffLight.gateFactor(LocalTime.of(15, 30), changed(DarkParams.LATE_GATE, 0.1)), 1e-9);
        assertEquals(2, KickOffLight.band(0.05, p), "over the first cut only");
        assertEquals(3, KickOffLight.band(0.05, changed(DarkParams.CUT + 2, 0.04)), "a lower second cut");
        assertEquals(1, KickOffLight.band(0.05, changed(DarkParams.CUT + 1, 0.06)), "a higher first cut: it holds");
        assertEquals(java.util.List.of(LocalTime.of(14, 0), LocalTime.of(15, 0)), changed(DarkParams.STEP, 60).choices());
        assertEquals(4, p.choices().size());
        assertTrue(KickOffLight.read(era(), null, DEC_1890.atTime(15, 0)) == null);
    }
}
