package com.rndmodgames.futtoboru.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/** SND-03 (MATCH_SOUND §4): the sound manifests and their checks. */
class AudioManifestTest {

    private static final Path AUDIO_DIR = Paths.get("src", "main", "resources", "audio");

    private static final byte[] KICK_BYTES = "fake ogg".getBytes(StandardCharsets.UTF_8);

    /** A sounds.json holding every known cue; {@code kick} gets one file {@code sfx/kick.ogg}. */
    private static String sounds(String extraCue) {
        String rows = AudioCues.ALL.stream().map(id -> id.equals(AudioCues.KICK)
                ? "\"kick\":[{\"files\":[\"sfx/kick.ogg\"],\"bus\":\"effects\",\"priority\":5,\"maxVoices\":3,"
                        + "\"cooldownMs\":60,\"layers\":\"by-strength\",\"durationMs\":{\"sfx/kick.ogg\":180}}]"
                : "\"" + id + "\":[{\"files\":[],\"bus\":\"crowd\",\"priority\":1,\"maxVoices\":1}]")
                .collect(Collectors.joining(","));
        return "{" + rows + (extraCue == null ? "" : "," + extraCue) + "}";
    }

    private static String sources(String licence, String sha) {
        return "[{\"file\":\"sfx/kick.ogg\",\"sha256\":\"" + sha + "\",\"licence\":\"" + licence
                + "\",\"author\":\"test\",\"url\":\"https://example.org/kick\"}]";
    }

    private static final Function<String, byte[]> FILES = Map.of("sfx/kick.ogg", KICK_BYTES)::get;

    private static List<String> check(String sounds, String sources, List<String> onDisk) {
        return AudioManifest.parse(sounds, sources).problems(FILES, onDisk);
    }

    @Test
    void goodManifestHasNoProblems() {
        List<String> p = check(sounds(null), sources("CC0-1.0", AudioManifest.sha256(KICK_BYTES)),
                List.of("sfx/kick.ogg"));
        assertEquals(List.of(), p);
        AudioManifest m = AudioManifest.parse(sounds(null), sources("CC0-1.0", AudioManifest.sha256(KICK_BYTES)));
        AudioManifest.Entry kick = m.entry(AudioCues.KICK, 1888);
        assertEquals(180L, kick.files().get(0).durationMs());
        assertEquals("by-strength", kick.layers());
        assertEquals(Bus.EFFECTS, m.spec(AudioCues.KICK, 1888).bus());
        assertEquals(60L, m.spec(AudioCues.KICK, 1888).cooldownMs());
    }

    @Test
    void variantWithoutSourceEntryFails() {
        List<String> p = check(sounds(null), "[]", List.of());
        assertTrue(p.contains("missing source entry: sfx/kick.ogg (cue kick)"), p::toString);
    }

    @Test
    void fileOnDiskWithoutSourceEntryFails() {
        List<String> p = check(sounds(null), sources("CC0-1.0", AudioManifest.sha256(KICK_BYTES)),
                List.of("sfx/kick.ogg", "candidates/whistle.ogg"));
        assertEquals(List.of("missing source entry: candidates/whistle.ogg"), p);
    }

    @Test
    void badLicenceFails() {
        for (String bad : List.of("CC-BY-4.0", "CC-BY-NC", "", "unknown")) {
            List<String> p = check(sounds(null), sources(bad, AudioManifest.sha256(KICK_BYTES)), List.of());
            assertTrue(p.stream().anyMatch(s -> s.startsWith("bad licence: sfx/kick.ogg")), p::toString);
        }
    }

    @Test
    void unknownCueFails() {
        List<String> p = check(sounds("\"vuvuzela\":[{\"files\":[],\"bus\":\"crowd\",\"maxVoices\":1}]"),
                sources("PD", AudioManifest.sha256(KICK_BYTES)), List.of());
        assertTrue(p.contains("unknown cue: vuvuzela"), p::toString);
    }

    @Test
    void cueTheCodeEmitsButManifestLacksFails() {
        String noWhistle = sounds(null).replace("\"whistle_full\":[{\"files\":[],\"bus\":\"crowd\",\"priority\":1,"
                + "\"maxVoices\":1}],", "");
        List<String> p = check(noWhistle, sources("PD", AudioManifest.sha256(KICK_BYTES)), List.of());
        assertTrue(p.contains("missing cue: whistle_full"), p::toString);
    }

    @Test
    void shaMismatchFails() {
        List<String> p = check(sounds(null), sources("generated", "00ff"), List.of());
        assertTrue(p.contains("sha256 mismatch: sfx/kick.ogg"), p::toString);
    }

    @Test
    void orphanSourceEntryFails() {
        String src = "[{\"file\":\"sfx/gone.ogg\",\"sha256\":\"ab\",\"licence\":\"PD\",\"author\":\"x\","
                + "\"tool\":\"tools/audio/bake.py\"}]";
        List<String> p = AudioManifest.parse("{}", src).problems(FILES, List.of());
        assertTrue(p.contains("orphan source entry (no file): sfx/gone.ogg"), p::toString);
    }

    @Test
    void badRowsAreReported() {
        String bad = "{\"kick\":[{\"bus\":\"stadium\",\"maxVoices\":1}],"
                + "\"shot\":[{\"bus\":\"effects\",\"maxVoices\":1,\"files\":[\"a.ogg\"]}]}";
        List<String> p = AudioManifest.parse(bad, "[]").problems(FILES, List.of());
        assertTrue(p.stream().anyMatch(s -> s.contains("unknown bus 'stadium'")), p::toString);
        assertTrue(p.stream().anyMatch(s -> s.contains("no durationMs for a.ogg: shot")), p::toString);
        assertTrue(AudioManifest.parse(null, null).problems(FILES, List.of()).contains("missing manifest: "
                + AudioManifest.SOUNDS));
    }

    @Test
    void shippedManifestsPass() throws IOException {
        AudioManifest m = AudioManifest.loadShipped();
        List<String> onDisk;
        try (Stream<Path> walk = Files.walk(AUDIO_DIR)) {
            onDisk = walk.filter(Files::isRegularFile).map(f -> AUDIO_DIR.relativize(f).toString().replace('\\', '/'))
                    .filter(AudioManifest::isAudioFile).toList();
        }
        assertEquals(List.of(), m.problems(AudioManifest::resourceBytes, onDisk));
        assertEquals(java.util.Set.copyOf(AudioCues.ALL), m.cues().keySet());
        CueSpec whistle = m.spec(AudioCues.WHISTLE_FULL, 1965);
        assertTrue(whistle.protectedVoice());
        assertEquals(Bus.WHISTLE, whistle.bus());
        CueSpec roar = m.spec(AudioCues.ROAR, 1965);
        assertEquals(Bus.EFFECTS, roar.duckBus());
        assertEquals(-6f, roar.duckDb());
        assertEquals(1500L, roar.duckMs());
        assertEquals(null, m.entry(AudioCues.NET, 1888));
        assertNotNull(m.entry(AudioCues.NET, 1891));
        assertTrue(m.entry(AudioCues.BED_MURMUR, 1888).loop());
    }

    @Test
    void shippedCrowdErasCover1888And1965() {
        CrowdEras eras = CrowdEras.loadShipped();
        CrowdEras.Era v = eras.forSeason(1888);
        CrowdEras.Era s = eras.forSeason(1965);
        assertNotNull(v);
        assertEquals(10000, v.refGate());
        assertEquals(40000, s.refGate());
        assertFalse(v.hasLayer(AudioCues.CHANT));
        assertFalse(v.rattles());
        assertFalse(v.net());
        assertTrue(v.whistleFromTouchline());
        assertTrue(s.hasLayer(AudioCues.CHANT));
        assertTrue(s.rattles() && s.jeerWhistles());
        assertEquals(v, eras.forSeason(1900));
        assertEquals(v, eras.forSeason(1870));
    }

    @Test
    void eraEntriesPickBySeasonAndGeneratedFilesNameTheirScript() {
        String whistle = "\"whistle_short\":[{\"files\":[\"sfx/kick.ogg\"],\"bus\":\"whistle\",\"maxVoices\":1,"
                + "\"protected\":true,\"pan\":\"touchline\",\"until\":1890,\"durationMs\":{\"sfx/kick.ogg\":300}},"
                + "{\"files\":[\"sfx/kick.ogg\"],\"wetFiles\":[\"sfx/kick.ogg\"],\"wetPitchFactor\":0.92,"
                + "\"bus\":\"whistle\",\"maxVoices\":1,\"from\":1891,\"durationMs\":{\"sfx/kick.ogg\":300}}]";
        String all = sounds(null).replace("\"whistle_short\":[{\"files\":[],\"bus\":\"crowd\",\"priority\":1,"
                + "\"maxVoices\":1}]", whistle);
        String sha = AudioManifest.sha256(KICK_BYTES);
        String generated = "[{\"file\":\"sfx/kick.ogg\",\"sha256\":\"" + sha + "\",\"licence\":\"generated\","
                + "\"author\":\"futtoboru contributors\",\"url\":\"\",\"edits\":\"seed 1888; script tools/audio/bake_sfx.py\"}]";
        AudioManifest m = AudioManifest.parse(all, generated);
        assertEquals(List.of(), m.problems(FILES, List.of("sfx/kick.ogg")));
        assertEquals("touchline", m.entry(AudioCues.WHISTLE_SHORT, 1890).pan());
        assertEquals(null, m.entry(AudioCues.WHISTLE_SHORT, 1891).pan());
        assertEquals(0.92f, m.entry(AudioCues.WHISTLE_SHORT, 1965).wetPitchFactor());
        List<String> p = AudioManifest.parse(all, generated.replace("; script tools/audio/bake_sfx.py", ""))
                .problems(FILES, List.of());
        assertTrue(p.contains("generated file names no script: sfx/kick.ogg"), p::toString);
        List<String> noUrl = check(sounds(null), sources("CC0-1.0", sha).replace("https://example.org/kick", ""),
                List.of());
        assertTrue(noUrl.contains("no url: sfx/kick.ogg"), noUrl::toString);
    }

    @Test
    void crowdEraWithUnknownLayerThrows() {
        assertThrows(IllegalArgumentException.class, () -> CrowdEras.parse("{\"eras\":[{\"id\":\"x\",\"from\":"
                + "1888,\"refGate\":1,\"homeShare\":0.5,\"layers\":[\"vuvuzela\"]}]}"));
    }
}
