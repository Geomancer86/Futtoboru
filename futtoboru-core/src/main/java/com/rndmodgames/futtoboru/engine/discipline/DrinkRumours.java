package com.rndmodgames.futtoboru.engine.discipline;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DrinkRumour;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.vices.ViceWording;
import com.rndmodgames.futtoboru.engine.vices.VicesTuning;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * VH-6a: rumours of a man's drinking reach the secretary through observers (R-04): the trainer and the committee men
 * (each with the judging skill the perception system gives him), a local reporter and a supporter (fixed
 * placeholders). A source's reliability decides two things: how likely the rumour is about the man who really drinks
 * (else it is about any man, usually an innocent one), and the 1-5 stars the secretary sees for "how far to trust him"
 * (D46). The rumour is true when the man's real habit ({@link DrinkHabits}) is a heavy one.
 *
 * <p>The secretary may <b>have a word</b> (a true rumour: the habit eases a little; a false one costs the man's
 * spirits), <b>set the trainer to watch him</b> (a fortnight on, the trainer reports the truth; a false one costs a
 * little goodwill) or <b>let it be</b> (a true rumour lets the habit grow). An unanswered rumour is let be. AI clubs
 * answer at once by their rule book (D31): a strict book has a word, a soft one lets it be, a fair one sets a watch.
 * Rate limited per club and per man. Every number is a placeholder (D30).
 */
public final class DrinkRumours {

    public static final String MSG_RUMOUR = "DRINK_RUMOUR";
    public static final String MSG_REPORT = "DRINK_RUMOUR_REPORT";

    public static final String TRAINER = Observers.TRAINER;
    public static final String COMMITTEE = Observers.COMMITTEE;
    public static final String REPORTER = "reporter";
    public static final String SUPPORTER = "supporter";

    public enum Answer { WORD, WATCH, IGNORE }

    private DrinkRumours() {
    }

    /** The numbers in force: the code defaults with the era's {@code health/tuning.json} entries laid over (VH-2a). */
    public static Map<String, Double> defaults() {
        return VicesTuning.overlay("drink-rumours", codeDefaults());
    }

    /** Placeholder numbers (D30): the code defaults, used where the tuning data has no entry. */
    public static Map<String, Double> codeDefaults() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("club-chance", 0.20);        // a Tuesday a club hears a rumour at all
        m.put("club-gap-days", 14.0);      // at most one per club per fortnight
        m.put("man-gap-days", 42.0);       // and one per man per six weeks
        m.put("real-habit", 35.0);         // a habit from here is a real drinker (the trainer's note "a glass too many")
        m.put("reporter-reliability", 0.55);
        m.put("supporter-reliability", 0.45);
        m.put("min-reliability", 0.40);    // judging skill 3
        m.put("reliability-per-skill", 0.03);
        m.put("reply-days", 7.0);
        m.put("watch-days", 14.0);
        m.put("word-habit", -4.0);         // a word to a real drinker
        m.put("word-true-spirits", -1.0);
        m.put("word-false-spirits", -8.0); // accusing an innocent man
        m.put("watch-false-spirits", -1.5);
        m.put("ignore-true-habit", 6.0);   // a true rumour let be: the habit grows
        return m;
    }

    // ------------------------------------------------------------------------------------------------ reliability

    /** @return a source's reliability (0..1): the observer's mental judging skill, or the placeholder of the reporter / supporter */
    static double reliability(String source, int mentalSkill) {
        Map<String, Double> r = defaults();
        return switch (source) {
            case REPORTER -> r.get("reporter-reliability");
            case SUPPORTER -> r.get("supporter-reliability");
            default -> Math.min(0.95, r.get("min-reliability") + r.get("reliability-per-skill")
                    * Math.max(0, mentalSkill - 3));
        };
    }

    /** @return the 1-5 stars of trust for a reliability (the words {@code rumour_trust_1..5} follow them) */
    public static int trustStars(double reliability) {
        return Math.max(1, Math.min(5, (int) Math.round((reliability - 0.3) * 8)));
    }

    public static PerceptionStars.Rating trustRating(int stars) {
        return PerceptionStars.whole(stars);
    }

    public static String trustKey(int stars) {
        return "rumour_trust_" + Math.max(1, Math.min(5, stars));
    }

    /** @return true when this man really is a heavy drinker */
    public static boolean isReal(Player p) {
        return DrinkHabits.of(p) >= defaults().get("real-habit");
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** Daily: watches end, unanswered rumours lapse, and on Tuesdays a club may hear a new one. */
    public static void daily(SaveGame game, LocalDateTime today, RandomSource root, MessageManager messages) {
        if (game == null || today == null || game.getAllClubs() == null) {
            return;
        }
        VicesTuning.setDay(today.toLocalDate());
        for (DrinkRumour r : new ArrayList<>(game.getDrinkRumours())) {
            if (r.isOpen() && r.getReplyBy() != null && today.toLocalDate().isAfter(r.getReplyBy().toLocalDate())) {
                answer(game, r, Answer.IGNORE, today, null); // unanswered: let be
            }
            if (r.getWatchUntil() != null && !today.isBefore(r.getWatchUntil())) {
                report(game, r, today, messages);
            }
        }
        HealthRumours.weekly(game, today, root); // VH-6b: Mondays, hidden knocks and colds
        if (today.getDayOfWeek() != DayOfWeek.TUESDAY || root == null || game.getGameStartDate() == null
                || today.isBefore(game.getGameStartDate().plusDays(28))) {
            return;
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            hear(game, club, today, root, messages, true);
        }
    }

    /** One club's Tuesday: maybe a rumour of drink; returns it (or null). */
    static DrinkRumour hear(SaveGame game, Club club, LocalDateTime today, RandomSource root, MessageManager messages) {
        return hear(game, club, today, root, messages, false);
    }

    /** One club's Tuesday: maybe a rumour (VH-6b: of health when {@code mixed} and the draw says so); returns it (or null). */
    static DrinkRumour hear(SaveGame game, Club club, LocalDateTime today, RandomSource root, MessageManager messages,
            boolean mixed) {
        if (club == null || club.getId() == null || club.getPlayers() == null || club.getPlayers().isEmpty()) {
            return null;
        }
        Map<String, Double> rules = defaults();
        RandomSource r = root.fork("rumour:" + club.getId() + ":" + today.toLocalDate().toEpochDay());
        if (r.nextDouble() >= rules.get("club-chance") || tooSoon(game, club.getId(), null, today,
                rules.get("club-gap-days").longValue())) {
            return null;
        }
        // the source: the trainer or a committee man (by their skill), or the town (a reporter, a supporter)
        List<Observers.Observer> watchers = new ArrayList<>();
        for (Observers.Observer o : Observers.of(game, club, root)) {
            if (Observers.TRAINER.equals(o.role()) || Observers.COMMITTEE.equals(o.role())) {
                watchers.add(o);
            }
        }
        String source;
        String name = "";
        double reliability;
        int pick = r.nextInt(watchers.isEmpty() ? 4 : 10);
        if (pick < 2) {
            source = REPORTER;
            reliability = reliability(source, 0);
        } else if (pick < 4) {
            source = SUPPORTER;
            reliability = reliability(source, 0);
        } else {
            Observers.Observer o = watchers.get(r.nextInt(watchers.size()));
            source = o.role();
            name = o.name();
            reliability = reliability(source, Perception.skill(o.judgement(), Perception.Group.MENTAL));
        }
        // VH-6b: a share of the rumours is about health (own streams: the drink draws below do not move)
        boolean health = mixed && r.fork("kind").nextDouble() < HealthRumours.defaults().get("share");
        boolean wet = health && HealthRumours.wetSpell(root, club, today.toLocalDate());
        // the man: a faithful source names a man by his habit; a poor one names any man
        List<Player> men = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && (health || !DrinkHabits.pledged(p))
                    && !tooSoon(game, club.getId(), p.getId(), today, rules.get("man-gap-days").longValue())) {
                men.add(p);
            }
        }
        if (men.isEmpty()) {
            return null;
        }
        Player man;
        if (health) {
            man = HealthRumours.name(men, reliability, r.fork("health-man"), wet);
        } else if (r.nextDouble() < reliability) {
            double total = 0;
            for (Player p : men) {
                total += DrinkHabits.of(p) + 1;
            }
            double at = r.nextDouble() * total;
            man = men.get(men.size() - 1);
            for (Player p : men) {
                at -= DrinkHabits.of(p) + 1;
                if (at < 0) {
                    man = p;
                    break;
                }
            }
        } else {
            man = men.get(r.nextInt(men.size()));
        }
        DrinkRumour d = new DrinkRumour();
        d.setId(nextId(game));
        d.setClubId(club.getId());
        d.setPlayerId(man.getId());
        d.setSource(source);
        d.setSourceName(name);
        d.setTrust(trustStars(reliability));
        d.setReal(isReal(man) ? Boolean.TRUE : null);
        d.setSeenDay(1 + r.nextInt(7));
        d.setHeardOn(today);
        if (health) {
            HealthRumours.fill(d, man, wet, r.fork("health-symptom"));
        }
        game.getDrinkRumours().add(d);
        // health is no vice: the "softened" setting pauses only the drink letters
        if (TeamSheets.isManaged(club, game) && (health || !ViceWording.softened())) {
            d.setReplyBy(today.toLocalDate().plusDays(rules.get("reply-days").longValue()).atTime(23, 59, 59));
            Message letter = health ? HealthRumours.letter(d, man, today) : letter(d, man, today);
            if (messages != null) {
                messages.deliverMessage(letter);
            }
            d.setLetterId(letter.getId());
        } else {
            // D31: the AI committee answers by its rule book; so does the player's, with no letter, while the
            // content setting is softened (VH-2a: the rumour letters pause, the draws above are the same)
            answer(game, d, advise(club), today, null);
        }
        return d;
    }

    private static boolean tooSoon(SaveGame game, Long clubId, Long playerId, LocalDateTime today, long gapDays) {
        for (DrinkRumour d : game.getDrinkRumours()) {
            if (clubId.equals(d.getClubId()) && (playerId == null || playerId.equals(d.getPlayerId()))
                    && d.getHeardOn() != null && d.getHeardOn().toLocalDate().plusDays(gapDays).isAfter(today.toLocalDate())) {
                return true;
            }
        }
        return false;
    }

    /** @return what an AI club's committee does with a rumour: its rule book's character */
    public static Answer advise(Club club) {
        return switch (RuleBook.scaleOf(club)) {
            case RuleBook.STRICT -> Answer.WORD;
            case RuleBook.SOFT -> Answer.IGNORE;
            default -> Answer.WATCH;
        };
    }

    // ------------------------------------------------------------------------------------------------ the answer

    /**
     * Applies an answer. Returns the follow-up letter for the player's club (null for an AI club or when the rumour was
     * answered already); the caller need not deliver it.
     */
    public static Message answer(SaveGame game, DrinkRumour d, Answer a, LocalDateTime today, MessageManager messages) {
        if (game == null || d == null || a == null || !d.isOpen()) {
            return null;
        }
        d.setAnswer(a.name());
        d.setAnsweredOn(today);
        Club club = game.getClubById(d.getClubId());
        Player p = playerOf(game, d);
        if (p == null || club == null) {
            return null;
        }
        if (d.isHealth()) {
            return HealthRumours.answered(game, d, club, p, a, today, messages); // VH-6b
        }
        Map<String, Double> r = defaults();
        switch (a) {
            case WORD -> {
                if (d.isReal()) {
                    DrinkHabits.shift(p, r.get("word-habit"));
                    Spirits.shift(p, r.get("word-true-spirits"));
                } else {
                    Spirits.shift(p, r.get("word-false-spirits")); // he was wronged
                }
            }
            case WATCH -> {
                d.setWatchUntil(today.plusDays(r.get("watch-days").longValue()));
                if (!d.isReal()) {
                    Spirits.shift(p, r.get("watch-false-spirits")); // he sees he is watched
                }
            }
            default -> {
                if (d.isReal()) {
                    DrinkHabits.shift(p, r.get("ignore-true-habit"));
                }
            }
        }
        if (!TeamSheets.isManaged(club, game) || messages == null || ViceWording.softened()) {
            return null;
        }
        String name = TeamSheets.nameOf(p);
        String key = switch (a) {
            case WORD -> d.isReal() ? "rumour_him_word_true" : "rumour_him_word_false";
            case WATCH -> "rumour_him_watch";
            default -> "rumour_him_ignore";
        };
        Message m = base(MSG_REPORT, LanguageModLoader.format("rumour_followup_title", name), LanguageModLoader.format(key, name),
                today);
        messages.deliverMessage(m);
        return m;
    }

    /** A watch ends: the trainer reports the truth. */
    static void report(SaveGame game, DrinkRumour d, LocalDateTime today, MessageManager messages) {
        d.setWatchUntil(null);
        Club club = game.getClubById(d.getClubId());
        Player p = playerOf(game, d);
        if (d.isHealth()) {
            HealthRumours.report(game, d, club, p, today, messages); // VH-6b
            return;
        }
        if (p == null || club == null || !TeamSheets.isManaged(club, game) || messages == null
                || ViceWording.softened()) {
            return; // VH-2a: softened, the drink reports pause too
        }
        // the watch is long enough to be sure: the truth is the man's real habit now
        String name = TeamSheets.nameOf(p);
        boolean drinks = isReal(p);
        Message m = base(MSG_REPORT, LanguageModLoader.format("rumour_report_title", name),
                LanguageModLoader.format(drinks ? "rumour_report_true" : "rumour_report_false", name)
                        + (drinks ? "\n" + LanguageModLoader.format("drink_note_line", name,
                                LanguageModLoader.getValue(DrinkHabits.noteKey(game, p))) : ""),
                today);
        messages.deliverMessage(m);
    }

    // ------------------------------------------------------------------------------------------------ lookups

    public static Player playerOf(SaveGame game, DrinkRumour d) {
        Club club = game.getClubById(d.getClubId());
        if (club == null || club.getPlayers() == null) {
            return null;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && d.getPlayerId() != null && d.getPlayerId().equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    /** The rumour a letter tells (its action data is the rumour id), or null. */
    public static DrinkRumour ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        long id = ((Number) letter.getActionData()).longValue();
        for (DrinkRumour d : game.getDrinkRumours()) {
            if (d.getId() != null && d.getId() == id) {
                return d;
            }
        }
        return null;
    }

    private static long nextId(SaveGame game) {
        long max = 0;
        for (DrinkRumour d : game.getDrinkRumours()) {
            max = Math.max(max, d.getId() == null ? 0 : d.getId());
        }
        return max + 1;
    }

    // ------------------------------------------------------------------------------------------------ letters

    private static Message letter(DrinkRumour d, Player p, LocalDateTime today) {
        String name = TeamSheets.nameOf(p);
        String weekday = LanguageModLoader.getValue(switch (d.getSeenDay()) {
            case 1 -> "report_weekday_1";
            case 2 -> "report_weekday_2";
            case 3 -> "report_weekday_3";
            case 5 -> "report_weekday_5";
            case 6 -> "report_weekday_6";
            case 7 -> "report_weekday_7";
            default -> "report_weekday_4";
        });
        String textKey = switch (d.getSource()) {
            case TRAINER -> "rumour_text_trainer";
            case COMMITTEE -> "rumour_text_committee";
            case REPORTER -> "rumour_text_reporter";
            default -> "rumour_text_supporter";
        };
        StringBuilder text = new StringBuilder(LanguageModLoader.format(textKey, name, weekday, d.getSourceName()));
        text.append("\n").append(LanguageModLoader.format("rumour_trust_line",
                LanguageModLoader.getValue(trustKey(d.getTrust()))));
        Message m = base(MSG_RUMOUR, LanguageModLoader.format("rumour_title", name,
                GameFormat.mediumDate(today.toLocalDate())), text.toString(), today);
        m.setActionData(d.getId());
        ReplyMarks.mark(m, d.getReplyBy().toLocalDate());
        return m;
    }

    static Message base(String type, String title, String text, LocalDateTime today) {
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setMessageTime(today);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
