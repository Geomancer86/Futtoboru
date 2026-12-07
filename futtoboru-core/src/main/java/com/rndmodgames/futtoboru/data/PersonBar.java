package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * TRF-03: one bar on a man, kept on the man ({@link Person#getBars()}): what kind of bar, which body laid it, from
 * when until when (an open end while it stands), and why. The SFA's bar on a Scot who went south as a professional
 * (SCOT-PRO) is the first kind; strike blacklists, outlaw bans and defector bans (TRF-14/15) add theirs.
 * Optional in saves (null lists read as none).
 */
public class PersonBar implements Serializable {

    private static final long serialVersionUID = 1L;

    /** kind: no club of the issuing body's country may engage him, and he is never capped by it */
    public static final String KIND_PROFESSIONAL = "professional";

    /** body: the Scottish Football Association */
    public static final String BODY_SFA = "sfa";

    /** reason: he went south and was paid to play in England while the SFA barred professionals */
    public static final String REASON_WENT_SOUTH = "went_south";

    /** TRF-15 kind: he may not play for any club anywhere while it stands (a defector's ban) */
    public static final String KIND_DEFECTOR = "defector";

    /** TRF-15 body: FIFA (its bar closes every country) */
    public static final String BODY_FIFA = "fifa";

    /** TRF-15 reason: he left a body that lets no man go (state football) without its leave */
    public static final String REASON_DEFECTED = "defected";

    /** TRF-14 kind: an outlaw (he went to a league outside FIFA): no club inside FIFA may engage him */
    public static final String KIND_OUTLAW = "outlaw";

    /** TRF-14 reason: he went to Colombia's El Dorado league outside FIFA */
    public static final String REASON_EL_DORADO = "el_dorado";

    private String kind;
    private String body;
    /** the day it was laid; null when not known (an old save's bar): in force from the start */
    private LocalDateTime from;
    /** the day it was lifted (exclusive); null while it stands */
    private LocalDateTime until;
    private String reason;

    public PersonBar() {
    }

    public PersonBar(String kind, String body, LocalDate from, LocalDate until, String reason) {
        this.kind = kind;
        this.body = body;
        this.from = from != null ? from.atStartOfDay() : null;
        this.until = until != null ? until.atStartOfDay() : null;
        this.reason = reason;
    }

    /** The SFA's bar on a Scot paid to play in England, laid on {@code day} (null when not known). */
    public static PersonBar sfa(LocalDate day) {
        return new PersonBar(KIND_PROFESSIONAL, BODY_SFA, day, null, REASON_WENT_SOUTH);
    }

    /** @return true when the bar stands on {@code day}: laid on or before it and not yet lifted (null day: ever laid) */
    public boolean inForce(LocalDate day) {
        if (day == null) {
            return until == null;
        }
        return (from == null || !from.toLocalDate().isAfter(day)) && (until == null || day.isBefore(until.toLocalDate()));
    }

    public boolean is(String kind, String body) {
        return kind != null && kind.equals(this.kind) && body != null && body.equals(this.body);
    }

    public String getKind() {
        return kind;
    }

    public String getBody() {
        return body;
    }

    public LocalDate getFrom() {
        return from != null ? from.toLocalDate() : null;
    }

    public LocalDate getUntil() {
        return until != null ? until.toLocalDate() : null;
    }

    /** Lifts the bar from {@code day} (an amnesty, the rule ending). */
    public void setUntil(LocalDate day) {
        this.until = day != null ? day.atStartOfDay() : null;
    }

    public String getReason() {
        return reason;
    }
}
