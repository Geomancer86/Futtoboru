package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * FIX-SCO65-A (SCO65-03): a 1965-66 Kilmarnock career. The save never played 1964-65, so the qualification graph reads
 * the sourced tables and finals of that season (history before the start, D17): Kilmarnock (champions) enter the
 * European Cup and Celtic (Scottish Cup winners) the Cup Winners' Cup, as in 1965-66. The Glasgow Charity Cup is the
 * Glasgow FA's, in Scotland, not the save's main authority's (IFAB, "International").
 */
@Tag("slow") // ~6 s: a 1965-66 career
class Sco65EntryTests extends BaseTest {

    static SaveGame game;

    @BeforeAll
    static void career() {
        Futtoboru app = new Futtoboru(1965L);
        app.prepareNewGame(1965L, "1965-66");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country scotland = db.getCountryByDataId("scotland");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(scotland);
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1965-66"))
                .manager(owner).countries(new ArrayList<>(List.of(scotland, db.getCountryByDataId("england"))))
                .startingCountry(scotland).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("kilmarnock")).seed(1965L));
        for (LocalDate d = LocalDate.of(1965, 7, 1); d.isBefore(LocalDate.of(1965, 10, 1))
                && ContinentalCups.edition(game, "european-cup", "1965-66") == null; d = d.plusDays(1)) {
            ContinentalCups.daily(game, d, RandomSource.seeded(1965L));
        }
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Long id(String dataId) {
        for (Club c : game.getAllClubs()) {
            if (dataId.equals(c.getDataId())) {
                return c.getId();
            }
        }
        return null;
    }

    @Test
    void theChampionsAndCupWinnersOf1964To65Enter() {
        CompetitionEdition ec = ContinentalCups.edition(game, "european-cup", "1965-66");
        assertNotNull(ec, "the 1965-66 European Cup is made");
        assertTrue(ec.getParticipantClubsIds().contains(id("kilmarnock")), "the Scottish champions of 1964-65");
        assertTrue(ec.getParticipantClubsIds().contains(id("newton-heath")), "the English champions of 1964-65");
        CompetitionEdition cwc = ContinentalCups.edition(game, "cup-winners-cup", "1965-66");
        assertNotNull(cwc);
        assertTrue(cwc.getParticipantClubsIds().contains(id("celtic")), "the Scottish Cup winners of 1965");
        assertTrue(cwc.getParticipantClubsIds().contains(id("liverpool")), "the FA Cup winners of 1965");
        assertNotEquals(CupEntry.Reason.CUT, CupEntry.reasonFor(ContinentalCups.competition(game, "european-cup"), ec,
                game.getClubById(id("kilmarnock"))), "no 'the entry was full' line on the cup's page");
    }

    @Test
    void aClubOutOfAContinentalCupIsToldWhyNeverThatTheEntryWasFull() {
        com.rndmodgames.localization.LanguageModLoader.useCountry(null);
        Club kilmarnock = game.getClubById(id("kilmarnock"));
        Competition cwc = ContinentalCups.competition(game, "cup-winners-cup");
        CompetitionEdition edition = ContinentalCups.edition(game, "cup-winners-cup", "1965-66");
        assertEquals(CupEntry.Reason.NOT_QUALIFIED, CupEntry.reasonFor(cwc, edition, kilmarnock));
        String why = com.rndmodgames.futtoboru.tables.competitions.CupDetailScreenTable.whyNotEntered(game, cwc, edition,
                kilmarnock);
        assertTrue(why.contains(ContinentalCups.competition(game, "european-cup").getName()), why);
        Competition glasgow = new Competition();
        glasgow.setDataId(CharityCups.PREFIX + "glasgow-charity-cup");
        assertEquals(CupEntry.Reason.NOT_INVITED, CupEntry.reasonFor(glasgow, new CompetitionEdition(), kilmarnock));
    }

    @Test
    void theGlasgowCharityCupIsTheGlasgowFasInScotland() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        CharityCupData.Def glasgow = null;
        for (CharityCupData.Def d : CharityCupData.defs(db.getGameData(), 1965)) {
            if ("glasgow-charity-cup".equals(d.id())) {
                glasgow = d;
            }
        }
        assertNotNull(glasgow, "held in 1965-66");
        Competition cup = new Competition();
        CharityCups.organise(game, cup, glasgow);
        Authority body = db.getAuthorityByDataId("glasgow-fa");
        assertEquals(body.getId(), cup.getAuthorityId());
        assertEquals(db.getCountryByDataId("scotland").getId(), cup.getCountryId());
    }
}
