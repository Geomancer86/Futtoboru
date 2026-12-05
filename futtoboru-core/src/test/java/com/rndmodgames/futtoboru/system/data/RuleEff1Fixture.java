package com.rndmodgames.futtoboru.system.data;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * RULE-EFF1 test fixture: the shipped core era files plus the four laws that still wait in the staging pack (D42: no
 * research into core before 15 Dec): the 1891 markings, the 1892 kicker's second touch and dangerous play, the 1893
 * penalty for pushing, with the dates and effects staging gives them. So the engine code can be proved before and
 * after each date until F1 promotes them.
 */
public final class RuleEff1Fixture {

    /** The four staged laws as an extra events file (a mod pack's {@code era/events.json}). */
    public static final String STAGED_LAWS = "["
            + event("ifab-1891-penalty-area-markings", "1891-06-02", "1891-09-01", "rules.penaltyArea", "\"LINE_1891\"")
            + "," + event("ifab-1892-penalty-kicker-no-second-touch", "1892-06-13", "1892-09-01",
                    "rules.penaltyKickerSecondTouch", "false")
            + "," + event("ifab-1892-dangerous-play-defined", "1892-06-13", "1892-09-01", "rules.dangerousPlay", "true")
            + "," + event("ifab-1893-penalty-for-pushing", "1893-06-01", "1893-09-01", "rules.penaltyForPushing", "true")
            + "]";

    private RuleEff1Fixture() {
    }

    private static String event(String id, String announced, String effective, String param, String value) {
        return "{\"id\":\"" + id + "\",\"kind\":\"rule\",\"authority\":\"ifab\",\"announced\":\"" + announced
                + "\",\"effective\":\"" + effective + "\",\"effects\":[{\"param\":\"" + param
                + "\",\"op\":\"set\",\"value\":" + value + "}],\"message\":{\"key\":\"era." + id + "\"}}";
    }

    /** Core baseline and events, then the staged laws. */
    public static EraProfile profile() {
        return EraProfile.parse(read(EraProfile.RESOURCE_ROOT + "baseline.json"),
                List.of(read(EraProfile.RESOURCE_ROOT + "events.json"), STAGED_LAWS));
    }

    private static String read(String path) {
        try (InputStream in = RuleEff1Fixture.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("missing " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
