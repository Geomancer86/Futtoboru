package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * DEL-01d (docs/design/INBOX_DELEGATION.md §10 item 10, "trust drift"): how one delegate's past picks of one kind of
 * letter turned out, as his club's secretary has seen them. The newest outcomes are kept (codes of
 * {@code engine.inbox.DelegateTrust}, oldest first) and narrow or widen the secretary's view of the man's judging stars
 * for that kind. Owned by a club (any club's delegated letters are judged, D31). Optional on the save: a save without
 * any reads an empty list, so {@code SAVE_VERSION} stays (no bump).
 */
public class DelegateRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long clubId;
    /** the delegate: {@code p<personId>} for a named man (the trainer), else his office ({@code committee}) */
    private String delegate;
    /** the kind of letter: the rule id of {@code inbox/delegation.json} */
    private String ruleId;
    private List<String> recent = new ArrayList<>();

    public DelegateRecord() {
    }

    public DelegateRecord(Long clubId, String delegate, String ruleId) {
        this.clubId = clubId;
        this.delegate = delegate;
        this.ruleId = ruleId;
    }

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    public String getDelegate() {
        return delegate;
    }

    public void setDelegate(String delegate) {
        this.delegate = delegate;
    }

    public String getRuleId() {
        return ruleId;
    }

    public void setRuleId(String ruleId) {
        this.ruleId = ruleId;
    }

    /** @return the newest outcomes, oldest first (never null) */
    public List<String> getRecent() {
        if (recent == null) {
            recent = new ArrayList<>();
        }
        return recent;
    }

    public void setRecent(List<String> recent) {
        this.recent = recent;
    }
}
