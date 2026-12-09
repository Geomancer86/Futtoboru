package com.rndmodgames.futtoboru.engine.inbox;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;

/**
 * DESK-PRESET (D57 Q-G2): who answers which desk from the first day, chosen at New Career. A preset is only a set of
 * DEL-01 standing policies ({@link InboxDelegate#setPolicy}) written for the player's club at the start, keyed by the
 * stable {@code delegation_rule} ids of {@code inbox/delegation.json}; no new lever. The player takes any desk back
 * later where DEL-01 allows it (the Responsibilities card, the inbox's delegation controls), and every letter a
 * delegate answers keeps its stamp and "why" line. A preset policy never takes an URGENT letter
 * ({@link #keepsForSecretary}).
 *
 * <ul>
 * <li>{@link #SECRETARY} (default): the minor desks (trial letters, friendly invitations, supporters' petitions) go to a
 * committee man; the player keeps the team sheet, signings and terms, money, the committee and the annual meeting.</li>
 * <li>{@link #EVERY_LETTER}: nothing is handed on (the behaviour before the preset).</li>
 * <li>{@link #FOOTBALL}: the trainer reads the trial letters and the committee runs the club's business (friendlies,
 * petitions, discipline, the trainer's post, and QOL-DESK: the committee's tabled motions, the reporter's letters and
 * the League committee's questions); the player keeps his men's terms and the eleven.</li>
 * </ul>
 */
public enum DeskPreset {

    SECRETARY("secretary", Map.of(
            "recruitment", DelegationPolicy.ROLE_COMMITTEE,
            "friendly-invitation", DelegationPolicy.ROLE_COMMITTEE,
            "supporters-petition", DelegationPolicy.ROLE_COMMITTEE)),
    EVERY_LETTER("every", Map.of()),
    FOOTBALL("football", Map.of(
            "recruitment", DelegationPolicy.ROLE_TRAINER,
            "friendly-invitation", DelegationPolicy.ROLE_COMMITTEE,
            "supporters-petition", DelegationPolicy.ROLE_COMMITTEE,
            "discipline", DelegationPolicy.ROLE_COMMITTEE,
            "trainer-applicants", DelegationPolicy.ROLE_COMMITTEE,
            "tabled-motion", DelegationPolicy.ROLE_COMMITTEE,
            "press-reporter", DelegationPolicy.ROLE_COMMITTEE,
            "committee-question", DelegationPolicy.ROLE_COMMITTEE)),
    /**
     * POL-18: the manager's desk of a club on the manager rung: the clerical letters go to the post that would hold
     * them (the committee man, the trainer); the manager keeps discipline, his men's requests, injuries, the eleven
     * and the committee's own business.
     */
    MANAGER("manager", Map.of(
            "recruitment", DelegationPolicy.ROLE_TRAINER,
            "friendly-invitation", DelegationPolicy.ROLE_COMMITTEE,
            "supporters-petition", DelegationPolicy.ROLE_COMMITTEE,
            "trainer-applicants", DelegationPolicy.ROLE_COMMITTEE,
            "press-reporter", DelegationPolicy.ROLE_COMMITTEE,
            "committee-question", DelegationPolicy.ROLE_COMMITTEE));

    /** the desk preset of a new career (D57 Q-G2) */
    public static final DeskPreset DEFAULT = SECRETARY;

    /**
     * POL-18: the preset a career starts on when nobody picked one: the manager's desk for a club on the manager rung
     * ({@code ClubRoles.MANAGER}, the club's latched rung, no era literal), else the default.
     */
    public static DeskPreset forRung(String rung) {
        return com.rndmodgames.futtoboru.engine.club.ClubRoles.MANAGER.equals(rung) ? MANAGER : DEFAULT;
    }

    /**
     * FIX-DEV7: the presets New Career offers for a start on {@code rung}: the manager's desk only to a club on the
     * manager rung (no manager's post, and no such word, in a secretary's career of 1888).
     */
    public static java.util.List<DeskPreset> offered(String rung) {
        java.util.List<DeskPreset> out = new java.util.ArrayList<>();
        for (DeskPreset p : values()) {
            if (p != MANAGER || forRung(rung) == MANAGER) {
                out.add(p);
            }
        }
        return out;
    }

    /** the key of the chosen preset in {@link SaveGame#getWorld()} */
    public static final String WORLD_KEY = "deskPreset";

    private final String id;
    private final Map<String, String> delegated;

    DeskPreset(String id, Map<String, String> delegated) {
        this.id = id;
        this.delegated = delegated;
    }

    /** the stable id kept in the save */
    public String id() {
        return id;
    }

    /** @return the {@code delegation_rule} id to the role ({@code trainer}/{@code committee}) it is handed to */
    public Map<String, String> delegated() {
        return Collections.unmodifiableMap(delegated);
    }

    /** the language key naming the preset */
    public String labelKey() {
        return "newcareer_desk_" + id;
    }

    /** the language key of its one-line "why" */
    public String whyKey() {
        return "newcareer_desk_" + id + "_why";
    }

    /** {@code value} as a preset; anything unknown (or nothing) is the default */
    public static DeskPreset parse(String value) {
        if (value != null) {
            String v = value.trim().toLowerCase(Locale.ROOT);
            for (DeskPreset p : values()) {
                if (p.id.equals(v)) {
                    return p;
                }
            }
        }
        return DEFAULT;
    }

    /** @return the game's desk preset, or null for a save from before the preset */
    public static DeskPreset of(SaveGame game) {
        String id = game != null && game.getWorld() != null ? game.getWorld().get(WORLD_KEY) : null;
        return id == null ? null : parse(id);
    }

    /**
     * Writes the preset's standing policies for {@code club} (each replacing any policy on that desk) and records the
     * preset in the world. A rule missing from the data, not delegable, or not open to the role is skipped. Rules are
     * written in data order, so the policy list is the same every time.
     *
     * @return how many desks were handed on
     */
    public int apply(SaveGame game, Club club, LocalDateTime now) {
        if (game == null) {
            return 0;
        }
        game.getWorld().put(WORLD_KEY, id);
        if (club == null || club.getId() == null) {
            return 0;
        }
        Map<String, DataRecord> rules = new LinkedHashMap<>();
        for (DataRecord r : DelegationCatalog.rules()) {
            String rid = DelegationCatalog.idOf(r);
            if (rid != null) {
                rules.putIfAbsent(rid, r);
            }
        }
        int handed = 0;
        for (Map.Entry<String, DataRecord> e : rules.entrySet()) {
            String role = delegated.get(e.getKey());
            DataRecord r = e.getValue();
            if (role == null || !Boolean.TRUE.equals(r.bool("delegable", false)) || !r.strs("eligible").contains(role)) {
                continue;
            }
            String scope = r.str("scope");
            String key = r.str("key");
            InboxDelegate.clearPolicy(game, club, scope, key);
            DelegationPolicy p = new DelegationPolicy(club.getId(), scope, key, role, null, now);
            p.setPreset(true);
            game.getDelegationPolicies().add(p);
            handed++;
        }
        return handed;
    }

    /**
     * @return true when a letter a preset policy covers still stays with the secretary: anything URGENT is his (a
     *         policy he set by hand is his own call and takes it anyway)
     */
    public static boolean keepsForSecretary(DelegationPolicy policy, Message letter) {
        return policy != null && policy.isPreset() && letter != null
                && letter.getPriority() == MessagePriority.URGENT;
    }
}
