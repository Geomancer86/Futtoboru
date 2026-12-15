package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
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
import com.rndmodgames.futtoboru.data.RetainedSettlement;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RET-02e: a man's answer to the retained list's terms in one sentence, reason first ({@link ContractManager#replyLine}),
 * the same in the replies letter, the row and the settled summary; and the settled summary after 1 May.
 */
class ReplyLineTests extends BaseTest {

    private EngineTestWorld world;
    private ContractManager contracts;
    private Club mine;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        contracts = world.engine.getContractManager();
        mine = world.club(0);
        mine.getStadium().setCapacity(40000); // ARG68-09: these tests read terms inside the band, not a small club's means
        FollowAdviceTests.squad(world, mine, 24);
        FollowAdviceTests.squad(world, world.club(1), 16);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        world.game.setContractsSeason(1888);
    }

    private static PlayerContract contract(int type, int wage, int summer) {
        PlayerContract c = new PlayerContract(1L, 2L, type);
        c.setWeeklyWage(ContractBand.ofShillings(wage));
        c.setSummerWage(ContractBand.ofShillings(summer));
        c.setRetain(PlayerContract.Retain.RETAINED);
        c.setOfferedWage(ContractBand.ofShillings(wage));
        c.setOfferedSummerWage(ContractBand.ofShillings(summer));
        return c;
    }

    private static void assertWords(String line, String name) {
        assertFalse(line.isEmpty());
        assertTrue(line.startsWith(name), "the sentence starts with the man: " + line);
        assertFalse(line.contains("{"), "an unfilled argument: " + line);
        assertFalse(line.contains("retained_") || line.contains("contracts_"), "a raw key: " + line);
    }

    // ------------------------------------------------------------------------------------- every reason

    @Test
    void everyAnswerHasItsOwnSentenceWithItsReason() {
        String name = "Jack Holmes";
        List<String> lines = new ArrayList<>();

        PlayerContract accepted = contract(ContractType.PROFESSIONAL, 30, 0);
        accepted.setAnswer(PlayerContract.Answer.ACCEPTED);
        lines.add(ContractManager.replyLine(name, accepted));
        assertEquals(LanguageModLoader.format("retained_answer_accepted", name,
                LanguageModLoader.format("contracts_terms", Money.format(ContractBand.ofShillings(30)))),
                lines.get(lines.size() - 1));

        PlayerContract summer = contract(ContractType.PROFESSIONAL, 30, 15);
        summer.setAnswer(PlayerContract.Answer.ACCEPTED);
        lines.add(ContractManager.replyLine(name, summer));
        assertTrue(lines.get(lines.size() - 1).contains(Money.format(ContractBand.ofShillings(15))), "summer pay named");

        PlayerContract amateur = contract(ContractType.AMATEUR, 0, 0);
        amateur.setAnswer(PlayerContract.Answer.ACCEPTED);
        lines.add(ContractManager.replyLine(name, amateur));
        assertEquals(LanguageModLoader.format("retained_answer_accepted_amateur", name), lines.get(lines.size() - 1));

        PlayerContract money = contract(ContractType.PROFESSIONAL, 30, 0);
        money.setAnswer(PlayerContract.Answer.DECLINED);
        money.setRefusalReason(ContractTerms.REFUSED_WAGE);
        money.setRefusalShillings(5);
        lines.add(ContractManager.replyLine(name, money));
        assertEquals(LanguageModLoader.format("retained_answer_declined_wage", name,
                Money.format(ContractBand.ofShillings(5))), lines.get(lines.size() - 1), "he names the sum");

        PlayerContract moneyOld = contract(ContractType.PROFESSIONAL, 30, 0); // an older save: no sum kept
        moneyOld.setAnswer(PlayerContract.Answer.DECLINED);
        moneyOld.setRefusalReason(ContractTerms.REFUSED_WAGE);
        lines.add(ContractManager.replyLine(name, moneyOld));
        assertEquals(LanguageModLoader.format("retained_answer_declined_wage_plain", name), lines.get(lines.size() - 1));

        PlayerContract elsewhere = contract(ContractType.PROFESSIONAL, 30, 0);
        elsewhere.setAnswer(PlayerContract.Answer.DECLINED);
        elsewhere.setRefusalReason(ContractTerms.REFUSED_ELSEWHERE);
        lines.add(ContractManager.replyLine(name, elsewhere));
        assertEquals(LanguageModLoader.format("retained_answer_declined_elsewhere", name), lines.get(lines.size() - 1));

        PlayerContract amateurNo = contract(ContractType.AMATEUR, 0, 0);
        amateurNo.setAnswer(PlayerContract.Answer.DECLINED);
        amateurNo.setRefusalReason(ContractTerms.REFUSED_ELSEWHERE);
        lines.add(ContractManager.replyLine(name, amateurNo));
        assertEquals(LanguageModLoader.format("retained_answer_declined_amateur", name), lines.get(lines.size() - 1));

        PlayerContract noReason = contract(ContractType.PROFESSIONAL, 30, 0);
        noReason.setAnswer(PlayerContract.Answer.DECLINED);
        lines.add(ContractManager.replyLine(name, noReason));
        assertEquals(LanguageModLoader.format("retained_answer_declined", name), lines.get(lines.size() - 1));

        for (String line : lines) {
            assertWords(line, name);
        }
        assertEquals(lines.size(), new HashSet<>(lines).size(), "each answer reads differently: " + lines);

        PlayerContract waiting = contract(ContractType.PROFESSIONAL, 30, 0);
        assertEquals("", ContractManager.replyLine(name, waiting), "no answer yet, no sentence");
    }

    @Test
    void theSettledLineSaysWhyAManLeftWithoutTerms() {
        String name = "Jack Holmes";
        PlayerContract released = contract(ContractType.PROFESSIONAL, 30, 0);
        released.setRetain(PlayerContract.Retain.NOT_RETAINED);
        String bySecretary = ContractManager.settledLine(name, released, false);
        String byCommittee = ContractManager.settledLine(name, released, true);
        assertEquals(LanguageModLoader.format("retained_left_not_retained", name), bySecretary);
        assertEquals(LanguageModLoader.format("retained_left_committee", name), byCommittee);
        PlayerContract committeeTerms = contract(ContractType.PROFESSIONAL, 30, 0);
        committeeTerms.setAnswer(PlayerContract.Answer.ACCEPTED);
        String kept = ContractManager.settledLine(name, committeeTerms, true);
        assertTrue(kept.contains(ContractManager.replyLine(name, committeeTerms)), kept);
        assertEquals(ContractManager.replyLine(name, committeeTerms), ContractManager.settledLine(name, committeeTerms,
                false));
        for (String line : List.of(bySecretary, byCommittee, kept)) {
            assertWords(line, name);
        }
    }

    // ------------------------------------------------------------------------- the letter and the row

    private void day(int month, int day) {
        LocalDateTime date = LocalDateTime.of(1889, month, day, 4, 0);
        world.game.setGameDate(date);
        contracts.afterDay(date);
    }

    /** AGE-01: how many of these men retired at the 1 May rollover (the seeded ageing draw) */
    static int retiredOf(List<Player> men) {
        int n = 0;
        for (Player p : men) {
            n += p != null && p.getPerson() != null && p.getPerson().isRetired() ? 1 : 0;
        }
        return n;
    }

    private List<Message> letters(String type) {
        List<Message> out = new ArrayList<>();
        for (Message m : world.game.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                out.add(m);
            }
        }
        return out;
    }

    /** Sends terms to three men: what one asks, a cut another will refuse, and an amateur; returns them */
    private List<PlayerContract> sendThree() {
        day(4, 20);
        List<PlayerContract> ending = contracts.endingContracts(mine);
        PlayerContract asks = ending.get(0);
        PlayerContract cut = ending.get(1);
        PlayerContract amateur = null;
        for (PlayerContract c : ending) {
            if (c.isAmateur()) {
                amateur = c;
                break;
            }
        }
        assertNotNull(amateur, "the squad has an amateur");
        contracts.offerAsking(mine, asks);
        contracts.retain(cut);
        contracts.changeOfferedWage(mine, cut, -20);
        contracts.offerAsking(mine, amateur);
        assertEquals(3, contracts.sendTerms(mine));
        return List.of(asks, cut, amateur);
    }

    @Test
    void theRepliesLetterGivesEachManTheSentenceTheRowGives() {
        List<PlayerContract> sent = sendThree();
        assertTrue(letters(ContractManager.MESSAGE_REPLIES).isEmpty(), "nobody answers the day the terms go");
        day(4, 21);
        List<Message> replies = letters(ContractManager.MESSAGE_REPLIES);
        assertEquals(1, replies.size());
        String body = replies.get(0).getPlainTextMessage();
        Set<String> answers = new HashSet<>();
        for (PlayerContract c : sent) {
            assertNotNull(c.getAnswer(), "he answered");
            Player p = ContractManager.playerOf(mine, c);
            String line = ContractManager.replyLine(p, c);
            assertWords(line, ContractManager.nameOf(p));
            assertTrue(body.contains(line), "the letter says '" + line + "':\n" + body);
            answers.add(c.getAnswer() + "/" + c.getRefusalReason());
        }
        PlayerContract cut = sent.get(1);
        assertEquals(PlayerContract.Answer.DECLINED, cut.getAnswer(), "a 20s cut is refused");
        assertEquals(ContractTerms.REFUSED_WAGE, cut.getRefusalReason());
        assertNotNull(cut.getRefusalShillings(), "the sum he named is kept");
        String said = ContractManager.replyLine(ContractManager.playerOf(mine, cut), cut);
        assertTrue(said.contains(Money.format(ContractBand.ofShillings(cut.getRefusalShillings()))), said);
        day(4, 28); // a week on, the row reads as the letter did
        assertEquals(said, ContractManager.replyLine(ContractManager.playerOf(mine, cut), cut));
        assertTrue(answers.size() >= 2, "different answers: " + answers);
    }

    // ------------------------------------------------------------------------------- the settled summary

    @Test
    void fromMayTheSummarySaysWhoStayedAndWhoLeftAndWhyAsTheLetterDoes() {
        sendThree();
        day(4, 21);
        PlayerContract released = contracts.endingContracts(mine).get(2);
        contracts.release(released);
        assertNull(contracts.settledSummary(mine), "no summary while the list is open");
        int men = contracts.endingContracts(mine).size();
        String releasedName = ContractManager.nameOf(ContractManager.playerOf(mine, released));
        List<String> names = new ArrayList<>();
        List<Player> listed = new ArrayList<>();
        for (PlayerContract c : contracts.endingContracts(mine)) {
            listed.add(ContractManager.playerOf(mine, c));
            names.add(ContractManager.nameOf(listed.get(listed.size() - 1)));
        }

        day(5, 1);
        assertEquals(1889, contracts.runningSeason(world.game), "the season rolled over");
        RetainedSettlement summary = contracts.settledSummary(mine);
        assertNotNull(summary, "the settled summary from 1 May");
        assertEquals(1889, summary.getSeason());
        // AGE-01: a man who retires at the rollover never reaches the settlement (the letter lists him under Retired)
        assertEquals(men - retiredOf(listed), summary.getStayed().size() + summary.getLeft().size(),
                "every man of the list, once");
        assertFalse(summary.getStayed().isEmpty());
        assertFalse(summary.getLeft().isEmpty());
        Message letter = letters(ContractManager.MESSAGE_CLOSE_SEASON).get(0);
        for (String line : summary.getStayed()) {
            assertTrue(letter.getPlainTextMessage().contains(line), "the letter says '" + line + "'");
        }
        for (String line : summary.getLeft()) {
            assertTrue(letter.getPlainTextMessage().contains(line), "the letter says '" + line + "'");
            assertFalse(line.contains("{") || line.contains("retained_"), line);
        }
        assertTrue(summary.getLeft().contains(LanguageModLoader.format("retained_left_not_retained", releasedName)),
                summary.getLeft().toString());
        String committeeMark = LanguageModLoader.format("retained_settled_committee_terms", "").trim();
        int committee = 0;
        for (String name : names) {
            committee += summary.getLeft().contains(LanguageModLoader.format("retained_left_committee", name)) ? 1 : 0;
        }
        List<String> all = new ArrayList<>(summary.getStayed());
        all.addAll(summary.getLeft());
        for (String line : all) {
            committee += line.endsWith(committeeMark) ? 1 : 0; // the committee's terms, taken or refused
        }
        assertEquals(men - 4 - retiredOf(listed), committee, "the men left undecided are named as the committee's");

        day(9, 1);
        assertNotNull(contracts.settledSummary(mine), "kept through the closed season");
        world.game.setGameDate(LocalDateTime.of(1890, 4, 20, 12, 0));
        assertNull(contracts.settledSummary(mine), "the next list replaces it");
    }
}
