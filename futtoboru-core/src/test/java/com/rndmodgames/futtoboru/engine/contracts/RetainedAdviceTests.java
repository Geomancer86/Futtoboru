package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * RET-02b: the retained-list advice. The trainer's and the committee's verdicts with their reasons (pure), and the
 * committee's promise on a seeded squad: its advice is the 1 May decision for an undecided man, and splitting the
 * view out of {@code committeeDecides} changed no outcome.
 */
class RetainedAdviceTests extends BaseTest {

    private static final Position[] LINES = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };
    private static final LocalDate MAY_DAY = LocalDate.of(1889, 5, 1);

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
        squad(mine, 24);
        squad(ai, 24);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
    }

    /** {@code size} men of mixed ages and pay engaged for 1888-89: some veterans, some on summer pay, two amateurs */
    private void squad(Club club, int size) {
        while (club.getPlayers().size() < size) {
            Person person = new Person();
            person.setId(world.game.getIdAllocator().nextId());
            Player player = new Player();
            player.setPerson(person);
            club.getPlayers().add(player);
        }
        for (int i = 0; i < club.getPlayers().size(); i++) {
            Player p = club.getPlayers().get(i);
            p.setId(p.getPerson().getId());
            p.getPerson().setName("Man");
            p.getPerson().setLastname(club.getName() + " " + i);
            p.getPerson().setBirthDate(LocalDateTime.of(1852 + (i * 7) % 19, 1 + i % 12, 1, 0, 0));
            p.getPerson().setCurrentClubId(club.getId());
            p.setPosition(LINES[i % LINES.length]);
            new PlayerAttributeGenerator().generatePlayerAttributes(p, p.getPerson(), world.game.getGameDate(),
                    RandomSource.seeded(p.getPerson().getId()));
            int type = i % 11 == 10 ? ContractType.AMATEUR : ContractType.PROFESSIONAL;
            PlayerContract c = new PlayerContract();
            c.setId(world.game.getIdAllocator().nextId());
            c.setPlayerId(p.getId());
            c.setClubId(club.getId());
            c.setContractType(type);
            c.setSeason(1888);
            c.setStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
            c.setEndDate(ContractCalendar.seasonEnd(1888));
            c.setWeeklyWage(ContractBand.ofShillings(type == ContractType.AMATEUR ? 0 : 20 + (i * 13) % 31));
            c.setSummerWage(ContractBand.ofShillings(type == ContractType.AMATEUR || i % 3 != 0 ? 0 : 12));
            club.addPlayerContract(c);
        }
    }

    private String decide(Club club) {
        List<PlayerContract> ending = ContractManager.endingOf(club, 1888);
        contracts.committeeDecides(club, ending, 1888, MAY_DAY);
        StringBuilder sb = new StringBuilder();
        for (PlayerContract c : ending) {
            sb.append(c.getPlayerId()).append(':').append(c.getRetain()).append('/').append(c.getOfferedWage())
                    .append('/').append(c.getOfferedSummerWage()).append(';');
        }
        return sb.toString();
    }

    /** The secretary marks two men; a third club has a big ground (no means cut) */
    private void marksAndARichClub() {
        mine.getContractForPlayer(mine.getPlayers().get(0).getId()).setRetain(PlayerContract.Retain.RETAINED);
        mine.getContractForPlayer(mine.getPlayers().get(0).getId()).setOfferedWage(ContractBand.ofShillings(50));
        mine.getContractForPlayer(mine.getPlayers().get(1).getId()).setRetain(PlayerContract.Retain.NOT_RETAINED);
        world.club(2).getStadium().setCapacity(40000);
        squad(world.club(2), 24);
    }

    private List<RetainedAdvice.Advice> advice(Club club) {
        return RetainedAdvice.forClub(world.game, Futtoboru.randomOf(application), club, 1888, MAY_DAY);
    }

    // --------------------------------------------------------------------------------- the committee's promise

    @Test
    void theSplitChangesNoOutcome() {
        marksAndARichClub();
        String digest = decide(ai) + "|" + decide(mine) + "|" + decide(world.club(2));
        // pinned on the pre-split committeeDecides (develop f57b56b8): same retains, offers and summer pay.
        // Re-pinned after FUT-03 IQ-ATTR-2 (merge 612daa703): ContractTerms.ability / ClubJudges.idsFor now count
        // footballIq for halves and forwards, an intended change in offers (passes at 2ca256411, the merge's parent).
        // Re-pinned 2026-12-14 (FIX-RED-1214): ECO-* money and the AI-trainer review changed the retain/offer figures again, no logic change here.
        // Re-pinned 2026-12-03: a later AI-economy change (committee wage planning, FIX-AIDEBT2/FIX-AIDEBT3/FIX-AIMONEY)
        // shifted the retain/offer figures; deterministic, independent of TR-6a/VH-3a, no logic change in RetainedAdvice.
        assertEquals(-1675961643, digest.hashCode(), digest); // re-pinned ARG68-09: asks stop at a small club's means
    }

    @Test
    void theCommitteesVerdictIsTheFirstOfMayDecisionForAnUndecidedMan() {
        marksAndARichClub();
        int undecided = 0;
        int letGo = 0;
        int cheap = 0;
        for (Club club : new Club[] { ai, mine, world.club(2) }) {
            List<RetainedAdvice.Advice> before = advice(club);
            assertEquals(ContractManager.endingOf(club, 1888).size(), before.size(), "one advice per ending man");
            List<Boolean> wasUndecided = new ArrayList<>();
            for (RetainedAdvice.Advice a : before) {
                wasUndecided.add(a.contract().getRetain() == null);
            }
            decide(club);
            for (int i = 0; i < before.size(); i++) {
                RetainedAdvice.Advice a = before.get(i);
                if (!wasUndecided.get(i)) {
                    continue;
                }
                undecided++;
                RetainedAdvice.Voice committee = a.committee();
                PlayerContract c = a.contract();
                if (committee.verdict() == RetainedAdvice.Verdict.LET_GO) {
                    letGo++;
                    assertEquals(PlayerContract.Retain.NOT_RETAINED, c.getRetain(), "let go means let go");
                    assertNull(committee.wage());
                } else {
                    cheap += committee.verdict() == RetainedAdvice.Verdict.KEEP_IF_CHEAP ? 1 : 0;
                    assertEquals(PlayerContract.Retain.RETAINED, c.getRetain(), "kept means kept");
                    assertEquals(0, c.getOfferedWage().compareTo(committee.wage()), "at the wage it named");
                }
            }
        }
        assertTrue(undecided > 60 && letGo > 0 && cheap > 0, undecided + " / " + letGo + " / " + cheap);
    }

    @Test
    void aManOverTheMeansIsKeptOnlyIfCheap() {
        // a 5000 ground cannot pay 24 professionals: the committee keeps them at its cut wage
        RetainedAdvice.Advice kept = null;
        for (RetainedAdvice.Advice a : advice(ai)) {
            if (!a.contract().isAmateur() && a.committee().verdict() != RetainedAdvice.Verdict.LET_GO) {
                kept = a;
                break;
            }
        }
        assertNotNull(kept);
        assertEquals(RetainedAdvice.Verdict.KEEP_IF_CHEAP, kept.committee().verdict());
        assertTrue(kept.committee().reasons().contains(RetainedAdvice.Reason.OVER_MEANS));
        assertEquals(RetainedAdvice.Reason.OVER_MEANS, kept.committee().reasons().get(0), "money speaks first");
        // the rich club's committee keeps its best man outright
        squad(world.club(2), 24);
        world.club(2).getStadium().setCapacity(40000);
        RetainedAdvice.Advice best = advice(world.club(2)).get(0);
        assertEquals(RetainedAdvice.Verdict.KEEP, best.committee().verdict());
        assertFalse(best.committee().reasons().contains(RetainedAdvice.Reason.OVER_MEANS));
    }

    // ------------------------------------------------------------------------------------------ pure voices

    private static final Map<String, Double> W = RetainedAdvice.defaults();

    private static ContractBand band() {
        ContractBand b = new ContractBand();
        b.setSeasonWageMin(ContractBand.pounds(BigDecimal.valueOf(20)));
        b.setSeasonWageMax(ContractBand.pounds(BigDecimal.valueOf(50)));
        b.setMinimumSquad(16);
        b.setSquadSize(20);
        return b;
    }

    private static CommitteeView.Choice choice(CommitteeView.Release release, int askShillings) {
        PlayerContract c = new PlayerContract();
        c.setContractType(ContractType.PROFESSIONAL);
        BigDecimal ask = ContractBand.ofShillings(askShillings);
        return new CommitteeView.Choice(c, new Player(), 5, true, release, ask, release == null ? ask : null,
                release == null ? BigDecimal.ZERO : null);
    }

    @Test
    void aVeteranIsLetGoByBothForHisAge() {
        RetainedAdvice.TrainerFacts old = new RetainedAdvice.TrainerFacts(6.2, 8, 22, 35, 80, 0, 50, 3, 2);
        RetainedAdvice.Voice trainer = RetainedAdvice.trainer(old, band(), ContractBand.ofShillings(30), W);
        assertEquals(RetainedAdvice.Verdict.LET_GO, trainer.verdict());
        assertEquals(RetainedAdvice.Reason.AGE_VETERAN, trainer.reasons().get(0));
        assertNull(trainer.wage());

        RetainedAdvice.CommitteeFacts facts = new RetainedAdvice.CommitteeFacts(false, 30, 20, 50, false, false, 1,
                false, false);
        RetainedAdvice.Voice committee = RetainedAdvice.committee(facts, choice(CommitteeView.Release.VETERAN, 30), W);
        assertEquals(RetainedAdvice.Verdict.LET_GO, committee.verdict());
        assertEquals(RetainedAdvice.Reason.AGE_VETERAN, committee.reasons().get(0));
        assertNull(committee.wage());
    }

    @Test
    void aFavouriteOfTheCrowdIsKeptForTheTown() {
        RetainedAdvice.CommitteeFacts facts = new RetainedAdvice.CommitteeFacts(false, 42, 20, 50, true, false, 4,
                true, false);
        RetainedAdvice.Voice committee = RetainedAdvice.committee(facts, choice(null, 42), W);
        assertEquals(RetainedAdvice.Verdict.KEEP, committee.verdict());
        assertEquals(RetainedAdvice.Reason.CROWD_FAVOURITE, committee.reasons().get(0));
        assertTrue(committee.reasons().contains(RetainedAdvice.Reason.WAGE_HIGH));
        assertTrue(committee.reasons().contains(RetainedAdvice.Reason.SUMMER_PAY));
        assertEquals(ContractBand.ofShillings(42), committee.wage());
    }

    @Test
    void theTrainerKeepsHisBestMenAndNamesAPriceForTheDoubtful() {
        RetainedAdvice.TrainerFacts star = new RetainedAdvice.TrainerFacts(7.1, 20, 22, 26, 80, 0, 60, 1, 2);
        RetainedAdvice.Voice keep = RetainedAdvice.trainer(star, band(), ContractBand.ofShillings(40), W);
        assertEquals(RetainedAdvice.Verdict.KEEP, keep.verdict());
        assertEquals(RetainedAdvice.Reason.NO_COVER, keep.reasons().get(0), "the heaviest reason first");
        assertTrue(keep.reasons().containsAll(List.of(RetainedAdvice.Reason.FORM_GOOD,
                RetainedAdvice.Reason.FIRST_ELEVEN, RetainedAdvice.Reason.AGE_PRIME)));

        // seldom picked (-1.5) but young and rising (+1): keep if cheap, at 80% of his 30s ask = 24s
        RetainedAdvice.TrainerFacts reserve = new RetainedAdvice.TrainerFacts(0, 3, 22, 20, 80, 0, 50, 4, 2);
        RetainedAdvice.Voice cheap = RetainedAdvice.trainer(reserve, band(), ContractBand.ofShillings(30), W);
        assertEquals(RetainedAdvice.Verdict.KEEP_IF_CHEAP, cheap.verdict());
        assertEquals(ContractBand.ofShillings(24), cheap.wage());
        assertEquals(RetainedAdvice.Reason.SELDOM_PICKED, cheap.reasons().get(0), "the doubt first");

        // out for a month, low in spirits, past his prime: let go
        RetainedAdvice.TrainerFacts crock = new RetainedAdvice.TrainerFacts(5.5, 4, 22, 30, 40, 30, 20, 4, 2);
        RetainedAdvice.Voice go = RetainedAdvice.trainer(crock, band(), ContractBand.ofShillings(30), W);
        assertEquals(RetainedAdvice.Verdict.LET_GO, go.verdict());
        assertTrue(go.reasons().containsAll(List.of(RetainedAdvice.Reason.LONG_INJURY,
                RetainedAdvice.Reason.SPIRITS_LOW, RetainedAdvice.Reason.FORM_POOR)));
    }

    @Test
    void theDataWeightsAreTheCodeDefaults() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        assertNotNull(data);
        Map<String, Double> defaults = RetainedAdvice.defaults();
        int n = 0;
        for (DataRecord r : data.all(GameData.ADVICE_RULE)) {
            assertEquals("placeholder", r.str("confidence"), r.id());
            assertEquals(defaults.get(r.id()), r.decimal("value").doubleValue(), 1e-9, r.id());
            n++;
        }
        assertEquals(defaults.size(), n, "one record per rule");
        for (RetainedAdvice.Reason reason : RetainedAdvice.Reason.values()) {
            assertTrue(defaults.containsKey(reason.weightId()), reason.code());
        }
    }
}
