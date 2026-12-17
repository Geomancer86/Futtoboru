package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/** ARG68-04r: Gimnasia de Jujuy starts 1967 with the Liga Jujena's matches on its list (it had none from January to May). */
@Tag("slow") // builds the 1967 world, no day is played
class Jujuy1967FixturesTest extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void gimnasiaMeetsTheFourOtherClubsHomeAndAway() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(1967L);
        app.prepareNewGame(1967L, "1967");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(argentina);
        Club pick = db.getClubByDataId("gimnasia-y-esgrima-de-jujuy");
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1967"))
                .manager(owner).countries(new ArrayList<>(List.of(argentina))).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(pick).ecsEngine(false).seed(1967L));
        Club mine = game.getCurrentClub();
        Set<String> rivals = new TreeSet<>();
        Set<LocalDate> days = new TreeSet<>();
        for (Match m : mine.getScheduledMatches()) {
            if (m.getMatchType() == null || m.getMatchType() == Match.FRIENDLY_MATCH) {
                continue;
            }
            Long other = mine.getId().equals(m.getHomeClubId()) ? m.getAwayClubId() : m.getHomeClubId();
            rivals.add(game.getClubById(other).getDataId() + (mine.getId().equals(m.getHomeClubId()) ? " home" : " away"));
            days.add(m.getMatchDateTime().toLocalDate());
        }
        System.out.println("ARG68-04r start " + game.getGameDate().toLocalDate() + " matches " + days + " " + rivals);
        for (String club : List.of("talleres-perico", "altos-hornos-zapla", "independiente-jujuy", "atletico-gorriti-jujuy")) {
            assertTrue(rivals.contains(club + " home") && rivals.contains(club + " away"), club + " in " + rivals);
        }
        assertEquals(1967, days.iterator().next().getYear());
        assertTrue(days.iterator().next().isBefore(LocalDate.of(1967, 6, 1)), "the first match is before June: " + days);
    }
}
