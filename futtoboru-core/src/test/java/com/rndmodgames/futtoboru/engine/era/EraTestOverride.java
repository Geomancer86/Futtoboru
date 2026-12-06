package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * Test only (SUB-02, SUB-03): puts an era with named substitutes in force for tests outside this package (no shipped
 * era has them yet) through the package-private {@code EraRules.testLoaded} hook. The shipped core baseline and events
 * plus one test event; {@link #clear()} restores the shipped data.
 */
public final class EraTestOverride {

    private EraTestOverride() {
    }

    /**
     * SUB-02: from {@code effective} (ISO date) on, {@code named} men are named and may come on under {@code reason}
     * ({@code INJURY}, {@code GOALKEEPER_INJURY}, {@code ANY}).
     */
    public static void substitutes(int named, String reason, String effective) {
        EraRules.testLoaded = profile("test-sub-02", named, reason, effective, effective);
    }

    /** SUB-03: load a profile built by {@link #withSubstitutes}. */
    public static void load(EraProfile profile) {
        EraRules.testLoaded = profile;
    }

    /** SUB-03: the shipped era plus substitutes from 1965-08-22 (after the shipped ER65-03 event): {@code max} named and allowed, replaced for {@code reason}. */
    public static EraProfile withSubstitutes(int max, String reason) {
        return profile("test-sub-03", max, reason, "1965-06-01", "1965-08-22");
    }

    /**
     * TRF-06: from {@code effective} (ISO date) on, the Football League (and its family) has the transfer deadline
     * {@code monthDay} (MM-DD); no other competition does.
     */
    public static void transferDeadline(String monthDay, String effective) {
        String base = read("gamedata/core/era/baseline.json");
        String events = read("gamedata/core/era/events.json");
        String extra = "[{\"id\":\"test-trf-06\",\"kind\":\"authority\",\"authority\":\"football-league\","
                + "\"announced\":\"" + effective + "\",\"effective\":\"" + effective + "\",\"scope\":"
                + "{\"competitions\":[\"football-league\"]},\"effects\":[{\"param\":\"league.transferDeadline\","
                + "\"op\":\"set\",\"value\":\"" + monthDay + "\"}],\"message\":{\"key\":\"era.test-trf-06\"}}]";
        EraRules.testLoaded = EraProfile.parse(base, List.of(events, extra));
    }

    /**
     * TRF-07: from {@code effective} (ISO date) on, the Football League (and its family) allows {@code perSeason}
     * loans; with {@code deadline} (MM-DD, or null) also a transfer deadline.
     */
    public static void loans(int perSeason, String effective, String deadline) {
        String base = read("gamedata/core/era/baseline.json");
        String events = read("gamedata/core/era/events.json");
        String effects = "{\"param\":\"league.loansPerSeason\",\"op\":\"set\",\"value\":" + perSeason + "}"
                + (deadline != null ? ",{\"param\":\"league.transferDeadline\",\"op\":\"set\",\"value\":\"" + deadline
                        + "\"}" : "");
        String extra = "[{\"id\":\"test-trf-07\",\"kind\":\"authority\",\"authority\":\"football-league\","
                + "\"announced\":\"" + effective + "\",\"effective\":\"" + effective + "\",\"scope\":"
                + "{\"competitions\":[\"football-league\"]},\"effects\":[" + effects + "],"
                + "\"message\":{\"key\":\"era.test-trf-07\"}}]";
        EraRules.testLoaded = EraProfile.parse(base, List.of(events, extra));
    }

    /** Back to the shipped era data. */
    public static void clear() {
        EraRules.testLoaded = null;
    }

    private static EraProfile profile(String id, int named, String reason, String announced, String effective) {
        String base = read("gamedata/core/era/baseline.json");
        String events = read("gamedata/core/era/events.json");
        String extra = "[{\"id\":\"" + id + "\",\"kind\":\"rule\",\"authority\":\"test\",\"announced\":\"" + announced
                + "\",\"effective\":\"" + effective + "\",\"effects\":[{\"param\":\"rules.substitutesNamed\","
                + "\"op\":\"set\",\"value\":" + named + "},{\"param\":\"rules.maxSubstitutes\",\"op\":\"set\","
                + "\"value\":" + named + "},{\"param\":\"rules.substituteReason\",\"op\":\"set\",\"value\":\"" + reason
                + "\"}],\"message\":{\"key\":\"era." + id + "\"}}]";
        return EraProfile.parse(base, List.of(events, extra));
    }

    private static String read(String path) {
        try (InputStream in = EraTestOverride.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
