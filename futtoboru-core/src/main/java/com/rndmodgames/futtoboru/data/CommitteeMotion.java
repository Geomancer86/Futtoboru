package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * COM-01: one motion a secretary put to his committee (the minute book of {@link ClubCommittee#getMotions()}): what
 * he asked, the day, how each man voted by name, and whether it was carried. Saved with the committee (optional).
 */
public class CommitteeMotion implements Serializable {

    private static final long serialVersionUID = 1L;

    /** A wider wage band. */
    public static final String WAGE_BAND = "wage_band";
    /** MEANS-01: more for wages this season (a share of the means, carried on the overdraft facility). */
    public static final String WAGE_MEANS = "wage_means";
    /** Money for an advert in the papers. */
    public static final String ADVERT = "advert";
    /** Money for a week away before a cup tie. */
    public static final String WEEK_AWAY = "week_away";
    /** PRESS-01: a change of the admission price (a penny or two on the gate). */
    public static final String ADMISSION = "admission_price";
    /** PRESS-01: a rise in the trainer's wage. */
    public static final String TRAINER_WAGE = "trainer_wage";
    /** PRESS-01: a friendly against a famous side, the visitors' guarantee paid. */
    public static final String FAMOUS_FRIENDLY = "famous_friendly";
    /** DIS-03: a stricter scale of fines in the club's rule book. */
    public static final String RULES_STRICTER = "rules_stricter";
    /** DIS-03: a softer scale of fines in the club's rule book. */
    public static final String RULES_SOFTER = "rules_softer";
    /** DEPTH-PRESS: a committee man moves to give the trainer notice. */
    public static final String SACK_TRAINER = "sack_trainer";
    /** DEPTH-PRESS: a committee man moves a friendly abroad at the season's end. */
    public static final String FRIENDLY_ABROAD = "friendly_abroad";
    /** DEPTH-PRESS: a committee man moves to ban drink in the pavilion. */
    public static final String BAN_DRINK = "ban_drink";

    private String kind;
    private LocalDateTime putOn;
    private Integer seasonYear;
    private Boolean passed;
    private Integer costPence;
    private List<MemberVote> votes = new ArrayList<>();
    /** TR-4b: for a booking vote, the week's data id (null for the monthly motions and in older saves). */
    private String detail;
    /** TR-4b: for a booking vote, the cup tie it prepares for. */
    private Long matchId;
    /** DEPTH-PRESS: tabled by the committee itself (not put by the secretary); null in older saves. */
    private Boolean tabled;
    /** DEPTH-PRESS: the secretary's stance on a tabled motion (TabledMotions.Stance name), null until taken. */
    private String stance;
    /** DEPTH-PRESS: the tabled motion was voted in its amended (smaller) form. */
    private Boolean amended;
    /** DEPTH-PRESS: the day a tabled motion's letter must be answered by, and the letter's id. */
    private LocalDateTime replyBy;
    private Long letterId;

    public CommitteeMotion() {
    }

    public boolean isTabled() {
        return Boolean.TRUE.equals(tabled);
    }

    public void setTabled(Boolean tabled) {
        this.tabled = tabled;
    }

    public String getStance() {
        return stance;
    }

    public void setStance(String stance) {
        this.stance = stance;
    }

    public boolean isAmended() {
        return Boolean.TRUE.equals(amended);
    }

    public void setAmended(Boolean amended) {
        this.amended = amended;
    }

    public LocalDateTime getReplyBy() {
        return replyBy;
    }

    public void setReplyBy(LocalDateTime replyBy) {
        this.replyBy = replyBy;
    }

    public Long getLetterId() {
        return letterId;
    }

    public void setLetterId(Long letterId) {
        this.letterId = letterId;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public LocalDateTime getPutOn() {
        return putOn;
    }

    public void setPutOn(LocalDateTime putOn) {
        this.putOn = putOn;
    }

    public Integer getSeasonYear() {
        return seasonYear;
    }

    public void setSeasonYear(Integer seasonYear) {
        this.seasonYear = seasonYear;
    }

    public boolean isPassed() {
        return Boolean.TRUE.equals(passed);
    }

    public void setPassed(Boolean passed) {
        this.passed = passed;
    }

    public int getCostPence() {
        return costPence != null ? costPence : 0;
    }

    public void setCostPence(Integer costPence) {
        this.costPence = costPence;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    /** @return true for a vote on a booking (not the one motion a month) */
    public boolean isBooking() {
        return detail != null;
    }

    public List<MemberVote> getVotes() {
        if (votes == null) {
            votes = new ArrayList<>();
        }
        return votes;
    }

    public void setVotes(List<MemberVote> votes) {
        this.votes = votes;
    }

    /** One member's vote, by name, with the reason he gave (a bundle key). */
    public static class MemberVote implements Serializable {

        private static final long serialVersionUID = 1L;

        private String name;
        private String role;
        private Boolean yes;
        private String reason;

        public MemberVote() {
        }

        public MemberVote(String name, String role, boolean yes, String reason) {
            this.name = name;
            this.role = role;
            this.yes = yes;
            this.reason = reason;
        }

        public String getName() {
            return name;
        }

        public String getRole() {
            return role;
        }

        public boolean isYes() {
            return Boolean.TRUE.equals(yes);
        }

        public String getReason() {
            return reason;
        }
    }
}
