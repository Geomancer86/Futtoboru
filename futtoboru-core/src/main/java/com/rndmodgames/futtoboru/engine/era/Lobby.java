package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-06 (D89, AUTHORITY_POLITICS 5): the one lobbying path. A lobby action costs something (money, days, Standing) and
 * moves a group's stance toward the chair through what {@link BlocVote} reads: its <b>trust</b> and the <b>favours</b> it
 * owes, and how much the observer <b>knows</b> of it (the forecast's spread narrows, {@link Needs#knowledge}). A promise
 * and a coalition are recorded in the save (the ledger that keeps them is {@link Promises}, ASM-07). The same table serves the player's
 * seat, the AI office-seekers ({@link #seekReelection}) and the League expansion campaign ({@code ExpansionCampaign}
 * reads its costs, case bonuses and AI menu from here). Seeded randomness only; every number is a placeholder (D30); no
 * body, country or year is named (D80).
 */
public final class Lobby {

    /** the actions of the table; {@code ROUND} and {@code DINNER} are meetings with many men and at table */
    public enum Action {
        MEETING, LETTER, POLL, LEAK, PROMISE, COALITION, ROUND, DINNER;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * What an action costs and does (placeholders): money in pence, the days it takes, Standing paid, the trust and
     * favours it adds to the group, the knowledge of the group it gives, and the bonus it adds to a club's case at an
     * election of clubs ({@code ExpansionCampaign}).
     */
    public record Spec(int pence, int days, int standing, double trust, double favours, double knowledge,
            double caseBonus) {
    }

    static final Map<Action, Spec> SPECS = Map.of(
            Action.MEETING, new Spec(0, 1, 0, 0.06, 0, 0.25, 0),
            Action.LETTER, new Spec(120, 0, 0, 0.03, 0, 0.08, 0.03),
            Action.POLL, new Spec(600, 0, 0, 0, 0, 0.30, 0),
            Action.LEAK, new Spec(0, 0, 0, 0.06, 0, 0, 0),
            Action.PROMISE, new Spec(0, 0, 4, 0.12, 0.05, 0, 0.05),
            Action.COALITION, new Spec(0, 0, 6, 0, 0.25, 0, 0),
            Action.ROUND, new Spec(1440, 6, 0, 0.08, 0, 0.30, 0.08),
            Action.DINNER, new Spec(3600, 1, 0, 0.05, 0.08, 0.10, 0.07));

    /** one meeting a week */
    static final int MEETING_GAP_DAYS = 7;
    /** a coalition needs this much trust */
    static final double COALITION_TRUST = 0.6;
    /** a leak is traced to the leaker with this chance, and then costs Standing and trust */
    static final double TRACE = 0.25;
    static final int TRACE_STANDING = 3;
    static final double TRACE_TRUST = 0.15;
    /** an AI seeker's chance to canvass: base plus its case (D30) */
    static final double AI_BASE = 0.25;
    static final double AI_PER_STANDING = 0.60;

    private static final String LAST_MEETING = "lobby/meeting";

    /** what an action did: whether it was taken, and the line that says why the stance moved (or why it was not) */
    public record Outcome(boolean done, String why) {
    }

    private Lobby() {
    }

    public static Spec spec(Action a) {
        return SPECS.get(a);
    }

    /** the actions the player's screen offers, in order */
    public static List<Action> playerActions() {
        return List.of(Action.MEETING, Action.LETTER, Action.POLL, Action.LEAK, Action.PROMISE, Action.COALITION);
    }

    // ------------------------------------------------------------------------------------------ the player's actions

    /** true when the player may take {@code a} toward {@code group} of the body on {@code day} (money, a free week, trust) */
    public static boolean can(SaveGame game, Action a, String bodyId, String group, LocalDate day) {
        if (game == null || bodyId == null || group == null || day == null) {
            return false;
        }
        Spec s = spec(a);
        if (s.pence() > 0 && !CandidateSources.canAfford(game.getCurrentClub(), s.pence())) {
            return false;
        }
        if (isMeeting(a) && !meetingFree(game, day)) {
            return false;
        }
        return a != Action.COALITION || BlocVote.trust(game, bodyId, group) >= COALITION_TRUST;
    }

    private static boolean isMeeting(Action a) {
        return a == Action.MEETING || a == Action.ROUND || a == Action.DINNER;
    }

    private static boolean meetingFree(SaveGame game, LocalDate day) {
        String last = game.getBlocs().get(LAST_MEETING);
        try {
            return last == null || !LocalDate.parse(last).plusDays(MEETING_GAP_DAYS).isAfter(day);
        } catch (java.time.format.DateTimeParseException ex) {
            return true;
        }
    }

    /**
     * The player takes {@code a} toward {@code group}: books its money and Standing, moves the group's trust, favours and
     * what the player knows of it, records a promise or a coalition, and says why in words + stars (D46).
     */
    public static Outcome take(SaveGame game, Action a, String bodyId, String group, String kind, LocalDate day,
            RandomSource rng, LocalDateTime now) {
        if (!can(game, a, bodyId, group, day)) {
            return new Outcome(false, LanguageModLoader.getValue("asm_lobby_cannot"));
        }
        Spec s = spec(a);
        Club own = game.getCurrentClub();
        if (s.pence() > 0) {
            Shortlists.book(own, s.pence(), now);
        }
        if (s.standing() > 0) {
            Delegate.adjust(game, -s.standing());
        }
        double before = BlocVote.trust(game, bodyId, group);
        String name = BlocVote.groupName(group, kind);
        boolean traced = false;
        if (a == Action.LEAK) {
            traced = rng.fork("lobby:" + bodyId + ":" + group + ":" + day + ":leak").nextDouble() < TRACE;
            if (traced) {
                Delegate.adjust(game, -TRACE_STANDING);
            }
        }
        apply(game, a, bodyId, group, traced);
        if (isMeeting(a)) {
            game.getBlocs().put(LAST_MEETING, day.toString());
        }
        if (a == Action.PROMISE || a == Action.COALITION) {
            game.getBlocs().merge(a.id() + "/" + bodyId + "/" + group, day.toString(), (x, y) -> x + "," + y);
            if (a == Action.PROMISE) {
                Promises.record(game, bodyId, group, kind, day, true); // ASM-07: the ledger keeps it to its due day
            }
        }
        String why = LanguageModLoader.format(doneKey(a, traced), name)
                + LanguageModLoader.format("asm_lobby_trust", BlocVote.trustWords(before),
                        BlocVote.trustWords(BlocVote.trust(game, bodyId, group)));
        return new Outcome(true, why);
    }

    /** the words of an action done (a leak may be traced) */
    static String doneKey(Action a, boolean traced) {
        return switch (a) {
            case LETTER -> "asm_lobby_letter";
            case POLL -> "asm_lobby_poll";
            case LEAK -> traced ? "asm_lobby_leak_traced" : "asm_lobby_leak";
            case PROMISE -> "asm_lobby_promise";
            case COALITION -> "asm_lobby_coalition";
            default -> "asm_lobby_meeting";
        };
    }

    /** the button's words of an action id ("meeting") */
    public static String buttonKey(String action) {
        return switch (action) {
            case "letter" -> "asm_lobby_btn_letter";
            case "poll" -> "asm_lobby_btn_poll";
            case "leak" -> "asm_lobby_btn_leak";
            case "promise" -> "asm_lobby_btn_promise";
            case "coalition" -> "asm_lobby_btn_coalition";
            default -> "asm_lobby_btn_meeting";
        };
    }

    /** the effect on the group, with no cost: trust, favours and knowledge (a traced leak costs trust instead) */
    private static void apply(SaveGame game, Action a, String bodyId, String group, boolean traced) {
        Spec s = spec(a);
        double trust = traced ? -TRACE_TRUST : s.trust();
        if (trust != 0) {
            BlocVote.setTrust(game, bodyId, group, BlocVote.trust(game, bodyId, group) + trust);
        }
        if (s.favours() != 0) {
            BlocVote.setFavours(game, bodyId, group, BlocVote.favours(game, bodyId, group) + s.favours());
        }
        if (s.knowledge() != 0) {
            game.getBlocs().put("know/" + group,
                    String.format(Locale.ROOT, "%.4f", Math.min(1, knowledge(game, group) + s.knowledge())));
        }
    }

    /** what the player has learnt of a group by meeting, writing to and polling it, 0..1 (adds to {@link Needs#knowledge}) */
    public static double knowledge(SaveGame game, String group) {
        String s = game == null ? null : game.getBlocs().get("know/" + group);
        try {
            return s == null ? 0 : Double.parseDouble(s);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    // ------------------------------------------------------------------------------------------ the AI's actions

    /**
     * D31: an AI office-seeker (or an AI club canvassing) weighs the menu by its case {@code standing}: a draw against the
     * base chance, the circular always, a round of visits when a draw allows, a dinner when its case is good, a promise
     * when it is weak. {@code affordable} says whether the AI can pay an action; {@code pay} books it.
     */
    public static List<Action> seek(RandomSource dice, double standing, Predicate<Action> affordable,
            Consumer<Action> pay) {
        List<Action> acts = new ArrayList<>();
        if (dice.nextDouble() >= AI_BASE + AI_PER_STANDING * Math.min(1.0, standing)) {
            return acts;
        }
        if (affordable.test(Action.LETTER)) {
            pay.accept(Action.LETTER);
            acts.add(Action.LETTER);
        }
        if (dice.nextDouble() < 0.6 && affordable.test(Action.ROUND)) {
            pay.accept(Action.ROUND);
            acts.add(Action.ROUND);
        }
        if (standing >= 0.55 && dice.nextDouble() < 0.5 && affordable.test(Action.DINNER)) {
            pay.accept(Action.DINNER);
            acts.add(Action.DINNER);
        }
        if (standing < 0.55 && dice.nextDouble() < 0.5) {
            acts.add(Action.PROMISE);
        }
        return acts;
    }

    /**
     * An AI chair seeking re-election lobbies each group of the electorate before the vote with the same actions
     * (letters, meetings, promises; no money, no Standing): the groups' trust and favours toward the chair move.
     * Seeded by body, group and day.
     */
    public static void seekReelection(SaveGame game, String bodyId, List<String> groups, LocalDate day,
            RandomSource rng) {
        for (String g : groups) {
            RandomSource dice = rng.fork("lobby:" + bodyId + ":" + g + ":" + day);
            for (Action a : seek(dice, BlocVote.trust(game, bodyId, g), x -> true, x -> { })) {
                apply(game, a, bodyId, g, false);
                if (a == Action.PROMISE) {
                    Promises.record(game, bodyId, g, "bloc", day, false); // ASM-07: an AI chair's promise is kept to the same ledger
                }
            }
        }
    }
}
