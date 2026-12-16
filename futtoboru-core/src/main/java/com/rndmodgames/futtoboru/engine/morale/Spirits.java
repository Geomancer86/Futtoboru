package com.rndmodgames.futtoboru.engine.morale;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * MOR-01a: a man's spirits, one value 0..100 on {@link Player#getSpirits()} (null reads as level), for every man of
 * every club by the same rule (D31). A pure weekly rule, no draws, so no random stream: on each Monday
 * ({@link #weekly}) every man moves by what the week before did to him:
 * <ul>
 * <li>each match of his club's: picked ({@code picked}), or fit but left out ({@code left-out}); the eleven also
 * {@code win} or {@code loss} with the result;</li>
 * <li>the eleven also take the secretary's word before the match ({@link DressingRoomWord}, MD-01d);</li>
 * <li>his wage against what he asked ({@code wage-short} x the shortfall, else {@code wage-met});</li>
 * <li>an injury of {@code long-injury-days} or more ({@code long-injury});</li>
 * <li>then he drifts {@code drift} of the way back to {@code level}.</li>
 * </ul>
 * A fine is a one-off ({@link #fine}, for DIS-01). MOR-03 (R-FUT-D24): the eleven's mean spirits reach the instant
 * result as a small side factor ({@link #sideFactor}, the same shape as condition, neutral at {@code level}, no draw);
 * MOR-01b shows them in words. Numbers are placeholders ({@code gamedata/core/morale/rules.json}, D30).
 */
public final class Spirits {

    public static final String LEVEL = "level";
    public static final String MIN = "min";
    public static final String MAX = "max";
    public static final String DRIFT = "drift";
    public static final String PICKED = "picked";
    public static final String LEFT_OUT = "left-out";
    public static final String WIN = "win";
    public static final String LOSS = "loss";
    public static final String WAGE_SHORT = "wage-short";
    public static final String WAGE_MET = "wage-met";
    public static final String FINE = "fine";
    public static final String LONG_INJURY_DAYS = "long-injury-days";
    public static final String LONG_INJURY = "long-injury";
    /** MOR-03: how hard the eleven's mean spirits move the instant result (x (1 + weight x (mean - level) / 100)). */
    public static final String RESULT_WEIGHT = "result-weight";
    /** MOR-03: the eleven's mean spirits below which "the men were low" is a why of the match. */
    public static final String WHY_LOW = "why-low";
    /** MOR-03: the eleven's mean spirits at or above which "the men were in good heart" is a why of the match. */
    public static final String WHY_HIGH = "why-high";

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Map<String, Double> cached;

    private Spirits() {
    }

    /** The code defaults (the shipped placeholders). */
    public static Map<String, Double> defaults() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put(LEVEL, 50.0);
        m.put(MIN, 0.0);
        m.put(MAX, 100.0);
        m.put(DRIFT, 0.1);
        m.put(PICKED, 1.5);
        m.put(LEFT_OUT, -3.0);
        m.put(WIN, 2.0);
        m.put(LOSS, -2.0);
        m.put(WAGE_SHORT, -6.0);
        m.put(WAGE_MET, 0.5);
        m.put(FINE, -8.0);
        m.put(LONG_INJURY_DAYS, 21.0);
        m.put(LONG_INJURY, -1.5);
        m.put(RESULT_WEIGHT, 0.1);
        m.put(WHY_LOW, 35.0);
        m.put(WHY_HIGH, 80.0);
        m.put("derby-word-win", 6.0); // RIV-01b: the derby word, per man of the eleven
        m.put("derby-word-draw", -2.5);
        m.put("derby-word-loss", -6.0);
        return m;
    }

    /** The rule values of the loaded game data over the code defaults. */
    public static synchronized Map<String, Double> rules() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data == null) {
            return defaults();
        }
        if (GameData.keyOf(data) != cachedFor) {
            Map<String, Double> m = defaults();
            for (DataRecord r : data.all(GameData.SPIRITS_RULE)) {
                BigDecimal v = r.has("value") ? r.decimal("value") : null;
                if (v != null) {
                    m.put(r.id(), v.doubleValue());
                }
            }
            cached = m;
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    /** @return his spirits; level when none are saved */
    public static double of(Player p) {
        return of(rules(), p);
    }

    static double of(Map<String, Double> rules, Player p) {
        return p != null && p.getSpirits() != null ? p.getSpirits() : rules.get(LEVEL);
    }

    /** MOR-03: the mean spirits of these men (level for none). */
    public static double mean(List<Player> men) {
        return mean(rules(), men);
    }

    static double mean(Map<String, Double> rules, List<Player> men) {
        if (men == null || men.isEmpty()) {
            return rules.get(LEVEL);
        }
        double sum = 0;
        for (Player p : men) {
            sum += of(rules, p);
        }
        return sum / men.size();
    }

    /**
     * MOR-03: the instant result's side factor from the eleven's spirits, the same shape as condition
     * ({@code Training.sideFactor}) but both ways: x (1 + {@code result-weight} x (mean - {@code level}) / 100).
     * Exactly 1 when the mean is level (every man unsaved or at level) and with nobody on the field; no draw.
     */
    public static double sideFactor(List<Player> onField) {
        return sideFactor(rules(), onField);
    }

    static double sideFactor(Map<String, Double> rules, List<Player> onField) {
        if (onField == null || onField.isEmpty()) {
            return 1.0;
        }
        return 1.0 + rules.get(RESULT_WEIGHT) * (mean(rules, onField) - rules.get(LEVEL)) / 100.0;
    }

    /**
     * ENG-SPIRITS: one man's share of {@link #sideFactor} for the ECS engine, which plays men, not a side: x (1 +
     * {@code result-weight} x (his spirits - {@code level}) / 100) on his ratings. The mean of the eleven's factors is
     * the instant result's side factor (the rule is linear). Exactly 1 at level and with no spirits saved; no draw.
     */
    public static double manFactor(Player p) {
        Map<String, Double> rules = rules();
        double off = of(rules, p) - rules.get(LEVEL);
        return off == 0 ? 1.0 : 1.0 + rules.get(RESULT_WEIGHT) * off / 100.0;
    }

    /** MOR-03: -1 when these men are low enough to be a why ({@code why-low}), +1 in good heart ({@code why-high}), else 0. */
    public static int why(List<Player> men) {
        if (men == null || men.isEmpty()) {
            return 0;
        }
        Map<String, Double> rules = rules();
        double m = mean(rules, men);
        return m < rules.get(WHY_LOW) ? -1 : m >= rules.get(WHY_HIGH) ? 1 : 0;
    }

    /** A fine: one-off fall in his spirits. */
    public static void fine(Player p) {
        add(rules(), p, com.rndmodgames.futtoboru.engine.discipline.Temperament.swing(p, rules().get(FINE))); // VH-3a
    }

    /** DIS-01: a one-off change of his spirits (kept within min..max). */
    public static void shift(Player p, double delta) {
        add(rules(), p, delta);
    }

    private static void add(Map<String, Double> rules, Player p, double delta) {
        double v = of(rules, p) + delta;
        p.setSpirits(Math.max(rules.get(MIN), Math.min(rules.get(MAX), v)));
    }

    /** Mondays: every man of every club takes what the week before did to him. */
    public static void weekly(SaveGame game, LocalDateTime today) {
        if (game == null || today == null || today.getDayOfWeek() != DayOfWeek.MONDAY) {
            return;
        }
        Map<String, Double> rules = rules();
        for (Club club : ContractManager.uniqueClubs(game)) {
            weekly(game, club, today, rules);
            com.rndmodgames.futtoboru.engine.career.DressingRoom.weekly(game, club, today); // CAREER-08: his men's view
            com.rndmodgames.futtoboru.engine.discipline.RuleBook.weekly(club, today); // DIS-03: the men and the rule book
        }
    }

    /** One club's week: the matches from seven days before {@code today} up to it. */
    static void weekly(SaveGame game, Club club, LocalDateTime today, Map<String, Double> rules) {
        if (club == null || club.getPlayers() == null) {
            return;
        }
        LocalDateTime from = today.toLocalDate().minusDays(7).atStartOfDay();
        LocalDateTime to = today.toLocalDate().atStartOfDay();
        ContractBand band = bandOf(game, club, today.toLocalDate());
        // CAREER-08: his men's view of the secretary softens or sharpens a defeat (1 for a man of neutral standing)
        double lossFactor = com.rndmodgames.futtoboru.engine.career.DressingRoom
                .lossFactor(com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.topPostOf(game, club));
        // MD-01d: the word before each match of the week, once per match (the eleven heard it)
        Map<Match, Double> words = new java.util.IdentityHashMap<>();
        if (club.getPlayedMatches() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m != null && m.getMatchDateTime() != null && !m.getMatchDateTime().isBefore(from)
                        && m.getMatchDateTime().isBefore(to)) {
                    words.put(m, DressingRoomWord.spiritsDelta(club, m));
                }
            }
        }
        for (Player p : club.getPlayers()) {
            if (p == null || p.getId() == null) {
                continue;
            }
            double delta = 0;
            if (club.getPlayedMatches() != null) {
                for (Match m : club.getPlayedMatches()) {
                    if (m != null && m.getMatchDateTime() != null && !m.getMatchDateTime().isBefore(from)
                            && m.getMatchDateTime().isBefore(to)) {
                        delta += matchDelta(rules, club, p, m, words.getOrDefault(m, 0.0), lossFactor);
                    }
                }
            }
            delta += wageDelta(rules, club, p, band, today.toLocalDate());
            if (p.getInjury() != null && p.getInjury().getDaysOut() != null
                    && p.getInjury().getDaysOut() >= rules.get(LONG_INJURY_DAYS)) {
                delta += rules.get(LONG_INJURY);
            }
            add(rules, p, delta);
            // the drift back to level
            double v = of(rules, p);
            p.setSpirits(v + (rules.get(LEVEL) - v) * rules.get(DRIFT));
        }
    }

    /** MOR-02: true when he was fit but not in the eleven in this match of the club's (the {@code left-out} mover). */
    public static boolean wasLeftOut(Club club, Player p, Match m) {
        boolean home = club.getId() != null && club.getId().equals(m.getHomeClubId());
        TeamSheet sheet = home ? m.getHomeSheet() : m.getAwaySheet();
        if (sheet == null || sheet.slotOf(p.getId()) >= 0) {
            return false;
        }
        List<Long> out = home ? m.getHomeOutIds() : m.getAwayOutIds();
        return out != null ? !out.contains(p.getId()) : Availability.isAvailable(p);
    }

    private static double matchDelta(Map<String, Double> rules, Club club, Player p, Match m, double word,
            double lossFactor) {
        boolean home = club.getId() != null && club.getId().equals(m.getHomeClubId());
        TeamSheet sheet = home ? m.getHomeSheet() : m.getAwaySheet();
        if (sheet == null) {
            return 0;
        }
        if (sheet.slotOf(p.getId()) < 0) {
            // left out: only when he was fit to play ON MATCH DAY (a hurt man is not slighted, even if fit by Monday)
            List<Long> out = home ? m.getHomeOutIds() : m.getAwayOutIds();
            boolean fit = out != null ? !out.contains(p.getId()) : Availability.isAvailable(p); // old saves: today's
            // VH-3a: a hot head takes being dropped harder
            return fit ? com.rndmodgames.futtoboru.engine.discipline.Temperament.swing(p, rules.get(LEFT_OUT)) : 0;
        }
        double d = rules.get(PICKED) + word;
        int mine = home ? goals(m.getHomeGoals()) : goals(m.getAwayGoals());
        int theirs = home ? goals(m.getAwayGoals()) : goals(m.getHomeGoals());
        if (mine > theirs) {
            d += rules.get(WIN);
        } else if (mine < theirs) {
            d += rules.get(LOSS) * lossFactor;
        }
        return d;
    }

    private static int goals(Integer g) {
        return g == null ? 0 : g;
    }

    /** His wage against what he asked: short pays a share of {@code wage-short}, met or beaten {@code wage-met}. */
    private static double wageDelta(Map<String, Double> rules, Club club, Player p, ContractBand band, LocalDate day) {
        double ratio = wageRatio(club, p, band, day);
        if (Double.isNaN(ratio)) {
            return 0;
        }
        return ratio >= 1.0 ? rules.get(WAGE_MET) : rules.get(WAGE_SHORT) * (1.0 - Math.max(0, ratio));
    }

    /** MOR-02: his wage over what he asked (NaN when he has no active engagement or no band). */
    public static double wageRatio(SaveGame game, Club club, Player p, LocalDate day) {
        return wageRatio(club, p, bandOf(game, club, day), day);
    }

    private static double wageRatio(Club club, Player p, ContractBand band, LocalDate day) {
        if (band == null) {
            return Double.NaN;
        }
        PlayerContract c = contractOf(club, p);
        if (c == null || !Boolean.TRUE.equals(c.getIsActive())) {
            return Double.NaN;
        }
        if (c.isAmateur() || c.getWeeklyWage() == null || c.getWeeklyWage().signum() <= 0) {
            return Double.NaN; // JUJ-05: an unpaid (amateur) man does not weigh his pay against an ask
        }
        // ECO88-01: the terms he signed at the career's start are what he asked, while that engagement runs
        BigDecimal signed = c.signedAskOn(com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(
                club, day));
        BigDecimal ask = signed != null ? signed : ContractTerms.askingWage(p, band, day);
        if (ask == null || ask.signum() <= 0) {
            return Double.NaN;
        }
        return c.getWeeklyWage().doubleValue() / ask.doubleValue();
    }

    private static PlayerContract contractOf(Club club, Player p) {
        if (club.getPlayerContracts() == null) {
            return null;
        }
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && p.getId().equals(c.getPlayerId())) {
                return c;
            }
        }
        return null;
    }

    private static ContractBand bandOf(SaveGame game, Club club, LocalDate day) {
        int season = game.getContractsSeason() != null ? game.getContractsSeason()
                : SeasonWindow.yearOf(day, java.time.Month.AUGUST); // ARG-PLAY-2
        return ContractManager.bandOf(game, club, season);
    }
}
