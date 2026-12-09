package com.rndmodgames.futtoboru.data.recruitment;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * TRF-07 (D73, docs/design/TRANSFERS_ABROAD.md 5.5): one man lent by his club to another for the rest of a season, no
 * fee. While it runs he is in the borrower's squad (and team sheet) with his engagement, which the borrower pays; on
 * {@link #returnOn} he goes back. Saved in {@code SaveGame.loans} (optional; kept after the return, so a season's loans
 * are counted against {@code league.loansPerSeason}).
 */
public class Loan implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long player;
    /** the club that lent him (his own club) */
    private Long lender;
    /** the club he plays for while it runs */
    private Long borrower;
    /** the engagement season it counts against (ContractCalendar.seasonOf) */
    private int season;
    private LocalDateTime start;
    /** the day he goes back to his club: the season's end (the day the retained lists open) */
    private LocalDateTime returnOn;
    /** true once he is back */
    private boolean returned;

    public Loan() {
    }

    public Loan(Long id, Long player, Long lender, Long borrower, int season, LocalDateTime start,
            LocalDateTime returnOn) {
        this.id = id;
        this.player = player;
        this.lender = lender;
        this.borrower = borrower;
        this.season = season;
        this.start = start;
        this.returnOn = returnOn;
    }

    public Long getId() {
        return id;
    }

    public Long getPlayer() {
        return player;
    }

    public Long getLender() {
        return lender;
    }

    public Long getBorrower() {
        return borrower;
    }

    public int getSeason() {
        return season;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getReturnOn() {
        return returnOn;
    }

    public boolean isReturned() {
        return returned;
    }

    public void setReturned(boolean returned) {
        this.returned = returned;
    }
}
