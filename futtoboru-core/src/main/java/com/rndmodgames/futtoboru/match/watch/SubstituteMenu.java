package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem.Refusal;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * TAC65-09 (START_1965.md 2 item 5): what the watch screen's Substitute button offers the manager now. Shown only when
 * his side names a bench (none before 1965); open when at least one man on the field may be replaced by a free bench
 * man, else greyed with the referee's why. Every check is {@link SubstitutionSystem#checkOrder}, the same rule the
 * engine applies at the dead ball ({@link SubstitutionSystem#check}), so the button never offers an order the referee
 * would refuse. The order itself goes through the match's logged command path ({@link #send}). Pure, apart from
 * reading the live match.
 */
public final class SubstituteMenu {

    /** The referee's check of one pair: original slot off, bench place on; null when allowed. */
    public interface Rule {
        Refusal check(int slot, int benchPlace);
    }

    /** One man on the picker: his original slot (or bench place), his name, and why he cannot be chosen (null: can). */
    public record Man(int index, String name, Refusal why) {
    }

    /**
     * What the button shows: hidden when no bench is named; {@code why} null when open; the men who may go off and the
     * bench men who may go on, and the rule that checks a pair.
     */
    public record State(boolean shown, Refusal why, List<Man> off, List<Man> bench, Rule rule, String line) {

        public State(boolean shown, Refusal why, List<Man> off, List<Man> bench, Rule rule) {
            this(shown, why, off, bench, rule, null);
        }

        /** the button can be pressed */
        public boolean open() {
            return shown && why == null;
        }

        /** the referee's check of a pair (NO_MAN when the state has no rule) */
        public Refusal check(int slot, int benchPlace) {
            return rule == null ? Refusal.NO_MAN : rule.check(slot, benchPlace);
        }
    }

    /** No bench named (every match before 1965): no button. */
    public static final State HIDDEN = new State(false, null, List.of(), List.of(), null);

    /**
     * CONT-12: the button greyed with the competition's own why line ({@code Bench.competitionWhy}, e.g. no substitutes
     * in a UEFA cup tie of 1965-66) in the place of {@code state} when it is hidden (no bench named); {@code state}
     * itself when it is shown or there is no such line.
     */
    public static State competition(State state, String line) {
        if (line == null || line.isEmpty() || (state != null && state.shown())) {
            return state != null ? state : HIDDEN;
        }
        return new State(true, Refusal.NO_SUBSTITUTES, List.of(), List.of(), null, line);
    }

    /** The refusals from the most telling to the least, for the one why of a man or of the button. */
    private static final Refusal[] TELLING = { Refusal.NO_SUBSTITUTES, Refusal.LIMIT, Refusal.NOT_INJURED,
            Refusal.ALREADY_OFF, Refusal.NO_MAN };

    private SubstituteMenu() {
    }

    /** The state of the manager's side in the live match, read only. */
    public static State of(EcsMatchEngine.Live live, Team side, IntFunction<String> offName,
            IntFunction<String> benchName) {
        SubstitutionSystem subs = live == null ? null : live.substitutes();
        if (subs == null) {
            return HIDDEN;
        }
        return of(subs.onField(side), subs.benchPlaces(side), (slot, place) -> subs.checkOrder(side, slot, place),
                offName, benchName);
    }

    /**
     * The state from the men on the field (original slots), the bench places named and the referee's rule: a man's why
     * is null when some bench man may replace him, else the most telling refusal; the button's likewise over the men.
     */
    public static State of(List<Integer> fieldSlots, List<Integer> benchPlaces, Rule rule, IntFunction<String> offName,
            IntFunction<String> benchName) {
        if (benchPlaces == null || benchPlaces.isEmpty()) {
            return HIDDEN;
        }
        List<Man> off = new ArrayList<>();
        Refusal button = null;
        boolean anyOpen = false;
        for (int slot : fieldSlots) {
            Refusal why = null;
            boolean open = false;
            for (int place : benchPlaces) {
                Refusal r = rule.check(slot, place);
                if (r == null) {
                    open = true;
                    break;
                }
                why = telling(why, r);
            }
            off.add(new Man(slot, name(offName, slot), open ? null : why));
            anyOpen |= open;
            if (!open) {
                button = telling(button, why);
            }
        }
        List<Man> on = new ArrayList<>();
        for (int place : benchPlaces) {
            Refusal why = null;
            boolean open = false;
            for (int slot : fieldSlots) {
                Refusal r = rule.check(slot, place);
                if (r == null) {
                    open = true;
                    break;
                }
                why = telling(why, r);
            }
            on.add(new Man(place, name(benchName, place), open ? null : why != null ? why : Refusal.NO_MAN));
        }
        if (anyOpen) {
            return new State(true, null, off, on, rule);
        }
        return new State(true, button != null ? button : Refusal.NO_MAN, off, on, rule);
    }

    /** The more telling of two refusals (either may be null). */
    static Refusal telling(Refusal a, Refusal b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        for (Refusal r : TELLING) {
            if (r == a || r == b) {
                return r;
            }
        }
        return a;
    }

    private static String name(IntFunction<String> names, int index) {
        String n = names == null ? null : names.apply(index);
        return n != null ? n : "?";
    }

    /** The why line's language key of a refusal. */
    public static String whyKey(Refusal why) {
        return "watch_sub_why_" + why.name().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Sends the manager's order on the match's logged path (a re-watch replays it): bench place {@code benchPlace} on
     * for original slot {@code slot} at the next dead ball. Refused (null) when the referee's check says no now.
     */
    public static MatchCommand send(EcsMatchEngine.Live live, Team side, int slot, int benchPlace) {
        if (live == null || live.finished()) {
            return null;
        }
        SubstitutionSystem subs = live.substitutes();
        if (subs == null || subs.checkOrder(side, slot, benchPlace) != null) {
            return null;
        }
        MatchCommand c = MatchCommand.substitute(live.ticksDone(), side, slot, benchPlace);
        live.command(c);
        return c;
    }
}
