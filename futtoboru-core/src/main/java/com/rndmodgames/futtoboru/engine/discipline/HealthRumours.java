package com.rndmodgames.futtoboru.engine.discipline;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DrinkRumour;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.injuries.Constitution;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.engine.vices.VicesTuning;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * VH-6b: rumours of a man's health ("Smith has a cough he keeps from the trainer", "Jones is favouring his left
 * knee"), heard through the same observers, letter, trust stars and three answers as the drink rumours
 * ({@link DrinkRumours}); a {@link DrinkRumour} with kind {@code health}. They are not vices, so the "softened" content
 * setting does not hide them.
 *
 * <p><b>True</b> when the man has a hidden knock or cold ({@link Player#getHiddenComplaint()}: a small share of what a
 * man picks up each week goes unreported by him, drawn on Mondays for every club) or is delicate
 * ({@link Constitution}) in a wet spell; false otherwise. <b>Have a word</b>: a true rumour, he owns up and the trainer
 * treats him (out a few days, no worse injury); a false one costs his goodwill. <b>Set the trainer to watch him</b>:
 * a fortnight on the trainer reports the truth (a true one is treated then). <b>Let it be</b>: a true one may worsen
 * into a longer injury. AI clubs answer by their rule book at once (D31). Rate limited with the drink rumours (one
 * per club per fortnight, one per man per six weeks). Every number is a placeholder (D30).
 */
public final class HealthRumours {

    public static final String KNOCK = "knock";
    public static final String ILLNESS = "illness";
    public static final String COUGH = "cough";
    public static final String KNEE = "knee";

    private HealthRumours() {
    }

    /** The numbers in force: the code defaults with the era's {@code health/tuning.json} entries laid over. */
    public static Map<String, Double> defaults() {
        return VicesTuning.overlay("health-rumours", codeDefaults());
    }

    /** Placeholder numbers (D30): used where the tuning data has no entry. */
    public static Map<String, Double> codeDefaults() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("share", 0.35);               // of the rumours a club hears, this share is about health
        m.put("onset-weekly", 0.12);        // a man's weekly chance of a minor knock or cold
        m.put("hidden-share", 0.15);        // the share of those he does not report
        m.put("illness-share", 0.5);        // of the hidden ones, the share that are colds (the rest knocks)
        m.put("wet-factor", 1.5);           // the onset in a wet spell
        m.put("wet-days", 4.0);             // a wet spell: the club's ground heavy on this many of the past 7 days
        m.put("delicate-below", 25.0);      // constitution under this is delicate
        m.put("complaint-days", 21.0);      // an unreported complaint fades after this
        m.put("word-days", 3.0);            // out after owning up (before his constitution)
        m.put("watch-days", 14.0);
        m.put("watch-out-days", 3.0);       // out when a watch finds it
        m.put("word-false-spirits", -6.0);  // accusing a healthy man of hiding a complaint
        m.put("watch-false-spirits", -1.0);
        m.put("worsen-chance", 0.5);        // a true rumour let be
        m.put("worsen-days", 14.0);
        return m;
    }

    /** @return the share of a man's knocks and colds that he does not report */
    public static double hiddenShare() {
        return defaults().get("hidden-share");
    }

    // ------------------------------------------------------------------------------------------------ the state

    /**
     * @return true in a wet spell: the club's ground was heavy (wet or muddy, by the same weather the training and
     *         match grounds use) on most of the past seven days; a frozen day is not wet
     */
    public static boolean wetSpell(RandomSource root, Club club, LocalDate day) {
        if (root == null || club == null || day == null) {
            return false;
        }
        int heavy = 0;
        for (int i = 1; i <= 7; i++) {
            if (Fatigue.groundOn(root, club, day.minusDays(i)) == Fatigue.Ground.HEAVY) {
                heavy++;
            }
        }
        return heavy >= defaults().get("wet-days");
    }

    public static boolean delicate(Player p) {
        return Constitution.of(p) < defaults().get("delicate-below");
    }

    /** @return true when a rumour of him is true: a hidden complaint, or a delicate man in a wet spell */
    public static boolean isReal(Player p, boolean wet) {
        return p.getHiddenComplaint() != null || delicate(p) && wet;
    }

    /** @return what the source says of a man who really is ailing: a cold is a cough, a knock a knee */
    static String symptomOf(Player p) {
        return KNOCK.equals(p.getHiddenComplaint()) ? KNEE : COUGH;
    }

    static InjuryKind kindOf(DrinkRumour d) {
        return KNEE.equals(d.getSymptom()) ? InjuryKind.KNOCK : InjuryKind.INFLUENZA;
    }

    // ------------------------------------------------------------------------------------------------ the week

    /** Mondays, every club: complaints fade or end, and a man may pick one up and keep it to himself. */
    static void weekly(SaveGame game, LocalDateTime today, RandomSource root) {
        if (game == null || today == null || root == null || today.getDayOfWeek() != DayOfWeek.MONDAY
                || game.getAllClubs() == null) {
            return;
        }
        VicesTuning.setDay(today.toLocalDate());
        Map<String, Double> r = defaults();
        double base = r.get("onset-weekly") * r.get("hidden-share");
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getPlayers() == null) {
                continue;
            }
            double clubBase = base * (wetSpell(root, club, today.toLocalDate()) ? r.get("wet-factor") : 1.0);
            RandomSource rng = root.fork("hidden:" + club.getId() + ":" + today.toLocalDate().toEpochDay());
            for (Player p : club.getPlayers()) {
                if (p == null || p.getId() == null) {
                    continue;
                }
                double draw = rng.nextDouble();
                double kind = rng.nextDouble();
                if (p.getHiddenComplaint() != null) {
                    if (p.getInjury() != null || p.getHiddenSince() == null
                            || !p.getHiddenSince().plusDays(r.get("complaint-days").longValue()).isAfter(today)) {
                        p.setHiddenComplaint(null, null); // reported at last (hurt), or it passed
                    }
                } else if (p.getInjury() == null && draw < clubBase * Constitution.illnessFactor(p)) {
                    p.setHiddenComplaint(kind < r.get("illness-share") ? ILLNESS : KNOCK, today);
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ hearing

    /** @return the man a source names: a faithful one finds an ailing man when there is one, a poor one names any man */
    static Player name(List<Player> men, double reliability, RandomSource r, boolean wet) {
        if (r.nextDouble() < reliability) {
            List<Player> real = new ArrayList<>();
            for (Player p : men) {
                if (isReal(p, wet)) {
                    real.add(p);
                }
            }
            if (!real.isEmpty()) {
                return real.get(r.nextInt(real.size()));
            }
        }
        return men.get(r.nextInt(men.size()));
    }

    /** Fills a health rumour about this man (what the source says he has: his real complaint, or a made-up one). */
    static void fill(DrinkRumour d, Player man, boolean wet, RandomSource r) {
        boolean real = isReal(man, wet);
        d.setKind("health");
        d.setReal(real ? Boolean.TRUE : null);
        d.setSymptom(real ? symptomOf(man) : r.nextDouble() < 0.5 ? COUGH : KNEE);
    }

    static Message letter(DrinkRumour d, Player p, LocalDateTime today) {
        String name = TeamSheets.nameOf(p);
        String textKey = switch (d.getSource()) {
            case DrinkRumours.TRAINER -> "health_rumour_text_trainer";
            case DrinkRumours.COMMITTEE -> "health_rumour_text_committee";
            case DrinkRumours.REPORTER -> "health_rumour_text_reporter";
            default -> "health_rumour_text_supporter";
        };
        String phrase = LanguageModLoader.getValue(
                KNEE.equals(d.getSymptom()) ? "health_symptom_knee" : "health_symptom_cough");
        StringBuilder text = new StringBuilder(LanguageModLoader.format(textKey, name, phrase, d.getSourceName()));
        text.append("\n").append(LanguageModLoader.format("rumour_trust_line",
                LanguageModLoader.getValue(DrinkRumours.trustKey(d.getTrust()))));
        Message m = DrinkRumours.base(DrinkRumours.MSG_RUMOUR, LanguageModLoader.format("rumour_title", name,
                GameFormat.mediumDate(today.toLocalDate())), text.toString(), today);
        m.setActionData(d.getId());
        ReplyMarks.mark(m, d.getReplyBy().toLocalDate());
        return m;
    }

    // ------------------------------------------------------------------------------------------------ the answer

    /** @return true when a true rumour let be turns into a longer injury (no random stream: the same every run) */
    static boolean worsens(DrinkRumour d, Player p) {
        return DrinkHabits.hash((d.getId() == null ? 0 : d.getId()) * 1_000_003L + (p.getId() == null ? 0 : p.getId()), 23)
                < defaults().get("worsen-chance");
    }

    /** Applies an answer to a health rumour; returns the follow-up letter for the player's club (or null). */
    static Message answered(SaveGame game, DrinkRumour d, Club club, Player p, DrinkRumours.Answer a, LocalDateTime today,
            MessageManager messages) {
        Map<String, Double> r = defaults();
        String key;
        int days = 0;
        switch (a) {
            case WORD -> {
                if (d.isReal()) {
                    days = laidUp(p, d, today, r.get("word-days").intValue());
                    key = "health_rumour_him_word_true";
                } else {
                    Spirits.shift(p, r.get("word-false-spirits"));
                    key = "health_rumour_him_word_false";
                }
            }
            case WATCH -> {
                d.setWatchUntil(today.plusDays(r.get("watch-days").longValue()));
                if (!d.isReal()) {
                    Spirits.shift(p, r.get("watch-false-spirits"));
                }
                key = "health_rumour_him_watch";
            }
            default -> {
                key = "health_rumour_him_ignore";
                if (d.isReal() && worsens(d, p)) {
                    days = laidUp(p, d, today, r.get("worsen-days").intValue());
                    key = "health_rumour_him_ignore_worse";
                }
            }
        }
        if (!TeamSheets.isManaged(club, game) || messages == null) {
            return null;
        }
        String name = TeamSheets.nameOf(p);
        Message m = DrinkRumours.base(DrinkRumours.MSG_REPORT, LanguageModLoader.format("rumour_followup_title", name),
                LanguageModLoader.format(key, name, days), today);
        messages.deliverMessage(m);
        return m;
    }

    /**
     * He owns up (or breaks down): the complaint is cleared and he is out for the days (his constitution scales them)
     * unless he is hurt already; returns the days.
     */
    private static int laidUp(Player p, DrinkRumour d, LocalDateTime today, int days) {
        p.setHiddenComplaint(null, null);
        if (p.getInjury() != null) {
            return 0;
        }
        int out = Constitution.scaleDays(p, days);
        p.setInjury(new PlayerInjury(kindOf(d), today.toLocalDate().atStartOfDay(), out, null));
        return out;
    }

    /** A watch ends: the trainer reports the truth; a true one is treated now (every club alike). */
    static void report(SaveGame game, DrinkRumour d, Club club, Player p, LocalDateTime today, MessageManager messages) {
        d.setWatchUntil(null);
        if (p == null || club == null) {
            return;
        }
        int days = d.isReal() ? laidUp(p, d, today, defaults().get("watch-out-days").intValue()) : 0;
        if (!TeamSheets.isManaged(club, game) || messages == null) {
            return;
        }
        String name = TeamSheets.nameOf(p);
        messages.deliverMessage(DrinkRumours.base(DrinkRumours.MSG_REPORT,
                LanguageModLoader.format("rumour_report_title", name),
                LanguageModLoader.format(d.isReal() ? "health_report_true" : "health_report_false", name, days), today));
    }
}
