package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-23 (D89): what comes out brings things down, by dated per-country data: a corrupt board is removed by the world
 * body's normalisation committee with its why, a clean one is not, an AI president suffers the same, a suspension
 * runs and ends, a court case ends a career, a bankruptcy takes a step; seeded, same seed same history.
 */
class ConsequencesTests {

    private static final String BODY = "assoc";
    private static final String COUNTRY = "argentina";
    private static final LocalDate DAY = LocalDate.of(1969, 6, 1);
    private static final Body B = PresidencyTests.BODY;
    private static final Office PRES = PresidencyTests.PRES;
    private static final String P = Presidency.CAST_PLAYER;

    private static void landed(SaveGame g, String who, LocalDate day, String channel) {
        PoliticsState.of(g).exposed().put(BODY + "/" + Mandate.part(who) + "/" + day + "/" + channel, "|check|");
    }

    private static List<Message> after(SaveGame g, String who, long seed) {
        return Consequences.after(g, PresidencyTests.DATA, B, PRES, COUNTRY, who, DAY, RandomSource.seeded(seed), null);
    }

    /** the first seed on which the consequence of {@code kind} fires on a fresh game from {@code make} */
    private static long seedFor(Function<Long, SaveGame> make, String who, String kind) {
        for (long seed = 1; seed < 300; seed++) {
            SaveGame g = make.apply(seed);
            after(g, who, seed);
            if (Consequences.history(g, BODY, who).stream().anyMatch(d -> d.kind().equals(kind))) {
                return seed;
            }
        }
        throw new AssertionError("no seed fires " + kind);
    }

    private static SaveGame president(String channel, int times) {
        SaveGame g = PresidencyTests.elected(PresidencyTests.winningSeed());
        g.getAllClubs().forEach(c -> c.setDataId("club-" + c.getId()));
        for (int i = 0; i < times; i++) {
            landed(g, P, DAY.minusMonths(i), channel);
        }
        return g;
    }

    @Test
    void aCorruptBoardIsRemovedWithItsWhyAndACleanOneIsNot() {
        Function<Long, SaveGame> corrupt = s -> president("world-body", 2);
        long seed = seedFor(corrupt, P, Consequences.NORMALISATION);
        SaveGame g = corrupt.apply(seed);
        assertTrue(Presidency.holds(g, BODY, "president"));
        List<Message> sent = after(g, P, seed);
        assertFalse(Presidency.holds(g, BODY, "president"), "the president is out of the chair");
        OfficeHolders.Holder h = OfficeHolders.Holder.decode(g, g.getOfficeHolders().get("assoc/president"));
        assertNotEquals(g.getOwner().getId(), h.personId(), "a new man holds the office");
        Message letter = sent.stream().filter(m -> Consequences.MSG.equals(m.getMessageType())).findFirst().orElse(null);
        assertNotNull(letter);
        String why = LanguageModLoader.format("asm23_why", 2, OfficeHolders.word("asm22_channel_", "world-body"),
                GameFormat.mediumDate(DAY.minusMonths(1)));
        assertTrue(letter.getPlainTextMessage().contains(why), letter.getPlainTextMessage());
        assertTrue(sent.stream().anyMatch(m -> Consequences.MSG_PRESS.equals(m.getMessageType())), "and the press has it");
        assertTrue(Mandate.points(g, BODY, P) <= 50, "his mandate is ended with the term");

        SaveGame clean = PresidencyTests.elected(PresidencyTests.winningSeed());
        for (long s = 1; s < 100; s++) {
            assertTrue(after(clean, P, s).isEmpty(), "nothing came out, nothing comes down");
        }
        assertTrue(Presidency.holds(clean, BODY, "president"));
        assertTrue(PoliticsState.read(clean).consequences().isEmpty());
        SaveGame onceOnly = president("world-body", 1); // one exposure is not enough for the committee
        for (long s = 1; s < 100; s++) {
            after(onceOnly, P, s);
        }
        assertTrue(Consequences.history(onceOnly, BODY, P).stream().noneMatch(d -> d.kind().equals(Consequences.NORMALISATION)));
    }

    @Test
    void anAiPresidentIsRemovedTheSameWayWithOnlyTheNews() {
        Function<Long, SaveGame> make = s -> {
            SaveGame g = PresidencyTests.game();
            OfficeHolders.daily(g, LocalDate.of(1967, 3, 4), RandomSource.seeded(1), null, PresidencyTests.DATA);
            landed(g, holderName(g), DAY, "world-body");
            landed(g, holderName(g), DAY.minusMonths(1), "world-body");
            return g;
        };
        SaveGame probe = make.apply(1L);
        String name = holderName(probe);
        long seed = seedFor(s -> make.apply(s), name, Consequences.NORMALISATION);
        SaveGame g = make.apply(seed);
        List<Message> sent = after(g, name, seed);
        assertTrue(sent.stream().noneMatch(m -> Consequences.MSG.equals(m.getMessageType())), "no letter to the player");
        assertEquals(1, sent.stream().filter(m -> Consequences.MSG_PRESS.equals(m.getMessageType())).count());
        assertTrue(sent.get(0).getPlainTextMessage().contains(name), "the press names the generated man");
        assertNotEquals(name, holderName(g), "a new man holds the office");
        SaveGame again = make.apply(seed);
        after(again, name, seed);
        assertEquals(PoliticsState.read(g).consequences(), PoliticsState.read(again).consequences(), "seeded");
        assertEquals(g.getOfficeHolders().get("assoc/president"), again.getOfficeHolders().get("assoc/president"));
    }

    private static String holderName(SaveGame g) {
        return OfficeHolders.Holder.decode(g, g.getOfficeHolders().get("assoc/president")).name();
    }

    @Test
    void aSuspensionRunsAndEnds() {
        Function<Long, SaveGame> make = s -> president("world-body", 1);
        long seed = seedFor(make, P, Consequences.SUSPENSION);
        SaveGame g = make.apply(seed);
        after(g, P, seed);
        assertTrue(Consequences.suspended(g, BODY, P, DAY));
        assertTrue(Consequences.suspended(g, BODY, P, DAY.plusMonths(11)));
        assertFalse(Consequences.suspended(g, BODY, P, DAY.plusMonths(12)), "it ends on its day");
        assertTrue(Presidency.holds(g, BODY, "president"), "he is suspended, not removed");
    }

    @Test
    void aCourtCaseEndsACareerInOfficeAndHeMayNotStandAgain() {
        Function<Long, SaveGame> make = s -> president("court", 1);
        long seed = seedFor(make, P, Consequences.COURT_CASE);
        SaveGame g = make.apply(seed);
        after(g, P, seed);
        assertFalse(Presidency.holds(g, BODY, "president"));
        assertTrue(Consequences.barred(g, BODY, P));
        assertNotNull(Presidency.mayStand(g, PresidencyTests.DATA, B, PRES));
        assertNull(Presidency.mayStand(PresidencyTests.game(), PresidencyTests.DATA, B, PRES), "another man may");
    }

    @Test
    void aBankruptcyTakesAStepAndAStrikeRuns() {
        Function<Long, SaveGame> make = s -> president("audit", 2);
        long seed = seedFor(make, P, Consequences.BANKRUPTCY);
        SaveGame g = make.apply(seed);
        after(g, P, seed);
        Consequences.Done d = Consequences.history(g, BODY, P).stream()
                .filter(x -> x.kind().equals(Consequences.BANKRUPTCY)).findFirst().orElseThrow();
        String club = d.detail().split(":")[0];
        assertEquals(1, Consequences.step(g, club));
        assertTrue(Presidency.holds(g, BODY, "president"), "a club's trouble does not unseat him");

        long strike = seedFor(make, P, Consequences.STRIKE);
        SaveGame s = make.apply(strike);
        after(s, P, strike);
        assertTrue(Consequences.strikeOn(s, BODY, P, DAY.plusDays(10)));
        assertFalse(Consequences.strikeOn(s, BODY, P, DAY.plusMonths(3)));
    }

    @Test
    void theRowsAreDatedPerCountryAndNameNoPerson() {
        assertTrue(Consequences.available(COUNTRY, LocalDate.of(1880, 1, 1)).isEmpty(), "before its year, nothing");
        assertFalse(Consequences.available(COUNTRY, DAY).isEmpty());
        assertTrue(Consequences.available(COUNTRY, DAY).stream().anyMatch(r -> r.kind().equals(Consequences.NORMALISATION)));
    }
}
