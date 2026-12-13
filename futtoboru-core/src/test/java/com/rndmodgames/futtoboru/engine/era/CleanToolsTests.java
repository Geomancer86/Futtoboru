package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ASM-24 (D89): the clean tools cost standing now and pay back later, cover their channel's risk, are offered by letter
 * (and taken by AI presidents by trait); a clean president who uses them is re-elected in the test world where a
 * corrupt one with exposure is not (seeded).
 */
class CleanToolsTests {

    private static final String BODY = "assoc";
    private static final String COUNTRY = "argentina";
    private static final String P = Presidency.CAST_PLAYER;
    private static final LocalDate START = LocalDate.of(1969, 1, 1);

    /** the first offer of the player-president on the first of a month: {game, letter} */
    private static Object[] offered() {
        SaveGame g = PresidencyTests.elected(PresidencyTests.winningSeed());
        for (int seed = 1; seed < 100; seed++) {
            for (LocalDate d = START.plusMonths(1); d.isBefore(START.plusMonths(14)); d = d.plusMonths(1)) {
                List<Message> sent = CleanTools.daily(g, BODY, "Association", COUNTRY, P, d, RandomSource.seeded(seed), null);
                for (Message m : sent) {
                    if (CleanTools.owns(m)) {
                        return new Object[] { g, m, d };
                    }
                }
            }
            g = PresidencyTests.elected(PresidencyTests.winningSeed());
        }
        throw new AssertionError("no offer");
    }

    @Test
    void aToolCostsStandingNowCutsRiskAtOnceAndPaysBackLater() {
        Object[] o = offered();
        SaveGame g = (SaveGame) o[0];
        Message letter = (Message) o[1];
        LocalDate day = (LocalDate) o[2];
        CleanTools.Entry e = CleanTools.offer(g, letter);
        assertNotNull(e);
        assertFalse(CleanTools.answered(g, letter));
        CleanTools.Tool t = CleanTools.byId(e.toolId());
        int before = Mandate.points(g, BODY, P);
        Exposure.add(g, BODY, P, t.channel(), 3);
        assertTrue(CleanTools.adopt(g, e.key(), COUNTRY, day));
        assertFalse(CleanTools.adopt(g, e.key(), COUNTRY, day), "adopted once");
        assertTrue(CleanTools.answered(g, letter));
        assertEquals(before - t.costMandate(), Mandate.points(g, BODY, P), "the cost comes now");
        assertEquals(3 - t.exposureCut(), Exposure.on(g, BODY, P, t.channel()), 1e-9);
        assertEquals(0, CleanTools.cover(g, BODY, P, t.channel(), day), "no cover before the months have run");
        LocalDate due = day.plusMonths(t.paybackMonths());
        assertTrue(CleanTools.cover(g, BODY, P, t.channel(), due) > 0);
        List<Message> sent = new ArrayList<>();
        for (LocalDate d = day.plusDays(1); !d.isAfter(due.plusDays(1)); d = d.plusDays(1)) {
            sent.addAll(CleanTools.daily(g, BODY, "Association", COUNTRY, P, d, RandomSource.seeded(1), null));
        }
        assertTrue(sent.stream().anyMatch(m -> CleanTools.MSG_PAYBACK.equals(m.getMessageType())), "a letter says it paid");
        assertTrue(Mandate.points(g, BODY, P) >= before - t.costMandate() + t.paybackMandate() - 1, "and the mandate rose");
        assertTrue(t.paybackMandate() > t.costMandate(), "the clean way pays more than it costs");
    }

    @Test
    void aToolCostsTheClubMoneyAndIsRefusedWithAWhyWhenItCannotPay() {
        Object[] o = offered();
        SaveGame g = (SaveGame) o[0];
        Message letter = (Message) o[1];
        LocalDate day = (LocalDate) o[2];
        CleanTools.Entry e = CleanTools.offer(g, letter);
        CleanTools.Tool t = CleanTools.byId(e.toolId());
        assertTrue(t.costPence() > 0, "a tool costs money");
        assertTrue(letter.getPlainTextMessage().contains(com.rndmodgames.futtoboru.engine.finances.Money.format(
                com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(t.costPence()))), "the cost line names it");
        java.math.BigDecimal before = g.getCurrentClub().getClubBalance();
        assertNull(CleanTools.refusal(g, e.key()));
        g.getCurrentClub().setClubBalance(java.math.BigDecimal.ONE);
        assertNotNull(CleanTools.refusal(g, e.key()), "a poor club is told why");
        int mandate = Mandate.points(g, BODY, P);
        assertFalse(CleanTools.adopt(g, e.key(), COUNTRY, day), "refused");
        assertEquals(mandate, Mandate.points(g, BODY, P));
        assertEquals(CleanTools.OPEN, CleanTools.offer(g, letter).status());
        g.getCurrentClub().setClubBalance(before);
        assertTrue(CleanTools.adopt(g, e.key(), COUNTRY, day));
        assertTrue(g.getCurrentClub().getClubBalance().compareTo(before) < 0, "the money left the books");
    }

    @Test
    void declinedAndLapsedOffersChangeNothing() {
        Object[] o = offered();
        SaveGame g = (SaveGame) o[0];
        Message letter = (Message) o[1];
        LocalDate day = (LocalDate) o[2];
        int before = Mandate.points(g, BODY, P);
        assertTrue(CleanTools.decline(g, CleanTools.offer(g, letter).key(), day));
        assertEquals(before, Mandate.points(g, BODY, P));
        Object[] o2 = offered();
        SaveGame g2 = (SaveGame) o2[0];
        CleanTools.daily(g2, BODY, "Association", COUNTRY, P, ((LocalDate) o2[2]).plusDays(40), RandomSource.seeded(1), null);
        assertEquals(CleanTools.LAPSED, CleanTools.offer(g2, (Message) o2[1]).status());
    }

    @Test
    void anAiPresidentTakesToolsByHisTraitsSeeded() {
        int taken = 0;
        for (int seed = 1; seed <= 40; seed++) {
            SaveGame g = PresidencyTests.game();
            SaveGame same = PresidencyTests.game();
            for (LocalDate d = START; d.isBefore(START.plusYears(3)); d = d.plusMonths(1)) {
                assertTrue(CleanTools.daily(g, BODY, "Association", COUNTRY, "Don Generado", d, RandomSource.seeded(seed),
                        null).isEmpty(), "an AI president gets no letter");
                CleanTools.daily(same, BODY, "Association", COUNTRY, "Don Generado", d, RandomSource.seeded(seed), null);
            }
            assertEquals(PoliticsState.read(g).cleanTools(), PoliticsState.read(same).cleanTools(), "seeded");
            taken += PoliticsState.read(g).cleanTools().values().stream().filter(v -> v.startsWith("adopted")).count();
        }
        assertTrue(taken > 0, "some AI presidents go clean");
    }

    @Test
    void aCleanPresidentWhoUsesTheToolsIsReElectedAndACorruptOneWithExposureIsNot() {
        LocalDate election = LocalDate.of(1971, 1, 1);
        int clean = 0;
        int corrupt = 0;
        int plain = 0;
        int runs = 0;
        for (long seed = 1; seed <= 60; seed++) {
            SaveGame c = PresidencyTests.elected(PresidencyTests.winningSeed());
            SaveGame k = PresidencyTests.elected(PresidencyTests.winningSeed());
            SaveGame b = PresidencyTests.elected(PresidencyTests.winningSeed()); // no tools, no exposure
            for (SaveGame g : new SaveGame[] { c, k, b }) { // a realistic electorate: half trusts the chair at the start
                BlocVote.setTrust(g, BODY, "big", 0.5);
                BlocVote.setTrust(g, BODY, "lower", 0.5);
            }
            for (CleanTools.Tool t : CleanTools.available(COUNTRY, LocalDate.of(1969, 3, 1))) { // all four, a year before
                String key = BODY + "/player/" + t.id();
                PoliticsState.of(c).cleanTools().put(key, new CleanTools.Entry(key, BODY, "player", t.id(), CleanTools.OPEN,
                        LocalDate.of(1969, 3, 1), null, null).encode());
                CleanTools.adopt(c, key, COUNTRY, LocalDate.of(1969, 3, 1));
            }
            for (LocalDate d = LocalDate.of(1969, 3, 2); d.isBefore(election.minusDays(1)); d = d.plusDays(1)) {
                CleanTools.daily(c, BODY, "Association", COUNTRY, P, d, RandomSource.seeded(seed), null);
            }
            // the corrupt one: what he took came out three times and the world body has acted
            for (int i = 0; i < 3; i++) {
                PoliticsState.of(k).exposed().put(BODY + "/player/" + LocalDate.of(1970, 6 + i, 1) + "/world-body", "|check|");
                Mandate.nudge(k, BODY, P, -9);
            }
            Consequences.after(k, PresidencyTests.DATA, PresidencyTests.BODY, PresidencyTests.PRES, COUNTRY, P,
                    LocalDate.of(1970, 8, 1), RandomSource.seeded(seed), null);
            if (seed == 1) {
                assertTrue(BlocVote.trust(c, BODY, "big") > BlocVote.trust(b, BODY, "big"), "the tools won the groups' trust"); // the mandate that feeds the vote: tools lift it, exposure lowers it
                double fc = Mandate.factor(c, BODY, P);
                assertTrue(fc > Mandate.factor(b, BODY, P) && Mandate.factor(b, BODY, P) > Mandate.factor(k, BODY, P),
                        "clean " + fc + " > untouched > corrupt " + Mandate.factor(k, BODY, P));
            }
            for (SaveGame g : new SaveGame[] { c, k, b }) {
                OfficeHolders.daily(g, election, RandomSource.seeded(seed), null, PresidencyTests.DATA);
            }
            runs++;
            clean += Presidency.holds(c, BODY, "president") ? 1 : 0;
            plain += Presidency.holds(b, BODY, "president") ? 1 : 0;
            corrupt += Presidency.holds(k, BODY, "president") ? 1 : 0;
        }
        assertTrue(clean > corrupt, "clean " + clean + " vs corrupt " + corrupt + " of " + runs);
        assertTrue(clean >= plain + 6, "the tools pay by at least 6 of 60: clean " + clean + " vs untouched " + plain + " of " + runs);
        assertTrue(corrupt <= plain, "exposure costs: corrupt " + corrupt + " vs untouched " + plain);
    }
}
