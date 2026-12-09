package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.recruitment.ScotchApproach;
import com.rndmodgames.futtoboru.engine.era.AmateurExpenses;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * SCOT-PLAY-2 slice 3: in a Dumbarton career of 1890-91 the English AI clubs send men north often enough that a season
 * (August 1890 to April 1891) sees several approaches to AI Scottish clubs ({@link ScotchProfessors#AI_A_WEEK_AMATEUR},
 * a placeholder rate), not one or none, and not a flood. The world is the real Scottish start; only the professors' day
 * ({@link ScotchProfessors#daily}) is stepped, so the count reads the rate alone. D31: the Scottish AI clubs answer
 * (kept, refused or gone), and they pick their expenses policy by their means.
 */
@Tag("slow")
class ScotchApproachRateTest extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aSeasonSeesSeveralApproachesFromEngland() {
        Futtoboru app = new Futtoboru(1890L);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if ("1890-91".equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview);
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        List<Country> selected = builder.defaultCountries(season, builder.countries(season));
        Country scotland = builder.startingCountries(season, selected).get(0);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1858, 5, 2, 0, 0));
        owner.setCountry(scotland);
        SaveGame game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(scotland).profession(db.getProfessionByDataId(Profession.SECRETARY))
                .club(db.getClubByDataId("dumbarton")).seed(1890L).ecsEngine(false));
        RandomSource root = Futtoboru.randomOf(app);
        Club mine = game.getCurrentClub();

        List<String> balances = new java.util.ArrayList<>();
        int generousAi = 0;
        int strictAi = 0;
        for (Club c : game.getAllClubs()) {
            if (c != mine && AmateurExpenses.applies(game, c, LocalDate.of(1890, 8, 1))) {
                balances.add(c.getClubBalance() == null ? "-" : c.getClubBalance().toPlainString());
                if (AmateurExpenses.GENEROUS.equals(AmateurExpenses.policyOf(game, c))) {
                    generousAi++;
                } else {
                    strictAi++;
                }
            }
        }
        assertEquals(AmateurExpenses.STRICT, AmateurExpenses.policyOf(game, mine), "the player's club starts strict");

        LocalDate from = LocalDate.of(1890, 8, 1);
        LocalDate to = LocalDate.of(1891, 4, 30);
        Set<Long> made = new HashSet<>();
        Set<String> outcomes = new HashSet<>();
        int toAi = 0;
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            ScotchProfessors.daily(game, d.atTime(4, 0), root);
            for (ScotchApproach a : game.getScotchApproaches()) { // settled ones are pruned after 60 days
                if (made.add(a.getId())) {
                    toAi += mine.getId().equals(a.getScotClub()) ? 0 : 1;
                }
                if (!a.isOpen()) {
                    outcomes.add(a.getStatus());
                }
            }
        }
        Log.info(Log.ENGINE_GAME, "SCOT-PLAY-2 rate: " + made.size() + " approaches Aug 1890-Apr 1891 (" + toAi
                + " to AI Scots), outcomes " + outcomes + "; AI expenses generous " + generousAi + ", strict "
                + strictAi + "; balances " + balances);
        assertTrue(made.size() >= 4, "several approaches a season: " + made.size());
        assertTrue(made.size() <= 40, "not a flood: " + made.size());
        assertTrue(toAi >= 3, "AI Scottish clubs are sought too (D31): " + toAi);
        assertTrue(generousAi + strictAi >= 15, "the AI Scots pay expenses: " + (generousAi + strictAi));
    }
}
