package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.inbox.DeskPreset;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * LP-02 (FUT-04 Motion 2): the League week measured. {@link PlayerBot} plays seed 1888 for Preston from the new game
 * to mid-October 1888 (as on the Friday playtest), once per desk preset, pulling the club's levers by its seeded rules;
 * {@link LoopProbe} counts, per League week (Monday to Sunday), the real decisions, the stops of "Continue to next
 * event", the letters that needed a reply and those only read. The table goes to {@code target/loop-probe.md}. Only
 * sanity is asserted: the numbers are measured, not targeted.
 */
@Tag("slow")
class LoopProbeWeekTests extends BaseTest {

    static final long SEED = 1888;
    /** the run stops on the morning of this day */
    static final LocalDate UNTIL = LocalDate.of(1888, 10, 15);
    /** the weeks measured: the Monday before the League's first Saturday (8 Sep 1888) to the last whole week */
    static final LocalDate FROM = LocalDate.of(1888, 9, 3);
    static final LocalDate TO = LocalDate.of(1888, 10, 14);

    @AfterAll
    static void reset() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theLeagueWeekPerDeskPreset() throws IOException {
        Map<DeskPreset, LoopProbe.Summary> rows = new LinkedHashMap<>();
        List<String> detail = new ArrayList<>();
        for (DeskPreset preset : List.of(DeskPreset.SECRETARY, DeskPreset.EVERY_LETTER, DeskPreset.FOOTBALL)) {
            GameplayRun.Plan plan = GameplayRun.Plan.of(SEED);
            plan.until = UNTIL;
            plan.strategy.deskPreset = preset;
            GameplayRun run = GameplayRun.play(plan);
            assertEquals(UNTIL, run.bot.today(), preset + ": the run reached mid-October");
            LoopProbe.Result r = run.loopResult(preset.id(), FROM, TO);
            LoopProbe.Summary s = LoopProbe.summary(title(preset), r, run.leagueMatchDays());
            rows.put(preset, s);
            detail.add("- " + title(preset) + ": levers pulled over the run " + run.bot.leversPulled);
            detail.add("- " + title(preset) + ": in the League weeks, decisions by type " + r.offeredByType
                    + "; stops by kind " + r.stopsByKind + "; reply letters by type " + r.replyByType);
        }
        List<String> out = new ArrayList<>();
        out.add("# Loop probe (LP-02)");
        out.add("");
        out.add("Seed " + SEED + ", Preston North End, PlayerBot from the new game to " + UNTIL + "; League weeks "
                + FROM + " to " + TO + " (Monday to Sunday, a League match of the club in the week).");
        out.add("");
        out.addAll(LoopProbe.TABLE_HEAD);
        rows.values().forEach(s -> out.add(s.row()));
        out.add("");
        out.addAll(detail);
        Path file = Paths.get("target", "loop-probe.md");
        Files.createDirectories(file.getParent());
        Files.write(file, out, StandardCharsets.UTF_8);
        out.forEach(l -> System.out.println("AUTOTEST loop-probe " + l));

        for (LoopProbe.Summary s : rows.values()) {
            assertTrue(s.weeks() > 0, s.title() + ": no League week measured");
            assertEquals(0, s.emptyWeeks(), s.title() + ": a League week with no stop and no decision");
        }
        assertTrue(rows.get(DeskPreset.SECRETARY).replyTotal() < rows.get(DeskPreset.EVERY_LETTER).replyTotal(),
                "the default desk leaves fewer letters to answer than Every letter: " + rows.values());
    }

    static String title(DeskPreset p) {
        switch (p) {
        case SECRETARY:
            return "Secretary's desk (default)";
        case EVERY_LETTER:
            return "Every letter";
        default:
            return "Football only";
        }
    }
}
