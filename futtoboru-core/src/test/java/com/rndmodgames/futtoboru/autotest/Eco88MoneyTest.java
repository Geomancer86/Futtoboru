package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ECO88-01 (D31), seeded 1888 start (Preston, the secretary reading his letters and pressing Continue):
 * (a) the gate does not depend on the match engine: Preston's home League gates of September, before the two engines'
 * results part (the supporters' mood follows results, FAN-02), are the same on the instant result and on ECS;
 * (b) a League club of 1888 runs roughly level: April to December (the close season's pay, April with no match and
 * only seven of eleven home gates, no Cup tie yet) costs no League club more than {@link #APR_DEC_LOW} and the twelve
 * no more than {@link #APR_DEC_MEAN} on the average (the season to 30 April 1889 then ends in credit for all twelve).
 */
@Tag("slow")
class Eco88MoneyTest extends BaseTest {

    /**
     * placeholder band (D30): April-December balance change of an 1888 League club, pounds. A club that runs level over
     * the season is behind by its close season at the turn of the year (Everton 1888-89 ended GBP 23 in debt, staging
     * accounts-everton-1888-89). Seed 1888, before ECO88-01: Notts County -663, Derby -505, Preston -308, mean -235;
     * after: -454, -439, -226, mean -180 (to 30 Apr 1889 every club in credit: Preston +63, Notts -79 on 300).
     */
    static final double APR_DEC_LOW = -480;
    static final double APR_DEC_HIGH = 400;
    static final double APR_DEC_MEAN = -200;
    /** placeholder band (D30): a September gate's difference between the engines, as a share */
    static final double GATE_BAND = 0.02;

    @AfterAll
    static void finish() {
        System.clearProperty("bot.engine");
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void septemberGatesAreTheSameOnBothEngines() {
        Map<LocalDate, BigDecimal> instant = homeGates(play(false, LocalDate.of(1888, 10, 1)).game());
        Map<LocalDate, BigDecimal> ecs = homeGates(play(true, LocalDate.of(1888, 10, 1)).game());
        System.out.println("ECO88 gates instant " + instant + " ecs " + ecs);
        assertEquals(instant.keySet(), ecs.keySet(), "the same home fixtures");
        assertTrue(instant.size() >= 2, "two September home gates: " + instant);
        for (LocalDate day : instant.keySet()) {
            double a = instant.get(day).doubleValue();
            double b = ecs.get(day).doubleValue();
            assertTrue(Math.abs(a - b) <= GATE_BAND * a, day + ": instant " + a + " v ECS " + b);
        }
    }

    @Test
    void aLeagueClubOf1888RunsRoughlyLevelToDecember() {
        Map<String, BigDecimal> start = new TreeMap<>();
        PlayerBot bot = play(false, null);
        SaveGame g = bot.game();
        for (Club c : g.getAllClubs()) {
            if (c != null && c.getDataId() != null) {
                start.put(c.getDataId(), c.getClubBalance());
            }
        }
        advance(bot, LocalDate.of(1888, 12, 31));
        Collection<String> league = DatabaseLoader.getInstance().getSeasonLeagueClubs(1888);
        int seen = 0;
        StringBuilder all = new StringBuilder();
        for (Club c : g.getAllClubs()) {
            if (c == null || !league.contains(c.getDataId())) {
                continue;
            }
            seen++;
            double change = c.getClubBalance().subtract(start.get(c.getDataId())).doubleValue();
            all.append(c.getDataId()).append(' ').append(Math.round(change)).append("; ");
        }
        System.out.println("ECO88 Apr-Dec " + all);
        assertEquals(12, seen);
        double sum = 0;
        for (Club c : g.getAllClubs()) {
            if (c == null || !league.contains(c.getDataId())) {
                continue;
            }
            double change = c.getClubBalance().subtract(start.get(c.getDataId())).doubleValue();
            assertTrue(change >= APR_DEC_LOW && change <= APR_DEC_HIGH, c.getDataId() + " Apr-Dec " + change + ": " + all);
            sum += change;
        }
        assertTrue(sum / seen >= APR_DEC_MEAN, "the League's mean Apr-Dec " + sum / seen + ": " + all);
    }

    /** a new 1888 career at Preston on the engine asked for, played to {@code until} (null: day one) */
    private static PlayerBot play(boolean ecs, LocalDate until) {
        if (ecs) {
            System.setProperty("bot.engine", MatchEngine.ECS);
        } else {
            System.clearProperty("bot.engine");
        }
        DatabaseLoader.resetDatabaseLoaderInstance();
        PlayerBot bot = PlayerBot.newGame(1888L, new PlayerBot.Strategy());
        if (until != null) {
            advance(bot, until);
        }
        return bot;
    }

    /** reads every letter and presses Continue (or plays the match) until the day */
    private static void advance(PlayerBot bot, LocalDate until) {
        SaveGame g = bot.game();
        FuttoboruGameEngine e = bot.engine();
        int guard = 0;
        while (g.getGameDate().toLocalDate().isBefore(until) && guard++ < 400) {
            var before = g.getGameDate();
            for (int press = 0; press < 8; press++) {
                for (var m : g.getAllMessages()) {
                    if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                        m.setIsRead(true);
                        m.setIsMandatory(false);
                    }
                }
                if (e.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                    e.playMatchAndContinue();
                } else {
                    e.continueGame();
                }
                if (g.getGameDate().isAfter(before)) {
                    break;
                }
            }
        }
    }

    /** Preston's League gates at home, by day */
    private static Map<LocalDate, BigDecimal> homeGates(SaveGame g) {
        Club pne = g.getCurrentClub();
        Map<LocalDate, BigDecimal> out = new TreeMap<>();
        for (MatchIncome mi : pne.getMatchIncomes()) {
            if (mi.getMatchType() != null && mi.getMatchType() == Match.LEAGUE_MATCH && mi.getAttendance() != null
                    && mi.getAttendance() > 0) {
                out.put(mi.getMatchDate().toLocalDate(), mi.getTicketRevenue());
            }
        }
        return out;
    }
}
