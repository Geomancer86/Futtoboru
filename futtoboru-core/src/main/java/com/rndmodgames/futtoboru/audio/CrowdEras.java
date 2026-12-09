package com.rndmodgames.futtoboru.audio;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * SND-03 (MATCH_SOUND §2.4): the crowd era profiles of {@code audio/crowd_eras.json} ({@code from} = season start year), data only (the crowd model,
 * SND-06, reads them). A row holds from its season until the next row starts; a pack can add a row without code.
 */
public final class CrowdEras {

    public static final String FILE = AudioManifest.ROOT + "crowd_eras.json";

    /**
     * One era band: reference gate for full crowd gain, the home share of the crowd, the loop layers that exist
     * ({@link AudioCues} ids), rattles, jeer whistles, the full-time whistle blasts, whether the whistle sounds from
     * the touchline (referee off the pitch), frame material and goal nets.
     */
    public record Era(String id, int fromYear, int refGate, float homeShare, Set<String> layers, boolean rattles,
            boolean jeerWhistles, int fullTimeBlasts, boolean whistleFromTouchline, String frame, boolean net) {

        public boolean hasLayer(String cueId) {
            return layers.contains(cueId);
        }
    }

    private final List<Era> eras;

    private CrowdEras(List<Era> eras) {
        this.eras = List.copyOf(eras);
    }

    public static CrowdEras loadShipped() {
        String text = AudioManifest.resourceText(FILE);
        if (text == null) {
            throw new IllegalStateException("missing " + FILE);
        }
        return parse(text);
    }

    /** Parses the file; a bad row (unknown layer, share outside 0..1, gate <= 0) throws. */
    public static CrowdEras parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        List<Era> out = new ArrayList<>();
        JsonValue list = root.get("eras");
        for (JsonValue row = list == null ? null : list.child; row != null; row = row.next) {
            String id = row.getString("id");
            Set<String> layers = Set.of(row.require("layers").asStringArray());
            for (String layer : layers) {
                if (!AudioCues.IDS.contains(layer)) {
                    throw new IllegalArgumentException("era " + id + ": unknown layer " + layer);
                }
            }
            float home = row.getFloat("homeShare");
            int ref = row.getInt("refGate");
            if (home < 0f || home > 1f || ref <= 0) {
                throw new IllegalArgumentException("era " + id + ": homeShare 0..1 and refGate > 0");
            }
            out.add(new Era(id, row.getInt("from"), ref, home, layers,
                    row.getBoolean("rattles", false), row.getBoolean("jeerWhistles", false),
                    row.getInt("fullTimeBlasts", 3), row.getBoolean("whistleFromTouchline", false),
                    row.getString("frame", "wood"), row.getBoolean("net", true)));
        }
        if (out.isEmpty()) {
            throw new IllegalArgumentException("no crowd eras");
        }
        out.sort(Comparator.comparingInt(Era::fromYear));
        return new CrowdEras(out);
    }

    public List<Era> eras() {
        return eras;
    }

    /** The row for the season starting in {@code year}: the latest row that has started, else the first row. */
    public Era forSeason(int year) {
        Era pick = eras.get(0);
        for (Era e : eras) {
            if (e.fromYear() <= year) {
                pick = e;
            }
        }
        return pick;
    }
}
