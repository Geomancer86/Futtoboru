package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * Test support (SUB-03): lets a test outside this package load a profile into {@link EraRules} (the package-private
 * {@code testLoaded} hook) and build the shipped era with one extra substitutes event. Call {@link #clear()} after.
 */
public final class EraTestOverride {

    private EraTestOverride() {
    }

    public static void load(EraProfile profile) {
        EraRules.testLoaded = profile;
    }

    public static void clear() {
        EraRules.testLoaded = null;
    }

    /** The shipped era plus substitutes from 1965-08-01: {@code max} named and allowed, replaced for {@code reason}. */
    public static EraProfile withSubstitutes(int max, String reason) throws IOException {
        String base = read("gamedata/core/era/baseline.json");
        String events = read("gamedata/core/era/events.json");
        String extra = "[{\"id\":\"test-sub-03\",\"kind\":\"rule\",\"authority\":\"test\",\"announced\":\"1965-06-01\","
                + "\"effective\":\"1965-08-01\",\"effects\":[{\"param\":\"rules.substitutesNamed\",\"op\":\"set\","
                + "\"value\":" + max + "},{\"param\":\"rules.maxSubstitutes\",\"op\":\"set\",\"value\":" + max
                + "},{\"param\":\"rules.substituteReason\",\"op\":\"set\",\"value\":\"" + reason + "\"}],"
                + "\"message\":{\"key\":\"era.test-sub-03\"}}]";
        return EraProfile.parse(base, List.of(events, extra));
    }

    private static String read(String path) throws IOException {
        try (InputStream in = EraTestOverride.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
