package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG67-24 (D85, RB3-ARG-CBA-CLUBS): the Cordoba clubs reach the Torneo Regional and the Nacional 1967-72 as history did,
 * by edges naming the sourced club (no Liga table is sourced, D17), and the game says why: a history line (the edge's
 * {@code story} key) on the club's card and its start step.
 */
@org.junit.jupiter.api.Tag("slow")
class CordobaRoutesTests extends BaseTest {

    private static final String RACING = "racing-cordoba-1965";
    private static final String INSTITUTO = "instituto-atletico-central-cordoba";
    private static final String BELGRANO = "club-atletico-belgrano";
    private static final String TALLERES = "talleres-cordoba";

    private static void load() {
        new Futtoboru(1967L).prepareNewGame(1967L, "1967");
    }

    @Test
    void eachYearsEntrantsAreNamedWithTheirRealRoute() {
        load();
        String[][] expected = { { "1967", RACING, "route_story_cordoba_1967", "group 3" },
                { "1967", INSTITUTO, "route_story_cordoba_1967", "group 3" },
                { "1968", BELGRANO, "route_story_cordoba_1968", "Torneo Clasificaci" },
                { "1969", TALLERES, "route_story_cordoba_1969", "playoff with Sportivo Belgrano" },
                { "1970", TALLERES, "route_story_cordoba_1970", "beat Belgrano" },
                { "1971", BELGRANO, "route_story_cordoba_1971", "fixed place" },
                { "1972", BELGRANO, "route_story_cordoba_1972", "direct place" } };
        for (String[] e : expected) {
            List<String> stories = Qualification.stories(Qualification.rulesAt(Integer.parseInt(e[0])), e[1]);
            assertEquals(List.of(e[2]), stories, e[0] + " " + e[1]);
            String text = LanguageModLoader.format(stories.get(0));
            assertTrue(text.contains(e[3]), text);
            assertTrue(text.contains("In " + e[0]), text);
        }
    }

    @Test
    void aClubTheRowsDoNotNameHasNoLineAndTheGroupsStayWhole() {
        load();
        assertTrue(Qualification.stories(Qualification.rulesAt(1969), BELGRANO).isEmpty());
        assertTrue(Qualification.stories(Qualification.rulesAt(1969), RACING).isEmpty());
        assertTrue(Qualification.stories(Qualification.rulesAt(1967), "chaco-for-ever").isEmpty());
        // splitting a group's invitation keeps every club once, in its group, and the group's first club
        Qualification.Rule r1967 = Qualification.rulesAt(1967).stream()
                .filter(r -> "argentine-torneo-regional".equals(r.to())).findFirst().orElseThrow();
        List<String> groupC = new ArrayList<>();
        for (Qualification.Edge e : r1967.edges(Qualification.INVITATION)) {
            if ("GC".equals(e.stage())) {
                groupC.addAll(e.clubs());
            }
        }
        assertEquals(groupC.size(), groupC.stream().distinct().count());
        assertTrue(groupC.contains(RACING) && groupC.contains(INSTITUTO) && groupC.contains("chaco-for-ever"));
        assertEquals("chaco-for-ever", groupC.get(0), "the group's first club is unchanged");
    }

    @Test
    void theStartStepOfACordobaClubTellsTheYearsRoute() {
        load();
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(java.time.LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        NewCareerChoices choices = new NewCareerChoices().season(db.getSeasonByDataId("1967")).manager(owner)
                .countries(selected).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(RACING)).seed(1967L);
        String line = new NewCareerBuilder(new Futtoboru(1967L)).routeLine(choices);
        assertNotNull(line);
        assertEquals(LanguageModLoader.format("route_story_cordoba_1967"), line);
        assertFalse(line.contains("{"), line);
    }

    @Test
    void theConflictingChampionsAreNotPickedAndNotesKeepTheRoute() throws Exception {
        String json = new String(getClass().getResourceAsStream("/gamedata/season-1965/qualification.json").readAllBytes(),
                StandardCharsets.UTF_8);
        assertTrue(json.contains("1970 Liga champion (es Wikipedia list: Belgrano; the Talleres page: Talleres won the Oficial)"));
        assertTrue(json.contains("1972 Liga champion (es Wikipedia list: Instituto; the Belgrano page: Belgrano)"));
        assertTrue(json.contains("the row picks neither side for the champion"));
        assertTrue(json.contains("Sportivo Belgrano (low: its league is not stated on the page; the 1965 world holds no such club)"));
    }
}
