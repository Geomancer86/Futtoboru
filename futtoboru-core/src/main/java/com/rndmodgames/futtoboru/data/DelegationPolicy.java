package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * DELEG-01 (docs/design/INBOX_DELEGATION.md §6.1): a standing instruction, one per rule, that a trusted man answers
 * every future letter of a kind the day it arrives. Owned by a club so AI clubs carry theirs too (D31). Optional on
 * the save: a save without any reads an empty list, so {@code SAVE_VERSION} stays 3 (no bump).
 *
 * <p>The delegate is named either by {@code role} ("trainer"/"committee", resolved to a live observer at answer time)
 * or by {@code personId} (a named man; if he has left, the policy falls back to the role or lapses). The scope is
 * {@code category} (a {@link MessageCategory} name) or {@code messageType} (a specific {@code Message.messageType});
 * the most specific enabled policy wins (message-type over category).
 */
public class DelegationPolicy implements Serializable {

    private static final long serialVersionUID = 1L;

    /** scope values */
    public static final String SCOPE_CATEGORY = "category";
    public static final String SCOPE_MESSAGE_TYPE = "messageType";

    /** role values (never "secretary": that is the player himself) */
    public static final String ROLE_TRAINER = "trainer";
    public static final String ROLE_COMMITTEE = "committee";

    private Long clubId;
    private String scope;
    private String key;
    private String role;
    private Long personId;
    private Boolean enabled;
    private LocalDateTime since;
    /** DESK-PRESET: true when the New Career desk preset wrote this rule (it leaves URGENT letters to the player) */
    private Boolean preset;

    public DelegationPolicy() {
    }

    public DelegationPolicy(Long clubId, String scope, String key, String role, Long personId, LocalDateTime since) {
        this.clubId = clubId;
        this.scope = scope;
        this.key = key;
        this.role = role;
        this.personId = personId;
        this.enabled = true;
        this.since = since;
    }

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    /** @return {@link #SCOPE_CATEGORY} or {@link #SCOPE_MESSAGE_TYPE} */
    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    /** @return the {@link MessageCategory} name or the {@code messageType} this rule covers */
    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    /** @return {@link #ROLE_TRAINER} or {@link #ROLE_COMMITTEE} when the delegate is a role, else null */
    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    /** @return the delegate's person id when a named man was chosen, else null */
    public Long getPersonId() {
        return personId;
    }

    public void setPersonId(Long personId) {
        this.personId = personId;
    }

    public boolean isEnabled() {
        return Boolean.TRUE.equals(enabled);
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public LocalDateTime getSince() {
        return since;
    }

    public void setSince(LocalDateTime since) {
        this.since = since;
    }

    /** DESK-PRESET: true when the New Career desk preset wrote this rule, not the player by hand */
    public boolean isPreset() {
        return Boolean.TRUE.equals(preset);
    }

    public Boolean getPreset() {
        return preset;
    }

    public void setPreset(Boolean preset) {
        this.preset = preset;
    }

    /** @return true when this rule is more specific than {@code other} (a message-type rule beats a category rule) */
    public boolean moreSpecificThan(DelegationPolicy other) {
        return SCOPE_MESSAGE_TYPE.equals(scope) && other != null && SCOPE_CATEGORY.equals(other.scope);
    }

    @Override
    public String toString() {
        return "DelegationPolicy[" + clubId + " " + scope + ":" + key + " -> "
                + (personId != null ? "person " + personId : "role " + role) + (isEnabled() ? "" : " (off)") + "]";
    }
}
