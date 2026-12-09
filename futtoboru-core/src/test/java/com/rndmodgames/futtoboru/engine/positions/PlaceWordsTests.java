package com.rndmodgames.futtoboru.engine.positions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData;
import com.rndmodgames.futtoboru.tables.recruitment.ListControls;
import com.rndmodgames.futtoboru.tables.squad.TeamSheetEditor;

/**
 * POS-c (D31, D80): the places of POS-a wherever a position shows or decides: a 1965 River Plate sheet names its
 * slots by the modern places, an AI club short of a centre back looks for one first, a 1965 list filters on the
 * modern places; an 1888 sheet, list and squad read exactly as before.
 */
class PlaceWordsTests {

    private static final LocalDate RIVER_1965 = LocalDate.of(1965, 4, 4);
    private static final LocalDate PRESTON_1888 = LocalDate.of(1888, 9, 8);

    @Test
    void riverPlate1965TeamSheetShowsModernSlotNames() {
        List<Place> slots = TeamSheetEditor.slotPlaces(TeamShape.FOUR_TWO_FOUR, "argentina", RIVER_1965);
        List<String> ids = new ArrayList<>();
        for (Place p : slots) {
            ids.add(p.id());
            assertTrue(p.labelKey(RIVER_1965).startsWith("position_place_"), p.id());
        }
        assertEquals(List.of("gk", "rb", "cb", "cb", "lb", "dm", "cm", "rw", "st", "st", "lw"), ids);
        // an 1888 2-3-5 keeps the old words, slot for slot
        List<Place> old = TeamSheetEditor.slotPlaces(TeamShape.TWO_THREE_FIVE, "england", PRESTON_1888);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            assertSame(TeamShape.TWO_THREE_FIVE.slot(s), old.get(s).position());
            assertEquals(TeamShape.TWO_THREE_FIVE.slot(s).labelKey(PRESTON_1888), old.get(s).labelKey(PRESTON_1888));
        }
    }

    @Test
    void anAi1965ClubShortOfACentreBackTargetsACentreBack() {
        List<Player> men = new ArrayList<>(List.of(man(Position.GOALKEEPER), man(Position.FULL_BACK),
                man(Position.FULL_BACK), man(Position.WING_HALF), man(Position.WING_HALF), man(Position.RIGHT_WING),
                man(Position.STRIKER), man(Position.STRIKER), man(Position.LEFT_WING)));
        Club club = club("argentina", men);
        Place gap = PlaceNeeds.shortPlace(club, TeamShape.FOUR_TWO_FOUR, RIVER_1965);
        assertEquals("cb", gap.id(), "two full backs read as the sided places: no centre back");

        Player striker = man(Position.STRIKER);
        Player stopper = man(Position.CENTRE_HALF);
        List<Player> ranked = PlaceNeeds.gapFirst(List.of(striker, stopper), club, gap, RIVER_1965);
        assertSame(stopper, ranked.get(0), "the centre back comes before a better-ranked striker");

        // the same club in 1888 reads lines, not places: nothing is short by place, the order stands
        Club old = club("england", men);
        assertNull(PlaceNeeds.shortPlace(old, TeamShape.TWO_THREE_FIVE, PRESTON_1888));
        assertEquals(List.of(striker, stopper), PlaceNeeds.gapFirst(List.of(striker, stopper), old, null, PRESTON_1888));
    }

    @Test
    void a1965RecruitmentFilterOffersModernPlaces() {
        List<String> ids = new ArrayList<>();
        for (Place p : ListControls.placeChoices(RIVER_1965, "argentina")) {
            ids.add(p.id());
        }
        assertTrue(ids.containsAll(List.of("gk", "rb", "cb", "lb", "dm", "cm", "am", "rw", "lw", "st")), ids.toString());
        assertTrue(ListControls.placeChoices(PRESTON_1888, "england").isEmpty(), "1888 keeps the line box");

        List<CandidateListData.Item<String>> items = List.of(
                new CandidateListData.Item<>("a", "A", 25, Position.CENTRE_HALF, 0, 0, 1, false, "", 0, false, "cb"),
                new CandidateListData.Item<>("b", "B", 25, Position.FULL_BACK, 0, 0, 1, false, "", 0, false, "rb"));
        List<CandidateListData.Item<String>> cbs = CandidateListData.apply(items, null, false,
                new CandidateListData.Filter(null, false, null, "cb"));
        assertEquals(1, cbs.size());
        assertEquals("a", cbs.get(0).ref());
    }

    private static Player man(Position position) {
        Player p = new Player();
        p.setPosition(position);
        p.setDexterity(10f);
        return p;
    }

    private static Club club(String country, List<Player> players) {
        Country c = new Country();
        c.setDataId(country);
        Club club = new Club("test");
        club.setCountry(c);
        club.setPlayers(players);
        return club;
    }
}
