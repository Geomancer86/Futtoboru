package com.rndmodgames.futtoboru.engine.grounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.GroundBuilt;
import com.rndmodgames.futtoboru.data.GroundWork;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** GRD-VIS: a finished work is kept with the ground (kind, side, year, places) for the viewer; saves round-trip it. */
@Tag("slow") // D111: 22 s, over the 2 s of a per-merge test
class GroundBuiltTests extends BaseTest {

    private static final LocalDateTime MAY = LocalDateTime.of(1889, 5, 8, 4, 0);
    private SaveGame game;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
    }

    private void build(Club club, String kind, int places) {
        ClubCommittee c = CommitteeManager.ensure(game, club, application.random());
        c.getGroundWorks().add(new GroundWork(kind, MAY, MAY.plusWeeks(1), 1000, places));
        GroundWorks.daily(game, MAY.plusWeeks(1), null);
    }

    @Test
    void aFinishedWorkIsRecordedOnTheGroundAndDrawn() {
        Club club = game.getCurrentClub();
        club.getStadium().setCapacity(8000);
        build(club, GroundWorks.STAND, 1500);
        assertEquals(1, club.getStadium().getBuilt().size());
        GroundBuilt b = club.getStadium().getBuilt().get(0);
        assertEquals(GroundWorks.STAND, b.getKind());
        assertEquals(1889, b.getYear());
        assertEquals(1500, b.getPlaces());
        assertNotNull(b.getSide());
        assertEquals(9500, club.getStadium().getCapacity().intValue());
        assertNotNull(GroundStands.forGround(club.getStadium()));
        assertTrue(GroundWorks.builtLine(club).contains("1,500"), GroundWorks.builtLine(club));
    }

    @Test
    void anAiClubsWorksAreRecordedTheSameWay() {
        Club ai = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (!TeamSheets.isManaged(c, game) && c.getStadium() != null) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        ai.getStadium().setCapacity(10000);
        build(ai, GroundWorks.BANKING, 4000);
        assertEquals(1, ai.getStadium().getBuilt().size());
        String side = ai.getStadium().getBuilt().get(0).getSide();
        assertTrue("LEFT".equals(side) || "RIGHT".equals(side), side);
        assertNotNull(GroundStands.forGround(ai.getStadium()));
    }

    @Test
    void theWorksSurviveASaveRoundTripAndAnOldSaveLoadsWithNone() {
        Club club = game.getCurrentClub();
        club.getStadium().setCapacity(8000);
        build(club, GroundWorks.STAND, 1500);
        build(club, GroundWorks.FENCING, 500);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "GRD-VIS", LocalDateTime.of(2000, 1, 1, 0, 0)));
        Club back = loaded.getGame().getCurrentClub();
        assertEquals(2, back.getStadium().getBuilt().size());
        for (int i = 0; i < 2; i++) {
            GroundBuilt a = club.getStadium().getBuilt().get(i);
            GroundBuilt b = back.getStadium().getBuilt().get(i);
            assertEquals(a.getKind(), b.getKind());
            assertEquals(a.getSide(), b.getSide());
            assertEquals(a.getYear(), b.getYear());
            assertEquals(a.getPlaces(), b.getPlaces());
        }
        assertEquals(10000, back.getStadium().getCapacity().intValue());
    }

    /** STANDS-ALL (D31): a save from before GRD-VIS has the finished works in the committee but none on the ground. */
    @Test
    void anOldSaveWithoutBuiltRecordsGetsThemBackFilledOnceOnLoad() {
        Club club = game.getCurrentClub();
        club.getStadium().setCapacity(8000);
        build(club, GroundWorks.STAND, 1500);
        build(club, GroundWorks.BANKING, 4000);
        build(club, GroundWorks.TURNSTILES, 0);
        java.util.List<GroundBuilt> before = new java.util.ArrayList<>(club.getStadium().getBuilt());
        assertEquals(3, before.size());
        club.getStadium().getBuilt().clear(); // an old save has no "built" key at all
        LoadResult old = SaveCodec.decode(SaveCodec.encode(game, "GRD-VIS", LocalDateTime.of(2000, 1, 1, 0, 0)));
        Club back = old.getGame().getCurrentClub();
        assertEquals(3, back.getStadium().getBuilt().size());
        for (int i = 0; i < 3; i++) {
            GroundBuilt a = before.get(i);
            GroundBuilt b = back.getStadium().getBuilt().get(i);
            assertEquals(a.getKind(), b.getKind());
            assertEquals(a.getSide(), b.getSide(), "the side the works would have gone up on");
            assertEquals(a.getYear(), b.getYear());
            assertEquals(a.getPlaces(), b.getPlaces());
        }
        assertTrue(GroundStands.forGround(back.getStadium()).structures(GroundStands.Side.valueOf(before.get(0).getSide()))
                .stream().anyMatch(s -> s.covered), "the stand is drawn again");
        // idempotent: nothing more to add, and a second round trip keeps three
        assertEquals(0, GroundWorks.backfillBuilt(old.getGame()));
        LoadResult again = SaveCodec.decode(SaveCodec.encode(old.getGame(), "GRD-VIS", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertEquals(3, again.getGame().getCurrentClub().getStadium().getBuilt().size());
        // a save with only the later works recorded keeps them and fills the earlier one in front
        back.getStadium().getBuilt().remove(0);
        assertEquals(1, GroundWorks.backfillBuilt(old.getGame()));
        assertEquals(GroundWorks.STAND, back.getStadium().getBuilt().get(0).getKind());
        assertEquals(3, back.getStadium().getBuilt().size());
    }
}
