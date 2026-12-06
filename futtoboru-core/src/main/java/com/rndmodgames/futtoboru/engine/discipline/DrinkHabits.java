package com.rndmodgames.futtoboru.engine.discipline;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease;
import com.rndmodgames.futtoboru.engine.injuries.Treatments;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.vices.ViceWording;
import com.rndmodgames.futtoboru.engine.vices.VicesTuning;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * VH-5a: a man's hidden drink habit (0..100, never shown as a number) and what the secretary can do about it.
 *
 * <p><b>Habit.</b> Every man has one, generated once from his id (a fixed hash, so the same in every run and for a man
 * who arrives later; saved on {@link Player#getDrinkHabit()} once it moves). Most men are moderate, a few abstain, a
 * few are heavy ({@code 100 x u^shape}, mean about 31). The drink offences of {@link DisciplineCases} draw from it:
 * the weight of drink among a man's offences, and with it his chance to offend at all, scale with {@code habit / mean},
 * so a club of average men offends as often as before. It drifts weekly ({@link #weekly}): down under the temperance
 * rule and while pledged, up when his spirits are low, when he is idle (long hurt) and under a soft rule book. A
 * pledged man ({@link Player#getPledgeOn()}) offends far less and may break it, a chance by his habit, his spirits and
 * the club's rule ({@link #weeklyRelapse}); a relapse is a new drink case with a letter.
 *
 * <p><b>The choice.</b> A man's second drink offence of the football year (and every relapse) asks the secretary to
 * choose, each with its price and a why line ({@link Choice}): take the pledge (cheap), a fine by the rule book, a
 * retreat stay (dear, weeks out, a bigger drop, a smaller relapse risk) or release him. AI clubs choose by their rule
 * book and purse ({@link #advise}), by the same code (D31). Observers see no number: the trainer's note
 * ({@link #noteKey}) says only how he is known to behave, from his drink offences on the books.
 *
 * <p>Every number is a placeholder (D30): VH-1 found no sourced rates for the habit's spread or a retreat's results
 * for 1888-92 (the Habitual Drunkards Act 1879 allowed retreats, but no football use is sourced).
 */
public final class DrinkHabits {

    /** cuts on a season's relapse chance into 1-5 stars of safety */
    private static final double[] RISK_CUTS = { 0.10, 0.25, 0.40, 0.60 };

    private DrinkHabits() {
    }

    /** The choices of a drink case. */
    public enum Choice { PLEDGE, FINE, RETREAT, RELEASE }

    /** What a choice costs and promises for this man. */
    public record Offer(Choice choice, BigDecimal cost, int weeksOut, double relapseSeason, boolean possible,
            String whyNot) {
    }

    /** The numbers in force: the code defaults with the era's {@code health/tuning.json} entries laid over (VH-2a). */
    public static Map<String, Double> defaults() {
        return VicesTuning.overlay("drink-habits", codeDefaults());
    }

    /** The code defaults (placeholders), used where the tuning data has no entry. */
    public static Map<String, Double> codeDefaults() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("shape", 2.2);
        m.put("mean", 31.0);
        m.put("drift-temperance", -0.3);
        m.put("drift-pledged", -0.4);
        m.put("drift-low-spirits", 0.3);
        m.put("drift-idle", 0.2);
        m.put("drift-soft-book", 0.1);
        m.put("drift-pull", 0.02); // FIX-DRINKDRIFT: share of the gap to his own generated base closed each week
        m.put("low-spirits-below", 40.0);
        m.put("idle-injury-days", 21.0);
        m.put("pledged-offence-share", 0.3);
        m.put("pledge-drop", 20.0);
        m.put("pledge-pence", 12.0); // a shilling to the temperance society
        m.put("pledge-spirits", 1.0);
        m.put("fine-drop", 2.0);
        m.put("retreat-drop", 40.0);
        m.put("retreat-pence", 720.0); // three pounds
        m.put("retreat-weeks", 6.0);
        m.put("retreat-spirits", 2.0);
        m.put("pledge-weeks", 26.0);
        m.put("relapse-base", 0.012);
        m.put("relapse-offset", 0.25);
        m.put("relapse-low-weight", 1.5);
        m.put("relapse-temperance", 0.6);
        m.put("relapse-retreat", 0.4);
        m.put("relapse-jump", 10.0);
        m.put("heavy-habit", 60.0);
        m.put("afford-times", 20.0);
        return m;
    }

    // ------------------------------------------------------------------------------------------------ the habit

    /** @return a value in [0,1) from the id and a salt: no random stream, the same every run (splitmix64) */
    public static double hash(long id, long salt) {
        long z = id * 0x9E3779B97F4A7C15L + salt * 0xBF58476D1CE4E5B9L + 0x632BE59BD9B4E019L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return (z >>> 11) / (double) (1L << 53);
    }

    /** @return the habit a man of this id is born with (0..100) */
    public static double generate(long id) {
        return Math.round(100.0 * Math.pow(hash(id, 1), defaults().get("shape")) * 10.0) / 10.0;
    }

    /** @return his habit; generated from his id the first time (and kept) */
    public static double of(Player p) {
        if (p.getDrinkHabit() == null) {
            p.setDrinkHabit(p.getId() != null ? generate(p.getId()) : defaults().get("mean"));
        }
        return p.getDrinkHabit();
    }

    static void shift(Player p, double delta) {
        p.setDrinkHabit(Math.max(0, Math.min(100, of(p) + delta)));
    }

    /** @return true when he is under a pledge or out of a retreat's promise */
    public static boolean pledged(Player p) {
        return p.getPledgeOn() != null;
    }

    /** @return the multiplier on the chance and weight of his drink offences: his habit over the mean, small if pledged */
    public static double factor(Player p) {
        Map<String, Double> r = defaults();
        double f = of(p) / r.get("mean");
        return pledged(p) ? f * r.get("pledged-offence-share") : f;
    }

    /** @return the trainer's note key: how he is known to behave, from his drink offences on the books (no number) */
    public static String noteKey(SaveGame game, Player p) {
        int drink = 0;
        for (DisciplineCase c : game.getDisciplineCases()) {
            if (DisciplineCases.DRINK.equals(c.getKind()) && p.getId() != null && p.getId().equals(c.getPlayerId())) {
                drink++;
            }
        }
        double h = of(p);
        int band = h < 15 ? 0 : h < 35 ? 1 : h < 60 ? 2 : h < 80 ? 3 : 4;
        // a man with a single offence is only known for a glass too many; the heavier words need a record
        return switch (drink < 2 ? Math.min(band, 2) : band) {
            case 0 -> "drink_note_0";
            case 1 -> "drink_note_1";
            case 2 -> "drink_note_2";
            case 3 -> "drink_note_3";
            default -> "drink_note_4";
        };
    }

    // ------------------------------------------------------------------------------------------------ the week

    /** Mondays: every man's habit drifts, pledges run out or break (a break opens a drink case). */
    public static void weekly(SaveGame game, LocalDateTime today, RandomSource root, MessageManager messages) {
        if (game == null || today == null || today.getDayOfWeek() != DayOfWeek.MONDAY || game.getAllClubs() == null) {
            return;
        }
        VicesTuning.setDay(today.toLocalDate());
        Map<String, Double> r = defaults();
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getPlayers() == null) {
                continue;
            }
            boolean temperance = RuleBook.temperance(club);
            boolean soft = RuleBook.SOFT.equals(RuleBook.scaleOf(club));
            for (Player p : new ArrayList<>(club.getPlayers())) {
                if (p == null || p.getId() == null) {
                    continue;
                }
                double d = 0;
                d += temperance ? r.get("drift-temperance") : 0;
                d += pledged(p) ? r.get("drift-pledged") : 0;
                d += Spirits.of(p) < r.get("low-spirits-below") ? r.get("drift-low-spirits") : 0;
                d += p.getInjury() != null && p.getInjury().getDaysOut() != null
                        && p.getInjury().getDaysOut() >= r.get("idle-injury-days") ? r.get("drift-idle") : 0;
                d += soft ? r.get("drift-soft-book") : 0;
                d += pull(p, r.get("drift-pull"));
                if (d != 0) {
                    shift(p, d);
                }
                if (pledged(p)) {
                    pledgeWeek(game, club, p, today, root, messages);
                }
            }
        }
    }

    /** @return the weekly pull of his habit back toward his own generated base (stops a long career drifting high) */
    static double pull(Player p, double rate) {
        return (generate(p.getId()) - of(p)) * rate;
    }

    private static void pledgeWeek(SaveGame game, Club club, Player p, LocalDateTime today, RandomSource root,
            MessageManager messages) {
        Map<String, Double> r = defaults();
        if (p.getPledgeOn().plusWeeks(r.get("pledge-weeks").longValue()).isBefore(today)) {
            p.setPledgeOn(null); // he has kept it the term: the promise is over, the lower habit stays
            p.setPledgeKind(null);
            return;
        }
        if (hash(p.getId(), today.toLocalDate().toEpochDay() * 31 + 7) < weeklyRelapse(club, p)) {
            p.setPledgeOn(null);
            p.setPledgeKind(null);
            shift(p, r.get("relapse-jump"));
            DisciplineCases.relapse(game, club, p, today, root, messages);
        }
    }

    /** @return the chance this week that a pledged man breaks it (from his habit, his spirits, the club's rule) */
    public static double weeklyRelapse(Club club, Player p) {
        return weeklyRelapse(club, of(p), Spirits.of(p), "retreat".equals(p.getPledgeKind()));
    }

    static double weeklyRelapse(Club club, double habit, double spirits, boolean retreat) {
        Map<String, Double> r = defaults();
        double low = Math.max(0, (r.get("low-spirits-below") - spirits) / r.get("low-spirits-below"));
        double w = r.get("relapse-base") * (habit / r.get("mean") + r.get("relapse-offset"))
                * (1 + r.get("relapse-low-weight") * low);
        if (RuleBook.temperance(club)) {
            w *= r.get("relapse-temperance");
        }
        return Math.min(1.0, retreat ? w * r.get("relapse-retreat") : w);
    }

    /** @return the chance he breaks it within its term, as a choice would leave him */
    static double seasonRelapse(Club club, Player p, Choice choice) {
        Map<String, Double> r = defaults();
        boolean retreat = choice == Choice.RETREAT;
        double habit = Math.max(0, of(p) - (retreat ? r.get("retreat-drop") : r.get("pledge-drop")));
        double w = weeklyRelapse(club, habit,
                Spirits.of(p) + (retreat ? r.get("retreat-spirits") : r.get("pledge-spirits")), retreat);
        return 1 - Math.pow(1 - w, r.get("pledge-weeks"));
    }

    /** @return the 1-5 stars of safety for a relapse chance (5: little to fear) */
    public static int safetyStars(double risk) {
        int stars = 5;
        for (double c : RISK_CUTS) {
            if (risk >= c) {
                stars--;
            }
        }
        return stars;
    }

    /** @return the bundle key of the risk's word (the same bands as the stars) */
    public static String riskKey(double risk) {
        return switch (safetyStars(risk)) {
            case 5 -> "drink_risk_5";
            case 4 -> "drink_risk_4";
            case 3 -> "drink_risk_3";
            case 2 -> "drink_risk_2";
            default -> "drink_risk_1";
        };
    }

    public static PerceptionStars.Rating riskStars(double risk) {
        return PerceptionStars.whole(safetyStars(risk));
    }

    // ------------------------------------------------------------------------------------------------ the choices

    /** @return what the choice costs and promises for this man at this club */
    public static Offer offer(Club club, Player p, DisciplineCase c, Choice choice) {
        Map<String, Double> r = defaults();
        return switch (choice) {
            case PLEDGE -> new Offer(choice, Shortlists.pounds(r.get("pledge-pence").intValue()), 0,
                    seasonRelapse(club, p, choice), true, null);
            case RETREAT -> {
                boolean can = CandidateSources.canAfford(club, r.get("retreat-pence").intValue());
                yield new Offer(choice, Shortlists.pounds(r.get("retreat-pence").intValue()),
                        r.get("retreat-weeks").intValue(), seasonRelapse(club, p, choice), can,
                        can ? null : "drink_not_afford");
            }
            case RELEASE -> {
                String why = MidSeasonRelease.whyNot(club, p);
                yield new Offer(choice, BigDecimal.ZERO, 0, 0, why == null, why);
            }
            default -> new Offer(choice, c.getFine() != null ? c.getFine() : BigDecimal.ZERO, 0, 0, true, null);
        };
    }

    /** Takes the pledge: cheap, the habit drops, he is bound for the term. */
    static void pledge(Club club, Player p, LocalDateTime today) {
        VicesTuning.setDay(today.toLocalDate());
        Map<String, Double> r = defaults();
        Shortlists.book(club, r.get("pledge-pence").intValue(), today);
        shift(p, -r.get("pledge-drop"));
        Spirits.shift(p, r.get("pledge-spirits"));
        p.setPledgeOn(today);
        p.setPledgeKind("pledge");
    }

    /** A retreat stay: dear, weeks out of the side, a bigger drop, a smaller risk of relapse. */
    static void retreat(Club club, Player p, LocalDateTime today) {
        VicesTuning.setDay(today.toLocalDate());
        Map<String, Double> r = defaults();
        Shortlists.book(club, r.get("retreat-pence").intValue(), today);
        shift(p, -r.get("retreat-drop"));
        Spirits.shift(p, r.get("retreat-spirits"));
        p.setPledgeOn(today);
        p.setPledgeKind("retreat");
        p.setRetreatUntil(today.toLocalDate().plusWeeks(r.get("retreat-weeks").longValue()).atTime(23, 59, 59));
    }

    /** A fine does little for the habit. */
    static void fined(Player p) {
        shift(p, -defaults().get("fine-drop"));
    }

    /**
     * The AI secretary's choice and the committee's (D31): a heavy drinker outside the eleven is released under a strict
     * book; a heavy drinker among the eleven goes to a retreat when the purse can bear {@code afford-times} fees; a strict
     * book fines; the rest take the pledge. No dice.
     */
    public static DisciplineCases.Answer advise(Club club, Player p) {
        Map<String, Double> r = defaults();
        boolean eleven = Treatments.oneOfTheEleven(club, p);
        boolean strict = RuleBook.STRICT.equals(RuleBook.scaleOf(club));
        boolean heavy = of(p) >= r.get("heavy-habit");
        BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
        BigDecimal fee = Shortlists.pounds(r.get("retreat-pence").intValue());
        if (strict && !eleven && heavy && MidSeasonRelease.whyNot(club, p) == null) {
            return DisciplineCases.Answer.RELEASE;
        }
        if (eleven && heavy && balance.compareTo(fee.multiply(BigDecimal.valueOf(r.get("afford-times")))) >= 0) {
            return DisciplineCases.Answer.RETREAT;
        }
        return strict ? DisciplineCases.Answer.FINE : DisciplineCases.Answer.PLEDGE;
    }

    /** @return the "why" line key of a choice for the letter */
    public static String whyKey(Choice c) {
        return switch (c) {
            case PLEDGE -> ViceWording.key("drink_why_pledge");
            case RETREAT -> ViceWording.key("drink_why_retreat");
            case RELEASE -> ViceWording.key("drink_why_release");
            default -> ViceWording.key("drink_why_fine");
        };
    }

    /** @return the bundle key of a choice's (or an answer's) name */
    public static String choiceKey(String name) {
        return switch (name) {
            case "PLEDGE" -> "drink_choice_pledge";
            case "RETREAT" -> "drink_choice_retreat";
            case "RELEASE" -> "drink_choice_release";
            default -> "drink_choice_fine";
        };
    }
}
