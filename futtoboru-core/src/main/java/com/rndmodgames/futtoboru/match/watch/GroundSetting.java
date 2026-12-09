package com.rndmodgames.futtoboru.match.watch;

import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;

/**
 * TS-03: the part of a ground's view setting a match and a trial day set the same way, in one place: the day and
 * the place's sun, the floodlight works and the town (smoke). View only.
 */
final class GroundSetting {

    private GroundSetting() {
    }

    /**
     * @param place     the home club's data id (the key of the town's smoke level)
     * @param latitude  degrees north of the ground, NaN: northern England
     * @param longitude degrees east, NaN: northern England
     */
    static void daylight(ViewFrame frame, String place, LocalDateTime when, double latitude, double longitude,
            boolean floodlit) {
        frame.setDaylight(when, latitude, longitude);
        frame.setFloodlit(floodlit);
        frame.setPlace(place);
    }
}
