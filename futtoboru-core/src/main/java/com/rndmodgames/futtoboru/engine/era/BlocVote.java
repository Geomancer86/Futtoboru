package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-05 (D89, D80, D46, AUTHORITY_POLITICS 3): the weighted electorate vote of an authority. Every voter group of the
 * dated electorate (a bloc of clubs, the union, a delegate...) and every non-voting stakeholder takes a <b>stance</b> on
 * each option before it (a motion and "no change", or the candidates of an election):
 * <pre>lean = trust x appeal + W_TRUST x (2 trust - 1) + W_FAVOUR x favours</pre>
 * where {@code appeal} (-1..1) is how well what the option offers answers the group's {@link Needs} (needs-weighted),
 * {@code trust} (0..1) is its trust in the man behind the option (the chair: saved per body and group, a newcomer the
 * placeholder default) and {@code favours} (0..1) what it owes him. A group that trusts the chair follows its needs; a
 * group that does not discounts the offer and leans against. "No change" leans 0. The stakeholders' mean lean (their
 * disposition toward the chair added) moves every voting group a little. Shares are a soft maximum of the leans.
 * <p>
 * The <b>forecast</b> is the stance itself (no draw), shown as words + stars whose spread follows the observer's
 * knowledge of the group (D46). The <b>vote</b> draws {@link #BALLOTS} ballots per voting group, in the electorate's
 * order, from the stream the caller forks ({@code pol:<body>:...}), each worth the group's weight (voter weight x member
 * clubs for a bloc): the same seed gives the same result. Every weight is a placeholder (D30). No body, country or year
 * is named here (D80).
 */
public final class BlocVote {

    /** How the man behind an option is judged. */
    public enum Backer {
        /** the sitting chair (incumbent, or the chair's own motion): the group's saved trust and favours */
        CHAIR,
        /** a newcomer: the default trust, no favours */
        NEWCOMER,
        /** "no change": no offer, lean 0 */
        STATUS_QUO
    }

    /** An option before the voters: an id, the words shown for it, what it offers per {@link Needs#DIMS} (-1..1). */
    public record Option(String id, String label, Map<String, Double> offer, Backer backer) {
    }

    /** One voter group (or a non-voting stakeholder, {@code votes} false) as the vote reads it. */
    public record Group(String id, String kind, double weight, boolean votes, Map<String, Double> needs, double trust,
            double favours, double disposition) {
    }

    /** A group's stance: its lean and share on each option, the need it cares most about and each option's appeal. */
    public record Stance(Group group, double[] lean, double[] share, double[] appeal, String need) {

        /** the option it leans to (the first on a tie) */
        public int leaning() {
            int best = 0;
            for (int i = 1; i < share.length; i++) {
                if (share[i] > share[best]) {
                    best = i;
                }
            }
            return best;
        }
    }

    /** One voting group's ballots per option. */
    public record GroupResult(Stance stance, double[] ballots) {

        public double cast() {
            double s = 0;
            for (double b : ballots) {
                s += b;
            }
            return s;
        }
    }

    /** A whole vote: every group's ballots (stakeholders with none), the tally per option and the most voted option. */
    public record Result(List<GroupResult> groups, double[] tally, int winner) {

        public double cast() {
            double s = 0;
            for (double t : tally) {
                s += t;
            }
            return s;
        }
    }

    /** A vote as saved for the page: its day, the winner's words and one line per group. */
    public record Saved(LocalDate day, String winner, List<SavedGroup> groups) {
    }

    /** One group of a saved vote: ballots to the winner of those it cast, its top need, met or not, trust, favours. */
    public record SavedGroup(String id, String kind, double won, double cast, String need, boolean met, double trust,
            double favours) {
    }

    /** the motion's options */
    public static final String FOR = "for";
    public static final String AGAINST = "against";
    /** a stakeholder's kind */
    public static final String STAKEHOLDER = "stakeholder";

    static final int BALLOTS = OfficeHolders.BALLOTS;
    /** placeholder weights (D30) */
    static final double TRUST_DEFAULT = 0.5;
    static final double W_TRUST = 0.3;
    static final double W_FAVOUR = 0.3;
    static final double W_STAKE = 0.1;
    static final double SHARP = 3.0;
    /** a forecast says "likely" from this share of the leading option (else "undecided") */
    static final double FIRM = 0.6;
    /** the five words of trust and of a forecast share, cut on 0..1 */
    static final double[] CUTS = { 0.2, 0.4, 0.6, 0.8 };
    private static final String[] TRUST_KEYS = { "asm_trust_band_1", "asm_trust_band_2", "asm_trust_band_3",
            "asm_trust_band_4", "asm_trust_band_5" };

    /**
     * What a motion offers per need, by the pressure word that raised it (placeholder, D30): a solvency law gives an even
     * split and grants, a wage law wage guarantees, a levelling law an even split and places, a crowd-safety law safety
     * at a price, an injury law safety, a scoring law exposure, a league-size law places and access.
     */
    static final Map<String, Map<String, Double>> EFFECTS = Map.of(
            PressureLedger.SOLVENCY, Map.of("split", 0.5, "grants", 0.5, "wages", 0.3),
            PressureLedger.WAGES, Map.of("wages", 0.8, "split", -0.2),
            PressureLedger.COMPETITIVENESS, Map.of("split", 0.6, "places", 0.3, "tv", -0.3),
            PressureLedger.CROWD_SAFETY, Map.of("safety", 0.4, "prices", -0.3, "grants", -0.2),
            PressureLedger.INJURIES, Map.of("safety", 0.5, "wages", 0.2),
            PressureLedger.SCORING, Map.of("tv", 0.5, "prices", -0.1),
            PressureLedger.LEAGUE_SIZE, Map.of("places", 0.8, "access", 0.5, "split", -0.3));

    private BlocVote() {
    }

    // ------------------------------------------------------------------------------------------ the stance

    /** what a motion raised by {@code word} offers (empty for a word with no effect) */
    public static Map<String, Double> effect(String word) {
        return word == null ? Map.of() : EFFECTS.getOrDefault(word, Map.of());
    }

    /** the two options of a motion: the chair's motion offering {@code offer}, and no change */
    public static List<Option> motion(String label, Map<String, Double> offer) {
        return List.of(new Option(FOR, label, offer, Backer.CHAIR),
                new Option(AGAINST, LanguageModLoader.getValue("asm_option_no_change"), Map.of(), Backer.STATUS_QUO));
    }

    /** an AI candidate's stance (0..1 per need, {@link Needs#stance}) as an offer (-1..1) */
    public static Map<String, Double> offerOf(Map<String, Double> stance) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : stance.entrySet()) {
            out.put(e.getKey(), 2 * e.getValue() - 1);
        }
        return out;
    }

    /** how well an offer answers the needs, -1 (takes what is needed) .. 1 (gives it); 0 when nothing is needed */
    static double appeal(Map<String, Double> needs, Map<String, Double> offer) {
        double sum = 0;
        double w = 0;
        for (String d : Needs.DIMS) {
            double n = needs.getOrDefault(d, 0.0);
            sum += n * offer.getOrDefault(d, 0.0);
            w += n;
        }
        return w <= 0 ? 0 : sum / w;
    }

    /** a group's lean on one option (see the class comment) */
    static double lean(Group g, Option o, double appeal) {
        switch (o.backer()) {
        case STATUS_QUO:
            return 0;
        case NEWCOMER:
            return TRUST_DEFAULT * appeal;
        default:
            return clampSigned(g.trust() * appeal + W_TRUST * (2 * g.trust() - 1) + W_FAVOUR * g.favours()
                    + (g.votes() ? 0 : g.disposition()));
        }
    }

    /** every group's stance on the options; the stakeholders' mean lean moves the voting groups by {@link #W_STAKE} */
    public static List<Stance> stances(List<Group> groups, List<Option> options) {
        int n = options.size();
        double[] stake = new double[n];
        int stakeholders = 0;
        List<double[]> leans = new ArrayList<>();
        List<double[]> appeals = new ArrayList<>();
        for (Group g : groups) {
            double[] lean = new double[n];
            double[] appeal = new double[n];
            for (int i = 0; i < n; i++) {
                appeal[i] = appeal(g.needs(), options.get(i).offer());
                lean[i] = lean(g, options.get(i), appeal[i]);
            }
            if (!g.votes()) {
                stakeholders++;
                for (int i = 0; i < n; i++) {
                    stake[i] += lean[i];
                }
            }
            leans.add(lean);
            appeals.add(appeal);
        }
        List<Stance> out = new ArrayList<>();
        for (int k = 0; k < groups.size(); k++) {
            Group g = groups.get(k);
            double[] lean = leans.get(k);
            if (g.votes() && stakeholders > 0) {
                for (int i = 0; i < n; i++) {
                    lean[i] = clampSigned(lean[i] + W_STAKE * stake[i] / stakeholders);
                }
            }
            out.add(new Stance(g, lean, shares(lean), appeals.get(k), Needs.top(g.needs())));
        }
        return out;
    }

    /** the soft maximum of the leans */
    static double[] shares(double[] lean) {
        double[] p = new double[lean.length];
        double sum = 0;
        for (int i = 0; i < p.length; i++) {
            p[i] = Math.exp(SHARP * lean[i]);
            sum += p[i];
        }
        for (int i = 0; i < p.length; i++) {
            p[i] /= sum;
        }
        return p;
    }

    /** The vote: {@link #BALLOTS} draws per voting group, in order, from {@code votes}; same seed, same result. */
    public static Result vote(List<Group> groups, List<Option> options, RandomSource votes) {
        double[] tally = new double[options.size()];
        List<GroupResult> out = new ArrayList<>();
        for (Stance s : stances(groups, options)) {
            double[] ballots = new double[options.size()];
            if (s.group().votes() && s.group().weight() > 0) {
                for (int b = 0; b < BALLOTS; b++) {
                    double r = votes.nextDouble();
                    int pick = options.size() - 1;
                    for (int i = 0; i < options.size(); i++) {
                        r -= s.share()[i];
                        if (r < 0) {
                            pick = i;
                            break;
                        }
                    }
                    ballots[pick] += s.group().weight();
                    tally[pick] += s.group().weight();
                }
            }
            out.add(new GroupResult(s, ballots));
        }
        int win = 0;
        for (int i = 1; i < tally.length; i++) {
            if (tally[i] > tally[win]) {
                win = i;
            }
        }
        return new Result(out, tally, win);
    }

    // ------------------------------------------------------------------------------------------ the world

    /** the first office electorate of the body on the day that has a bloc voter (its assembly), else null */
    public static LivingHistoryData.Electorate assembly(LivingHistoryData.Body body, LocalDate day) {
        for (LivingHistoryData.Office o : body.offices()) {
            LivingHistoryData.Electorate e = o.electorateOn(day);
            if (e != null && e.voters().stream().anyMatch(v -> "bloc".equals(v.kind()))) {
                return e;
            }
        }
        return null;
    }

    /**
     * The groups of an electorate on a day: each voter group (a bloc weighs its member clubs, a bloc with none is left
     * out; others weigh 1) with its needs, trust and favours toward the body's chair, then the body's stakeholders.
     */
    public static List<Group> groups(SaveGame game, String bodyId, String country, LivingHistoryData.Electorate e,
            LocalDate day) {
        List<Group> out = new ArrayList<>();
        for (LivingHistoryData.Voter v : e.voters()) {
            boolean bloc = "bloc".equals(v.kind());
            double size = bloc ? Blocs.members(game, country, v.of(), day).size() : 1;
            if (size <= 0) {
                continue;
            }
            String id = bloc ? v.of() : v.of() == null ? v.kind() : v.kind() + ":" + v.of();
            out.add(new Group(id, v.kind(), v.weight() * size, true, Needs.ofVoter(game, country, v.kind(), v.of(), day),
                    trust(game, bodyId, id), favours(game, bodyId, id), 0));
        }
        for (Blocs.Stakeholder s : Blocs.stakeholders(country, bodyId, day)) {
            out.add(new Group(s.id(), STAKEHOLDER, 0, false, Needs.of(game, country, s.id(), day),
                    trust(game, bodyId, s.id()), favours(game, bodyId, s.id()), s.disposition()));
        }
        return out;
    }

    /** a group's trust in the body's chair, 0..1 (placeholder default until promises are kept or broken, ASM-07) */
    public static double trust(SaveGame game, String bodyId, String group) {
        return read(game, "trust/" + bodyId + "/" + group, TRUST_DEFAULT);
    }

    public static void setTrust(SaveGame game, String bodyId, String group, double trust) {
        game.getBlocs().put("trust/" + bodyId + "/" + group, num(clamp(trust)));
    }

    /** what a group owes the body's chair, 0..1 (none until favours are done, ASM-06) */
    public static double favours(SaveGame game, String bodyId, String group) {
        return read(game, "favours/" + bodyId + "/" + group, 0);
    }

    public static void setFavours(SaveGame game, String bodyId, String group, double favours) {
        game.getBlocs().put("favours/" + bodyId + "/" + group, num(clamp(favours)));
    }

    /** a new chair: every group's trust and favours toward the body start again */
    static void newChair(SaveGame game, String bodyId) {
        game.getBlocs().keySet().removeIf(k -> k.startsWith("trust/" + bodyId + "/") || k.startsWith("favours/" + bodyId + "/"));
    }

    private static double read(SaveGame game, String key, double dflt) {
        String s = game == null ? null : game.getBlocs().get(key);
        try {
            return s == null ? dflt : Double.parseDouble(s);
        } catch (NumberFormatException ex) {
            return dflt;
        }
    }

    // ------------------------------------------------------------------------------------------ saving

    /** the saved form of a vote: {@code day;winner;id:kind:won:cast:need:met:trust:favours;...} */
    public static String encode(LocalDate day, Result r, List<Option> options) {
        StringBuilder sb = new StringBuilder(day.toString()).append(';').append(clean(options.get(r.winner()).label()));
        for (GroupResult g : r.groups()) {
            Stance s = g.stance();
            sb.append(';').append(clean(s.group().id())).append(':').append(s.group().kind()).append(':')
                    .append(num(g.ballots()[r.winner()])).append(':').append(num(g.cast())).append(':')
                    .append(s.need() == null ? "-" : s.need()).append(':').append(s.appeal()[r.winner()] > 0 ? 1 : 0)
                    .append(':').append(num(s.group().trust())).append(':').append(num(s.group().favours()));
        }
        return sb.toString();
    }

    /** a saved vote, or null */
    public static Saved decode(String s) {
        if (s == null || s.isEmpty()) {
            return null;
        }
        String[] p = s.split(";");
        if (p.length < 2) {
            return null;
        }
        try {
            List<SavedGroup> groups = new ArrayList<>();
            for (int i = 2; i < p.length; i++) {
                String[] f = p[i].split(":");
                if (f.length == 8) {
                    groups.add(new SavedGroup(f[0], f[1], Double.parseDouble(f[2]), Double.parseDouble(f[3]),
                            "-".equals(f[4]) ? null : f[4], "1".equals(f[5]), Double.parseDouble(f[6]),
                            Double.parseDouble(f[7])));
                }
            }
            return new Saved(LocalDate.parse(p[0]), p[1], groups);
        } catch (DateTimeParseException | NumberFormatException ex) {
            return null;
        }
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace(';', ',').replace(':', ' ');
    }

    private static String num(double v) {
        return String.format(Locale.ROOT, "%.4f", v);
    }

    // ------------------------------------------------------------------------------------------ words (D46)

    /** a group's name in words */
    public static String groupName(String id, String kind) {
        return "bloc".equals(kind) || STAKEHOLDER.equals(kind) ? OfficeHolders.word("asm_bloc_", id)
                : OfficeHolders.word("asm_voter_", id);
    }

    /** trust as a word and stars ("good trust (4 stars)"), everyone sees it alike */
    static String trustWords(double trust) {
        int band = PerceptionStars.band(trust, CUTS);
        return PerceptionStars.withText(LanguageModLoader.getValue(TRUST_KEYS[band - 1]),
                PerceptionStars.whole(band));
    }

    /** the forecast line of a group: "The big clubs: likely for the motion (3 to 4 stars)" with the observer's spread */
    public static String forecastText(Stance s, List<Option> options, double knowledge) {
        int lead = s.leaning();
        double share = s.share()[lead];
        PerceptionStars.Rating stars = PerceptionStars.around(share, CUTS,
                (1 - Math.max(0, Math.min(1, knowledge))) * Needs.MAX_SPREAD);
        String what;
        if (share >= FIRM) {
            what = LanguageModLoader.format("asm_forecast_likely", options.get(lead).label());
        } else {
            int second = lead == 0 ? 1 : 0;
            for (int i = 0; i < options.size(); i++) {
                if (i != lead && s.share()[i] > s.share()[second]) {
                    second = i;
                }
            }
            what = LanguageModLoader.format("asm_forecast_undecided", options.get(lead).label(),
                    options.get(second).label());
        }
        String name = groupName(s.group().id(), s.group().kind());
        return LanguageModLoader.format(s.group().votes() ? "asm_forecast_line" : "asm_forecast_stakeholder", name,
                PerceptionStars.withText(what, stars));
    }

    /** FIX-POL88 (POL88-06): the player's list label ("Your list") reads in lower case inside a sentence; a man's name stays */
    static String inSentence(String label) {
        if (label != null && !label.isEmpty() && (label.equals(LanguageModLoader.getValue("exec_your_list"))
                || label.equals(LanguageModLoader.getValue("asm_club_your_list")))) {
            return Character.toLowerCase(label.charAt(0)) + label.substring(1);
        }
        return label;
    }

    /** the result line of a group with its why: needs met or not, trust in the chair, favours owed */
    public static String whyText(SavedGroup g, String winner) {
        return whyText(g, winner, null);
    }

    /** as {@link #whyText(SavedGroup, String)} with the need worded as the era words it (POL88-05) */
    public static String whyText(SavedGroup g, String winner, java.time.LocalDate day) {
        String need = g.need() == null ? LanguageModLoader.getValue("asm_why_no_need")
                : LanguageModLoader.format(g.met() ? "asm_why_need_met" : "asm_why_need_unmet",
                        OfficeHolders.needWord(g.need(), day), inSentence(winner));
        String why = need + LanguageModLoader.format("asm_why_trust", trustWords(g.trust()))
                + (g.favours() > 0 ? LanguageModLoader.getValue("asm_why_favours") : "");
        String name = groupName(g.id(), g.kind());
        if (STAKEHOLDER.equals(g.kind())) {
            return LanguageModLoader.format("asm_vote_why_stakeholder", name, why);
        }
        return LanguageModLoader.format("asm_vote_why", name, GameFormat.decimal(g.won(), 0),
                GameFormat.decimal(g.cast(), 0), winner, why);
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double clampSigned(double v) {
        return Math.max(-1, Math.min(1, v));
    }
}
