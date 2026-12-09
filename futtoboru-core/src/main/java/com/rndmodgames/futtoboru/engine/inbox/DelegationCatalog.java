package com.rndmodgames.futtoboru.engine.inbox;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * DELEG-01 (docs/design/INBOX_DELEGATION.md §4, §8): the data-driven rules of who may be delegated what. Reads the
 * {@code inbox/delegation.json} records ({@code delegation_rule}, all {@code placeholder}, D30): per category or
 * {@code messageType}, the roles that may answer it ({@code eligible}), the AI clubs' default role, and whether it is
 * delegable at all. The player is the secretary, so a role is only ever {@code trainer} or {@code committee}
 * (never {@code secretary} = himself; "the committee" is his deputy, §4).
 *
 * <p>December slice: only the two rules whose star-scorer already exists (Recruitment, Friendly invitations).
 */
public final class DelegationCatalog {

    private DelegationCatalog() {
    }

    /** @return the rule that covers this letter (message-type over category), or null when none */
    public static DataRecord ruleFor(Message letter) {
        if (letter == null) {
            return null;
        }
        List<DataRecord> rules = rules();
        // message-type first (more specific), then category
        for (DataRecord r : rules) {
            if (DelegationPolicy.SCOPE_MESSAGE_TYPE.equals(r.str("scope"))
                    && r.str("key") != null && r.str("key").equals(letter.getMessageType())) {
                return r;
            }
        }
        if (letter.getCategory() != null) {
            for (DataRecord r : rules) {
                if (DelegationPolicy.SCOPE_CATEGORY.equals(r.str("scope"))
                        && letter.getCategory().name().equals(r.str("key"))) {
                    return r;
                }
            }
        }
        return null;
    }

    /** @return true when a letter of this kind may be handed to a trusted man */
    public static boolean isDelegable(Message letter) {
        DataRecord r = ruleFor(letter);
        return r != null && Boolean.TRUE.equals(r.bool("delegable", false));
    }

    /** @return the roles that may be delegated this letter ({@code trainer}, {@code committee}); empty when none */
    public static List<String> eligibleRoles(Message letter) {
        DataRecord r = ruleFor(letter);
        return r != null ? r.strs("eligible") : new ArrayList<>();
    }

    /** @return the AI clubs' default delegate role for this letter, or null */
    public static String defaultRole(Message letter) {
        DataRecord r = ruleFor(letter);
        return r != null ? r.str("default") : null;
    }

    /**
     * DEL-01a: a scorer's weight from its rule's {@code weights} object ({@code placeholder}, D30), or {@code def}
     * when the data has no such rule or weight.
     */
    public static double weight(String ruleId, String name, double def) {
        for (DataRecord r : rules()) {
            if (ruleId.equals(idOf(r)) && r.has("weights")) {
                com.badlogic.gdx.utils.JsonValue w = r.raw("weights");
                return w != null && w.has(name) ? w.getDouble(name) : def;
            }
        }
        return def;
    }

    /**
     * DEL-01c: a rule's id ({@code recruitment}, {@code discipline}...). The {@code delegation_rule} kind has no data
     * ids in {@link GameData} ({@link DataRecord#id()} is null for it), so the id is read as a plain field. This also
     * fixes {@link #weight}, which matched on {@code id()} and so always fell back to its defaults (the same values as
     * the data today, so no result moves).
     */
    public static String idOf(DataRecord rule) {
        return rule == null ? null : rule.str("id");
    }

    /** @return every delegation rule (recruitment, friendlies, discipline, supporters' petitions), in load order */
    public static List<DataRecord> rules() {
        GameData data = DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getGameData() : null;
        if (data == null) {
            return new ArrayList<>();
        }
        return data.records("delegation_rule", null);
    }
}
