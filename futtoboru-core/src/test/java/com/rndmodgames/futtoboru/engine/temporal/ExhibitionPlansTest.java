package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.Json;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.data.ExhibitionPlan.Failure;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds.Kind;
import com.rndmodgames.futtoboru.system.data.GameData;

/** E-05 S5 + S6: the lamp kinds and rules from the shipped data, and the seeded failure draw. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class ExhibitionPlansTest {

    private static final ExhibitionKinds KINDS = GameData.loadDefault().exhibitions();

    private static Match match(long id) {
        Match m = new Match();
        m.setId(id);
        return m;
    }

    @Test
    void kindsAvailableByYear() {
        assertEquals(List.of("wells-light", "arc-light"), ids(KINDS.availableOn(LocalDate.of(1889, 12, 2))));
        assertEquals(List.of("wells-light", "arc-light", "bulbs-on-poles"), ids(KINDS.availableOn(LocalDate.of(1895, 12, 16))));
        assertEquals(List.of("arc-light", "bulbs-on-poles"), ids(KINDS.availableOn(LocalDate.of(1897, 1, 5))));
        assertTrue(KINDS.availableOn(LocalDate.of(1901, 1, 1)).isEmpty());
        assertTrue(ExhibitionKinds.EMPTY.availableOn(LocalDate.of(1889, 12, 2)).isEmpty());
        assertEquals(14, KINDS.kind("wells-light").lampCount());
        assertEquals(4, KINDS.kind("arc-light").lampCount());
        assertEquals(8, KINDS.kind("bulbs-on-poles").lampCount());
    }

    @Test
    void monthWeekdayAndNotice() {
        assertTrue(KINDS.dateFits(LocalDate.of(1889, 12, 4)));      // Wednesday, December
        assertFalse(KINDS.dateFits(LocalDate.of(1889, 12, 7)));     // Saturday
        assertFalse(KINDS.dateFits(LocalDate.of(1889, 12, 8)));     // Sunday
        assertFalse(KINDS.dateFits(LocalDate.of(1889, 6, 5)));      // Wednesday in June
        assertFalse(KINDS.dateFits(LocalDate.of(1889, 4, 3)));      // April
        assertTrue(KINDS.dateFits(LocalDate.of(1890, 3, 12)));      // March, Wednesday
        assertFalse(ExhibitionKinds.EMPTY.dateFits(LocalDate.of(1889, 12, 4)));
        LocalDate today = LocalDate.of(1889, 11, 20);
        assertTrue(KINDS.noticeEnough(today, LocalDate.of(1889, 12, 4)));
        assertFalse(KINDS.noticeEnough(today, LocalDate.of(1889, 12, 3)));
    }

    @Test
    void fixedSeedGivesFixedPlan() {
        Kind k = KINDS.kind("wells-light");
        for (long id = 1; id <= 50; id++) {
            ExhibitionPlan a = ExhibitionPlans.draw(RandomSource.seeded(7), match(id), k, KINDS.rules());
            ExhibitionPlan b = ExhibitionPlans.draw(RandomSource.seeded(7), match(id), k, KINDS.rules());
            assertEquals(a.getFailure(), b.getFailure());
            assertEquals(a.getFailureMinute(), b.getFailureMinute());
            assertEquals(a.getFailureLamps(), b.getFailureLamps());
        }
    }

    @Test
    void ratiosNearThePlaceholderOver2000Draws() {
        Kind k = KINDS.kind("wells-light");
        Map<Failure, Integer> n = new EnumMap<>(Failure.class);
        RandomSource root = RandomSource.seeded(2024);
        for (long id = 1; id <= 2000; id++) {
            ExhibitionPlan p = ExhibitionPlans.draw(root, match(id), k, KINDS.rules());
            n.merge(p.getFailure(), 1, Integer::sum);
            if (p.getFailure() == Failure.NONE) {
                assertEquals(0, p.getFailureMinute());
            } else {
                assertTrue(p.getFailureMinute() >= 8 && p.getFailureMinute() <= 82);
            }
            if (p.getFailure() == Failure.PARTIAL) {
                int bits = Integer.bitCount(p.getFailureLamps());
                assertTrue(bits >= 1 && bits <= 14 / 4, "partial dark lamps " + bits);
                assertTrue(p.getFailureLamps() < (1 << 14));
            }
            assertEquals(p.getFailure() == Failure.TOTAL ? p.getFailureMinute() : 0, p.abandonAtMinute());
        }
        double failed = 2000 - n.getOrDefault(Failure.NONE, 0);
        assertEquals(0.15, failed / 2000, 0.03);
        assertEquals(0.5, n.getOrDefault(Failure.FLICKER, 0) / failed, 0.1);
        assertEquals(0.3, n.getOrDefault(Failure.PARTIAL, 0) / failed, 0.1);
        assertEquals(0.2, n.getOrDefault(Failure.TOTAL, 0) / failed, 0.1);
    }

    @Test
    void theDrawMovesNoOtherStream() {
        RandomSource root = RandomSource.seeded(99);
        double before = RandomSource.seeded(99).fork("ai-friendlies:x").nextDouble();
        ExhibitionPlans.draw(root, match(5), KINDS.kind("arc-light"), KINDS.rules());
        assertEquals(before, root.fork("ai-friendlies:x").nextDouble());
        assertEquals(RandomSource.seeded(99).nextDouble(), root.nextDouble());
    }

    @Test
    void theMatchSavesAndLoadsWithAndWithoutAPlan() {
        Match m = match(3);
        assertNull(roundTrip(m).getExhibition());
        ExhibitionPlan p = new ExhibitionPlan("wells-light", 14, 800);
        p.setFailure(Failure.TOTAL, 40, 0);
        m.setExhibition(p);
        m.setKickOffHour(19);
        m.setOccasion("gala");
        Match back = roundTrip(m);
        assertEquals(Failure.TOTAL, back.getExhibition().getFailure());
        assertEquals(40, back.getExhibition().abandonAtMinute());
        assertEquals(19, back.getKickOffHour());
        assertEquals("gala", back.getOccasion());
    }

    private static Match roundTrip(Match m) {
        Json json = new Json();
        return json.fromJson(Match.class, json.toJson(m));
    }

    private static List<String> ids(List<Kind> ks) {
        return ks.stream().map(Kind::id).toList();
    }
}
