package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * TAC-05 (Tactics Core §6, producer C3/C12): the captain's book, the orders agreed before the match that the armband
 * captain carries out on the field ("the autocrat on the field", who reshuffled his men in play). Three tactics:
 * <b>Plan</b> (the tactic in force on the sheet), <b>Chasing</b> and <b>Holding</b> (library tactic ids, optional),
 * and up to {@link #MAX_TRIGGERS} {@link BookTrigger triggers}, each a situation and what to do.
 *
 * <p>An <b>empty</b> book (no triggers) leaves the match to the captain's own reading, as before TAC-05: on ECS the
 * B-17 late-game orders ({@code match.ecs.ai.Captain}), on the instant result an AI side's interval word and nothing
 * for the secretary's side. So every default match plays bit for bit as it did. The old single standing order
 * ({@link StandingOrder}) is a book with one half-time trigger ({@link #fromStandingOrder}); the team sheet migrates
 * it when the book is first written.
 *
 * <p>Plain ids and values only: saved with the team sheet, frozen with it at kick-off.
 */
public class CaptainsBook implements Serializable {

    private static final long serialVersionUID = -2214806390561934417L;

    /** The most triggers a book holds (a captain remembers a few things, not a page). */
    public static final int MAX_TRIGGERS = 6;

    /** Library tactic id of the chasing plan; null: none chosen. */
    private String chasingId;
    /** Library tactic id of the holding plan; null: none chosen. */
    private String holdingId;
    private List<BookTrigger> triggers = new ArrayList<>();

    public CaptainsBook() {
    }

    /** The book the old standing order stands for: one half-time trigger (none for {@link StandingOrder#NONE}). */
    public static CaptainsBook fromStandingOrder(StandingOrder order) {
        CaptainsBook b = new CaptainsBook();
        BookTrigger t = triggerOf(order);
        if (t != null) {
            b.list().add(t);
        }
        return b;
    }

    /** The half-time trigger of a standing order, null for none. */
    static BookTrigger triggerOf(StandingOrder order) {
        if (order == null) {
            return null;
        }
        return switch (order) {
            case AHEAD_TIGHT -> BookTrigger.plan(BookTrigger.When.AHEAD_AT_HALF, 0, BookTrigger.Then.HOLDING);
            case LEVEL_ATTACK -> BookTrigger.plan(BookTrigger.When.LEVEL_AT_HALF, 0, BookTrigger.Then.CHASING);
            case BEHIND_ATTACK -> BookTrigger.plan(BookTrigger.When.BEHIND_AT_HALF, 0, BookTrigger.Then.CHASING);
            case NONE -> null;
        };
    }

    /**
     * The standing order the book's half-time triggers amount to (what the old hub box and the result page show):
     * the one standing order whose trigger the book holds, else {@link StandingOrder#NONE}.
     */
    public StandingOrder standingOrder() {
        for (StandingOrder o : StandingOrder.values()) {
            BookTrigger t = triggerOf(o);
            if (t != null && list().contains(t)) {
                return o;
            }
        }
        return StandingOrder.NONE;
    }

    /** Puts the standing order's trigger in the book in place of any other standing order's (NONE: removes them). */
    public void setStandingOrder(StandingOrder order) {
        for (StandingOrder o : StandingOrder.values()) {
            BookTrigger t = triggerOf(o);
            if (t != null) {
                list().remove(t);
            }
        }
        BookTrigger t = triggerOf(order);
        if (t != null) {
            add(t);
        }
    }

    public CaptainsBook copy() {
        CaptainsBook c = new CaptainsBook();
        c.chasingId = chasingId;
        c.holdingId = holdingId;
        for (BookTrigger t : list()) {
            c.list().add(t.copy());
        }
        return c;
    }

    /** True with no triggers: the captain plays it by his own lights (the default, before TAC-05). */
    public boolean isEmpty() {
        for (BookTrigger t : list()) {
            if (t != null && t.isValid()) {
                return false;
            }
        }
        return true;
    }

    /** @return the triggers, read-only, in the order written (the first that applies wins a clash) */
    public List<BookTrigger> getTriggers() {
        return Collections.unmodifiableList(list());
    }

    /** Adds a trigger (an invalid one, a copy of one already there, or one past the limit is refused). */
    public boolean add(BookTrigger t) {
        if (t == null || !t.isValid() || list().contains(t) || list().size() >= MAX_TRIGGERS) {
            return false;
        }
        list().add(t);
        return true;
    }

    /** Removes the trigger at {@code index}; @return false when there is none */
    public boolean remove(int index) {
        if (index < 0 || index >= list().size()) {
            return false;
        }
        list().remove(index);
        return true;
    }

    private List<BookTrigger> list() {
        if (triggers == null) {
            triggers = new ArrayList<>();
        }
        return triggers;
    }

    public String getChasingId() {
        return chasingId;
    }

    public void setChasingId(String chasingId) {
        this.chasingId = chasingId;
    }

    public String getHoldingId() {
        return holdingId;
    }

    public void setHoldingId(String holdingId) {
        this.holdingId = holdingId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CaptainsBook b)) {
            return false;
        }
        return Objects.equals(chasingId, b.chasingId) && Objects.equals(holdingId, b.holdingId)
                && list().equals(b.list());
    }

    @Override
    public int hashCode() {
        return Objects.hash(chasingId, holdingId, list());
    }

    @Override
    public String toString() {
        return "CaptainsBook chasing " + chasingId + " holding " + holdingId + " " + list();
    }
}
