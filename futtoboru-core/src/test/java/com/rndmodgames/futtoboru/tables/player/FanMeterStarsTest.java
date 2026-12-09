package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/** STARS-03 (D46): the fan meter's words and stars follow the % of the way to the next tier. */
class FanMeterStarsTest {

    @Test
    void theWordsFollowTheMeter() {
        assertEquals("player_fan_meter_1", PlayerDetailData.fanMeterKey(0));
        assertEquals("player_fan_meter_1", PlayerDetailData.fanMeterKey(19));
        assertEquals("player_fan_meter_3", PlayerDetailData.fanMeterKey(50));
        assertEquals("player_fan_meter_5", PlayerDetailData.fanMeterKey(95));
        assertEquals("player_fan_meter_top", PlayerDetailData.fanMeterKey(-1));
    }

    @Test
    void theStarsRiseWithTheMeterAndAreExact() {
        int before = 0;
        for (int p = 0; p <= 100; p += 10) {
            PerceptionStars.Rating r = PlayerDetailData.fanMeterStars(p);
            assertTrue(r.exact(), "the crowd is plain: " + r);
            assertTrue(r.lo() >= before, p + "% gives no fewer stars");
            before = r.lo();
        }
        assertEquals(PerceptionStars.whole(5), PlayerDetailData.fanMeterStars(-1));
        assertEquals(6, PlayerDetailData.fanMeterStars(50).lo(), "halfway: three stars");
    }
}
