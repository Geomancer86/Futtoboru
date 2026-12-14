package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay;

/** NAT66B-06: England's manager reads one national paper on a match, not the regional Ulster paper of its pool as a second. */
@Tag("slow")
class NationalPressTest extends BaseTest {

    static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start();
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void englandsManagerGetsNoRegionalSecondPaper() {
        NationalJob.appoint(run.game, "england", LocalDate.of(1965, 4, 1), false, null);
        assertEquals("england", NationalJob.country(run.game));
        assertNull(NationalMatchDay.secondPaper(run.game), "the Ulster paper is regional");
    }
}
