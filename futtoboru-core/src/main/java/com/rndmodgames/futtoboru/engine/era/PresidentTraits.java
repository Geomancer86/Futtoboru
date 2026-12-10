package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-20 (D89): the traits of an AI president ({@code rules/president-traits.json}, placeholder, D30). A holder is
 * dealt a few traits by a seeded draw (body + holder, never stored: the same game gives the same man); a trait answers
 * some vision questions the way it would, which gives his stated vision ({@link VisionQuiz#aiVision}); the vision in
 * turn shifts what he tables ({@link #needShift}, {@link #growth}). No body, country or year is named (D80).
 */
public final class PresidentTraits {

    private record Trait(String id, Map<String, String> answers) {
    }

    private record Table(int each, List<Trait> traits, Map<String, Double> need, Map<String, Double> growth) {
    }

    private static Table shipped;

    /** the language key prefix of the traits' words */
    public static final String PREFIX = "president_trait";

    private PresidentTraits() {
    }

    private static synchronized Table data() {
        if (shipped == null) {
            shipped = load();
        }
        return shipped;
    }

    private static Table load() {
        List<Trait> traits = new ArrayList<>();
        Map<String, Double> need = new LinkedHashMap<>();
        Map<String, Double> growth = new LinkedHashMap<>();
        int each = 2;
        try (InputStream in = PresidentTraits.class.getClassLoader().getResourceAsStream("rules/president-traits.json")) {
            if (in != null) {
                JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                each = root.getInt("each", 2);
                for (JsonValue t = root.get("traits").child; t != null; t = t.next) {
                    Map<String, String> a = new LinkedHashMap<>();
                    for (JsonValue v = t.get("answers").child; v != null; v = v.next) {
                        a.put(v.name, v.asString());
                    }
                    traits.add(new Trait(t.getString("id"), a));
                }
                for (JsonValue v = root.get("proposal").child; v != null; v = v.next) {
                    need.put(v.name, (double) v.getFloat("need", 0));
                    growth.put(v.name, (double) v.getFloat("growth", 1));
                }
            }
        } catch (IOException e) {
            // an unreadable file leaves no traits: the draw alone gives the vision
        }
        return new Table(each, traits, need, growth);
    }

    /** the trait ids of an AI holder of a body: a seeded draw without repeats, the same every time */
    public static List<String> of(SaveGame game, String bodyId, String holder) {
        List<String> pool = new ArrayList<>();
        for (Trait t : data().traits()) {
            pool.add(t.id());
        }
        long seed = game == null || game.getSeed() == null ? 0L : game.getSeed();
        RandomSource rng = RandomSource.seeded(seed).fork("trait:" + bodyId + "/" + holder);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < data().each() && !pool.isEmpty(); i++) {
            out.add(pool.remove(rng.nextInt(pool.size())));
        }
        return out;
    }

    /** the answer ("a"/"b") his traits give to a vision question, or null when none speaks to it (first trait wins) */
    public static String answer(List<String> traits, String questionId) {
        for (String id : traits) {
            for (Trait t : data().traits()) {
                if (t.id().equals(id) && t.answers().containsKey(questionId)) {
                    return t.answers().get(questionId);
                }
            }
        }
        return null;
    }

    /** the change to the line the blocs' need for places must clear before he tables growth (mean over the vision's axes) */
    public static double needShift(List<String> vision) {
        double s = 0;
        for (String a : vision) {
            s += data().need().getOrDefault(a, 0.0);
        }
        return vision.isEmpty() ? 0 : s / vision.size();
    }

    /** the multiplier on the share he grows the league by (mean over the vision's axes) */
    public static double growth(List<String> vision) {
        double s = 0;
        for (String a : vision) {
            s += data().growth().getOrDefault(a, 1.0);
        }
        return vision.isEmpty() ? 1 : s / vision.size();
    }

    /** "a populist, a provincial": the traits in words */
    public static String words(List<String> traits) {
        List<String> w = new ArrayList<>();
        for (String t : traits) {
            w.add(LanguageModLoader.getValue(PREFIX + "_" + t));
        }
        return String.join(", ", w);
    }
}
