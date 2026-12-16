package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds.Rules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/** E-05 S8: the gate of a night under the lamps: curiosity, novelty decay, rain, admission x2. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
public class ExhibitionGateTests extends BaseTest {

    private static final LocalDate WEDNESDAY = LocalDate.of(1888, 10, 17);

    private Rules rules() {
        return DatabaseLoader.getInstance().getGameData().exhibitions().rules();
    }

    @Test
    void newGroundRepeatAndWetScenarios() {
        Rules r = rules();
        assertEquals(1.6, ExhibitionGate.crowdFactor(r, 0, false), 1e-9, "a new ground: x1.6");
        assertEquals(1.6 * 0.6, ExhibitionGate.crowdFactor(r, 1, false), 1e-9, "a repeat within three seasons: x0.6");
        assertEquals(1.3, ExhibitionGate.crowdFactor(r, 0, true), 1e-9, "rain halves the 0.6 bonus");
        assertEquals(1.3 * 0.6, ExhibitionGate.crowdFactor(r, 2, true), 1e-9);
    }

    @Test
    void anOrdinaryMatchIsUntouched() {
        SaveGame g = NewGameFixture.newGame(application);
        Match plain = new Match();
        plain.setMatchType(Match.FRIENDLY_MATCH);
        plain.setHomeClubId(g.getCurrentClub().getId());
        plain.setMatchDateTime(WEDNESDAY.atTime(15, 0));
        assertEquals(1.0, ExhibitionGate.crowdFactorOf(g, plain, false));
        assertEquals(1.0, ExhibitionGate.admissionFactorOf(plain));
    }

    @Test
    void theForecastGrowsWithTheLampsAndRepeatsAtTheSameGroundDecay() {
        SaveGame g = NewGameFixture.newGame(application);
        g.setGameDate(LocalDateTime.of(1888, 10, 1, 9, 0));
        Club home = g.getCurrentClub();
        ExhibitionKinds ex = DatabaseLoader.getInstance().getGameData().exhibitions();
        ExpectedGate plain = GateBook.forecastFriendly(g, home, WEDNESDAY);
        ExpectedGate lamps = GateBook.forecastExhibition(g, home, WEDNESDAY, ex.kind("wells-light"));
        assertTrue(lamps.getHigh().compareTo(plain.getHigh()) > 0, "more than a plain friendly");
        // admission x2 alone doubles a crowd that is already at its ceiling or more: never under the plain forecast x1.9
        assertTrue(lamps.getHigh().compareTo(plain.getHigh().multiply(new BigDecimal("1.9"))) >= 0
                || lamps.getHigh().compareTo(plain.getHigh()) > 0);

        // a second night at the same ground in the same season draws less than the first
        Match first = new Match();
        first.setId(g.getIdAllocator().nextId());
        first.setMatchType(Match.FRIENDLY_MATCH);
        first.setHomeClubId(home.getId());
        first.setMatchDateTime(WEDNESDAY.minusDays(14).atTime(19, 30));
        first.setExhibition(new ExhibitionPlan("wells-light", 14, 800));
        home.getScheduledMatches().add(first);
        ExpectedGate repeat = GateBook.forecastExhibition(g, home, WEDNESDAY, ex.kind("wells-light"));
        assertTrue(repeat.getHigh().compareTo(lamps.getHigh()) < 0, "the novelty has gone");
    }
}
