package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * A club's team sheet (G-01, D19-6, D30 A1): the eleven men in their places, the shape, the club's style and the
 * captain. A club has a <b>standing</b> sheet ({@link Club#getTeamSheet()}: the player edits his on the Squad and
 * Match Preview screens; an AI club's is the last one it played), and every played match keeps the sheet each side
 * used, <b>frozen at kick-off</b> ({@link Match#getHomeSheet()} / {@link Match#getAwaySheet()}), so history shows who
 * played. 1888 rules (D7): no substitutes, so the eleven at kick-off are the side for the whole match; a club with
 * fewer than eleven fit men plays short (empty places stay {@code null}).
 *
 * <p><b>Contract for the match engines.</b> The instant result ({@code engine.simulation.MatchSimulator}) and the
 * ECS engine ({@code match.ecs.EcsMatchEngine.play}, when it is wired to real matches) read the frozen match sheet
 * as the line-up and nothing else about who plays:
 * <ul>
 *   <li>{@link #getPlayerId(int) slot i} (0..10, 0 = keeper) holds a {@link Player#getId() player id} of the club's
 *       squad, or {@code null} when the club plays a man short in that place;</li>
 *   <li>{@link #position(int) the place's position} is {@code getShape().slot(i)}, the same {@link Position} as slot i
 *       of the engine's {@code match.ecs.body.Shape} with the label {@code getShape().label()} (kick-off spots come
 *       from there); a man whose own {@link Player#getPosition()} differs plays out of position;</li>
 *   <li>{@link #getStyle()} is the club style (dribbling / combination) for the AI's intent weights;</li>
 *   <li>{@link #getCaptainId()} is one of the eleven (or {@code null} with nobody on the sheet);</li>
 *   <li>{@link #getTactic()} (TAC-01) is the tactic in force, never null: the shape and style above are derived from
 *       it, so every engine reads one source ({@code engine.tactics.TacticCompiler} compiles it for each engine).</li>
 * </ul>
 * The sheet holds ids only (no game objects), so it is plain state in the save (an optional field: saves without
 * it load, and the sheet is picked again).
 *
 * <p>SUB-01 (D73): the sheet also names a <b>bench</b> ({@link #getBench()}), men who are not in the eleven, sized at
 * kick-off by the era parameter {@code rules.substitutesNamed} of the match's date and competition and frozen with the
 * eleven. Every era with no named substitutes (all play before 1965) has an empty bench; old saves load with one.
 */
public class TeamSheet implements Serializable {

    private static final long serialVersionUID = 4471889361504217331L;

    /** The club whose sheet this is. */
    private Long clubId;
    private TeamShape shape = TeamShape.TWO_THREE_FIVE;
    private ClubStyle style = ClubStyle.COMBINATION;
    /** Player id per place, in slot order; {@code null} = empty. Always {@link TeamShape#SLOTS} entries. */
    private List<Long> playerIds = emptySlots();
    private Long captainId;
    /** MD-01c: the match whose orders to the captain the player confirmed on this sheet (null: none). */
    private Long ordersMatchId;
    /** MD-01c: what was ordered (shape, style, captain) when the orders were given; null: none given. */
    private TeamShape ordersShape;
    private ClubStyle ordersStyle;
    private Long ordersCaptainId;
    /** MATCH-02: the standing order for the change of ends (null: none, as {@link StandingOrder#NONE}). */
    private StandingOrder standingOrder;
    /** ORD-FOG: the order for a murky day (null: none, as {@link MurkOrder#CAPTAIN}). */
    private MurkOrder murkOrder;
    /** MATCH-05: the man the secretary names to take penalty kicks (optional; null: the best by attributes) */
    private Long penaltyTakerId;
    /** ER66-09: the secretary's shoot-out order (optional; null: the trainer's list) */
    private List<Long> shootoutTakerIds;
    /** TAC66-12: corner, free-kick and long-throw takers and a named man-marker (optional; null: none named) */
    private SetPieceTakers setPieceTakers;
    /** XI-ROTATE: the mode the eleven was last filled by (optional; null: Best XI, as an old save). */
    private SelectionMode selectionMode;
    /**
     * TAC-01: the tactic in force (a copy, frozen with the sheet); null = the plain tactic of the shape and style
     * fields ({@link Tactic#fromLegacy}), as every sheet before TAC-01. When set, shape and style follow it.
     */
    private Tactic tactic;
    /**
     * TAC-05: the captain's book (Plan / Chasing / Holding and the triggers); null = none written: the book the old
     * {@link #standingOrder} stands for ({@link CaptainsBook#fromStandingOrder}), empty for most sheets.
     */
    private CaptainsBook captainsBook;
    /**
     * SUB-01: the men named as substitutes, in order (optional; null = none, as every sheet before SUB-01 and every
     * era without named substitutes). Never holds a man of the eleven.
     */
    private List<Long> bench;
    /**
     * FIX-SHEET-AUTO: the eleven as the club's own selector (committee or trainer) last picked it: shape, places and
     * captain ({@link #pickKey()}); null = picked by hand (an old save too). While the sheet still matches it, nobody
     * has touched it and the selector picks again for every match; any change by hand makes it the player's pick.
     */
    private String autoPickKey;
    /**
     * SHEET-ECS (D31): the way of playing as the club's selector last gave it: the tactic (shape, settings, roles), the
     * captain's book and the named set-piece men ({@link #tacticKey()}); null = never given by the selector. While the
     * sheet still matches it the player has not touched how his side plays, and the trainer sets it as an AI club's.
     */
    private String autoTacticKey;

    public TeamSheet() {
    }

    public TeamSheet(Long clubId, TeamShape shape, ClubStyle style) {
        this.clubId = clubId;
        this.shape = shape != null ? shape : TeamShape.TWO_THREE_FIVE;
        this.style = style != null ? style : ClubStyle.COMBINATION;
    }

    private static List<Long> emptySlots() {
        List<Long> slots = new ArrayList<>(TeamShape.SLOTS);
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            slots.add(null);
        }
        return slots;
    }

    /** @return an independent copy (what a match freezes) */
    public TeamSheet copy() {
        TeamSheet c = new TeamSheet(clubId, getShape(), getStyle());
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            c.playerIds.set(i, getPlayerId(i));
        }
        c.captainId = captainId;
        c.ordersMatchId = ordersMatchId;
        c.ordersShape = ordersShape;
        c.ordersStyle = ordersStyle;
        c.ordersCaptainId = ordersCaptainId;
        c.standingOrder = standingOrder;
        c.murkOrder = murkOrder;
        c.penaltyTakerId = penaltyTakerId;
        c.shootoutTakerIds = shootoutTakerIds != null ? new ArrayList<>(shootoutTakerIds) : null;
        c.setPieceTakers = setPieceTakers != null ? setPieceTakers.copy() : null;
        c.selectionMode = selectionMode;
        c.tactic = tactic != null ? tactic.copy() : null;
        c.captainsBook = captainsBook != null ? captainsBook.copy() : null;
        c.bench = bench != null ? new ArrayList<>(bench) : null;
        c.autoPickKey = autoPickKey;
        c.autoTacticKey = autoTacticKey;
        return c;
    }

    // ------------------------------------------------------------------------------------------------- places

    /** @return the player id in place {@code slot} (0 = keeper), or null when the place is empty */
    public Long getPlayerId(int slot) {
        List<Long> ids = slotsList();
        return ids.get(slot);
    }

    /**
     * Puts {@code playerId} in place {@code slot}. A man already in another place swaps with the one who was here
     * (the editor's "move him there"); {@code null} empties the place (and clears the captaincy if it was his).
     */
    public void setPlayerId(int slot, Long playerId) {
        List<Long> ids = slotsList();
        Long previous = ids.get(slot);
        if (playerId == null) {
            ids.set(slot, null);
            if (previous != null && previous.equals(captainId)) {
                captainId = null;
            }
            return;
        }
        int other = slotOf(playerId);
        if (other == slot) {
            return;
        }
        if (bench != null && bench.remove(playerId) && bench.isEmpty()) {
            bench = null; // SUB-01: a man of the bench put in the eleven leaves the bench
        }
        if (other >= 0) {
            ids.set(other, previous);
        } else if (previous != null && previous.equals(captainId)) {
            captainId = null; // the captain left the side
        }
        ids.set(slot, playerId);
    }

    /** @return the place of {@code playerId}, or -1 when he is not on the sheet */
    public int slotOf(Long playerId) {
        if (playerId == null) {
            return -1;
        }
        List<Long> ids = slotsList();
        for (int i = 0; i < ids.size(); i++) {
            if (playerId.equals(ids.get(i))) {
                return i;
            }
        }
        return -1;
    }

    public boolean isSelected(Long playerId) {
        return slotOf(playerId) >= 0;
    }

    /** @return how many places have a man */
    public int selectedCount() {
        int n = 0;
        for (Long id : slotsList()) {
            if (id != null) {
                n++;
            }
        }
        return n;
    }

    /** @return the men on the sheet, in slot order (empty places left out) */
    public List<Long> selectedIds() {
        List<Long> out = new ArrayList<>();
        for (Long id : slotsList()) {
            if (id != null) {
                out.add(id);
            }
        }
        return out;
    }

    /** Empties every place and the captaincy (shape and style stay). */
    public void clearPlayers() {
        playerIds = emptySlots();
        captainId = null;
    }

    /** @return the position of place {@code slot} in this sheet's shape */
    public Position position(int slot) {
        return getShape().slot(slot);
    }

    /**
     * Changes the shape and moves each man to a place of the new shape: first one with the position he had, then one
     * in the same line, then any free place (he then plays out of position and the editor says so). Nobody is
     * dropped.
     */
    public void reshape(TeamShape newShape) {
        if (newShape == null || newShape == getShape()) {
            return;
        }
        TeamShape old = getShape();
        Long[] men = new Long[TeamShape.SLOTS];
        Position[] had = new Position[TeamShape.SLOTS];
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            men[i] = getPlayerId(i);
            had[i] = old.slot(i);
        }
        Long[] placed = new Long[TeamShape.SLOTS];
        boolean[] done = new boolean[TeamShape.SLOTS];
        for (int pass = 0; pass < 3; pass++) {
            for (int i = 0; i < TeamShape.SLOTS; i++) {
                if (men[i] == null || done[i]) {
                    continue;
                }
                for (int s = 0; s < TeamShape.SLOTS; s++) {
                    Position p = newShape.slot(s);
                    boolean fits = pass == 0 ? p == had[i] : pass == 1 ? p.getLine() == had[i].getLine() : true;
                    if (placed[s] == null && fits) {
                        placed[s] = men[i];
                        done[i] = true;
                        break;
                    }
                }
            }
        }
        List<Long> ids = emptySlots();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            ids.set(s, placed[s]);
        }
        playerIds = ids;
        setShape(newShape);
    }

    /** The stored list, repaired to exactly {@link TeamShape#SLOTS} entries (a damaged save). */
    private List<Long> slotsList() {
        if (playerIds == null || playerIds.size() != TeamShape.SLOTS) {
            List<Long> fixed = emptySlots();
            if (playerIds != null) {
                for (int i = 0; i < Math.min(playerIds.size(), TeamShape.SLOTS); i++) {
                    fixed.set(i, playerIds.get(i));
                }
            }
            playerIds = fixed;
        }
        return playerIds;
    }

    // ------------------------------------------------------------------------------------------------- bench

    /** SUB-01: the men named on the bench, in order, a copy; empty when none are named (never null). */
    public List<Long> getBench() {
        return bench != null ? new ArrayList<>(bench) : new ArrayList<>();
    }

    /**
     * SUB-01: names the bench: nulls, repeats and men of the eleven are left out; an empty list (or null) clears it.
     * The size is the caller's (the era's {@code rules.substitutesNamed}, applied at kick-off).
     */
    public void setBench(List<Long> ids) {
        List<Long> named = new ArrayList<>();
        if (ids != null) {
            for (Long id : ids) {
                if (id != null && !named.contains(id) && !isSelected(id)) {
                    named.add(id);
                }
            }
        }
        bench = named.isEmpty() ? null : named;
    }

    /** SUB-01: true when {@code playerId} is named on the bench. */
    public boolean isOnBench(Long playerId) {
        return playerId != null && bench != null && bench.contains(playerId);
    }

    /** SUB-01: how many men are named on the bench. */
    public int benchCount() {
        return bench != null ? bench.size() : 0;
    }

    // ------------------------------------------------------------------------------------------- the rest

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    /** The shape: the tactic's when the sheet has one (TAC-01), else the stored shape. */
    public TeamShape getShape() {
        if (tactic != null) {
            return tactic.getShape();
        }
        return shape != null ? shape : TeamShape.TWO_THREE_FIVE;
    }

    /** Sets the shape (and the tactic's) without moving anybody; the editor uses {@link #reshape(TeamShape)}. */
    public void setShape(TeamShape shape) {
        this.shape = shape;
        if (tactic != null && shape != null) {
            tactic.setShape(shape);
        }
    }

    /** The club style the old code paths read: the tactic's passing game (TAC-01) when set, else the stored style. */
    public ClubStyle getStyle() {
        if (tactic != null) {
            return tactic.legacyStyle();
        }
        return style != null ? style : ClubStyle.COMBINATION;
    }

    /** Sets the style; a tactic on the sheet takes the matching passing game ({@link Tactic#setLegacyStyle}). */
    public void setStyle(ClubStyle style) {
        this.style = style;
        if (tactic != null) {
            tactic.setLegacyStyle(style);
        }
    }

    /**
     * TAC-01: the tactic in force, never null: the sheet's own, or the plain tactic of its shape and style (a fresh
     * object, not stored; {@link Tactic#fromLegacy}) for a sheet that has none (every sheet before TAC-01).
     */
    public Tactic getTactic() {
        if (tactic != null) {
            return tactic;
        }
        return Tactic.fromLegacy(Tactic.DEFAULT_ID, getShape(), getStyle(), null);
    }

    /** TAC-01: true when the sheet carries its own tactic (false: it plays the plain one of its shape and style). */
    public boolean hasTactic() {
        return tactic != null;
    }

    /**
     * TAC-01: puts a copy of {@code t} in force: the men move to the new shape ({@link #reshape}), and the stored
     * shape and style follow it so old code paths keep reading the same; null takes the tactic off (the sheet plays
     * the plain tactic of its shape and style again).
     */
    public void applyTactic(Tactic t) {
        if (t == null) {
            tactic = null;
            return;
        }
        Tactic c = t.copy();
        tactic = null;
        reshape(c.getShape());
        tactic = c;
        shape = c.getShape();
        style = c.legacyStyle();
    }

    public Long getCaptainId() {
        return captainId;
    }

    /** The captain must be one of the eleven; anybody else is refused (the captaincy is left as it was). */
    public void setCaptainId(Long captainId) {
        if (captainId == null || isSelected(captainId)) {
            this.captainId = captainId;
        }
    }

    /** MD-01c: the match whose orders the player confirmed on this sheet, or null. */
    public Long getOrdersMatchId() {
        return ordersMatchId;
    }

    public void setOrdersMatchId(Long ordersMatchId) {
        this.ordersMatchId = ordersMatchId;
    }

    public TeamShape getOrdersShape() {
        return ordersShape;
    }

    public ClubStyle getOrdersStyle() {
        return ordersStyle;
    }

    public Long getOrdersCaptainId() {
        return ordersCaptainId;
    }

    /**
     * MATCH-02: the standing order for the change of ends, never null ({@link StandingOrder#NONE}: none). TAC-05: with
     * a book written, the standing order its half-time triggers amount to ({@link CaptainsBook#standingOrder}).
     */
    public StandingOrder getStandingOrder() {
        if (captainsBook != null) {
            return captainsBook.standingOrder();
        }
        return StandingOrder.orNone(standingOrder);
    }

    /** MATCH-02 / TAC-05: sets the standing order; with a book written, as the book's half-time trigger. */
    public void setStandingOrder(StandingOrder standingOrder) {
        if (captainsBook != null) {
            captainsBook.setStandingOrder(StandingOrder.orNone(standingOrder));
            return;
        }
        this.standingOrder = standingOrder;
    }

    /** ORD-FOG: the order for a murky day, never null ({@link MurkOrder#CAPTAIN}: left to the captain). */
    public MurkOrder getMurkOrder() {
        return MurkOrder.orCaptain(murkOrder);
    }

    /** ORD-FOG: sets the order for a murky day (null or {@link MurkOrder#CAPTAIN}: left to the captain, not stored). */
    public void setMurkOrder(MurkOrder order) {
        this.murkOrder = order == MurkOrder.CAPTAIN ? null : order;
    }

    /**
     * TAC-05: the captain's book, never null: the one written on this sheet, or (none written) the book of the old
     * standing order ({@link CaptainsBook#fromStandingOrder}), a fresh object that is not stored: read it, and write
     * through {@link #editCaptainsBook()}.
     */
    public CaptainsBook getCaptainsBook() {
        if (captainsBook != null) {
            return captainsBook;
        }
        return CaptainsBook.fromStandingOrder(getStandingOrder());
    }

    /** TAC-05: true when the sheet carries a book of its own (false: the old standing order's, maybe empty). */
    public boolean hasCaptainsBook() {
        return captainsBook != null;
    }

    /**
     * TAC-05: the book to write in, stored on the sheet: an old standing order migrates into it as its half-time
     * trigger (and the old field is cleared), so the order is never lost and never counted twice.
     */
    public CaptainsBook editCaptainsBook() {
        if (captainsBook == null) {
            captainsBook = CaptainsBook.fromStandingOrder(getStandingOrder());
            standingOrder = null;
        }
        return captainsBook;
    }

    /** TAC-05: puts a copy of {@code book} on the sheet (null: back to none, the old standing order cleared too). */
    public void setCaptainsBook(CaptainsBook book) {
        this.captainsBook = book != null ? book.copy() : null;
        if (book == null) {
            standingOrder = null;
        }
    }

    /**
     * MATCH-05: the man named to take penalty kicks, or null (the side's best by attributes takes them,
     * {@code PenaltyKicks.taker}); a man named who is not on the sheet on the day leaves it to the best too.
     */
    public Long getPenaltyTakerId() {
        return penaltyTakerId;
    }

    public void setPenaltyTakerId(Long penaltyTakerId) {
        this.penaltyTakerId = penaltyTakerId;
    }

    /**
     * TAC66-12: the named corner, free-kick and long-throw takers and man-marker, or null when none is named (the
     * side's best by attribute takes every dead ball, as before).
     */
    public SetPieceTakers getSetPieceTakers() {
        return setPieceTakers;
    }

    /** TAC66-12: puts a copy on the sheet; null or one naming nobody clears it (the save writes nothing new). */
    public void setSetPieceTakers(SetPieceTakers takers) {
        this.setPieceTakers = takers == null || takers.none() ? null : takers.copy();
    }

    /**
     * ER66-09: the order the secretary chose for a shoot-out's kicks (player ids; null or empty: the trainer's list,
     * {@code engine.cup.PenaltyShootout#trainerList}). A man not on the sheet on the day is skipped.
     */
    public List<Long> getShootoutTakerIds() {
        return shootoutTakerIds;
    }

    public void setShootoutTakerIds(List<Long> ids) {
        this.shootoutTakerIds = ids == null || ids.isEmpty() ? null : new ArrayList<>(ids);
    }

    /** XI-ROTATE: the mode the eleven was last filled by, never null ({@link SelectionMode#BEST_XI} by default). */
    public SelectionMode getSelectionMode() {
        return SelectionMode.orBest(selectionMode);
    }

    public void setSelectionMode(SelectionMode selectionMode) {
        this.selectionMode = selectionMode;
    }

    /** FIX-SHEET-AUTO: the selector (committee or trainer) picked this eleven as it stands now. */
    public void markSelectorPick() {
        this.autoPickKey = pickKey();
    }

    /** FIX-SHEET-AUTO: the player keeps this eleven as his own (a lock): the selector no longer picks again. */
    public void markPickedByHand() {
        this.autoPickKey = null;
    }

    /**
     * FIX-SHEET-AUTO: true while the eleven is still the selector's last pick (nobody changed its shape, places or
     * captain since): the club's selector picks again for the next match. False once the player changed it or kept it.
     */
    public boolean isSelectorPick() {
        return autoPickKey != null && autoPickKey.equals(pickKey());
    }

    /** SHEET-ECS: the selector set the way of playing as it stands now (tactic, captain's book, set-piece men). */
    public void markSelectorTactic() {
        this.autoTacticKey = tacticKey();
    }

    /**
     * SHEET-ECS (D31): true while the way of playing is still the selector's: the key it left matches, or (a sheet
     * from before SHEET-ECS) the selector still picks the eleven and nothing beyond the plain tactic of its shape was
     * ever chosen. False once the player changed the tactic, a role, the book or a set-piece man.
     */
    public boolean isSelectorTactic() {
        if (autoTacticKey != null) {
            return autoTacticKey.equals(tacticKey());
        }
        return isSelectorPick() && legacyTactic() && captainsBook == null && standingOrder == null
                && setPieceTakers == null;
    }

    /** SHEET-ECS: the sheet plays the plain tactic of its shape and style ({@link Tactic#fromLegacy}), nothing chosen. */
    private boolean legacyTactic() {
        if (tactic == null) {
            return true;
        }
        if (tactic.getId() != null && !Tactic.DEFAULT_ID.equals(tactic.getId())) {
            return false;
        }
        Tactic legacy = Tactic.fromLegacy(tactic.getId(), tactic.getShape(), getStyle(), tactic.getCreated());
        legacy.setName(tactic.getName());
        return tactic.equals(legacy);
    }

    /**
     * SHEET-ECS: takes the selector's whole pick {@code pick} (eleven, captain, tactic, captain's book, set-piece and
     * penalty men); what only the player sets (selection mode, orders, murk order, shoot-out list, bench) stays.
     */
    public void adoptSelectorPick(TeamSheet pick) {
        applyTactic(pick.getTactic());
        List<Long> ids = slotsList();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            ids.set(s, pick.getPlayerId(s));
        }
        captainId = pick.captainId;
        captainsBook = pick.captainsBook != null ? pick.captainsBook.copy() : null;
        setPieceTakers = pick.setPieceTakers != null ? pick.setPieceTakers.copy() : null;
        penaltyTakerId = pick.penaltyTakerId;
        if (bench != null) {
            bench.removeIf(this::isSelected);
        }
    }

    /** SHEET-ECS: the tactic, the captain's book and the set-piece men, as one string. */
    private String tacticKey() {
        return getTactic().getShape() + "|" + getTactic().hashCode() + "|" + getTactic().getRoles() + "|"
                + java.util.Objects.hashCode(captainsBook) + "|" + standingOrder + "|"
                + java.util.Objects.hashCode(setPieceTakers);
    }

    /** FIX-SHEET-AUTO: the shape, the man in each place and the captain, as one string. */
    private String pickKey() {
        return getShape().name() + slotsList() + captainId;
    }

    /** MD-01c: records the orders given for {@code matchId}: the sheet's shape, style and captain as they are now. */
    public void recordOrders(Long matchId) {
        this.ordersMatchId = matchId;
        this.ordersShape = getShape();
        this.ordersStyle = getStyle();
        this.ordersCaptainId = captainId;
    }

    /** @return the player ids in slot order (null = empty place), a copy */
    public List<Long> getPlayerIds() {
        return new ArrayList<>(slotsList());
    }

    @Override
    public String toString() {
        return getShape().label() + " " + getStyle() + " " + slotsList() + " captain " + captainId;
    }
}
