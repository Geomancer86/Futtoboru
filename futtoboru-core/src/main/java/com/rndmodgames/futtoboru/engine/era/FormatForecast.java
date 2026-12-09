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
import com.rndmodgames.futtoboru.engine.era.FormatProposal.Proposal;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-18 (D89, AUTHORITY_POLITICS 9): the forecast of a format proposal, computed from data
 * ({@code rules/format-forecast.json}, placeholder weights, D30): what the new shape would do to the money per club,
 * the gates, the travel, the competitiveness, the meaning of the season and the derbies, each a score 0..1 (0.5 = as
 * the league is now), in words + 1-5 stars (D46) with a why line naming the numbers behind it. Never a flat penalty.
 * <p>
 * A passed format keeps its forecast in {@link PoliticsState#forecasts}, with the ledger's level of the measures that
 * have a reader; a season after it started {@link #settle} writes what the ledger shows then, and {@link #reviews}
 * lines the actual up against the forecast for the president's desk. AI presidents weigh the same forecast before
 * they table a format ({@link #aiAccepts}, D31). No competition, country or year is named here (D80).
 */
public final class FormatForecast {

    private static final String RESOURCE = "rules/format-forecast.json";

    /** One measure: its score, 1-5 stars, the word keys and the why line. */
    public record Effect(String measure, double score, int stars, String why) {
        public String measureKey() {
            return FormatForecast.measureKey(measure);
        }

        public String levelKey() {
            return FormatForecast.levelKey(stars);
        }

        public PerceptionStars.Rating rating() {
            return PerceptionStars.whole(stars);
        }

        /** the line for the form: "Money per club: worse (2 stars). why" */
        public String line() {
            return LanguageModLoader.format("fc_line", LanguageModLoader.getValue(measureKey()),
                    PerceptionStars.withText(LanguageModLoader.getValue(levelKey()), rating()), why);
        }
    }

    /** The forecast of one proposal: its effects in the data's order. */
    public record Forecast(List<Effect> effects) {
        public Effect of(String measure) {
            for (Effect e : effects) {
                if (e.measure().equals(measure)) {
                    return e;
                }
            }
            return null;
        }
    }

    /** One measure a season after: what was forecast against what the ledger showed (stars 0 = not measured). */
    public record Review(String competition, int fromYear, String measure, int forecastStars, int actualStars) {
        public String line() {
            String f = PerceptionStars.withText(LanguageModLoader.getValue(levelKey(forecastStars)),
                    PerceptionStars.whole(forecastStars));
            if (actualStars <= 0) {
                return LanguageModLoader.format("fc_review_none", LanguageModLoader.getValue(measureKey(measure)), f);
            }
            String a = PerceptionStars.withText(LanguageModLoader.getValue(levelKey(actualStars)),
                    PerceptionStars.whole(actualStars));
            return LanguageModLoader.format(
                    forecastStars == actualStars ? "fc_review_same" : actualStars > forecastStars ? "fc_review_better"
                            : "fc_review_worse",
                    LanguageModLoader.getValue(measureKey(measure)), f, a);
        }
    }

    static String levelKey(int stars) {
        return "fc_level_" + stars;
    }

    static String measureKey(String measure) {
        return "fc_measure_" + measure;
    }

    private record Actual(String word, boolean invert) {
    }

    private record Data(List<String> measures, Map<String, Double> weights, double placesBaseline, double[] cuts,
            double sameBand, Map<String, Actual> actual, double aiMinNet, Map<String, Double> aiWeights) {
    }

    private static Data shipped;

    private FormatForecast() {
    }

    private static synchronized Data data() {
        if (shipped == null) {
            shipped = load();
        }
        return shipped;
    }

    private static Data load() {
        List<String> measures = new ArrayList<>();
        Map<String, Double> weights = new LinkedHashMap<>();
        Map<String, Actual> actual = new LinkedHashMap<>();
        Map<String, Double> aiWeights = new LinkedHashMap<>();
        double base = 0.2;
        double same = 0.05;
        double minNet = -0.1;
        double[] cuts = { 0.2, 0.4, 0.6, 0.8 };
        try (InputStream in = FormatForecast.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in != null) {
                JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (JsonValue m = root.get("measures").child; m != null; m = m.next) {
                    measures.add(m.asString());
                }
                for (JsonValue w = root.get("weights").child; w != null; w = w.next) {
                    weights.put(w.name, w.asDouble());
                }
                base = root.getDouble("placesBaseline", base);
                same = root.getDouble("sameBand", same);
                for (int i = 0; i < 4; i++) {
                    cuts[i] = root.get("wordCuts").getDouble(i);
                }
                for (JsonValue a = root.get("actual").child; a != null; a = a.next) {
                    actual.put(a.name, new Actual(a.getString("word"), a.getBoolean("invert", false)));
                }
                JsonValue ai = root.get("ai");
                minNet = ai.getDouble("minNet", minNet);
                for (JsonValue w = ai.get("weights").child; w != null; w = w.next) {
                    aiWeights.put(w.name, w.asDouble());
                }
            }
        } catch (IOException e) {
            // an unreadable file leaves no forecast
        }
        return new Data(measures, weights, base, cuts, same, actual, minNet, aiWeights);
    }

    /** the measures, in the data's order */
    public static List<String> measures() {
        return data().measures();
    }

    private static double w(String key) {
        return data().weights().getOrDefault(key, 0.0);
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static int matches(int clubsInSection) {
        return Math.max(0, (clubsInSection - 1) * 2);
    }

    // ------------------------------------------------------------------------------------------------ the forecast

    /** the forecast of {@code p} against a league of {@code current} clubs (pure, no draw) */
    public static Forecast of(Proposal p, int current) {
        Data d = data();
        double growth = current <= 0 ? 0 : (p.size() - current) / (double) current;
        double share = p.size() <= 0 ? 1 : (double) Math.max(1, current) / p.size();
        int now = matches(current);
        int next = matches(p.size() / Math.max(1, p.sections()));
        double matchRatio = now <= 0 ? 1 : next / (double) now;
        double stakes = p.size() <= 0 ? 0 : (p.up() + p.down()) / (double) p.size();
        double meaning = d.placesBaseline() <= 0 ? 0 : (stakes - d.placesBaseline()) / d.placesBaseline();
        long pct = Math.round(share * 100);
        List<Effect> out = new ArrayList<>();
        for (String m : d.measures()) {
            double s = switch (m) {
                case "money" -> 0.5 + 0.5 * w("moneySplit") * (share - 1) + 0.5 * w("moneyMatches") * (matchRatio - 1);
                case "gates" -> 0.5 + 0.5 * w("gatesMatches") * (matchRatio - 1) - w("gatesTalent") * growth * 0.5;
                case "travel" -> 0.5 - 0.5 * w("travel") * growth + w("travelSections") * (p.sections() - 1);
                case "competitiveness" -> 0.5 - 0.5 * w("talent") * growth;
                case "meaning" -> 0.5 + 0.5 * w("meaning") * meaning;
                case "derbies" -> 0.5 + 0.5 * w("derbies") * growth;
                default -> 0.5;
            };
            s = clamp(s);
            String dir = s < 0.5 - d.sameBand() ? "down" : s > 0.5 + d.sameBand() ? "up" : "same";
            String whyKey = "fc_why_" + m + "_" + dir;
            String why = LanguageModLoader.format(whyKey, p.size(), current, next, now, pct);
            out.add(new Effect(m, s, PerceptionStars.band(s, d.cuts()), why));
        }
        return new Forecast(out);
    }

    /** the weighted mean of how far each measure moves from "as now" (what an AI president weighs, D31) */
    public static double net(Forecast f) {
        double sum = 0;
        double w = 0;
        for (Effect e : f.effects()) {
            double weight = data().aiWeights().getOrDefault(e.measure(), 1.0);
            sum += weight * (e.score() - 0.5);
            w += weight;
        }
        return w <= 0 ? 0 : sum / w;
    }

    /** true when an AI president would table a format with this forecast: the net reaches the data's floor */
    public static boolean aiAccepts(Forecast f) {
        return aiAccepts(f, data().aiMinNet());
    }

    static boolean aiAccepts(Forecast f, double minNet) {
        return net(f) >= minNet;
    }

    /** the forecast lines of a proposal for the form, words + stars with a why each */
    public static List<String> lines(Proposal p, int current) {
        List<String> out = new ArrayList<>();
        for (Effect e : of(p, current).effects()) {
            out.add(e.line());
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ actual vs forecast

    private static double good(SaveGame game, Actual a) {
        double level = VisionIndicators.level(game, a.word(), 0);
        return a.invert() ? 1 - level : level;
    }

    private static String key(Proposal p) {
        return p.body() + "/" + p.competition() + "/" + p.fromYear();
    }

    /** a passed format's forecast and the ledger's level now are kept, to be set against the season it starts */
    static void record(SaveGame game, Proposal p, int current) {
        StringBuilder sb = new StringBuilder();
        for (Effect e : of(p, current).effects()) {
            Actual a = data().actual().get(e.measure());
            sb.append(sb.length() == 0 ? "" : ";").append(e.measure()).append('=').append(e.stars()).append(':')
                    .append(a == null ? "" : String.valueOf(Math.round(good(game, a) * 1000) / 1000.0)).append(':');
        }
        PoliticsState.of(game).forecasts().put(key(p), sb.toString());
    }

    private static int yearOf(String key) {
        return Integer.parseInt(key.substring(key.lastIndexOf('/') + 1));
    }

    /** writes the actual of every kept forecast whose season has been played (once, on {@code day}) */
    public static void settle(SaveGame game, LocalDate day) {
        if (game == null || day == null) {
            return;
        }
        PoliticsState s = PoliticsState.read(game);
        for (Map.Entry<String, String> e : new LinkedHashMap<>(s.forecasts()).entrySet()) {
            if (yearOf(e.getKey()) >= Committee.season(day) || !e.getValue().endsWith(":")) {
                continue;
            }
            StringBuilder sb = new StringBuilder();
            for (String part : e.getValue().split(";")) {
                String[] kv = part.split("=", 2);
                String[] f = kv[1].split(":", -1);
                Actual a = data().actual().get(kv[0]);
                String actual = "";
                if (a != null && !f[1].isEmpty()) {
                    double score = clamp(0.5 + (good(game, a) - Double.parseDouble(f[1])));
                    actual = String.valueOf(PerceptionStars.band(score, data().cuts()));
                }
                sb.append(sb.length() == 0 ? "" : ";").append(kv[0]).append('=').append(f[0]).append(':').append(f[1])
                        .append(':').append(actual.isEmpty() ? "0" : actual);
            }
            PoliticsState.of(game).forecasts().put(e.getKey(), sb.toString());
        }
    }

    /** the actual against the forecast of every format of {@code body} a season has been played on */
    public static List<Review> reviews(SaveGame game, String bodyId, LocalDate day) {
        List<Review> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        settle(game, day);
        for (Map.Entry<String, String> e : PoliticsState.read(game).forecasts().entrySet()) {
            String[] k = e.getKey().split("/");
            if (k.length < 3 || !k[0].equals(bodyId) || e.getValue().endsWith(":")) {
                continue;
            }
            for (String part : e.getValue().split(";")) {
                String[] kv = part.split("=", 2);
                String[] f = kv[1].split(":", -1);
                out.add(new Review(k[1], yearOf(e.getKey()), kv[0], Integer.parseInt(f[0]), Integer.parseInt(f[2])));
            }
        }
        return out;
    }
}
