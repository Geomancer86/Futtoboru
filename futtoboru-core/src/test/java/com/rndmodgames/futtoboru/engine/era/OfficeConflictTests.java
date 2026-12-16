package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalManagers;
import com.rndmodgames.futtoboru.engine.internationals.NationalOffers;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * ASM-11: the dated office-conflict rule of a posts row: a president (or executive member) offered the national post
 * gets a choice letter; taking the post vacates the office, keeping the office refuses the post; an AI manager who is
 * the body's office-holder loses the post; a row without the rule bars nothing.
 */
@Tag("slow") // D111: 16 s, over the 2 s of a per-merge test
class OfficeConflictTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1968, 5, 1);
    private static final String ELECTORATE = "\"electorate\":[{\"from\":\"1967-01-01\",\"voters\":[{\"kind\":\"bloc\","
            + "\"of\":\"big\",\"weight\":1}],\"majority\":0.5}],\"terms\":[{\"from\":\"1967-01-01\",\"years\":2}]";
    private static final LivingHistoryData DATA = LivingHistoryData.parse(List.of("{\"bodies\":[{\"id\":\"assoc\","
            + "\"name\":\"Test Association\",\"authority\":\"auth\",\"from\":\"1950-01-01\",\"majority\":0.6,"
            + "\"memberClubs\":\"*\",\"country\":\"argentina\",\"confidence\":\"placeholder\",\"sources\":[\"x\"],"
            + "\"offices\":[{\"id\":\"executive\",\"seats\":4," + ELECTORATE + ",\"mayHoldWith\":[]},"
            + "{\"id\":\"president\",\"seats\":1," + ELECTORATE + ",\"mayHoldWith\":[]}]}]}"), null);
    private static final String SIDE = "nowhere";

    private static NationalData.Posts row(List<String> conflicts) {
        return new NationalData.Posts("p", "auth", LocalDate.of(1950, 1, 1), null, List.of(), null, 0, List.of(),
                "forbidden", "body-arranges", 0, 0, conflicts);
    }

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setSeed(11L);
        Person me = new Person();
        me.setId(7L);
        me.setName("Juan");
        me.setLastname("Secretario");
        Club club = new Club();
        club.setId(100L);
        club.setName("Some Club");
        club.setStaffId(3L, 7L);
        ClubCommittee cc = new ClubCommittee();
        cc.setSecretaryId(7L);
        club.setCommittee(cc);
        g.addClub(club);
        me.setCurrentClubId(100L);
        g.setOwner(me);
        return g;
    }

    private static SaveGame president() {
        SaveGame g = game();
        PoliticsState.of(g).presidencies().put("assoc/president", "1967-01-01");
        return g;
    }

    @Test
    void aPresidentOfferedThePostGetsTheChoiceLetterAndNothingIsTaken() {
        SaveGame g = president();
        NationalData.Posts rule = row(List.of("president", "executive"));
        assertEquals("president", OfficeConflict.held(g, DATA, rule).kind());
        assertTrue(OfficeConflict.offer(g, DATA, rule, SIDE, DAY, null));
        assertTrue(OfficeConflict.asked(g, SIDE));
        assertFalse(NationalJob.holds(g), "he is not appointed while the letter waits");
        Message m = OfficeConflict.letter(DATA, OfficeConflict.held(g, DATA, rule), SIDE, DAY);
        assertTrue(OfficeConflict.owns(m));
        assertTrue(m.getPlainTextMessage().contains("Why:"), m.getPlainTextMessage());
        assertEquals(4, OfficeConflict.data(m).length);
        assertFalse(OfficeConflict.answered(g, m));
        assertNull(OfficeConflict.held(president(), DATA, row(List.of())), "no rule row, no conflict");
        assertNull(OfficeConflict.held(game(), DATA, rule), "he holds no office");
    }

    @Test
    void takingThePostLeavesTheOfficeAndKeepingTheOfficeRefusesThePost() {
        NationalData nat = NationalData.of(GameData.loadDefault());
        NationalData.Posts rule = row(List.of("president"));
        SaveGame g = president();
        OfficeConflict.offer(g, DATA, rule, SIDE, DAY, null);
        assertTrue(OfficeConflict.take(g, DATA, rule, nat, Map.of(), SIDE, DAY, null));
        assertFalse(Presidency.holds(g, "assoc", "president"), "the chair is vacated");
        assertTrue(NationalJob.holds(g, SIDE));
        assertFalse(OfficeConflict.asked(g, SIDE));
        assertNull(g.getCurrentClub(), "dualRole forbidden: he left his club too");

        SaveGame k = president();
        OfficeConflict.offer(k, DATA, rule, SIDE, DAY, null);
        OfficeConflict.keep(k, SIDE);
        assertTrue(Presidency.holds(k, "assoc", "president"), "he kept the chair");
        assertFalse(NationalJob.holds(k));
        assertFalse(OfficeConflict.asked(k, SIDE));
    }

    @Test
    void anExecutiveMemberLeavesTheSeatToTakeThePost() {
        NationalData nat = NationalData.of(GameData.loadDefault());
        NationalData.Posts rule = row(List.of("executive"));
        SaveGame g = game();
        g.getDelegateBook().put(Committee.officeKey("assoc", "executive"), "1967");
        assertEquals("executive", OfficeConflict.held(g, DATA, rule).kind());
        assertTrue(OfficeConflict.take(g, DATA, rule, nat, Map.of(), SIDE, DAY, null));
        assertFalse(ExecSeat.seated(g, DATA.body("assoc"), ExecSeat.officeOf(DATA.body("assoc"))));
        assertTrue(NationalJob.holds(g, SIDE));
    }

    @Test
    void theShippedArgentinePostResolvesToItsBodyAndAnAfaPresidentGetsTheLetterThroughAccept() {
        NationalData nat = NationalData.of(GameData.loadDefault());
        String authority = "argentine-association-football-league";
        Map<String, String> bodies = Map.of(authority, "argentina");
        LivingHistoryData real = LivingHistoryData.loadDefault();
        NationalData.Posts row = NationalOffers.postsOf(nat, bodies, "argentina", DAY);
        assertNotNull(row, "the shipped row of the Argentine body on the day");
        assertNotNull(OfficeConflict.bodyOf(real, row.body()), "its era body resolves by authority");
        SaveGame g = game();
        g.getOwner().setReputation(95);
        PoliticsState.of(g).presidencies().put("aafl/president", "1967-01-01");
        NationalOffers.open(g, "argentina", DAY, "dismissed");
        NationalOffers.daily(g, nat, bodies, DAY, null);
        assertTrue(NationalOffers.vacancy(g, "argentina").invited(), "the Association writes to him");
        assertFalse(NationalOffers.accept(g, nat, bodies, "argentina", DAY, null), "not appointed");
        assertTrue(OfficeConflict.asked(g, "argentina"), "the OFFICE_CONFLICT letter asks which to leave");
        assertFalse(NationalJob.holds(g));
    }

    @Test
    void anAiManagerWhoIsTheBodysPresidentLosesThePost() {
        NationalData nat = NationalData.of(GameData.loadDefault());
        SaveGame g = game();
        NationalManagers.Post man = NationalManagers.ensure(g, nat, SIDE, DAY);
        assertNotNull(man);
        NationalData.Posts rule = row(List.of("president"));
        assertFalse(OfficeConflict.resolveAi(g, DATA, rule, SIDE, DAY), "another man is president");
        g.getOfficeHolders().put("assoc/president", new OfficeHolders.Holder(99L, man.fullName(), LocalDate.of(1967, 1, 1),
                LocalDate.of(1969, 1, 1), true).encode());
        assertTrue(OfficeConflict.resolveAi(g, DATA, rule, SIDE, DAY));
        assertNull(NationalManagers.post(g, SIDE), "he lost the post");
        assertNotNull(NationalOffers.vacancy(g, SIDE), "the post is on the job board");
    }
}
