package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.LimitedCompany;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-04 (D73, MANAGER_CAREER §2.2): the body's kind by country and date (ladder.json {@code bodies}), kept on the
 * committee when seated, a board once incorporated; the chairman's casting vote decides a tied wage vote (a majority
 * is untouched); each kind has its own words.
 */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class CommitteeBodiesTests extends BaseTest {

    private SaveGame game;
    private Club mine;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        assertNotNull(mine);
        assertNotNull(mine.getCommittee());
    }

    @Test
    void theKindByCountryAndDate() {
        assertEquals(CommitteeBodies.MEMBERS_COMMITTEE, CommitteeBodies.defaultKind("england", LocalDate.of(1888, 9, 8)));
        assertEquals(CommitteeBodies.BOARD, CommitteeBodies.defaultKind("england", LocalDate.of(1905, 9, 1)));
        assertEquals(CommitteeBodies.MEMBERS_COMMITTEE, CommitteeBodies.defaultKind("scotland", LocalDate.of(1890, 8, 16)));
        assertEquals(CommitteeBodies.COMISION_DIRECTIVA,
                CommitteeBodies.defaultKind("argentina", LocalDate.of(1893, 4, 1)));
        assertEquals(CommitteeBodies.MEMBERS_COMMITTEE, CommitteeBodies.defaultKind("italy", LocalDate.of(1965, 1, 1)),
                "no row: a members' committee");
        assertEquals(CommitteeBodies.MEMBERS_COMMITTEE, CommitteeBodies.defaultKind((String) null, LocalDate.of(1900, 1, 1)));
    }

    @Test
    void seatedWithTheKindOfItsDayAndKeptThen() {
        assertEquals(CommitteeBodies.MEMBERS_COMMITTEE, mine.getCommittee().getKind(), "an 1888 English club");
        game.setGameDate(LocalDateTime.of(1906, 9, 1, 12, 0));
        assertEquals(CommitteeBodies.MEMBERS_COMMITTEE, CommitteeBodies.kindOf(game, mine), "kept on the committee");
        mine.getCommittee().setKind(null); // an older save
        assertEquals(CommitteeBodies.BOARD, CommitteeBodies.kindOf(game, mine), "the country's body on the day");
        mine.getCommittee().setKind(CommitteeBodies.MEMBERS_COMMITTEE);
        LimitedCompany co = new LimitedCompany();
        co.setIncorporatedOn(LocalDateTime.of(1897, 5, 1, 12, 0));
        mine.getCommittee().setCompany(co);
        assertEquals(CommitteeBodies.BOARD, CommitteeBodies.kindOf(game, mine), "a limited company has a board");
    }

    private static CommitteeMember member(String role, double generosity) {
        CommitteeMember m = new CommitteeMember();
        m.setName("A");
        m.setLastname(role);
        m.setRole(role);
        m.setGenerosity(generosity);
        m.setPatience(0.5);
        return m;
    }

    @Test
    void theChairmansCastingVoteDecidesATieOnly() {
        List<CommitteeMember> chairFor = List.of(member(CommitteeMember.PRESIDENT, 1.0),
                member(CommitteeMember.TREASURER, 0.0));
        assertTrue(Committee.carried(chairFor, 1, 1, 0.0), "tie: the chairman voted for");
        List<CommitteeMember> chairAgainst = List.of(member(CommitteeMember.PRESIDENT, 0.0),
                member(CommitteeMember.TREASURER, 1.0));
        assertFalse(Committee.carried(chairAgainst, 1, 1, 0.0), "tie: the chairman voted against");
        assertFalse(Committee.carried(List.of(member(CommitteeMember.MEMBER, 1.0), member(CommitteeMember.MEMBER, 0.0)),
                1, 1, 0.0), "no chairman: a tie is lost, as before");
        assertTrue(Committee.carried(chairAgainst, 3, 2, 0.0), "a majority carries whatever the chairman");
        assertFalse(Committee.carried(chairFor, 2, 3, 0.0), "a majority against carries whatever the chairman");
    }

    @Test
    void aTiedWageVoteGoesTheChairmansWay() {
        ClubCommittee c = mine.getCommittee();
        c.setConfidence(50);
        List<CommitteeMember> members = new ArrayList<>();
        members.add(member(CommitteeMember.PRESIDENT, 1.0));
        members.add(member(CommitteeMember.TREASURER, 1.0));
        members.add(member(CommitteeMember.MEMBER, 0.0));
        members.add(member(CommitteeMember.MEMBER, 0.0));
        c.getMembers().clear();
        c.getMembers().addAll(members);
        BigDecimal weekly = Committee.bandWeekly(mine).multiply(BigDecimal.valueOf(1.1)).setScale(2, RoundingMode.HALF_UP);

        Committee.WageDecision carried = Committee.previewWage(game, mine, weekly, false);
        assertTrue(carried.voted());
        assertEquals(2, carried.yes());
        assertEquals(2, carried.no());
        assertTrue(carried.approved(), "the chairman voted for: carried on his casting vote");
        assertTrue(Committee.castingVote(carried));

        c.getMembers().get(0).setGenerosity(0.0);
        c.getMembers().get(2).setGenerosity(1.0);
        Committee.WageDecision lost = Committee.previewWage(game, mine, weekly, false);
        assertEquals(2, lost.yes());
        assertFalse(lost.approved(), "the chairman voted against: lost on his casting vote");

        c.getMembers().get(3).setGenerosity(1.0);
        Committee.WageDecision majority = Committee.previewWage(game, mine, weekly, false);
        assertTrue(majority.approved(), "3 to 1: carried against the chairman");
        assertFalse(Committee.castingVote(majority));
    }

    @Test
    void labelsAndConfidenceWordsPerKind() {
        assertEquals("committee_title", CommitteeBodies.titleKey(CommitteeBodies.MEMBERS_COMMITTEE));
        assertEquals("board_title", CommitteeBodies.titleKey(CommitteeBodies.BOARD));
        assertEquals("comision_title", CommitteeBodies.titleKey(CommitteeBodies.COMISION_DIRECTIVA));
        assertEquals(Committee.confidenceKey(70), CommitteeBodies.confidenceKey(CommitteeBodies.MEMBERS_COMMITTEE, 70));
        assertEquals("board_confidence_pleased", CommitteeBodies.confidenceKey(CommitteeBodies.BOARD, 70));
        assertEquals("comision_role_president",
                CommitteeBodies.roleKey(CommitteeBodies.COMISION_DIRECTIVA, CommitteeMember.PRESIDENT));
        assertEquals("Chairman", LanguageModLoader.getValue(
                CommitteeBodies.roleKey(CommitteeBodies.BOARD, CommitteeMember.PRESIDENT)));
        for (String kind : new String[] { CommitteeBodies.BOARD, CommitteeBodies.COMISION_DIRECTIVA }) {
            for (String key : new String[] { CommitteeBodies.titleKey(kind), CommitteeBodies.confidenceLabelKey(kind),
                    CommitteeBodies.membersKey(kind), CommitteeBodies.roleKey(kind, CommitteeMember.TREASURER),
                    CommitteeBodies.roleKey(kind, CommitteeMember.MEMBER) }) {
                assertNotEquals(key, LanguageModLoader.getValue(key), kind + ": " + key + " has words");
            }
            for (int confidence : new int[] { 90, 70, 55, 40, 25, 5 }) {
                String key = CommitteeBodies.confidenceKey(kind, confidence);
                assertNotEquals(key, LanguageModLoader.getValue(key), kind + ": " + key + " has words");
            }
        }
        assertEquals("The Board of Directors of Preston",
                LanguageModLoader.format(CommitteeBodies.titleKey(CommitteeBodies.BOARD), "Preston"));
    }
}
