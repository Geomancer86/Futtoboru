package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.fans.FanMeter;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchRatings;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;

/**
 * RET-02b (docs/design/RETAINED_LIST.md section 4): the retained-list advice. For each man whose engagement ends with
 * the season, two verdicts (keep / keep if cheap / let go), each with the reason codes behind it:
 * <ul>
 * <li><b>The trainer</b> speaks of the man: form, his place on the sheets, age, condition, injury, spirits, cover for
 * his line. His codes are scored by the weights of {@code gamedata/core/contracts/advice.json} (placeholder, D30).</li>
 * <li><b>The committee</b> speaks of the money and the town: his ask against the band, the means, summer pay, the
 * crowd, the squad's size. Its verdict is not scored: it is {@link CommitteeView}, the rule the 1 May rollover applies
 * to an undecided man, so its advice is a promise. The weights only order its reasons.</li>
 * </ul>
 * No draws of its own and no UI: the screen turns the codes into words (RET-02c), AI clubs read the same verdicts
 * (RET-02g). The trainer reads what the club already knows of its own men (ratings, sheets, the medical room).
 */
public final class RetainedAdvice {

    /** A voice's verdict on one man */
    public enum Verdict { KEEP, KEEP_IF_CHEAP, LET_GO }

    /** The reason codes; {@link #code()} is the key part the screen's words use ({@code retained_reason_<code>}). */
    public enum Reason {
        FORM_GOOD("form_good", "w-form-good"),
        FORM_POOR("form_poor", "w-form-poor"),
        FIRST_ELEVEN("first_eleven", "w-first-eleven"),
        SELDOM_PICKED("seldom_picked", "w-seldom-picked"),
        AGE_RISING("age_rising", "w-age-rising"),
        AGE_PRIME("age_prime", "w-age-prime"),
        AGE_VETERAN("age_veteran", "w-age-veteran"),
        CONDITION_POOR("condition_poor", "w-condition-poor"),
        LONG_INJURY("long_injury", "w-long-injury"),
        SPIRITS_LOW("spirits_low", "w-spirits-low"),
        NO_COVER("no_cover", "w-no-cover"),
        WAGE_LOW("wage_low", "w-wage-low"),
        WAGE_FAIR("wage_fair", "w-wage-fair"),
        WAGE_HIGH("wage_high", "w-wage-high"),
        OVER_MEANS("over_means", "w-over-means"),
        SUMMER_PAY("summer_pay", "w-summer-pay"),
        CROWD_FAVOURITE("crowd_favourite", "w-crowd-favourite"),
        CROWD_COLD("crowd_cold", "w-crowd-cold"),
        SQUAD_FULL("squad_full", "w-squad-full"),
        SQUAD_SHORT("squad_short", "w-squad-short"),
        AMATEUR("amateur", "w-amateur"),
        WHIM("whim", "w-whim");

        private final String code;
        private final String weight;

        Reason(String code, String weight) {
            this.code = code;
            this.weight = weight;
        }

        public String code() {
            return code;
        }

        /** The advice rule holding this reason's weight */
        public String weightId() {
            return weight;
        }
    }

    /**
     * One voice's advice: the verdict, its reasons (those for the verdict first, by weight), and the wage it names:
     * the trainer's "keep at Ns or under" for keep if cheap, the committee's offer when it keeps him (null otherwise).
     */
    public record Voice(Verdict verdict, List<Reason> reasons, BigDecimal wage) {
        public Voice {
            reasons = Collections.unmodifiableList(new ArrayList<>(reasons));
        }

        /** The first {@code n} reasons (the screen shows one or two) */
        public List<Reason> top(int n) {
            return reasons.subList(0, Math.min(n, reasons.size()));
        }
    }

    /**
     * Both voices on one man; {@code facts} what the trainer knew of him and {@code asking} his ask (RET-02g: the
     * numbers the reason sentences name).
     */
    public record Advice(Player player, PlayerContract contract, Voice trainer, Voice committee, TrainerFacts facts,
            BigDecimal asking) {
        /** True when one would keep him and the other let him go */
        public boolean disagree() {
            return (trainer.verdict() == Verdict.LET_GO) != (committee.verdict() == Verdict.LET_GO);
        }
    }

    /**
     * What the trainer knows of one man, on the advice day. {@code formAverage} 0 = no rated match;
     * {@code clubMatches} the club's matches this season with a frozen sheet, {@code picked} his among them;
     * {@code othersInLine} the other men on the books in his line of the 2-3-5 and {@code lineNeeds} how many it needs.
     */
    public record TrainerFacts(double formAverage, int picked, int clubMatches, int age, double condition,
            int injuredDays, double spirits, int othersInLine, int lineNeeds) {
    }

    /**
     * What the committee weighs for one man. {@code askShillings} his asking wage; {@code bandMin/MaxShillings} next
     * season's band; {@code fanTier} 0-5 ({@link FanMeter#tierOf}).
     */
    public record CommitteeFacts(boolean amateur, int askShillings, int bandMinShillings, int bandMaxShillings,
            boolean summerPay, boolean overMeans, int fanTier, boolean seenByCrowd, boolean squadShort) {
    }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Map<String, Double> cached;

    private RetainedAdvice() {
    }

    // -------------------------------------------------------------------------------------------- the weights

    /** The code defaults (the shipped placeholders of {@code contracts/advice.json}) */
    public static Map<String, Double> defaults() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("form-good-from", 6.8);
        m.put("form-poor-below", 5.8);
        m.put("first-eleven-share", 0.6);
        m.put("seldom-share", 0.25);
        m.put("age-rising-upto", 21.0);
        m.put("age-prime-upto", 29.0);
        m.put("age-veteran-from", 32.0);
        m.put("condition-poor-below", 55.0);
        m.put("long-injury-days", 21.0);
        m.put("spirits-low-below", 35.0);
        m.put("w-form-good", 2.0);
        m.put("w-form-poor", -2.0);
        m.put("w-first-eleven", 2.0);
        m.put("w-seldom-picked", -1.5);
        m.put("w-age-rising", 1.0);
        m.put("w-age-prime", 0.5);
        m.put("w-age-veteran", -2.0);
        m.put("w-condition-poor", -1.0);
        m.put("w-long-injury", -2.0);
        m.put("w-spirits-low", -0.5);
        m.put("w-no-cover", 2.5);
        m.put("trainer-keep-from", 1.5);
        m.put("trainer-cheap-from", -0.5);
        m.put("cheap-wage-share", 0.8);
        m.put("wage-low-upto", 0.33);
        m.put("wage-high-from", 0.67);
        m.put("crowd-favourite-tier", 3.0);
        m.put("crowd-cold-tier", 0.0);
        m.put("w-wage-low", 1.0);
        m.put("w-wage-fair", 0.25);
        m.put("w-wage-high", -1.5);
        m.put("w-over-means", -2.0);
        m.put("w-summer-pay", -1.0);
        m.put("w-crowd-favourite", 2.0);
        m.put("w-crowd-cold", -0.5);
        m.put("w-squad-full", -2.0);
        m.put("w-squad-short", 1.5);
        m.put("w-amateur", 1.0);
        m.put("w-whim", -1.0);
        return m;
    }

    /** The advice rules of the loaded game data over the code defaults */
    public static synchronized Map<String, Double> rules() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data == null) {
            return defaults();
        }
        if (GameData.keyOf(data) != cachedFor) {
            Map<String, Double> m = defaults();
            for (DataRecord r : data.all(GameData.ADVICE_RULE)) {
                if (r.has("value") && r.decimal("value") != null) {
                    m.put(r.id(), r.decimal("value").doubleValue());
                }
            }
            cached = m;
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    // ------------------------------------------------------------------------------------------- the game

    /**
     * The advice on every man of the club whose engagement ends with {@code season}, in the committee's rank order.
     * The same call serves the player's retained list and an AI club's (RET-02g).
     *
     * @param day the advice day (the April day the list is read, or 1 May at the rollover)
     */
    public static List<Advice> forClub(SaveGame g, RandomSource root, Club club, int season, LocalDate day) {
        if (club == null || root == null) {
            return new ArrayList<>();
        }
        return of(club, CommitteeView.of(g, root, club, ContractManager.endingOf(club, season), season, day), day);
    }

    /** RET-02g: the advice on the men of a committee view already computed (an AI club applies the same view). */
    public static List<Advice> of(Club club, CommitteeView view, LocalDate day) {
        List<Advice> out = new ArrayList<>();
        Map<String, Double> w = rules();
        for (CommitteeView.Choice choice : view.choices()) {
            TrainerFacts tf = trainerFacts(club, choice.player(), day);
            out.add(new Advice(choice.player(), choice.contract(), trainer(tf, view.band(), choice.asking(), w),
                    committee(committeeFacts(club, choice, view, tf), choice, w), tf, choice.asking()));
        }
        return out;
    }

    /** What the trainer knows of {@code p} on {@code day} (this football season's matches, from 1 August) */
    public static TrainerFacts trainerFacts(Club club, Player p, LocalDate day) {
        Long id = ContractManager.idOf(p);
        LocalDate from = SeasonWindow.startOf(day, java.time.Month.AUGUST); // ARG-PLAY-2
        int matches = 0;
        int picked = 0;
        if (club.getPlayedMatches() != null && club.getId() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m == null || m.getMatchDateTime() == null || m.getMatchDateTime().toLocalDate().isBefore(from)
                        || m.getMatchDateTime().toLocalDate().isAfter(day)) {
                    continue;
                }
                TeamSheet sheet = club.getId().equals(m.getHomeClubId()) ? m.getHomeSheet() : m.getAwaySheet();
                if (sheet == null) {
                    continue;
                }
                matches++;
                if (id != null && sheet.slotOf(id) >= 0) {
                    picked++;
                }
            }
        }
        Position.Line line = p.getPosition() != null ? p.getPosition().getLine() : null;
        int others = 0;
        for (Player o : club.getPlayers()) {
            if (o != null && o != p && line != null && o.getPosition() != null && o.getPosition().getLine() == line) {
                others++;
            }
        }
        int needs = line == null ? 0 : LINE_NEEDS[line.ordinal()];
        Availability.Status status = Availability.of(p, day.atStartOfDay());
        int injured = status.getInjury() != null ? status.getDaysLeft() : 0;
        return new TrainerFacts(MatchRatings.seasonAverage(club, id, day), picked, matches,
                ContractTerms.age(p, day), Training.conditionOf(p, TrainingRules.of(DatabaseLoader.getInstance())), injured, Spirits.of(p), others, needs);
    }

    /** Men a 2-3-5 needs in each line (goal, backs, halves, forwards), as {@code ContractManager.shortLine} */
    private static final int[] LINE_NEEDS = { 1, 2, 3, 5 };

    private static CommitteeFacts committeeFacts(Club club, CommitteeView.Choice choice, CommitteeView view,
            TrainerFacts tf) {
        ContractBand band = view.band();
        PlayerContract c = choice.contract();
        boolean summer = choice.keep() ? choice.summer() != null && choice.summer().signum() > 0 : c.hasSummerPay();
        return new CommitteeFacts(c.isAmateur(), ContractBand.shillings(choice.asking()),
                ContractBand.shillings(band.getSeasonWageMin()), ContractBand.shillings(band.getSeasonWageMax()),
                summer, view.overMeans() || choice.cut(), FanMeter.tierOf(choice.player(), club),
                tf.clubMatches() > 0 && tf.picked() * 2 >= tf.clubMatches(), view.kept() < band.getMinimumSquad());
    }

    // -------------------------------------------------------------------------------------------- the voices

    /** The trainer's codes for these facts (unordered) */
    public static List<Reason> trainerReasons(TrainerFacts f, Map<String, Double> w) {
        List<Reason> r = new ArrayList<>();
        if (f.formAverage() > 0 && f.formAverage() >= w.get("form-good-from")) {
            r.add(Reason.FORM_GOOD);
        } else if (f.formAverage() > 0 && f.formAverage() < w.get("form-poor-below")) {
            r.add(Reason.FORM_POOR);
        }
        if (f.clubMatches() > 0) {
            double share = f.picked() / (double) f.clubMatches();
            if (share >= w.get("first-eleven-share")) {
                r.add(Reason.FIRST_ELEVEN);
            } else if (share <= w.get("seldom-share")) {
                r.add(Reason.SELDOM_PICKED);
            }
        }
        if (f.age() <= w.get("age-rising-upto")) {
            r.add(Reason.AGE_RISING);
        } else if (f.age() <= w.get("age-prime-upto")) {
            r.add(Reason.AGE_PRIME);
        } else if (f.age() >= w.get("age-veteran-from")) {
            r.add(Reason.AGE_VETERAN);
        }
        if (f.injuredDays() >= w.get("long-injury-days")) {
            r.add(Reason.LONG_INJURY);
        } else if (f.condition() < w.get("condition-poor-below")) {
            r.add(Reason.CONDITION_POOR);
        }
        if (f.spirits() < w.get("spirits-low-below")) {
            r.add(Reason.SPIRITS_LOW);
        }
        if (f.lineNeeds() > 0 && f.othersInLine() < f.lineNeeds()) {
            r.add(Reason.NO_COVER);
        }
        return r;
    }

    /** The trainer's voice: his codes scored; keep if cheap names a wage under his ask, never below the band */
    public static Voice trainer(TrainerFacts f, ContractBand band, BigDecimal asking, Map<String, Double> w) {
        List<Reason> reasons = trainerReasons(f, w);
        double score = 0;
        for (Reason r : reasons) {
            score += weight(r, w);
        }
        Verdict v = score >= w.get("trainer-keep-from") ? Verdict.KEEP
                : score >= w.get("trainer-cheap-from") ? Verdict.KEEP_IF_CHEAP : Verdict.LET_GO;
        BigDecimal wage = null;
        if (v == Verdict.KEEP_IF_CHEAP && asking != null && asking.signum() > 0) {
            int cheap = (int) Math.floor(ContractBand.shillings(asking) * w.get("cheap-wage-share"));
            int min = band != null ? ContractBand.shillings(band.getSeasonWageMin()) : 0;
            wage = ContractBand.ofShillings(Math.max(min, cheap));
        }
        return new Voice(v, ordered(reasons, v, w), wage);
    }

    /** The committee's codes for these facts and its view of the man (unordered) */
    public static List<Reason> committeeReasons(CommitteeFacts f, CommitteeView.Release release,
            Map<String, Double> w) {
        List<Reason> r = new ArrayList<>();
        if (release == CommitteeView.Release.SQUAD_FULL) {
            r.add(Reason.SQUAD_FULL);
        } else if (release == CommitteeView.Release.VETERAN) {
            r.add(Reason.AGE_VETERAN);
        } else if (release == CommitteeView.Release.WHIM) {
            r.add(Reason.WHIM);
        }
        if (f.amateur()) {
            r.add(Reason.AMATEUR);
        } else if (f.bandMaxShillings() > 0) {
            int span = f.bandMaxShillings() - f.bandMinShillings();
            double place = span <= 0 ? 0.5 : (f.askShillings() - f.bandMinShillings()) / (double) span;
            r.add(place <= w.get("wage-low-upto") ? Reason.WAGE_LOW
                    : place >= w.get("wage-high-from") ? Reason.WAGE_HIGH : Reason.WAGE_FAIR);
        }
        if (f.overMeans() && !f.amateur()) {
            r.add(Reason.OVER_MEANS);
        }
        if (f.summerPay()) {
            r.add(Reason.SUMMER_PAY);
        }
        if (f.fanTier() >= w.get("crowd-favourite-tier")) {
            r.add(Reason.CROWD_FAVOURITE);
        } else if (f.seenByCrowd() && f.fanTier() <= w.get("crowd-cold-tier")) {
            r.add(Reason.CROWD_COLD);
        }
        if (f.squadShort() && release == null) {
            r.add(Reason.SQUAD_SHORT);
        }
        return r;
    }

    /**
     * The committee's voice: let go when its view releases him; keep if cheap when it keeps him but its means cut his
     * offer ("keep at Ns or under"); else keep. The wage is its offer.
     */
    public static Voice committee(CommitteeFacts f, CommitteeView.Choice choice, Map<String, Double> w) {
        List<Reason> reasons = committeeReasons(f, choice.release(), w);
        Verdict v;
        if (!choice.keep()) {
            v = Verdict.LET_GO;
        } else if (choice.cut()) {
            v = Verdict.KEEP_IF_CHEAP;
        } else {
            v = Verdict.KEEP;
        }
        return new Voice(v, ordered(reasons, v, w), choice.wage());
    }

    private static double weight(Reason r, Map<String, Double> w) {
        Double d = w.get(r.weightId());
        return d != null ? d : 0;
    }

    /**
     * The reasons for the verdict first, largest weight first: those in his favour for keep, those against him for
     * let go and for keep if cheap (the doubt is why it is only "if cheap").
     */
    static List<Reason> ordered(List<Reason> reasons, Verdict v, Map<String, Double> w) {
        double sign = v == Verdict.KEEP ? 1 : -1;
        List<Reason> out = new ArrayList<>(reasons);
        out.sort(Comparator.comparingDouble((Reason r) -> -sign * weight(r, w)).thenComparing(Enum::ordinal));
        return out;
    }
}
