package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.save.GameFingerprint;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * LONG-65 (D79 gate): a 1965-66 career is saved in mid-season (15 October 1965), loaded back and checked identical
 * (the {@link GameFingerprint}, as {@code GameplayRun}'s round trip), saved again (a second round trip stays
 * identical), then the live career plays on to 1 December 1965 without a problem.
 * Prints one LONG65 report line. Jenkins nightly only ({@code Jenkinsfile.long}): never run locally.
 */
@Tag("slow")
class Season1965SaveRoundTripBotTest extends BaseTest {

    static final LocalDate SAVE_DAY = LocalDate.of(1965, 10, 15);
    static final LocalDate END = LocalDate.of(1965, 12, 1);
    static final LocalDateTime STAMP = LocalDateTime.of(2000, 1, 1, 0, 0);

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void aMidSeasonSaveLoadsIdenticalAndTheCareerContinues() {
        Career1965 run = Career1965.start();
        run.playTo(SAVE_DAY);
        assertTrue(run.problems.isEmpty(), run.problems.toString());

        String text = SaveCodec.encode(run.game, "LONG-65 round trip", STAMP);
        String live = GameFingerprint.of(run.game).toString();
        LoadResult back = SaveCodec.decode(text);
        // the decode bound the database to the copy; the bot plays on with the live game (FIX-CLUBREF)
        SaveCodec.rebind(run.game);
        assertTrue(back.isLoaded(), "the round trip loads: " + back);
        assertEquals(live, GameFingerprint.of(back.getGame()).toString(), "the loaded save is identical");

        LoadResult again = SaveCodec.decode(SaveCodec.encode(back.getGame(), "LONG-65 second", STAMP));
        SaveCodec.rebind(run.game);
        assertTrue(again.isLoaded(), "the second round trip loads: " + again);
        assertEquals(live, GameFingerprint.of(again.getGame()).toString(), "a second round trip is identical too");

        run.playTo(END);
        System.out.println(run.longReport("Season1965SaveRoundTripBot"));
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        assertEquals(END.plusDays(1), run.today());
    }
}
