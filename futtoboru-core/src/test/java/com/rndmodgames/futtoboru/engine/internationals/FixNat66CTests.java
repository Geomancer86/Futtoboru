package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamStrength;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-NAT66C: withdrawals, own goals, singular words, the desk's next window, full scorer names. */
class FixNat66CTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1965, 5, 25);
    private static final CallUps.Fixture FIXTURE = new CallUps.Fixture("hc-1965-05-25-scotland-v-wales", DAY, "scotland",
            "wales", "Hampden Park, Glasgow", "friendly");

    private static final class Letters extends MessageManager {
        final List<Message> got = new ArrayList<>();

        Letters() {
            super(null);
        }

        @Override
        public void deliverMessage(Message message) {
            got.add(message);
        }
    }

    private static Player scot(long id) {
        Country c = new Country();
        c.setDataId("scotland");
        c.setCommonName("Scotland");
        Person person = new Person();
        person.setId(id);
        person.setName("Ian" + id);
        person.setLastname("Brodie" + id);
        person.setCountry(c);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        return p;
    }

    @Test
    void aManHurtAfterTheCallUpWithdrawsAndALetterNamesHim() {
        Club mine = new Club("Mine");
        mine.setId(1L);
        Player hurt = scot(150);
        hurt.setCallUp(DAY.atStartOfDay(), FIXTURE.id());
        hurt.setInjury(new PlayerInjury(InjuryKind.KNOCK, DAY.minusDays(3).atStartOfDay(), 30, null));
        mine.getPlayers().add(hurt);
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        game.setOwner(owner);
        game.setAllClubs(new ArrayList<>(List.of(mine)));
        game.setNationalPost(new NationalPost("scotland", DAY.minusYears(1)));
        Letters letters = new Letters();
        List<NationalWithdrawals.Withdrawal> out = NationalWithdrawals.daily(game, DAY.minusDays(3).atStartOfDay(), letters,
                List.of(FIXTURE), List.of(mine), AwayWindows.NONE, CallUps::countryName);
        assertEquals(1, out.size());
        assertNull(hurt.getCallUpMatch(), "he is no longer called up");
        assertEquals(1, letters.got.size());
        Message m = letters.got.get(0);
        assertEquals(NationalWithdrawals.MSG_WITHDRAWN, m.getMessageType());
        assertTrue(m.getPlainTextMessage().startsWith("Ian150 Brodie150 has withdrawn"), m.getPlainTextMessage());
        assertFalse(m.getPlainTextMessage().contains("P:150"), "no raw link marker");
        assertNotNull(m.getTextLinks());
    }

    @Test
    void aManFitOnTheMatchDayDoesNotWithdraw() {
        Player p = scot(1);
        p.setInjury(new PlayerInjury(InjuryKind.KNOCK, DAY.minusDays(9).atStartOfDay(), 5, null));
        assertFalse(NationalWithdrawals.hurtOn(p, DAY));
        p.setInjury(new PlayerInjury(InjuryKind.KNOCK, DAY.minusDays(3).atStartOfDay(), 30, null));
        assertTrue(NationalWithdrawals.hurtOn(p, DAY));
    }

    @Test
    void aGoalWithNoScorerIsAnOwnGoal() {
        List<String> names = InternationalPlay.withOwnGoals(List.of("Ian Brodie"), 2);
        assertEquals(2, names.size());
        assertEquals(InternationalPlay.ownGoal(), names.get(1));
        assertEquals(List.of(), InternationalPlay.withOwnGoals(List.of(), 0));
    }

    @Test
    void scorerNamesAreFull() {
        Player p = scot(7);
        NationalSelection.Squad squad = new NationalSelection.Squad(List.of(new NationalSelection.Chosen(p, new Club("C"))));
        assertEquals(List.of("Ian7 Brodie7"), InternationalPlay.names(squad, List.of(7L)));
    }

    @Test
    void capsAndGoalsReadInTheSingular() {
        assertEquals("1 goal in 1 cap", NationalWords.goalsInCaps(1, 1));
        assertEquals("3 goals in 2 caps", NationalWords.goalsInCaps(3, 2));
        assertEquals("1 cap, 1 goal", NationalWords.capsAndGoals(1, 1));
        assertEquals("12 caps, 0 goals", NationalWords.capsAndGoals(12, 0));
    }

    @Test
    void aKeeperNeverScoresWhereverTheSheetPutHim() {
        Player keeper = scot(1);
        keeper.setPosition(Position.GOALKEEPER);
        Player forward = scot(2);
        forward.setPosition(Position.CENTRE_FORWARD);
        TeamSheet sheet = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        sheet.setPlayerId(8, 1L); // the sheet even puts the keeper at centre forward
        sheet.setPlayerId(9, 2L);
        java.util.Map<Long, Player> squad = java.util.Map.of(1L, keeper, 2L, forward);
        RandomSource random = RandomSource.seeded(5L);
        int keeperGoals = 0;
        for (int i = 0; i < 2000; i++) {
            if (TeamStrength.pickScorer(sheet, squad, random) == keeper) {
                keeperGoals++;
            }
        }
        assertTrue(keeperGoals < 20, "the keeper scored " + keeperGoals + " of 2000");
    }
}
