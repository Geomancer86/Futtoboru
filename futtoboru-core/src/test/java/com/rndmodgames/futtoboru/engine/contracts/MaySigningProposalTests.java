package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SigningProposal;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.system.generators.PositionAssigner;

/**
 * BUG-12: on 1 May the committee does not sign men for the player's club unasked. A letter (needs a reply, three days)
 * proposes them; he strikes names and signs the rest, or the committee signs them all when he does not answer. An AI
 * club still fills its squad at once (D31).
 */
class MaySigningProposalTests extends BaseTest {

    private static final Position[] TWO_THREE_FIVE = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };

    private EngineTestWorld world;
    private ContractManager contracts;
    private Club mine;
    private Club ai;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        contracts = world.engine.getContractManager();
        mine = world.club(0);
        ai = world.club(1);
        for (Club club : new Club[] { mine, ai }) {
            for (int i = 0; i < club.getPlayers().size(); i++) {
                Player p = club.getPlayers().get(i);
                p.setId(p.getPerson().getId());
                p.getPerson().setName("Man");
                p.getPerson().setLastname(club.getName() + " " + i);
                p.getPerson().setBirthDate(LocalDateTime.of(1865, 1, 1, 0, 0));
                p.getPerson().setCurrentClubId(club.getId());
                p.setPosition(TWO_THREE_FIVE[i]);
                new PlayerAttributeGenerator().generatePlayerAttributes(p, p.getPerson(), world.game.getGameDate(),
                        RandomSource.seeded(p.getPerson().getId()));
                PlayerContract c = new PlayerContract();
                c.setId(world.game.getIdAllocator().nextId());
                c.setPlayerId(p.getId());
                c.setClubId(club.getId());
                c.setContractType(ContractType.PROFESSIONAL);
                c.setSeason(1888);
                c.setStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
                c.setEndDate(ContractCalendar.seasonEnd(1888));
                c.setWeeklyWage(ContractBand.ofShillings(30));
                c.setSummerWage(ContractBand.ofShillings(0));
                club.addPlayerContract(c);
            }
        }
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        // the keeper and three more are let go; the AI club's committee decides all its men itself
        day(1889, 4, 16);
        for (int i = 0; i < 4; i++) {
            contracts.release(mine.getContractForPlayer(mine.getPlayers().get(i).getId()));
        }
        day(1889, 5, 1);
    }

    private void day(int year, int month, int day) {
        LocalDateTime date = LocalDateTime.of(year, month, day, 4, 0);
        world.game.setGameDate(date);
        contracts.afterDay(date);
    }

    private List<Message> messages(String type) {
        List<Message> out = new ArrayList<>();
        for (Message m : world.game.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                out.add(m);
            }
        }
        return out;
    }

    @Test
    void theMenAreProposedInALetterNotSigned() {
        SigningProposal proposal = world.game.getProposedSignings();
        assertNotNull(proposal, "the squad has no keeper: men are proposed");
        assertTrue(proposal.getPlayers().size() >= 1);
        assertEquals(proposal.getPlayers().size(), proposal.getLines().size());
        assertFalse(PositionAssigner.canFieldTwoThreeFive(mine.getPlayers()), "nobody signed yet");
        for (Long id : proposal.getPlayers()) {
            assertNull(mine.getContractForPlayer(id), "not engaged: " + id);
            assertTrue(world.game.getFreeAgents().stream().anyMatch(p -> id.equals(p.getId())), "still a free agent");
        }
        List<Message> letters = messages(ContractManager.MESSAGE_SIGNING_PROPOSAL);
        assertEquals(1, letters.size());
        Message letter = letters.get(0);
        assertEquals(Boolean.TRUE, letter.getNeedsReply());
        assertEquals(java.time.LocalDate.of(1889, 5, 4), letter.getReplyBy().toLocalDate());
        assertTrue(ReplyMarks.awaiting(world.game, letter, java.time.LocalDate.of(1889, 5, 2)));
        assertTrue(letter.getPlainTextMessage().contains(proposal.getLines().get(0)));
    }

    @Test
    void strikeOneAndSignTheRest() {
        SigningProposal proposal = world.game.getProposedSignings();
        int proposed = proposal.getPlayers().size();
        Long struck = proposal.getPlayers().get(0);
        int before = mine.getPlayers().size();
        int signed = contracts.answerProposal(Set.of(struck), false);
        assertEquals(proposed - 1, signed);
        assertEquals(before + proposed - 1, mine.getPlayers().size());
        assertNull(mine.getContractForPlayer(struck), "the struck man is not engaged");
        assertTrue(world.game.getFreeAgents().stream().anyMatch(p -> struck.equals(p.getId())));
        assertNull(world.game.getProposedSignings());
        assertTrue(ReplyMarks.answered(world.game, messages(ContractManager.MESSAGE_SIGNING_PROPOSAL).get(0)));
        for (Player p : mine.getPlayers()) {
            assertNotNull(mine.getContractForPlayer(p.getId()));
            assertEquals(Integer.valueOf(1889), mine.getContractForPlayer(p.getId()).getSeason());
        }
    }

    @Test
    void noAnswerAndTheCommitteeSignsThemAllAndSaysSo() {
        int proposed = world.game.getProposedSignings().getPlayers().size();
        int before = mine.getPlayers().size();
        day(1889, 5, 4);
        assertNotNull(world.game.getProposedSignings(), "the last day to answer");
        day(1889, 5, 5);
        assertNull(world.game.getProposedSignings());
        assertEquals(before + proposed, mine.getPlayers().size());
        assertTrue(PositionAssigner.canFieldTwoThreeFive(mine.getPlayers()));
        assertEquals(1, messages(ContractManager.MESSAGE_SIGNING_DONE).size());
    }

    @Test
    void anAiClubStillFillsItsSquadAtOnce() {
        ContractBand band = contracts.bandOf(ai, 1889);
        assertTrue(ai.getPlayers().size() >= band.getMinimumSquad());
        assertTrue(PositionAssigner.canFieldTwoThreeFive(ai.getPlayers()));
        assertEquals(Long.valueOf(mine.getId()), world.game.getProposedSignings().getClub(), "only the player's club is asked");
    }
}
