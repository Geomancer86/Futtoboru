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

/** ARG68-04r/s/t/u: a club of each of the seven new provincial leagues starts 1967 with their provincial league's matches on the list. */
@Tag("slow") // builds the 1967 world, no day is played
class ProvincialLeagues1967FixturesTest extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void gimnasiaMeetsTheFourOtherClubsHomeAndAway() {
        meetsHomeAndAway("gimnasia-y-esgrima-de-jujuy", List.of("talleres-perico", "altos-hornos-zapla", "independiente-jujuy",
                "atletico-gorriti-jujuy"));
    }

    @Test
    void sarmientoMeetsTheSixOtherClubsOfCatamarcaHomeAndAway() {
        meetsHomeAndAway("sarmiento-catamarca", List.of("atletico-policial-catamarca", "velez-sarsfield-catamarca",
                "americo-tesorieri-catamarca", "defensores-del-norte-catamarca", "juventud-unida-de-santa-rosa-catamarca",
                "deportivo-sumalao-catamarca"));
    }

    @Test
    void estudiantesMeetsTheFourOtherClubsOfSanLuisHomeAndAway() {
        meetsHomeAndAway("estudiantes-san-luis", List.of("defensores-del-oeste-san-luis", "juventud-unida-san-luis",
                "deportivo-pringles-san-luis", "lafinur-san-luis"));
    }

    @Test
    void tesorieriMeetsTheFourOtherClubsOfLaRiojaHomeAndAway() {
        meetsHomeAndAway("americo-tesorieri-la-rioja", List.of("union-la-rioja", "rioja-juniors-la-rioja",
                "san-lorenzo-de-varga-la-rioja", "atletico-riojano-la-rioja"));
    }

    @Test
    void chacoForEverMeetsTheSixOtherClubsOfChacoHomeAndAway() {
        meetsHomeAndAway("chaco-for-ever", List.of("sarmiento-resistencia", "don-orione-barranqueras",
                "central-norte-argentino-chaco", "independiente-tirol-chaco", "velez-sarsfield-libertad-chaco", "fontana-chaco"));
    }

    @Test
    void patronatoMeetsTheFiveOtherClubsOfParanaHomeAndAway() {
        meetsHomeAndAway("club-atletico-patronato", List.of("atletico-parana", "sportivo-urquiza-parana", "penarol-parana",
                "belgrano-parana", "talleres-parana"));
    }

    @Test
    void centralCordobaMeetsTheFourOtherClubsOfSantiagoHomeAndAway() {
        meetsHomeAndAway("club-atletico-central-cordoba-santiago-del-estero", List.of(
                "club-atletico-mitre-santiago-del-estero", "sarmiento-santiago-del-estero", "guemes-santiago-del-estero",
                "agua-y-energia-la-banda"));
    }

    @Test // ARG67R-01: five clubs and eight matches before
    void talleresMeetsTheSixOtherClubsOfCordobaHomeAndAway() {
        meetsHomeAndAway("talleres-cordoba", List.of("racing-cordoba-1965", "instituto-atletico-central-cordoba",
                "club-atletico-general-paz-juniors", "club-atletico-belgrano", "sportivo-belgrano-san-francisco",
                "las-palmas-cordoba"));
    }

    private static void meetsHomeAndAway(String managed, List<String> others) {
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
        Club pick = db.getClubByDataId(managed);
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
        for (String club : others) {
            assertTrue(rivals.contains(club + " home") && rivals.contains(club + " away"), club + " in " + rivals);
        }
        assertEquals(1967, days.iterator().next().getYear());
        assertTrue(days.iterator().next().isBefore(LocalDate.of(1967, 6, 1)), "the first match is before June: " + days);
    }
}
