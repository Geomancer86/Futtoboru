package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * TAC-01 (Tactics Core): a named way of playing, chosen from the period option catalogue
 * ({@code gamedata/core/tactics/options.json}, read by {@code engine.tactics.TacticCatalogue}): a {@link TeamShape},
 * one step per catalogue setting ("passing" -> "longShort", "backs" -> "playUp"...) and at most one note per kind of
 * place ({@link Position} -> place-note id). A club keeps a library of them ({@link Club#getTactics()}); its team sheet
 * carries the one in force ({@link TeamSheet#getTactic()}), frozen with the sheet at kick-off.
 *
 * <p><b>Sparse.</b> Only the settings the secretary changed are stored: a setting missing from {@link #getSettings()}
 * plays the catalogue's default step, which is today's behaviour. So the default tactic is a 2-3-5 with no settings and
 * plays bit for bit as before TAC-01, and a catalogue that later adds a setting needs no save change.
 *
 * <p>Plain ids and strings only (no game objects): plain state in the save; maps are {@link TreeMap}s so the save text
 * keeps one order.
 */
public class Tactic implements Serializable {

    private static final long serialVersionUID = -3815542766220913861L;

    /** The id of the tactic a club starts with (and the one an old save's sheet becomes). */
    public static final String DEFAULT_ID = "default";

    /** The setting ids the model itself knows (the catalogue holds the rest). */
    public static final String PASSING = "passing";

    /** The passing steps that play the old {@link ClubStyle#DRIBBLING} (the others play combination). */
    /** The 1880s dribbling game's passing step (CAL-DRIFT: no AI club's game on the modern sheet). */
    public static final String DRIBBLING_STEP = "dribbling";
    private static final String LONG_RUSHES_STEP = "longRushes";

    private String id;
    /** The name the secretary gave; null = the default name ({@code tac_default_name}). */
    private String name;
    private TeamShape shape = TeamShape.TWO_THREE_FIVE;
    /** setting id -> step id; a setting not here plays the catalogue default. */
    private TreeMap<String, String> settings = new TreeMap<>();
    /** {@link Position#name()} -> place-note id (optional, one per kind of place). */
    private TreeMap<String, String> notes = new TreeMap<>();
    /**
     * TAC66-09 (D84): slot index of the shape ("3") -> role id of {@code tactics/roles.json}; sparse, optional (an old
     * save has none: every slot plays the shape's own duty). Roles sit on the tactic's slots, not on the man.
     */
    private TreeMap<String, String> roles = new TreeMap<>();
    /**
     * REV65-11: slot index of the shape ("3") -> the disc's offset from its spot, "depth,lateral" in hundredths of half
     * the length and half the width ("4,-10"); sparse, optional (an old save has none: every man stands on his spot).
     * Like the roles, the offset sits on the tactic's slot, not on the man.
     */
    private TreeMap<String, String> offsets = new TreeMap<>();
    /** When it was made (game date); optional. */
    private LocalDateTime created;

    public Tactic() {
    }

    public Tactic(String id, String name, TeamShape shape, LocalDateTime created) {
        this.id = id;
        this.name = name;
        this.shape = shape != null ? shape : TeamShape.TWO_THREE_FIVE;
        this.created = created;
    }

    /**
     * The tactic that plays exactly what a pre-TAC-01 sheet played: its shape and, for a dribbling side, the
     * "dribbling" passing game (combination is the catalogue default, so nothing is stored for it).
     */
    public static Tactic fromLegacy(String id, TeamShape shape, ClubStyle style, LocalDateTime created) {
        Tactic t = new Tactic(id, null, shape, created);
        if (style == ClubStyle.DRIBBLING) {
            t.settings.put(PASSING, DRIBBLING_STEP);
        }
        return t;
    }

    /** @return an independent copy */
    public Tactic copy() {
        Tactic c = new Tactic(id, name, getShape(), created);
        c.settings = new TreeMap<>(settingsMap());
        c.notes = new TreeMap<>(notesMap());
        c.roles = new TreeMap<>(rolesMap());
        c.offsets = new TreeMap<>(offsetsMap());
        return c;
    }

    /**
     * The {@link ClubStyle} the old code paths (the ECS brains, the instant style fit, the reports) read: dribbling
     * for "dribbling" and "longRushes", combination for every other passing game (and the default).
     */
    public ClubStyle legacyStyle() {
        String passing = getStep(PASSING);
        return DRIBBLING_STEP.equals(passing) || LONG_RUSHES_STEP.equals(passing) ? ClubStyle.DRIBBLING
                : ClubStyle.COMBINATION;
    }

    /**
     * Sets the passing game to the old style: "dribbling" for {@link ClubStyle#DRIBBLING}, the default (combination)
     * otherwise; a passing game that already plays that style is kept ("longShort" stays for combination).
     */
    public void setLegacyStyle(ClubStyle style) {
        if (style == null || legacyStyle() == style) {
            return;
        }
        setStep(PASSING, style == ClubStyle.DRIBBLING ? DRIBBLING_STEP : null);
    }

    /** @return the step chosen for {@code setting}, or null when it plays the catalogue default */
    public String getStep(String setting) {
        return settingsMap().get(setting);
    }

    /** Chooses {@code step} for {@code setting}; null goes back to the catalogue default. */
    public void setStep(String setting, String step) {
        if (setting == null) {
            return;
        }
        if (step == null) {
            settingsMap().remove(setting);
        } else {
            settingsMap().put(setting, step);
        }
    }

    /** @return the chosen steps (setting id -> step id), read-only, in id order */
    public Map<String, String> getSettings() {
        return Collections.unmodifiableMap(settingsMap());
    }

    /** @return the note for places of this position, or null */
    public String getNote(Position position) {
        return position == null ? null : notesMap().get(position.name());
    }

    /** Sets the note for places of {@code position}; null clears it. */
    public void setNote(Position position, String noteId) {
        if (position == null) {
            return;
        }
        if (noteId == null) {
            notesMap().remove(position.name());
        } else {
            notesMap().put(position.name(), noteId);
        }
    }

    /** @return the place notes (position name -> note id), read-only, in name order */
    public Map<String, String> getNotes() {
        return Collections.unmodifiableMap(notesMap());
    }

    /** TAC66-09: the role set on slot {@code slot} of the shape, or null (the shape's own duty). */
    public String getRole(int slot) {
        return rolesMap().get(Integer.toString(slot));
    }

    /** TAC66-09: sets the role of slot {@code slot}; null goes back to the shape's own duty. */
    public void setRole(int slot, String roleId) {
        if (slot < 0 || slot >= TeamShape.SLOTS) {
            return;
        }
        if (roleId == null) {
            rolesMap().remove(Integer.toString(slot));
        } else {
            rolesMap().put(Integer.toString(slot), roleId);
        }
    }

    /** TAC66-09: the roles set (slot index as text -> role id), read-only. */
    public Map<String, String> getRoles() {
        return Collections.unmodifiableMap(rolesMap());
    }

    /** REV65-11: the offset of slot {@code slot}'s disc toward the goal attacked, a share of half the length (0: none). */
    public double offsetDepth(int slot) {
        return offsetPart(slot, 0);
    }

    /** REV65-11: the offset of slot {@code slot}'s disc to the left (attacking), a share of half the width (0: none). */
    public double offsetLateral(int slot) {
        return offsetPart(slot, 1);
    }

    /** REV65-11: true when slot {@code slot}'s disc stands off its spot. */
    public boolean hasOffset(int slot) {
        return offsetsMap().containsKey(Integer.toString(slot));
    }

    /** REV65-11: true when some disc stands off its spot. */
    public boolean hasOffsets() {
        return !offsetsMap().isEmpty();
    }

    /**
     * REV65-11: moves slot {@code slot}'s disc off its spot, kept in hundredths (the caller clamps it to the bounds);
     * both 0 puts him back on his spot (nothing stored).
     */
    public void setOffset(int slot, double depth, double lateral) {
        if (slot < 0 || slot >= TeamShape.SLOTS) {
            return;
        }
        long d = Math.round(depth * 100);
        long l = Math.round(lateral * 100);
        if (d == 0 && l == 0) {
            offsetsMap().remove(Integer.toString(slot));
        } else {
            offsetsMap().put(Integer.toString(slot), d + "," + l);
        }
    }

    /** REV65-11: the offsets set (slot index as text -> "depth,lateral" in hundredths), read-only. */
    public Map<String, String> getOffsets() {
        return Collections.unmodifiableMap(offsetsMap());
    }

    private double offsetPart(int slot, int part) {
        String v = offsetsMap().get(Integer.toString(slot));
        if (v == null) {
            return 0;
        }
        String[] parts = v.split(",");
        try {
            return parts.length == 2 ? Integer.parseInt(parts[part].trim()) / 100.0 : 0;
        } catch (NumberFormatException e) {
            return 0; // a damaged save: he stands on his spot
        }
    }

    /** True when nothing but the shape is chosen (every setting plays its default, no notes, no roles, no offsets). */
    public boolean isPlain() {
        return settingsMap().isEmpty() && notesMap().isEmpty() && rolesMap().isEmpty() && offsetsMap().isEmpty();
    }

    private TreeMap<String, String> offsetsMap() {
        if (offsets == null) {
            offsets = new TreeMap<>();
        }
        return offsets;
    }

    private TreeMap<String, String> rolesMap() {
        if (roles == null) {
            roles = new TreeMap<>();
        }
        return roles;
    }

    private TreeMap<String, String> settingsMap() {
        if (settings == null) {
            settings = new TreeMap<>();
        }
        return settings;
    }

    private TreeMap<String, String> notesMap() {
        if (notes == null) {
            notes = new TreeMap<>();
        }
        return notes;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public TeamShape getShape() {
        return shape != null ? shape : TeamShape.TWO_THREE_FIVE;
    }

    public void setShape(TeamShape shape) {
        TeamShape old = getShape();
        this.shape = shape;
        // TAC66-09: a slot whose line changed with the shape loses its role (an edit, no load step)
        for (String key : new java.util.ArrayList<>(rolesMap().keySet())) {
            int slot = Integer.parseInt(key);
            if (old.slot(slot).getLine() != getShape().slot(slot).getLine()) {
                rolesMap().remove(key);
            }
        }
        // REV65-11: a disc moved off its spot goes back to it when the shape changes (the spots differ)
        if (old != getShape()) {
            offsetsMap().clear();
        }
    }

    public LocalDateTime getCreated() {
        return created;
    }

    public void setCreated(LocalDateTime created) {
        this.created = created;
    }

    /** Same id, name, shape, settings, notes and date. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Tactic t)) {
            return false;
        }
        return Objects.equals(id, t.id) && Objects.equals(name, t.name) && getShape() == t.getShape()
                && settingsMap().equals(t.settingsMap()) && notesMap().equals(t.notesMap())
                && rolesMap().equals(t.rolesMap()) && offsetsMap().equals(t.offsetsMap())
                && Objects.equals(created, t.created);
    }

    @Override
    public int hashCode() {
        int h = Objects.hash(id, name, getShape(), settingsMap(), notesMap(), created);
        h = rolesMap().isEmpty() ? h : 31 * h + rolesMap().hashCode(); // TAC66-09: no roles hashes as before
        return offsetsMap().isEmpty() ? h : 31 * h + offsetsMap().hashCode(); // REV65-11: likewise
    }

    @Override
    public String toString() {
        return "Tactic " + id + " " + getShape().label() + " " + settingsMap() + " notes " + notesMap();
    }
}
