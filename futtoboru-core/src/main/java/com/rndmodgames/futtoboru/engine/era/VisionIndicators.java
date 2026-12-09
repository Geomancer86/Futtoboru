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
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-13 (D89, AUTHORITY_POLITICS 6): the five vision axes' indicators. Each axis is read from the pressure ledger's
 * monthly levels ({@link PressureLedger}) through data weights ({@code rules/vision-indicators.json}, placeholder,
 * D30): a score 0..1 (0.5 = as the era baseline, higher = better for the axis), its words + 1-5 stars (D46), a trend
 * against a year earlier and a "why" line naming the part that moves it most. The world is the same for every
 * president, so an AI president's indicators are the same readings (D31); {@link #ofVision} gives them for the axes
 * he stated. Reads only: no draw, never feeds a match (D17). No country or year is named here (D80).
 */
public final class VisionIndicators {

    private static final String RESOURCE = "rules/vision-indicators.json";

    /** how an indicator moved against a year ago */
    public enum Trend {
        RISING, STEADY, FALLING
    }

    /** one ledger word's weight in an axis */
    public record Part(String word, int weight, boolean invert) {
    }

    /** one axis read: the score, stars, trend and the word that explains it */
    public record Reading(String axis, double score, int stars, Trend trend, String whyWord, boolean good) {
        public String levelKey() {
            return "indicator_level_" + stars;
        }

        public String axisKey() {
            return VisionQuiz.PREFIX + "_axis_" + axis;
        }

        public String trendKey() {
            return "indicator_trend_" + trend.name().toLowerCase();
        }

        public String whyKey() {
            return "indicator_why_" + whyWord + (good ? "_good" : "_bad");
        }

        public PerceptionStars.Rating rating() {
            return PerceptionStars.whole(stars);
        }

        /** the why line in words */
        public String why() {
            return LanguageModLoader.getValue(whyKey());
        }
    }

    private record Table(Map<String, List<Part>> axes, int trendMonths, double trendStep) {
    }

    private static Table shipped;

    private VisionIndicators() {
    }

    private static synchronized Table data() {
        if (shipped == null) {
            shipped = load();
        }
        return shipped;
    }

    private static Table load() {
        Map<String, List<Part>> axes = new LinkedHashMap<>();
        int months = 12;
        double step = 0.04;
        try (InputStream in = VisionIndicators.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in != null) {
                JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                months = root.getInt("trendMonths", months);
                step = root.getDouble("trendStep", step);
                for (JsonValue a = root.get("axes").child; a != null; a = a.next) {
                    List<Part> parts = new ArrayList<>();
                    for (JsonValue p = a.child; p != null; p = p.next) {
                        parts.add(new Part(p.getString("word"), p.getInt("weight", 1), p.getBoolean("invert", false)));
                    }
                    axes.put(a.name, parts);
                }
            }
        } catch (IOException e) {
            // an unreadable file leaves no indicators
        }
        return new Table(axes, months, step);
    }

    /** the parts of an axis (empty for an unknown axis) */
    public static List<Part> parts(String axis) {
        return data().axes().getOrDefault(axis, List.of());
    }

    /** outside Living History the ledger is never recorded (its levels would change saves): read the world live, three seasons back */
    private static boolean live(SaveGame game) {
        return game != null && game.getGameDate() != null
                && WorldOptions.worldMode(game) != WorldMode.LIVING_HISTORY;
    }

    private static double level(SaveGame game, String word, int back) {
        if (live(game)) {
            if (back > 0) {
                return PressureLedger.NEUTRAL;
            }
            LocalDate today = game.getGameDate().toLocalDate();
            return PressureLedger.level(game, word, today.minusYears(3), today);
        }
        List<Integer> v = PressureLedger.values(game, word);
        int i = v.size() - 1 - back;
        return i >= 0 ? v.get(i) / 100.0 : PressureLedger.NEUTRAL;
    }

    /** the score of an axis from the ledger words' levels, {@code back} readings before the newest (0 = now) */
    static double score(SaveGame game, String axis, int back) {
        double sum = 0;
        int weights = 0;
        for (Part p : parts(axis)) {
            double level = level(game, p.word(), back);
            sum += (p.invert() ? 1 - level : level) * p.weight();
            weights += p.weight();
        }
        return weights == 0 ? PressureLedger.NEUTRAL : sum / weights;
    }

    /** the reading of one axis now; null for an unknown axis */
    public static Reading of(SaveGame game, String axis) {
        List<Part> parts = parts(axis);
        if (parts.isEmpty()) {
            return null;
        }
        double now = score(game, axis, 0);
        int before = data().trendMonths();
        boolean history = !live(game) && parts.stream().anyMatch(p -> PressureLedger.values(game, p.word()).size() > before);
        double delta = history ? now - score(game, axis, before) : 0;
        Trend trend = delta > data().trendStep() ? Trend.RISING
                : delta < -data().trendStep() ? Trend.FALLING : Trend.STEADY;
        // the why: the part furthest from the baseline, by weight
        Part top = parts.get(0);
        double far = -1;
        double topGood = 0.5;
        for (Part p : parts) {
            double level = level(game, p.word(), 0);
            double good = p.invert() ? 1 - level : level;
            double dist = Math.abs(good - 0.5) * p.weight();
            if (dist > far) {
                far = dist;
                top = p;
                topGood = good;
            }
        }
        return new Reading(axis, now, PressureLedger.stars(now), trend, top.word(), topGood >= 0.5);
    }

    /** all five axes, in the questionnaire's order */
    public static List<Reading> all(SaveGame game) {
        List<Reading> out = new ArrayList<>();
        for (String axis : VisionQuiz.axes()) {
            Reading r = of(game, axis);
            if (r != null) {
                out.add(r);
            }
        }
        return out;
    }

    /** the readings of the axes whoever chairs the body (the player or an AI president) stated, or empty */
    public static List<Reading> ofVision(SaveGame game, LivingHistoryData data, Body body, LocalDate day) {
        List<Reading> out = new ArrayList<>();
        for (String axis : VisionQuiz.visionOf(game, data, body, day)) {
            Reading r = of(game, axis);
            if (r != null) {
                out.add(r);
            }
        }
        return out;
    }
}
