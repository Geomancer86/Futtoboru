package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;

/**
 * ARG67-HB (D85): the real 1967 Argentina pack in Historical mode. The Primera's dated sizes (22 to 1969, 21 in 1970...)
 * come from the AFA pyramid's expand rows through ReElectionManager.dataSize; a player who is president of the AFA meets
 * the HIST_BLOCK vote the day before its meeting of the year the size changes; with no seat history applies.
 */
@Tag("slow")
class HistBlockArgentina1967Tests extends BaseTest {

    private static final String BODY = "aafl";
    private static final String COMP = "argentine-primera-division";

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame start() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(1967L);
        app.prepareNewGame(1967L, "1967");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretario");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(argentina);
        return new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1967")).manager(owner)
                .countries(new ArrayList<>(List.of(argentina))).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("boca-juniors"))
                .worldMode(WorldMode.HISTORICAL).seed(1967L));
    }

    @Test
    void theSourcedSizesAreDatedDataAndASeatedPlayerMeetsTheVoteBeforeTheCut() {
        SaveGame g = start();
        League primera = null;
        for (League l : Leagues.all(g)) {
            if (COMP.equals(Leagues.dataIdOf(g, l))) {
                primera = l;
            }
        }
        assertNotNull(primera, "the Primera is in the 1967 world");
        assertEquals(22, primera.getLeagueClubs().size());
        assertEquals(22, ReElectionManager.dataSize(g, primera, LocalDate.of(1968, 4, 15)));
        assertEquals(22, ReElectionManager.dataSize(g, primera, LocalDate.of(1969, 4, 15)));
        assertEquals(21, ReElectionManager.dataSize(g, primera, LocalDate.of(1970, 4, 15)));
        assertEquals(19, ReElectionManager.dataSize(g, primera, LocalDate.of(1971, 4, 15)));
        assertEquals(18, ReElectionManager.dataSize(g, primera, LocalDate.of(1972, 4, 15)));
        assertEquals(17, ReElectionManager.dataSize(g, primera, LocalDate.of(1973, 4, 15)));

        LocalDate eve = LocalDate.of(1970, 4, 14);
        assertTrue(HistBlock.daily(g, eve, RandomSource.seeded(7), null).isEmpty(), "no seat: history decides, nothing asked");
        assertNull(HistBlock.minute(g, BODY, COMP, 1970));

        PoliticsState.of(g).presidencies().put(BODY + "/president", "1967-01-01");
        assertTrue(HistBlock.daily(g, LocalDate.of(1969, 4, 14), RandomSource.seeded(7), null).isEmpty(),
                "1969 has no change: 22 stays 22");
        List<Message> sent = HistBlock.daily(g, eve, RandomSource.seeded(7), null);
        assertEquals(1, sent.size(), "the president of the AFA meets the vote before the cut to 21");
        assertEquals(HistBlock.MSG, sent.get(0).getMessageType());
        assertNotNull(HistBlock.minute(g, BODY, COMP, 1970));
    }
}
