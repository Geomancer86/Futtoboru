package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * SUB-02, test only: puts an era with named substitutes in force for tests outside this package (no shipped era has
 * them yet). The shipped core baseline and events plus one test event; {@link #clear()} restores the shipped data.
 */
public final class EraTestOverride {

    private EraTestOverride() {
    }

    /**
     * From {@code effective} (ISO date) on, {@code named} men are named and may come on under {@code reason}
     * ({@code INJURY}, {@code GOALKEEPER_INJURY}, {@code ANY}).
     */
    public static void substitutes(int named, String reason, String effective) {
        String base = read("gamedata/core/era/baseline.json");
        String events = read("gamedata/core/era/events.json");
        String extra = "[{\"id\":\"test-sub-02\",\"kind\":\"rule\",\"authority\":\"test\",\"announced\":\"" + effective
                + "\",\"effective\":\"" + effective + "\",\"effects\":[{\"param\":\"rules.substitutesNamed\","
                + "\"op\":\"set\",\"value\":" + named + "},{\"param\":\"rules.maxSubstitutes\",\"op\":\"set\","
                + "\"value\":" + named + "},{\"param\":\"rules.substituteReason\",\"op\":\"set\",\"value\":\"" + reason
                + "\"}],\"message\":{\"key\":\"era.test-sub-02\"}}]";
        EraRules.testLoaded = EraProfile.parse(base, List.of(events, extra));
    }

    /** Back to the shipped era data. */
    public static void clear() {
        EraRules.testLoaded = null;
    }

    private static String read(String path) {
        try (InputStream in = EraTestOverride.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
