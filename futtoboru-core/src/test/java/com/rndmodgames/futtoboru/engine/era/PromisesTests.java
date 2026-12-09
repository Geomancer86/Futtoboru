package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/** ASM-07: a kept promise raises the bloc's trust, a broken one costs it and the press writes; an old save has an empty ledger. */
class PromisesTests {

    private static final LocalDate DAY = LocalDate.of(1967, 8, 1);

    @Test
    void keptPromiseRaisesTrustAndBrokenOneCostsItWithAStory() {
        SaveGame g = new SaveGame();
        Promises.record(g, "t", "a", "bloc", DAY, true);
        RandomSource rng = RandomSource.seeded(3);
        assertTrue(Promises.settle(g, "t", DAY.plusDays(100), rng).isEmpty(), "not due yet");
        assertEquals(0.5, BlocVote.trust(g, "t", "a"), 1e-9);
        assertTrue(Promises.settle(g, "t", DAY.plusDays(Promises.DUE_DAYS), rng).isEmpty(), "kept: no story");
        assertEquals(0.6, BlocVote.trust(g, "t", "a"), 1e-9);

        SaveGame h = new SaveGame();
        Promises.record(h, "t", "a", "bloc", DAY, true);
        Delegate.adjust(h, -5); // Standing below where it was promised
        List<Message> news = Promises.settle(h, "t", DAY.plusDays(Promises.DUE_DAYS), rng);
        assertEquals(1, news.size());
        assertEquals(Promises.MSG_BROKEN, news.get(0).getMessageType());
        assertEquals(0.25, BlocVote.trust(h, "t", "a"), 1e-9);
        assertTrue(Promises.settle(h, "t", DAY.plusDays(400), rng).isEmpty(), "settled once");
        assertEquals(1, Promises.lines(h, "t").size());
    }

    @Test
    void oldSaveWithNoLedgerLoadsEmptyAndAiPromisesAreSeeded() {
        SaveGame old = new SaveGame();
        old.getBlocs().put("promise/t/a", DAY.toString()); // the ASM-06 record, no pledge row
        assertTrue(Promises.ledger(old, "t").isEmpty());
        assertTrue(Promises.settle(old, "t", DAY.plusYears(3), RandomSource.seeded(1)).isEmpty());

        SaveGame a = new SaveGame();
        SaveGame b = new SaveGame();
        Promises.record(a, "t", "a", "bloc", DAY, false);
        Promises.record(b, "t", "a", "bloc", DAY, false);
        Promises.settle(a, "t", DAY.plusYears(2), RandomSource.seeded(9));
        Promises.settle(b, "t", DAY.plusYears(2), RandomSource.seeded(9));
        assertEquals(BlocVote.trust(a, "t", "a"), BlocVote.trust(b, "t", "a"), 0);
    }
}
