package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * TOUR-01 (D60): a close-season tour abroad a club accepted, kept on the club ({@link Club#getTours()}). Plain state,
 * optional in saves (a save without it reads as no tours). The friendlies are played in the day loop by
 * {@code engine.travel.Tours}; the club's first team is away from the departure to the return.
 */
public class Tour implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String BOOKED = "BOOKED";
    public static final String AWAY = "AWAY";
    public static final String HOME = "HOME";

    /** One friendly of the tour. */
    public static class Game implements Serializable {
        private static final long serialVersionUID = 1L;
        private LocalDate date;
        private String opponent;
        /** true when the opponent is a generated side (no club of that country is loaded) */
        private boolean generated;
        private boolean played;
        private int goalsFor;
        private int goalsAgainst;

        public Game() {
        }

        public Game(LocalDate date, String opponent, boolean generated) {
            this.date = date;
            this.opponent = opponent;
            this.generated = generated;
        }

        public LocalDate getDate() {
            return date;
        }

        public String getOpponent() {
            return opponent;
        }

        public boolean isGenerated() {
            return generated;
        }

        public boolean isPlayed() {
            return played;
        }

        public int getGoalsFor() {
            return goalsFor;
        }

        public int getGoalsAgainst() {
            return goalsAgainst;
        }

        public void setResult(int goalsFor, int goalsAgainst) {
            this.goalsFor = goalsFor;
            this.goalsAgainst = goalsAgainst;
            this.played = true;
        }
    }

    private int season;
    /** the host country's code ("arg", "uru", "bra") */
    private String host;
    private LocalDate departure;
    private LocalDate returning;
    private int seaDays;
    private String state = BOOKED;
    /** pence: the fares and keep paid at the departure, the guarantee and gate share received */
    private int costPence;
    private int guaranteePence;
    private int gatePence;
    private List<Game> games = new ArrayList<>();
    private boolean guaranteePaid;
    private String news;

    public Tour() {
    }

    public int getSeason() {
        return season;
    }

    public void setSeason(int season) {
        this.season = season;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public LocalDate getDeparture() {
        return departure;
    }

    public void setDeparture(LocalDate departure) {
        this.departure = departure;
    }

    public LocalDate getReturning() {
        return returning;
    }

    public void setReturning(LocalDate returning) {
        this.returning = returning;
    }

    public int getSeaDays() {
        return seaDays;
    }

    public void setSeaDays(int seaDays) {
        this.seaDays = seaDays;
    }

    public String getState() {
        return state != null ? state : BOOKED;
    }

    public void setState(String state) {
        this.state = state;
    }

    public int getCostPence() {
        return costPence;
    }

    public void setCostPence(int costPence) {
        this.costPence = costPence;
    }

    public int getGuaranteePence() {
        return guaranteePence;
    }

    public void setGuaranteePence(int guaranteePence) {
        this.guaranteePence = guaranteePence;
    }

    public int getGatePence() {
        return gatePence;
    }

    public void setGatePence(int gatePence) {
        this.gatePence = gatePence;
    }

    public List<Game> getGames() {
        if (games == null) {
            games = new ArrayList<>();
        }
        return games;
    }

    public boolean isGuaranteePaid() {
        return guaranteePaid;
    }

    public void setGuaranteePaid(boolean guaranteePaid) {
        this.guaranteePaid = guaranteePaid;
    }

    public String getNews() {
        return news;
    }

    public void setNews(String news) {
        this.news = news;
    }

    /** @return true while the tour is booked or under way (not yet home) */
    public boolean isOpen() {
        return !HOME.equals(getState());
    }

    /** @return true when the club's men are abroad on this day (departure to the day before the return) */
    public boolean awayOn(LocalDate day) {
        return isOpen() && departure != null && returning != null && !day.isBefore(departure) && day.isBefore(returning);
    }
}
