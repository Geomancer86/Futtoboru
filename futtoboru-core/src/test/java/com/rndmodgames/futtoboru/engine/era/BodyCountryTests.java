package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/** GBH-01: a body's member clubs are limited to its country (the FA is England's; Scottish clubs sit nowhere yet). */
class BodyCountryTests {

    private static final LivingHistoryData DATA = LivingHistoryData.loadDefault();
    private static final LocalDate MEETING = LocalDate.of(1891, 6, 1);

    private static Club club(long id, String country) {
        Club c = new Club();
        c.setId(id);
        c.setClubBalance(BigDecimal.valueOf(100));
        Country k = new Country();
        k.setDataId(country);
        c.setCountry(k);
        return c;
    }

    private static SaveGame world(long playerClub, Club... clubs) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        g.setGameDate(g.getGameStartDate());
        WorldOptions.recordWorldMode(g, WorldMode.LIVING_HISTORY);
        g.setAllClubs(new ArrayList<>(List.of(clubs)));
        Person owner = new Person();
        owner.setCurrentClubId(playerClub);
        g.setOwner(owner);
        return g;
    }

    @Test
    void theFaSeatsOnlyEnglishClubs() {
        Body fa = DATA.body("fa");
        assertEquals("england", fa.country());
        SaveGame g = world(1, club(1, "england"), club(2, "scotland"), club(3, "england"), club(4, "scotland"));
        List<String> ids = new ArrayList<>();
        for (Meetings.Voter v : Meetings.voters(g, fa, MEETING)) {
            ids.add(v.id());
        }
        assertEquals(List.of("club:1", "club:3"), ids);
    }

    @Test
    void aScottishClubCannotSecondAtTheFa() {
        Body fa = DATA.body("fa");
        SaveGame g = world(1, club(1, "england"), club(2, "scotland"));
        String second = Delegate.seconder(Meetings.voters(g, fa, MEETING), PressureLedger.CROWD_SAFETY, 1.0,
                DATA.constants(), Stances.states(g, MEETING), 0, DATA, g.getCurrentClub());
        assertNull(second, "the only other voter is Scottish and has no seat");
    }

    @Test
    void aScottishPlayerClubGetsNoFaLetter() {
        SaveGame g = world(2, club(1, "england"), club(2, "scotland"));
        assertNull(Delegate.brief(g, "fa", 1891));
    }

    @Test
    void noCountryMeansEveryClub() {
        assertNull(DATA.body("football-league").country());
        Body any = new Body("x", "X", 6, 1, LocalDate.of(1863, 10, 26), List.of(), "*", 2, 0.5);
        SaveGame g = world(1, club(1, "england"), club(2, "scotland"));
        assertEquals(2, Meetings.voters(g, any, MEETING).size());
    }
}
