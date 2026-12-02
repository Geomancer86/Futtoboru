package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * RET-02c: "Follow the trainer" / "Follow the committee" on the open list. Every undecided man gets that voice's
 * choice as a draft, nothing is sent, a man already decided is left alone, and following the committee is exactly
 * its 1 May decision.
 */
public class FollowAdviceTests extends BaseTest {

    private static final Position[] LINES = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };
    private static final LocalDateTime APRIL = LocalDateTime.of(1889, 4, 20, 12, 0);

    private EngineTestWorld world;
    private ContractManager contracts;
    private Club mine;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        contracts = world.engine.getContractManager();
        mine = world.club(0);
        squad(world, mine, 24);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        world.game.setContractsSeason(1888);
        world.game.setGameDate(APRIL);
        // the secretary already decided two men
        mine.getContractForPlayer(mine.getPlayers().get(0).getId()).setRetain(PlayerContract.Retain.RETAINED);
        mine.getContractForPlayer(mine.getPlayers().get(0).getId()).setOfferedWage(ContractBand.ofShillings(50));
        mine.getContractForPlayer(mine.getPlayers().get(1).getId()).setRetain(PlayerContract.Retain.NOT_RETAINED);
    }

    /** {@code size} men of mixed ages and pay engaged for 1888-89: veterans, some on summer pay, two amateurs */
    public static void squad(EngineTestWorld world, Club club, int size) {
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
            p.getPerson().setLastname("Number" + i);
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

    private List<RetainedAdvice.Advice> advice() {
        return RetainedAdvice.forClub(world.game, Futtoboru.randomOf(application), mine, 1888, APRIL.toLocalDate());
    }

    private Map<PlayerContract, String> snapshot() {
        Map<PlayerContract, String> m = new java.util.LinkedHashMap<>();
        for (PlayerContract c : mine.getPlayerContracts()) {
            m.put(c, c.getRetain() + "/" + c.getOfferedWage() + "/" + c.getOfferedSummerWage());
        }
        return m;
    }

    @Test
    void followingTheTrainerDraftsEveryUndecidedManFromHisVerdict() {
        List<RetainedAdvice.Advice> before = advice();
        Map<PlayerContract, String> was = snapshot();
        ContractBand band = contracts.bandOf(mine, 1889);
        int undecided = 0;
        for (RetainedAdvice.Advice a : before) {
            undecided += FollowAdvice.undecided(a.contract()) ? 1 : 0;
        }
        assertEquals(22, undecided);

        FollowAdvice.Result result = contracts.followAdvice(mine, true);

        assertEquals(undecided, result.changed());
        int kept = 0;
        for (RetainedAdvice.Advice a : before) {
            PlayerContract c = a.contract();
            assertNull(c.getOfferSentDate(), "drafts only: nothing is sent");
            if (a.player() == mine.getPlayers().get(0) || a.player() == mine.getPlayers().get(1)) {
                assertEquals(was.get(c), c.getRetain() + "/" + c.getOfferedWage() + "/" + c.getOfferedSummerWage(),
                        "a man the secretary decided is left alone");
                continue;
            }
            RetainedAdvice.Voice t = a.trainer();
            if (t.verdict() == RetainedAdvice.Verdict.LET_GO) {
                assertEquals(PlayerContract.Retain.NOT_RETAINED, c.getRetain());
                assertTrue(result.letGo().contains(a.player()));
                continue;
            }
            kept++;
            assertEquals(PlayerContract.Retain.RETAINED, c.getRetain());
            assertTrue(result.kept().contains(a.player()));
            if (c.isAmateur()) {
                continue;
            }
            BigDecimal expected = t.verdict() == RetainedAdvice.Verdict.KEEP_IF_CHEAP && t.wage() != null ? t.wage()
                    : ContractTerms.askingWage(a.player(), band, APRIL.toLocalDate());
            assertEquals(0, expected.compareTo(c.getOfferedWage()), a.player().getPerson().getLastname());
            BigDecimal summer = c.hasSummerPay() ? ContractTerms.summerFor(expected, band) : BigDecimal.ZERO;
            assertEquals(0, summer.compareTo(c.getOfferedSummerWage()));
        }
        assertEquals(kept, result.kept().size());
        assertTrue(result.kept().size() > 0 && result.letGo().size() > 0, "a mixed squad: some kept, some let go");

        // a second press finds nobody undecided
        assertEquals(0, contracts.followAdvice(mine, true).changed());
    }

    @Test
    void followingTheCommitteeIsItsFirstOfMayDecision() {
        CommitteeView view = CommitteeView.of(world.game, Futtoboru.randomOf(application), mine,
                ContractManager.endingOf(mine, 1888), 1888, APRIL.toLocalDate());
        List<RetainedAdvice.Advice> before = advice();
        Map<PlayerContract, String> was = snapshot();

        FollowAdvice.Result result = contracts.followAdvice(mine, false);

        assertEquals(22, result.changed());
        for (RetainedAdvice.Advice a : before) {
            PlayerContract c = a.contract();
            assertNull(c.getOfferSentDate());
            CommitteeView.Choice choice = view.of(c);
            if (!choice.undecided()) {
                assertEquals(was.get(c), c.getRetain() + "/" + c.getOfferedWage() + "/" + c.getOfferedSummerWage());
                continue;
            }
            assertEquals(a.committee().verdict() == RetainedAdvice.Verdict.LET_GO,
                    c.getRetain() == PlayerContract.Retain.NOT_RETAINED, "the committee's advice is what it did");
            if (choice.keep() && choice.wage() != null) {
                assertEquals(choice.wage(), c.getOfferedWage());
                assertEquals(choice.summer(), c.getOfferedSummerWage());
            }
        }
        // the 1 May rule now has nobody left to decide: nothing moves
        Map<PlayerContract, String> after = snapshot();
        contracts.committeeDecides(mine, ContractManager.endingOf(mine, 1888), 1888, LocalDate.of(1889, 5, 1));
        assertEquals(after, snapshot());
    }

    @Test
    void aClosedListIsNotChangedByEitherPress() {
        world.game.setGameDate(LocalDateTime.of(1889, 3, 1, 12, 0));
        Map<PlayerContract, String> was = snapshot();
        assertEquals(0, contracts.followAdvice(mine, true).changed());
        assertEquals(0, contracts.followAdvice(mine, false).changed());
        assertEquals(was, snapshot());
    }

    @Test
    void theStatusLineSaysWhatChanged() {
        Player a = mine.getPlayers().get(2);
        Player b = mine.getPlayers().get(3);
        Player c = mine.getPlayers().get(4);
        String text = com.rndmodgames.futtoboru.tables.contracts.RetainedListScreenTable.followText(true,
                new FollowAdvice.Result(List.of(a, b), List.of(c)));
        assertTrue(text.contains("Number2, Number3"), text);
        assertTrue(text.contains("Number4"), text);
        assertTrue(text.startsWith(com.rndmodgames.localization.LanguageModLoader.getValue("retained_follow_as_trainer")),
                text);
        assertEquals(com.rndmodgames.localization.LanguageModLoader.getValue("retained_follow_none"),
                com.rndmodgames.futtoboru.tables.contracts.RetainedListScreenTable.followText(false,
                        new FollowAdvice.Result(new ArrayList<>(), new ArrayList<>())));
    }
}
