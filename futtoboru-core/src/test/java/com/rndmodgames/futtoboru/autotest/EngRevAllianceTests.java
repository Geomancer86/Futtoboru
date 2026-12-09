package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;

/** ENGREV-01 (D31): a Third Division club of 1965 is told nothing about "the Alliance" and applying to the League. */
@Tag("slow")
class EngRevAllianceTests extends BaseTest {

    @Test
    void hullCity1965IsNotAnAllianceClub() {
        Career1965 run = Career1965.start("1965-66", "england", "hull-city", List.of("england"), false);
        try {
            run.playTo(LocalDate.of(1965, 4, 5));
            Club own = run.game.getCurrentClub();
            for (String line : CommitteeManager.expectationLines(run.game, own.getCommittee(), own)) {
                assertFalse(line.contains("Alliance"), line);
            }
        } finally {
            Career1965.finish();
        }
    }
}
