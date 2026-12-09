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
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-22 (D89): a selfish treasurer brings a temptation; accepting gives the gain and adds exposure, and the favour
 * returns as an audit when its delay runs out, with its why; declining costs only his mood; an AI president takes them
 * by his advisor's law, seeded.
 */
class ExposureTests {

    private static final String BODY = "assoc";
    private static final String NAME = "Association";
    private static final String COUNTRY = "xx";
    private static final LocalDate START = LocalDate.of(1969, 1, 1);
    private static final String P = Presidency.CAST_PLAYER;

    private static SaveGame withAdvisor(String side, String law, String ethic) {
        SaveGame g = new SaveGame();
        PoliticsState.of(g).advisors().put(side + "/" + BODY + "/treasurer",
                new Advisors.Advisor(7L, "Don Siete", 14, law, ethic, 100, START).encode());
        return g;
    }

    /** the first offer a selfish treasurer brings the player whose kind returns after a delay: {game, letter} */
    private static Object[] delayedOffer() {
        for (int seed = 1; seed < 200; seed++) {
            SaveGame g = withAdvisor(Advisors.PLAYER, "neutral", "selfish");
            for (LocalDate d = START; d.isBefore(START.plusYears(2)); d = d.plusMonths(1)) {
                Message m = Exposure.monthly(g, BODY, NAME, COUNTRY, P, d, RandomSource.seeded(seed), null);
                if (m != null) {
                    Exposure.Offer o = Exposure.offer(g, m);
                    if (o.kind(COUNTRY).delayYears() >= 1) {
                        return new Object[] { g, m };
                    }
                    break;
                }
            }
        }
        throw new AssertionError("no delayed temptation in 200 seeds");
    }

    @Test
    void aSelfishTreasurerOffersAndAnAcceptedFavourReturnsAsAnAuditWithItsWhy() {
        Object[] found = delayedOffer();
        SaveGame g0 = (SaveGame) found[0];
        Message letter = (Message) found[1];
        Exposure.Offer offer = Exposure.offer(g0, letter);
        assertNotNull(offer);
        assertEquals("treasurer", offer.portfolio());
        assertEquals(Exposure.OPEN, offer.status());
        assertFalse(Exposure.answered(g0, letter), "an open offer awaits an answer");
        Temptations.Kind kind = offer.kind(COUNTRY);
        LocalDate accepted = offer.day();
        LocalDate due = accepted.plusMonths(Math.round(kind.delayYears() * 12));

        // find a settle seed whose audit lands on the due day (the draw is seeded; the risk is real)
        for (int seed = 1; seed < 400; seed++) {
            SaveGame g = copyOf(g0, letter);
            assertTrue(Exposure.accept(g, offer.key(), COUNTRY, accepted));
            assertTrue(Exposure.answered(g, letter));
            assertFalse(Exposure.accept(g, offer.key(), COUNTRY, accepted), "accepted once");
            assertEquals(50 + Math.round(kind.gain() * Exposure.data().gainStep()), Mandate.points(g, BODY, P),
                    "the gain comes now");
            assertEquals(kind.exposure(), Exposure.on(g, BODY, P, kind.channel()), 1e-9, "the exposure is added");
            List<Message> before = new ArrayList<>();
            List<Message> onDue = new ArrayList<>();
            for (LocalDate d = accepted.plusDays(1); !d.isAfter(due); d = d.plusDays(1)) {
                List<Message> sent = Exposure.settle(g, BODY, NAME, P, d, RandomSource.seeded(seed), null);
                (d.equals(due) ? onDue : before).addAll(sent);
            }
            Message audit = onDue.stream().filter(m -> Exposure.MSG_EXPOSED.equals(m.getMessageType())).findFirst()
                    .orElse(null);
            boolean earlyLate = before.stream().anyMatch(m -> Exposure.LATE.equals(m.getActionData()));
            assertFalse(earlyLate, "a favour never returns before its delay");
            if (audit == null) {
                continue;
            }
            String why = LanguageModLoader.format("asm22_why_late", GameFormat.mediumDate(accepted),
                    Exposure.kindWord(kind.kind()));
            assertTrue(audit.getPlainTextMessage().contains(why), "the letter carries its why: " + audit.getPlainTextMessage());
            assertTrue(onDue.stream().anyMatch(m -> Exposure.MSG_PRESS.equals(m.getMessageType())), "and the press has it");
            Exposure.Landed l = Exposure.landed(g, BODY, P).get(Exposure.landed(g, BODY, P).size() - 1);
            assertEquals(Exposure.LATE, l.how());
            assertEquals(accepted, l.accepted());
            assertEquals(kind.id(), l.kindId());
            assertTrue(PoliticsState.read(g).exposureDue().isEmpty(), "the favour is settled");

            // same seed, same history
            SaveGame again = copyOf(g0, letter);
            Exposure.accept(again, offer.key(), COUNTRY, accepted);
            for (LocalDate d = accepted.plusDays(1); !d.isAfter(due); d = d.plusDays(1)) {
                Exposure.settle(again, BODY, NAME, P, d, RandomSource.seeded(seed), null);
            }
            assertEquals(PoliticsState.read(g).exposed(), PoliticsState.read(again).exposed());
            assertEquals(Mandate.points(g, BODY, P), Mandate.points(again, BODY, P));
            return;
        }
        throw new AssertionError("no settle seed landed the audit");
    }

    @Test
    void decliningCostsNothingButTheAdvisorsMood() {
        Object[] found = delayedOffer();
        SaveGame g = (SaveGame) found[0];
        Message letter = (Message) found[1];
        Exposure.Offer offer = Exposure.offer(g, letter);
        assertTrue(Exposure.decline(g, offer.key(), offer.day()));
        assertTrue(Exposure.answered(g, letter));
        assertFalse(Mandate.judged(g, BODY, P), "no gain, no loss");
        assertTrue(PoliticsState.read(g).exposure().isEmpty());
        assertTrue(PoliticsState.read(g).exposureDue().isEmpty());
        assertEquals(Exposure.data().declineMood(), Exposure.mood(g, Advisors.PLAYER, BODY, "treasurer"));
        for (LocalDate d = offer.day(); d.isBefore(offer.day().plusYears(5)); d = d.plusDays(7)) {
            assertTrue(Exposure.settle(g, BODY, NAME, P, d, RandomSource.seeded(3), null).isEmpty(), "nothing comes out");
        }
    }

    @Test
    void anUnansweredOfferLapsesAndNoSelfishAdvisorOffersNothing() {
        Object[] found = delayedOffer();
        SaveGame g = (SaveGame) found[0];
        Exposure.Offer offer = Exposure.offer(g, (Message) found[1]);
        Exposure.settle(g, BODY, NAME, P, offer.day().plusDays(Exposure.data().replyDays() + 1), RandomSource.seeded(1), null);
        assertEquals(Exposure.LAPSED, Exposure.offer(g, offer.key()).status());
        SaveGame clean = withAdvisor(Advisors.PLAYER, "lawful", "good");
        for (LocalDate d = START; d.isBefore(START.plusYears(3)); d = d.plusMonths(1)) {
            assertNull(Exposure.monthly(clean, BODY, NAME, COUNTRY, P, d, RandomSource.seeded(5), null));
        }
        assertTrue(PoliticsState.read(clean).temptations().isEmpty());
    }

    @Test
    void anAiPresidentTakesTemptationsByHisAdvisorsLawSeeded() {
        int chaotic = 0;
        int lawful = 0;
        for (int seed = 1; seed <= 60; seed++) {
            for (String law : new String[] { "chaotic", "lawful" }) {
                SaveGame g = withAdvisor(Advisors.AI, law, "selfish");
                SaveGame same = withAdvisor(Advisors.AI, law, "selfish");
                for (LocalDate d = START; d.isBefore(START.plusYears(2)); d = d.plusMonths(1)) {
                    assertNull(Exposure.monthly(g, BODY, NAME, COUNTRY, "Don Generado", d, RandomSource.seeded(seed), null),
                            "an AI president gets no letter");
                    Exposure.monthly(same, BODY, NAME, COUNTRY, "Don Generado", d, RandomSource.seeded(seed), null);
                }
                assertEquals(PoliticsState.read(g).temptations(), PoliticsState.read(same).temptations(), "seeded");
                long took = PoliticsState.read(g).temptations().values().stream()
                        .filter(v -> v.contains("|" + Exposure.ACCEPTED + "|")).count();
                if ("chaotic".equals(law)) {
                    chaotic += took;
                } else {
                    lawful += took;
                }
            }
        }
        assertTrue(chaotic > lawful + 10, "chaotic " + chaotic + " vs lawful " + lawful);
    }

    /** a fresh game holding the same advisor and the same open offer */
    private static SaveGame copyOf(SaveGame g0, Message letter) {
        SaveGame g = new SaveGame();
        PoliticsState.of(g).advisors().putAll(PoliticsState.read(g0).advisors());
        String key = (String) letter.getActionData();
        PoliticsState.of(g).temptations().put(key, PoliticsState.read(g0).temptations().get(key));
        return g;
    }
}
