package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;

/**
 * SUB-05c (D73, ERA_RULES_1946_1966.md 6.4): in the instant result a keeper replaced by an outfield substitute sends
 * the best-handling fit outfield man in goal and the substitute plays his place, as the ECS engine does.
 */
class SubstituteKeeperSwapTests {

    private static final InstantSubstitutes.Rule INJURY = new InstantSubstitutes.Rule(SubstituteReason.INJURY, 1);
    private static final int HANDLER_SLOT = 7;

    /** Contract club 1 (no reserve keeper), every reserve on the bench, the inside right a fine handler. */
    private static Club club() {
        return MatchEngineContractTests.club(1, 100, 13);
    }

    private static TeamSheet sheet(Club club) {
        TeamSheet s = MatchEngineContractTests.sheet(club);
        List<Long> reserves = new ArrayList<>();
        for (Player p : TeamSheets.available(club)) {
            if (!s.isSelected(p.getId())) {
                reserves.add(p.getId());
            }
        }
        s.setBench(reserves);
        return s;
    }

    private static Player at(Club club, TeamSheet sheet, int slot) {
        return TeamSheets.squadById(club).get(sheet.getPlayerId(slot));
    }

    private static List<Substitution> decide(Club club, TeamSheet sheet, List<MatchInjury> hurt) {
        return InstantSubstitutes.decide(INJURY, sheet, club, hurt, () -> RandomSource.seeded(7).fork("subs:test"));
    }

    @Test
    void theBestHandlerGoesInGoalAndTheSubstitutePlaysHisPlace() {
        Club club = club();
        TeamSheet sheet = sheet(club);
        Player handler = at(club, sheet, HANDLER_SLOT);
        handler.setShotStopping(23f);
        handler.setHandToHand(23f);
        Player keeper = at(club, sheet, 0);
        List<Substitution> made = decide(club, sheet,
                List.of(new MatchInjury(keeper.getPerson().getId(), InjuryKind.CARRIED_OFF, 20, null, 9)));
        assertEquals(1, made.size());
        Substitution s = made.get(0);
        assertEquals(keeper.getId(), s.getOffId());
        assertNotEquals(Position.GOALKEEPER, TeamSheets.squadById(club).get(s.getOnId()).getPosition());
        assertEquals(handler.getId(), s.getKeeperId(), "the best handler takes the gloves");
        TeamSheet after = InstantSubstitutes.sheetsAfter(sheet, made).get(0);
        assertEquals(handler.getId(), after.getPlayerId(0), "he keeps goal");
        assertEquals(s.getOnId(), after.getPlayerId(HANDLER_SLOT), "the substitute plays his place");
    }

    @Test
    void aHurtManIsPassedOverForTheNextBestHandler() {
        Club club = club();
        TeamSheet sheet = sheet(club);
        Player handler = at(club, sheet, HANDLER_SLOT);
        handler.setShotStopping(23f);
        handler.setHandToHand(23f);
        Player second = at(club, sheet, 3);
        second.setShotStopping(22f);
        second.setHandToHand(22f);
        Player keeper = at(club, sheet, 0);
        List<Substitution> made = decide(club, sheet, List.of(
                new MatchInjury(handler.getPerson().getId(), InjuryKind.PASSENGER, 75, null, 3),
                new MatchInjury(keeper.getPerson().getId(), InjuryKind.CARRIED_OFF, 80, null, 9)));
        assertEquals(1, made.size());
        assertEquals(keeper.getId(), made.get(0).getOffId(), "the late passenger plays on; the keeper is replaced");
        assertEquals(second.getId(), made.get(0).getKeeperId(), "the hurt handler is passed over");
    }

    @Test
    void aReserveKeeperStillTakesTheKeepersPlace() {
        Club club = InstantSubstitutesTestsAccess.clubWithReserveKeeper();
        TeamSheet sheet = sheet(club);
        Player keeper = at(club, sheet, 0);
        List<Substitution> made = decide(club, sheet,
                List.of(new MatchInjury(keeper.getPerson().getId(), InjuryKind.CARRIED_OFF, 20, null, 9)));
        assertEquals(1, made.size());
        assertEquals(Position.GOALKEEPER, TeamSheets.squadById(club).get(made.get(0).getOnId()).getPosition());
        assertNull(made.get(0).getKeeperId());
        assertEquals(made.get(0).getOnId(), InstantSubstitutes.sheetsAfter(sheet, made).get(0).getPlayerId(0));
    }

    @Test
    void handlingIsReadAsTheEcsEngineReadsIt() {
        Player p = new Player();
        assertEquals(13.0, InstantSubstitutes.handling(p), 1e-9);
        p.setShotStopping(21f);
        p.setHandToHand(15f);
        assertEquals(18.0, InstantSubstitutes.handling(p), 1e-9);
    }

    /** A contract club with a reserve keeper on its books (as {@code InstantSubstitutesTests}). */
    private static final class InstantSubstitutesTestsAccess {
        static Club clubWithReserveKeeper() {
            Club c = club();
            com.rndmodgames.futtoboru.data.Person person = new com.rndmodgames.futtoboru.data.Person();
            person.setId(114L);
            Player keeper = new Player();
            keeper.setId(5114L);
            keeper.setPerson(person);
            keeper.setPosition(Position.GOALKEEPER);
            keeper.setSpeed(12f);
            keeper.setShotStopping(12f);
            c.getPlayers().add(keeper);
            return c;
        }
    }
}
