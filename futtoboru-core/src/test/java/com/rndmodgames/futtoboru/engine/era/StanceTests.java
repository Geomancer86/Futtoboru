package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Constants;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/** W-07: seat stances (club state, association outlook), the "why" lines, determinism, and AI adaptation. */
class StanceTests {

    private static final EraProfile ERA = EraProfile.loadDefault();
    private static final LivingHistoryData DATA = LivingHistoryData.loadDefault();
    private static final Constants C = DATA.constants();

    private static Club club(long id, double balance) {
        Club c = new Club();
        c.setId(id);
        c.setClubBalance(BigDecimal.valueOf(balance));
        return c;
    }

    private static SaveGame world(WorldMode mode, Club... clubs) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        g.setGameDate(g.getGameStartDate());
        WorldOptions.recordWorldMode(g, mode);
        g.setAllClubs(List.of(clubs));
        return g;
    }

    private static Stances.Stance of(Club c, String word) {
        SaveGame g = world(WorldMode.LIVING_HISTORY, c);
        return Stances.of(new Meetings.Voter("club:" + c.getId(), 1, c), word,
                Stances.states(g, LocalDate.of(1890, 6, 1)), 0, C.ownState(), DATA);
    }

    @Test
    void aRichClubBacksACostlyLawAPoorOneOpposesIt() {
        assertTrue(of(club(1, 500), PressureLedger.CROWD_SAFETY).value() > 0);
        assertTrue(of(club(2, -500), PressureLedger.CROWD_SAFETY).value() < 0);
        assertEquals(C.ownState(), of(club(3, -1), PressureLedger.SOLVENCY).value(), 1e-9);
        assertEquals(C.ownState(), of(club(3, -1), PressureLedger.WAGES).value(), 1e-9);
    }

    @Test
    void aRichAndAPoorSeatVoteDifferentlyOnTheSameLaw() throws IOException {
        String ev = "{\"id\":\"fa-test-stands\",\"kind\":\"rule\",\"authority\":\"fa\",\"announced\":\"1892-06-01\","
                + "\"effective\":\"1892-09-01\",\"effects\":[],\"message\":{\"key\":\"era.test\"},"
                + "\"confidence\":\"placeholder\",\"activation\":\"V\",\"pressure\":\"crowd-safety\",\"coded\":true}";
        EraProfile era = EraProfile.parse(resource("gamedata/core/era/baseline.json"), List.of("[" + ev + "]"));
        Constants flat = new Constants(0.5, 0.9, 3, 12, 10, 8, 3, 0.05, 0, 0.10, 0.05, 0.05); // no draw band
        Body fa = new Body("fa", "FA", 6, 1, LocalDate.of(1863, 10, 26), List.of(), "*", 2, 0.5);
        SaveGame g = world(WorldMode.LIVING_HISTORY, club(1, 900), club(2, -900));
        Meetings.ensureSeeded(g, era, DATA);
        g.getPressureLedger().put(PressureLedger.CROWD_SAFETY, "55,55,55,55");
        Meetings.Meeting m = Meetings.meet(g, fa, LocalDate.of(1889, 6, 1), RandomSource.seeded(3), flat, era);
        Meetings.Motion motion = m.motions().get(0);
        assertEquals(1, motion.forWeight(), motion.toString());
        assertEquals(2, motion.cast());
        assertTrue(motion.why().stream().anyMatch(w -> w.startsWith("club:1 for") && w.contains("afford")));
        assertTrue(motion.why().stream().anyMatch(w -> w.startsWith("club:2 against") && w.contains("red")));
        assertTrue(g.getMeetingLog().get("1889-06-01 fa why fa-test-stands").contains("club:2 against"));
    }

    @Test
    void associationSeatsReadTheirEraOutlook() {
        Meetings.Voter fa = new Meetings.Voter("fa", 1, null);
        Meetings.Voter sfa = new Meetings.Voter("sfa", 1, null);
        Stances.Stance a = Stances.of(fa, PressureLedger.COMPETITIVENESS, Map.of(), 0, C.ownState(), DATA);
        Stances.Stance b = Stances.of(sfa, PressureLedger.COMPETITIVENESS, Map.of(), 0, C.ownState(), DATA);
        assertTrue(a.value() < 0 && b.value() > 0, a + " " + b);
        assertTrue(a.why().contains("fa"));
        assertEquals(0, Stances.of(new Meetings.Voter("nobody", 1, null), PressureLedger.INJURIES, Map.of(), 0,
                C.ownState(), DATA).value());
        for (String assoc : List.of("fa", "sfa", "faw", "ifa")) {
            assertTrue(DATA.tuning().outlook().containsKey(assoc), assoc);
        }
    }

    @Test
    void theSameSeedGivesTheSameVotesAndReasons() {
        Body ifab = DATA.body("ifab");
        String[] logs = new String[2];
        for (int run = 0; run < 2; run++) {
            SaveGame g = world(WorldMode.LIVING_HISTORY, club(1, 5), club(2, -5));
            Meetings.ensureSeeded(g, ERA, DATA);
            g.getPressureLedger().put(PressureLedger.SCORING, "70,70,70,70,70,70");
            g.getPressureLedger().put(PressureLedger.INJURIES, "75,75,75,75,75,75");
            Meetings.meet(g, ifab, ifab.meeting(1889), RandomSource.seeded(42), C, ERA);
            logs[run] = g.getMeetingLog().toString();
        }
        assertEquals(logs[0], logs[1]);
        assertTrue(logs[0].contains("why"), logs[0]);
    }

    @Test
    void aPoorClubBuysATechnologyLaterThanARichOne() {
        Club rich = club(1, 1000);
        Club mid = club(2, 100);
        Club poor = club(3, -50);
        SaveGame g = world(WorldMode.LIVING_HISTORY, rich, mid, poor);
        assertEquals(0, Adaptations.purchaseLagMonths(g, rich, DATA));
        assertEquals(12, Adaptations.purchaseLagMonths(g, mid, DATA));
        assertEquals(24, Adaptations.purchaseLagMonths(g, poor, DATA));
        LocalDate nets = LocalDate.of(1891, 9, 1);
        assertEquals(LocalDate.of(1893, 9, 1), Adaptations.purchaseDate(g, poor, nets, DATA));
        assertTrue(Adaptations.hasBought(g, rich, nets, nets, DATA));
        assertTrue(!Adaptations.hasBought(g, poor, nets, nets.plusMonths(23), DATA));
        assertTrue(Adaptations.hasBought(g, poor, nets, nets.plusMonths(24), DATA));
        SaveGame hist = world(WorldMode.HISTORICAL, rich, mid, poor);
        assertEquals(0, Adaptations.purchaseLagMonths(hist, poor, DATA));
    }

    @Test
    void aKeeperChargeLawEasesRoughPlay() {
        LocalDate start = LocalDate.of(1888, 4, 1);
        EraProfile with = ERA.withSchedule(Map.of("ifab-1892-keeper-charge", LocalDate.of(1892, 9, 1)), start);
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        assertEquals(1, Adaptations.roughPlayScale(g, with, LocalDate.of(1892, 1, 1), DATA));
        assertEquals(0.5, Adaptations.roughPlayScale(g, with, LocalDate.of(1892, 10, 1), DATA), 1e-9);
        assertEquals(1, Adaptations.roughPlayScale(world(WorldMode.HISTORICAL), with, LocalDate.of(1892, 10, 1), DATA));
    }

    private static String resource(String path) throws IOException {
        try (InputStream in = StanceTests.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
