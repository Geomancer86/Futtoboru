package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-14 (D89, AUTHORITY_POLITICS 6): the president's mandate, the trust of board, assembly and press in a man who
 * keeps to his stated vision ({@link VisionQuiz}). Each decision he carries ({@code <question>.<option>}, tagged with
 * its effect on the five vision axes in {@code rules/mandate.json}, placeholder, D30) moves the mandate up by the
 * alignment of its tags with his stated axes, or down when it strays; a stray draws an editorial and the board and
 * assembly murmur when the mandate is low. The mandate scales the chair's offer at his re-election
 * ({@link #factor}), the player's and an AI president's alike (D31). {@link #decide} is the hook for any later decision
 * (ASM-17's format proposals add rows). Words and stars (D46); no body, country or year is named here (D80).
 */
public final class Mandate {

    private static final String RESOURCE = "rules/mandate.json";

    /** one judged decision: what it did to the mandate, on which axis, and where the mandate stands now */
    public record Judgement(String decision, String axis, int delta, int points, int stars, LocalDate day) {
        public boolean serves() {
            return delta > 0;
        }

        public String levelKey() {
            return Mandate.levelKey(stars);
        }

        public PerceptionStars.Rating rating() {
            return PerceptionStars.whole(stars);
        }

        /** the why line: the decision and the axis, in words */
        public String why() {
            return LanguageModLoader.format(serves() ? "mandate_why_serves" : "mandate_why_strays", title(decision),
                    LanguageModLoader.getValue(VisionQuiz.PREFIX + "_axis_" + axis));
        }
    }

    private record Table(int start, int step, double spread, Map<String, Map<String, Integer>> decisions) {
    }

    private static Table shipped;

    private Mandate() {
    }

    private static synchronized Table data() {
        if (shipped == null) {
            shipped = load();
        }
        return shipped;
    }

    private static Table load() {
        Map<String, Map<String, Integer>> ds = new LinkedHashMap<>();
        int start = 50;
        int step = 6;
        double spread = 0.2;
        try (InputStream in = Mandate.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in != null) {
                JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                start = root.getInt("start", start);
                step = root.getInt("step", step);
                spread = root.getDouble("spread", spread);
                for (JsonValue d = root.get("decisions").child; d != null; d = d.next) {
                    Map<String, Integer> tags = new LinkedHashMap<>();
                    for (JsonValue t = d.child; t != null; t = t.next) {
                        tags.put(t.name, t.asInt());
                    }
                    ds.put(d.name, tags);
                }
            }
        } catch (IOException e) {
            // an unreadable file tags nothing: the mandate stays where it is
        }
        return new Table(start, step, spread, ds);
    }

    /** a mandate as words + stars ("Firm (4 stars)", D46) */
    public static String words(int stars) {
        return PerceptionStars.withText(LanguageModLoader.getValue(levelKey(stars)), PerceptionStars.whole(stars));
    }

    /** the language key of a mandate's words for 1-5 stars */
    public static String levelKey(int stars) {
        return "mandate_level_" + stars;
    }

    /** the tags of a decision ({@code question.option}): axis to -2..2 (empty when untagged) */
    public static Map<String, Integer> tags(String decision) {
        return data().decisions().getOrDefault(decision, Map.of());
    }

    // ------------------------------------------------------------------------------------------------ the state

    /** the key part of whoever holds the chair: the player's, or an AI president's name */
    static String part(String who) {
        return Presidency.CAST_PLAYER.equals(who) ? PoliticsState.PLAYER : PoliticsState.AI_PREFIX + who;
    }

    private static String pointsKey(String bodyId, String who) {
        return bodyId + "/" + part(who);
    }

    /** the mandate's points 0..100 of a president (the data's start before any decision) */
    public static int points(SaveGame game, String bodyId, String who) {
        String v = PoliticsState.read(game).mandates().get(pointsKey(bodyId, who));
        return v == null ? data().start() : Integer.parseInt(v);
    }

    public static int stars(SaveGame game, String bodyId, String who) {
        return PressureLedger.stars(points(game, bodyId, who) / 100.0);
    }

    /** true once any decision has moved the mandate this term */
    public static boolean judged(SaveGame game, String bodyId, String who) {
        return PoliticsState.read(game).mandates().containsKey(pointsKey(bodyId, who));
    }

    /** the multiplier of the chair's offer at his re-election: 1.0 at the start, up to +-spread at the ends */
    public static double factor(SaveGame game, String bodyId, String who) {
        if (!judged(game, bodyId, who)) {
            return 1.0;
        }
        return 1.0 + (points(game, bodyId, who) - data().start()) / 50.0 * data().spread();
    }

    /** an offer (-1..1 per need) lifted or lowered by the mandate's factor, kept in range; the same map when the factor is 1 */
    static Map<String, Double> lift(Map<String, Double> offer, double factor) {
        if (factor == 1.0) {
            return offer;
        }
        Map<String, Double> out = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : offer.entrySet()) {
            out.put(e.getKey(), Math.max(-1.0, Math.min(1.0, e.getValue() + (factor - 1.0))));
        }
        return out;
    }

    /** the latest judged decision of a president, or null */
    public static Judgement last(SaveGame game, String bodyId, String who) {
        String prefix = pointsKey(bodyId, who) + "/";
        Judgement best = null;
        for (Map.Entry<String, String> e : PoliticsState.read(game).mandates().subMap(prefix, prefix + '￿').entrySet()) {
            String[] p = e.getValue().split("\\|", -1);
            LocalDate day = LocalDate.parse(p[0]);
            if (best == null || !day.isBefore(best.day())) {
                int pts = points(game, bodyId, who);
                best = new Judgement(p[3], p[2], Integer.parseInt(p[1]), pts, PressureLedger.stars(pts / 100.0), day);
            }
        }
        return best;
    }

    /** ASM-22: moves a president's mandate by {@code delta} points outside any decision (kept in 0..100); the new points */
    static int nudge(SaveGame game, String bodyId, String who, int delta) {
        int now = Math.max(0, Math.min(100, points(game, bodyId, who) + delta));
        PoliticsState.of(game).mandates().put(pointsKey(bodyId, who), String.valueOf(now));
        return now;
    }

    /** a new term: the mandate and its record start again */
    static void endTerm(SaveGame game, String bodyId) {
        PoliticsState.of(game).mandates().keySet().removeIf(k -> k.startsWith(bodyId + "/"));
    }

    // ------------------------------------------------------------------------------------------------ deciding

    /** the vision a president stated: the player's, or an AI president's seeded one */
    private static List<String> vision(SaveGame game, String bodyId, String who) {
        return Presidency.CAST_PLAYER.equals(who) ? VisionQuiz.stated(game, bodyId) : VisionQuiz.aiVision(game, bodyId, who);
    }

    static String title(String decision) {
        String q = decision.contains(".") ? decision.substring(0, decision.indexOf('.')) : decision;
        return LanguageModLoader.getValue(ExecSeat.PREFIX + "_q_" + q + "_title");
    }

    /**
     * Judges a decision the president carried on {@code season}'s {@code questionId}: the alignment of its tags with
     * his stated axes moves the mandate (recorded once per president, season and question). Returns null when the
     * decision is untagged, has no bearing on his vision, or was judged already.
     */
    public static Judgement decide(SaveGame game, String bodyId, String who, int season, String questionId,
            String decision, LocalDate day) {
        Map<String, Integer> tags = tags(decision);
        List<String> vision = game == null ? List.of() : vision(game, bodyId, who);
        PoliticsState s = PoliticsState.of(game);
        String logKey = pointsKey(bodyId, who) + "/" + season + "/" + questionId;
        if (tags.isEmpty() || vision.isEmpty() || s.mandates().containsKey(logKey)) {
            return null;
        }
        int alignment = 0;
        String axis = null;
        int strongest = 0;
        for (String a : vision) {
            int t = tags.getOrDefault(a, 0);
            alignment += t;
            if (Math.abs(t) > strongest) {
                strongest = Math.abs(t);
                axis = a;
            }
        }
        if (alignment == 0 || axis == null) {
            return null;
        }
        int delta = alignment * data().step();
        int now = Math.max(0, Math.min(100, points(game, bodyId, who) + delta));
        s.mandates().put(pointsKey(bodyId, who), String.valueOf(now));
        s.mandates().put(logKey, day + "|" + delta + "|" + axis + "|" + decision);
        return new Judgement(decision, axis, delta, now, PressureLedger.stars(now / 100.0), day);
    }

    /** the press, board and assembly on a judged decision: an editorial when he strays, praise when he keeps to it */
    static Message reaction(Body body, Judgement j, LocalDate today, MessageManager messages) {
        StringBuilder text = new StringBuilder(j.why());
        text.append("\n\n").append(LanguageModLoader.getValue(j.serves() ? "mandate_press_serves" : "mandate_press_strays"));
        if (j.stars() <= 2) {
            text.append("\n").append(LanguageModLoader.getValue("mandate_board_restless"));
        } else if (j.stars() >= 4) {
            text.append("\n").append(LanguageModLoader.getValue("mandate_board_content"));
        }
        text.append("\n").append(LanguageModLoader.format("mandate_now", words(j.stars())));
        Message m = Presidency.letter(Presidency.MSG_MANDATE, body.id(),
                LanguageModLoader.format(j.serves() ? "mandate_title_serves" : "mandate_title_strays", Bodies.nameOf(body, today)),
                text.toString(), j.decision(), today);
        if (messages != null) {
            messages.deliverMessage(m);
        }
        return m;
    }

    // ------------------------------------------------------------------------------------------------ the AI

    /**
     * An AI president's mandate before his re-election: each executive question of the seasons of his term that no
     * recorded decision judged is carried yes or no by a draw from a stream forked from the vote's (D31), and judged
     * against his seeded vision. Nothing happens for a season the executive already judged.
     */
    static void aiTerm(SaveGame game, String bodyId, String name, LocalDate end, int years, RandomSource rng) {
        int last = Committee.season(end);
        for (int season = last - Math.max(1, years); season < last; season++) {
            for (Committee.Question q : ExecSeat.QUESTIONS) {
                if (!Blocs.questionOpen(bodyId, q.id(), season + 1)) {
                    continue; // POL88-03: a question not yet asked of the body in that era
                }
                boolean yes = Counsel.follow(game, bodyId, name, q.id(), season, rng,
                        rng.fork("mandate:" + bodyId + ":" + name + ":" + season + ":" + q.id()).nextBoolean()); // ASM-16
                decide(game, bodyId, name, season, q.id(), q.id() + (yes ? ".yes" : ".no"), end);
            }
        }
    }
}
