package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-12 (D89, AUTHORITY_POLITICS 6): the vision questionnaire. On taking the chair the player answers five trade-off
 * questions; each answer adds data weights ({@code rules/vision-quiz.json}, placeholder, D30) to five axes, and the top
 * axis (and a second one close behind) is his stated vision, kept in {@link PoliticsState}. An AI president gets a
 * vision the same way: answers drawn from a stream forked from the game seed, the body and his name (D31). The words
 * are language keys; no body, country or year is named here (D80).
 */
public final class VisionQuiz {

    private static final String RESOURCE = "rules/vision-quiz.json";
    /** the language key prefix of the questionnaire's words */
    public static final String PREFIX = "vision";
    public static final String A = "a";
    public static final String B = "b";

    /** one question: the weights of each answer over the axes */
    public record Question(String id, Map<String, Integer> a, Map<String, Integer> b) {
        public Map<String, Integer> weights(String option) {
            return A.equals(option) ? a : b;
        }
    }

    private record Table(List<String> axes, List<Question> questions, int secondWithin) {
    }

    private static Table shipped;

    private VisionQuiz() {
    }

    private static synchronized Table data() {
        if (shipped == null) {
            shipped = load();
        }
        return shipped;
    }

    private static Table load() {
        List<String> axes = new ArrayList<>();
        List<Question> qs = new ArrayList<>();
        int within = 1;
        try (InputStream in = VisionQuiz.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in != null) {
                JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                within = root.getInt("secondWithin", 1);
                for (JsonValue v = root.get("axes").child; v != null; v = v.next) {
                    axes.add(v.asString());
                }
                for (JsonValue q = root.get("questions").child; q != null; q = q.next) {
                    qs.add(new Question(q.getString("id"), weights(q.get(A)), weights(q.get(B))));
                }
            }
        } catch (IOException e) {
            // an unreadable file leaves no questions: no vision is asked
        }
        return new Table(axes, qs, within);
    }

    private static Map<String, Integer> weights(JsonValue o) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (JsonValue v = o.child; v != null; v = v.next) {
            m.put(v.name, v.asInt());
        }
        return m;
    }

    public static List<String> axes() {
        return data().axes();
    }

    public static List<Question> questions() {
        return data().questions();
    }

    // ------------------------------------------------------------------------------------------------ the player

    private static String key(String bodyId, String questionId) {
        return bodyId + "/" + questionId;
    }

    /** the answer ("a" or "b") the player gave to a question, or null */
    public static String answer(SaveGame game, String bodyId, String questionId) {
        return PoliticsState.read(game).visionAnswers().get(key(bodyId, questionId));
    }

    /** the first question he has not answered, or null when all are */
    public static Question next(SaveGame game, String bodyId) {
        for (Question q : questions()) {
            if (answer(game, bodyId, q.id()) == null) {
                return q;
            }
        }
        return null;
    }

    public static boolean complete(SaveGame game, String bodyId) {
        return !questions().isEmpty() && next(game, bodyId) == null;
    }

    /** records an answer to the next unanswered question; the last one states his vision */
    public static boolean answer(SaveGame game, String bodyId, String questionId, String option) {
        Question q = game == null ? null : next(game, bodyId);
        if (q == null || !q.id().equals(questionId) || !(A.equals(option) || B.equals(option))) {
            return false;
        }
        PoliticsState s = PoliticsState.of(game);
        s.visionAnswers().put(key(bodyId, questionId), option);
        if (next(game, bodyId) == null) {
            List<String> axes = stated(tally(game, bodyId));
            s.visions().put(bodyId + "/" + PoliticsState.PLAYER, String.join(",", axes));
        }
        return true;
    }

    /** the player's stated vision of a body (empty until he has answered all questions) */
    public static List<String> stated(SaveGame game, String bodyId) {
        String v = PoliticsState.read(game).visions().get(bodyId + "/" + PoliticsState.PLAYER);
        return v == null || v.isEmpty() ? List.of() : List.of(v.split(","));
    }

    /** forgets the answers of a past term, so a new term asks again */
    static void reset(SaveGame game, String bodyId) {
        PoliticsState s = PoliticsState.of(game);
        for (Question q : questions()) {
            s.visionAnswers().remove(key(bodyId, q.id()));
        }
        s.visions().remove(bodyId + "/" + PoliticsState.PLAYER);
    }

    private static Map<String, Integer> tally(SaveGame game, String bodyId) {
        Map<String, Integer> t = new LinkedHashMap<>();
        for (String a : axes()) {
            t.put(a, 0);
        }
        for (Question q : questions()) {
            String o = answer(game, bodyId, q.id());
            if (o != null) {
                q.weights(o).forEach((axis, w) -> t.merge(axis, w, Integer::sum));
            }
        }
        return t;
    }

    /** the top axis, then a second when within the data's margin of it (axis order breaks ties) */
    static List<String> stated(Map<String, Integer> tally) {
        List<String> out = new ArrayList<>();
        int top = 0;
        for (Map.Entry<String, Integer> e : tally.entrySet()) {
            if (e.getValue() > top) {
                top = e.getValue();
                out.clear();
                out.add(e.getKey());
            }
        }
        if (out.isEmpty()) {
            return out;
        }
        int second = 0;
        String pick = null;
        for (Map.Entry<String, Integer> e : tally.entrySet()) {
            if (!out.contains(e.getKey()) && e.getValue() > second) {
                second = e.getValue();
                pick = e.getKey();
            }
        }
        if (pick != null && top - second <= data().secondWithin()) {
            out.add(pick);
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the AI

    /** an AI president's vision: answers drawn from a fork of the game seed, kept once drawn (D31) */
    static List<String> aiVision(SaveGame game, String bodyId, String holder) {
        String k = bodyId + "/" + PoliticsState.AI_PREFIX + holder;
        String saved = PoliticsState.read(game).visions().get(k);
        if (saved == null) {
            long seed = game.getSeed() == null ? 0L : game.getSeed();
            RandomSource rng = RandomSource.seeded(seed).fork("vision:" + k);
            Map<String, Integer> t = new LinkedHashMap<>();
            for (String a : axes()) {
                t.put(a, 0);
            }
            // ASM-20: in Living History his traits answer what they speak to; the draw is taken either way (same stream)
            List<String> traits = WorldOptions.worldMode(game) == WorldMode.LIVING_HISTORY
                    ? PresidentTraits.of(game, bodyId, holder) : List.of();
            for (Question q : questions()) {
                String o = rng.nextInt(2) == 0 ? A : B;
                String ta = PresidentTraits.answer(traits, q.id());
                o = ta == null ? o : ta;
                q.weights(o).forEach((axis, w) -> t.merge(axis, w, Integer::sum));
            }
            saved = String.join(",", stated(t));
            PoliticsState.of(game).visions().put(k, saved);
        }
        return saved.isEmpty() ? List.of() : List.of(saved.split(","));
    }

    // ------------------------------------------------------------------------------------------------ the words

    /** the stated vision of whoever chairs the body on a day (the player's, or the AI president's), or empty */
    public static List<String> visionOf(SaveGame game, LivingHistoryData data, Body body, LocalDate day) {
        String who = Presidency.president(game, data, body, day, null);
        if (who == null) {
            return List.of();
        }
        if (Presidency.CAST_PLAYER.equals(who)) {
            return stated(game, body.id());
        }
        return aiVision(game, body.id(), who);
    }

    /** the question's words */
    public static String text(Question q) {
        return LanguageModLoader.getValue(PREFIX + "_q_" + q.id() + "_text");
    }

    /** an answer's words ("a" or "b") */
    public static String text(Question q, String option) {
        return LanguageModLoader.getValue(PREFIX + "_q_" + q.id() + "_" + option);
    }

    /** UXP-20: the axes an answer pulls hardest (its top weight, ties kept), in words; empty when it pulls none */
    public static String leans(Question q, String option) {
        Map<String, Integer> w = q.weights(option);
        int top = 0;
        for (int v : w.values()) {
            top = Math.max(top, v);
        }
        List<String> axes = new ArrayList<>();
        if (top > 0) {
            for (String a : axes()) {
                if (w.getOrDefault(a, 0) == top) {
                    axes.add(a);
                }
            }
        }
        return words(axes);
    }

    /** "room for lower levels" / "a fairer game, clubs earning more": the axes in words */
    public static String words(List<String> axes) {
        List<String> w = new ArrayList<>();
        for (String a : axes) {
            w.add(LanguageModLoader.getValue(PREFIX + "_axis_" + a));
        }
        return String.join(", ", w);
    }

    /** the press and minutes line ("the president has said he wants ..."), or null when no vision is stated */
    public static String line(SaveGame game, LivingHistoryData data, Body body, LocalDate day) {
        List<String> v = visionOf(game, data, body, day);
        if (v.isEmpty()) {
            return null;
        }
        return LanguageModLoader.format(Presidency.holds(game, body) ? "vision_line_player" : "vision_line_ai",
                words(v));
    }
}
