package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * GATE-01: the admission a club chose for each kind of match it plays at home, in pence (one of the steps of
 * {@code economy.json}). A kind never chosen is null: the club then charges its standing's data price. Saved on
 * {@link Club#getAdmissionChoice()}; null on the club for older saves and for AI clubs this season.
 */
public class AdmissionChoice implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer league;
    private Integer cup;
    private Integer friendly;
    /** GATE-02: a Cup tie or holiday charges a step dearer (null: the default, yes; false: the same price). */
    private Boolean occasionStep;
    /** GATE-02: why an AI club last moved each price (a bundle key, {@code gate_why_*}); null before any move. */
    private String leagueWhy;
    private String cupWhy;
    private String friendlyWhy;
    /** GATE-02: the season tickets sold at the annual meeting's price: the season they hold for, how many, at what pence. */
    private Integer ticketSeason;
    private Integer ticketHolders;
    private Integer ticketPence;
    /** CHARITY-01: whether the holders of {@link #ticketSeason} are also admitted to home cup / friendly matches (era flags at the sale). */
    private Boolean ticketsCup;
    private Boolean ticketsFriendly;
    /** DEPTH-TICKETS: the summer sale: how many are expected to buy, the day it opened (epoch day), the weeks sold. */
    private Integer ticketTarget;
    private Long ticketSaleOpened;
    private Integer ticketSaleWeeks;
    /** DEPTH-TICKETS: the perks the holders bought: a seat in the stand, admission to the charity-cup ties. */
    private Boolean ticketsStand;
    private Boolean ticketsCharity;
    /** PRICE-AI: the goal the committee prices home gates for when it is handed the gate ({@code fill_ground}/{@code best_gate}); null = none chosen. */
    private String pricingGoal;

    public AdmissionChoice() {
    }

    /** The chosen pence for {@code matchType} ({@link Match#LEAGUE_MATCH}, ...), or null when none was chosen. */
    public Integer get(Integer matchType) {
        if (matchType != null && matchType == Match.LEAGUE_MATCH) {
            return league;
        }
        if (matchType != null && matchType == Match.CUP_MATCH) {
            return cup;
        }
        return friendly;
    }

    public void set(Integer matchType, Integer pence) {
        if (matchType != null && matchType == Match.LEAGUE_MATCH) {
            league = pence;
        } else if (matchType != null && matchType == Match.CUP_MATCH) {
            cup = pence;
        } else {
            friendly = pence;
        }
    }

    /** GATE-02: does a Cup tie or holiday charge a step dearer? Yes unless the club said no. */
    public boolean isOccasionStep() {
        return !Boolean.FALSE.equals(occasionStep);
    }

    public void setOccasionStep(boolean on) {
        occasionStep = on ? null : Boolean.FALSE;
    }

    /** GATE-02: the bundle key of why an AI club last moved its price for {@code matchType}, or null. */
    public String getWhy(Integer matchType) {
        if (matchType != null && matchType == Match.LEAGUE_MATCH) {
            return leagueWhy;
        }
        if (matchType != null && matchType == Match.CUP_MATCH) {
            return cupWhy;
        }
        return friendlyWhy;
    }

    public void setWhy(Integer matchType, String why) {
        if (matchType != null && matchType == Match.LEAGUE_MATCH) {
            leagueWhy = why;
        } else if (matchType != null && matchType == Match.CUP_MATCH) {
            cupWhy = why;
        } else {
            friendlyWhy = why;
        }
    }

    public Integer getTicketSeason() {
        return ticketSeason;
    }

    public int getTicketHolders() {
        return ticketHolders != null ? ticketHolders : 0;
    }

    public Integer getTicketPence() {
        return ticketPence;
    }

    /** GATE-02: the season tickets booked for {@code season} (the season's start year). */
    public void setTickets(Integer season, int holders, Integer pence) {
        this.ticketSeason = season;
        this.ticketHolders = holders;
        this.ticketPence = pence;
    }

    public boolean isTicketsCup() {
        return Boolean.TRUE.equals(ticketsCup);
    }

    public boolean isTicketsFriendly() {
        return Boolean.TRUE.equals(ticketsFriendly);
    }

    public Integer getTicketTarget() {
        return ticketTarget;
    }

    public Long getTicketSaleOpened() {
        return ticketSaleOpened;
    }

    public int getTicketSaleWeeks() {
        return ticketSaleWeeks != null ? ticketSaleWeeks : 0;
    }

    /** DEPTH-TICKETS: opens the summer sale: {@code target} expected buyers from the epoch day {@code opened}. */
    public void openSale(Integer target, Long opened) {
        this.ticketTarget = target;
        this.ticketSaleOpened = opened;
        this.ticketSaleWeeks = 0;
    }

    /** DEPTH-TICKETS: one more week of the sale, {@code sold} more holders. */
    public void sellWeek(int sold) {
        this.ticketHolders = getTicketHolders() + Math.max(0, sold);
        this.ticketSaleWeeks = getTicketSaleWeeks() + 1;
    }

    public boolean isTicketsStand() {
        return Boolean.TRUE.equals(ticketsStand);
    }

    public boolean isTicketsCharity() {
        return Boolean.TRUE.equals(ticketsCharity);
    }

    /** DEPTH-TICKETS: the perks of the season's tickets. */
    public void setTicketPerks(boolean stand, boolean charity) {
        this.ticketsStand = stand;
        this.ticketsCharity = charity;
    }

    /** CHARITY-01: the matches besides the League's the booked tickets admit their holders to. */
    public void setTicketAdmits(boolean cup, boolean friendly) {
        this.ticketsCup = cup;
        this.ticketsFriendly = friendly;
    }

    /** PRICE-AI: the committee's pricing goal when the gate is handed to it, or null when none is chosen. */
    public String getPricingGoal() {
        return pricingGoal;
    }

    public void setPricingGoal(String pricingGoal) {
        this.pricingGoal = pricingGoal;
    }
}
