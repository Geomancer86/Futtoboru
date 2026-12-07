package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * RG-10 (D75, REGENS.md §5): a live claim lifts the man's fame, his wage ask and clubs' interest in proportion to its
 * size; a club reads the claim through its own judges (a sharp eye and a loose one differ); lived up keeps the fame,
 * bust and fading take it back; the player's club and an AI club read the same; the same seed gives the same effects;
 * hype Off has none.
 */
class HypeEffectsTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1889, 9, 2);
    private static final RandomSource ROOT = RandomSource.seeded(17L);

    private static HypeClaim press(long subject, double size, double confidence) {
        HypeClaim c = new HypeClaim();
        c.setSubject(subject);
        c.setKind(HypeClaim.NEXT);
        c.setComparedTo("A:star-1860");
        c.setComparedLabel("Nick Star");
        c.setBy("paper:england");
        c.setByKind(HypeClaim.BY_PRESS);
        c.setDate(DAY);
        c.setSeason(1889);
        c.setSize(size);
        c.setLo(Math.max(0, size - 0.1));
        c.setHi(Math.min(1, size + 0.1));
        c.setConfidence(confidence);
        return c;
    }

    private static ContractBand band() {
        ContractBand b = new ContractBand();
        b.setStanding("test");
        b.setProfessionalShare(1.0);
        b.setSeasonWageMin(ContractBand.ofShillings(20));
        b.setSeasonWageMax(ContractBand.ofShillings(400));
        b.setSummerWageMin(BigDecimal.ZERO);
        b.setSummerWageMax(BigDecimal.ZERO);
        b.setMinimumSquad(12);
        b.setSquadSize(16);
        return b;
    }

    private static Player man(SaveGame g) {
        return g.getAllClubs().get(0).getPlayers().get(0);
    }

    /** the world of HypeTests with one press claim of this size about club 1's young man, after one Monday's effects */
    private static SaveGame hyped(double size, double confidence) {
        SaveGame g = HypeTests.world(false);
        g.getHypeClaims().add(press(101L, size, confidence));
        HypeEffects.weekly(g);
        return g;
    }

    @Test
    void fameWageAndInterestRiseWithALiveClaimInProportionToSize() {
        SaveGame none = HypeTests.world(false);
        SaveGame small = hyped(0.65, 0.5);
        SaveGame big = hyped(0.95, 0.9);
        int base = man(none).getPerson().getReputation();
        int fSmall = man(small).getPerson().getReputation() - base;
        int fBig = man(big).getPerson().getReputation() - base;
        assertTrue(fSmall > 0 && fBig > fSmall, "fame: small " + fSmall + " big " + fBig);
        assertTrue(fBig <= HypeEffects.FAME_CAP, "capped");
        assertEquals(fBig, big.getHypeClaims().get(0).getFameLift(), "the claim books the fame it holds");

        assertNull(man(none).getHypeAsk());
        assertTrue(man(small).getHypeAsk() > 0 && man(big).getHypeAsk() > man(small).getHypeAsk());
        assertTrue(man(big).getHypeAsk() <= HypeEffects.WAGE_CAP);
        BigDecimal ask0 = ContractTerms.askingWage(man(none), band(), DAY);
        BigDecimal askS = ContractTerms.askingWage(man(small), band(), DAY);
        BigDecimal askB = ContractTerms.askingWage(man(big), band(), DAY);
        assertTrue(ask0.compareTo(askS) < 0 && askS.compareTo(askB) < 0, ask0 + " < " + askS + " < " + askB);

        // club 2 has not seen him: it reads the claim as said
        Club other = none.getAllClubs().get(1);
        assertEquals(0.0, HypeEffects.interest(none, other, man(none), ROOT));
        double iS = HypeEffects.interest(small, small.getAllClubs().get(1), man(small), ROOT);
        double iB = HypeEffects.interest(big, big.getAllClubs().get(1), man(big), ROOT);
        assertTrue(iS > 0 && iB > iS && iB <= HypeEffects.INTEREST_CAP, "interest " + iS + " " + iB);
        // AI signings rank by it: the talk sits on top of the judges' estimate
        assertEquals(0.5 + iB, HypeEffects.withTalk(big, big.getAllClubs().get(1), p -> 0.5, ROOT)
                .applyAsDouble(man(big)), 1e-9);
    }

    /** club 2's committee man (this sharp) has watched club 1's man for ten matches; the paper said "0.95" */
    private static double interestThrough(int judge) {
        SaveGame g = HypeTests.world(false);
        Club other = g.getAllClubs().get(1);
        other.getCommittee().getMembers().get(0).setJudgement(new StaffJudgement(judge, judge, judge, judge, null,
                List.of()));
        for (Observers.Observer o : Observers.committee(other)) {
            Perception.watch(g, o.key(), man(g), 900f);
        }
        g.getHypeClaims().add(press(101L, 0.95, 0.8));
        return HypeEffects.interest(g, other, man(g), ROOT);
    }

    @Test
    void aSharpAndALooseEyeAtAnAiClubReadTheSameTalkDifferently() {
        double sharp = interestThrough(21);
        double loose = interestThrough(3);
        assertNotEquals(sharp, loose, "the club's own eye decides what the talk is worth");
        // the truth (ceiling 0.75) is worth this much; the sharp eye lands nearer it than the paper's 0.95 does
        double truth = HypeEffects.INTEREST_PER_CLAIM * HypeEffects.strength(0.75) * 0.8;
        double said = HypeEffects.INTEREST_PER_CLAIM * HypeEffects.strength(0.95) * 0.8;
        assertTrue(Math.abs(sharp - truth) < Math.abs(said - truth), "sharp " + sharp + " truth " + truth);
        assertTrue(Math.abs(sharp - truth) < Math.abs(loose - truth), "sharp " + sharp + " loose " + loose);
    }

    @Test
    void livedUpKeepsTheFameAndBustTakesItBack() {
        int base = man(HypeTests.world(false)).getPerson().getReputation();

        SaveGame lived = hyped(0.9, 0.8);
        HypeClaim c = lived.getHypeClaims().get(0);
        int lift = c.getFameLift();
        c.setSettled(true);
        c.setSettledOn(DAY.plusYears(3));
        c.setLivedUp(true);
        HypeEffects.weekly(lived);
        assertEquals(base + lift + HypeEffects.FAME_LIVED_BONUS, man(lived).getPerson().getReputation(),
                "lived up: the gain stays and grows");
        assertNull(man(lived).getHypeAsk(), "his ability carries his ask now");
        HypeEffects.weekly(lived);
        assertEquals(base + lift + HypeEffects.FAME_LIVED_BONUS, man(lived).getPerson().getReputation(), "once only");
        assertEquals(0.0, HypeEffects.interest(lived, lived.getAllClubs().get(1), man(lived), ROOT));

        SaveGame bust = hyped(0.9, 0.8);
        HypeClaim b = bust.getHypeClaims().get(0);
        b.setSettled(true);
        b.setSettledOn(DAY.plusYears(3));
        b.setLivedUp(false);
        HypeEffects.weekly(bust);
        assertEquals(base, man(bust).getPerson().getReputation(), "bust: the name falls back");
        assertNull(b.getFameLift());
        assertNull(man(bust).getHypeAsk(), "the ask eases");
        assertEquals(0.0, HypeEffects.interest(bust, bust.getAllClubs().get(1), man(bust), ROOT), "interest drops");

        SaveGame faded = hyped(0.9, 0.8);
        faded.getHypeClaims().get(0).setFadedOn(DAY.plusWeeks(10));
        HypeEffects.weekly(faded);
        assertEquals(base, man(faded).getPerson().getReputation(), "faded talk: the name falls back too");
    }

    @Test
    void thePlayersClubReadsTheTalkAsAnAiClubDoes() {
        SaveGame ai = HypeTests.world(false);
        SaveGame human = HypeTests.world(true); // the player runs club 1
        for (SaveGame g : List.of(ai, human)) {
            g.getHypeClaims().add(press(102L, 0.9, 0.7)); // about club 2's man
            HypeEffects.weekly(g);
        }
        Player aiMan = ai.getAllClubs().get(1).getPlayers().get(0);
        Player humanMan = human.getAllClubs().get(1).getPlayers().get(0);
        assertEquals(aiMan.getPerson().getReputation(), humanMan.getPerson().getReputation());
        assertEquals(aiMan.getHypeAsk(), humanMan.getHypeAsk());
        double asAi = HypeEffects.interest(ai, ai.getAllClubs().get(0), aiMan, ROOT);
        double asPlayer = HypeEffects.interest(human, human.getAllClubs().get(0), humanMan, ROOT);
        assertTrue(asAi > 0);
        assertEquals(asAi, asPlayer, "D31: one call for both");
    }

    @Test
    void theSameSeedGivesTheSameEffects() {
        SaveGame a = HypeTests.world(false);
        SaveGame b = HypeTests.world(false);
        HypeTests.mondays(a, 40, 11L);
        HypeTests.mondays(b, 40, 11L);
        assertEquals(a.getHypeClaims(), b.getHypeClaims());
        assertTrue(a.getHypeClaims().stream().anyMatch(c -> c.getFameLift() != null || c.isSettled()
                || c.getFadedOn() != null), "the Mondays spent some talk: " + a.getHypeClaims());
        List<Object> ea = new ArrayList<>();
        List<Object> eb = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            Player pa = a.getAllClubs().get(i).getPlayers().get(0);
            Player pb = b.getAllClubs().get(i).getPlayers().get(0);
            ea.add(pa.getPerson().getReputation());
            ea.add(pa.getHypeAsk());
            ea.add(HypeEffects.interest(a, a.getAllClubs().get(1 - i), pa, ROOT));
            eb.add(pb.getPerson().getReputation());
            eb.add(pb.getHypeAsk());
            eb.add(HypeEffects.interest(b, b.getAllClubs().get(1 - i), pb, ROOT));
        }
        assertEquals(ea, eb);
        // the fame held is exactly what the claims book
        for (int i = 0; i < 2; i++) {
            Player p = a.getAllClubs().get(i).getPlayers().get(0);
            int booked = a.getHypeClaims().stream().filter(c -> p.getId().equals(c.getSubject()))
                    .mapToInt(c -> c.getFameLift() == null ? 0 : c.getFameLift()).sum();
            assertEquals(50 + booked, p.getPerson().getReputation(), "reputation = base + booked lifts");
        }
    }

    @Test
    void hypeOffHasNoEffects() {
        SaveGame g = hyped(0.9, 0.8);
        assertTrue(man(g).getPerson().getReputation() > 50 && man(g).getHypeAsk() != null);
        WorldOptions.recordHype(g, false);
        HypeEffects.weekly(g);
        assertEquals(50, man(g).getPerson().getReputation(), "Off: the fame is given back");
        assertNull(man(g).getHypeAsk(), "Off: no lift on the ask");
        assertEquals(0.0, HypeEffects.interest(g, g.getAllClubs().get(1), man(g), ROOT), "Off: no interest");

        SaveGame off = HypeTests.world(false);
        WorldOptions.recordHype(off, false);
        off.getHypeClaims().add(press(101L, 0.9, 0.8));
        HypeEffects.weekly(off);
        assertEquals(50, man(off).getPerson().getReputation());
        assertNull(man(off).getHypeAsk());
    }
}
