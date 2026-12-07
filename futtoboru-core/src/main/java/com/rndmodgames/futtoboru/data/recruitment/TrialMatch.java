package com.rndmodgames.futtoboru.data.recruitment;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * TS-02a (RECRUITMENT_AND_TRIALS.md §5.4b): the August trial match of a club, First XI v Reserves on its own ground,
 * with up to four trialists. Offered to the secretary by letter (OFFERED), held when he says so (ARRANGED), played on
 * its day (PLAYED); declined, or called off when the day is taken. AI clubs hold theirs at once (ARRANGED then
 * PLAYED the same day). TS-02b reads {@link #getTrialists()} for the paper's lines and fills {@link #getGatePounds()}
 * and {@link #getCrowd()} (zero until then). Saved in {@code SaveGame.trialMatches} (optional).
 */
public class TrialMatch implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String OFFERED = "OFFERED";
    public static final String ARRANGED = "ARRANGED";
    public static final String PLAYED = "PLAYED";
    public static final String DECLINED = "DECLINED";
    public static final String CALLED_OFF = "CALLED_OFF";

    public static final String FIRST = "FIRST";
    public static final String RESERVES = "RESERVES";

    /** One trialist: the man, his side, what the match gave him. */
    public static class Trialist implements Serializable {

        private static final long serialVersionUID = 1L;

        private Long player;
        private String side = RESERVES;
        private int goals;
        /** the trainer's mark in tenths (0 until played) */
        private int mark;

        /** TS-02b: what the paper prints, kept at the match: his name, where he plays now, his position (enum name) */
        private String name;
        private String home;
        private String position;

        public String getName() {
            return name;
        }

        public String getHome() {
            return home;
        }

        public String getPosition() {
            return position;
        }

        public void setPaperFacts(String name, String home, String position) {
            this.name = name;
            this.home = home;
            this.position = position;
        }

        public Trialist() {
        }

        public Trialist(Long player, String side) {
            this.player = player;
            this.side = side;
        }

        public Long getPlayer() {
            return player;
        }

        public String getSide() {
            return FIRST.equals(side) ? FIRST : RESERVES;
        }

        public void setSide(String side) {
            this.side = side;
        }

        public boolean isFirst() {
            return FIRST.equals(side);
        }

        public int getGoals() {
            return goals;
        }

        public void setGoals(int goals) {
            this.goals = goals;
        }

        public int getMark() {
            return mark;
        }

        public void setMark(int mark) {
            this.mark = mark;
        }
    }

    private Long club;
    /** the football year (its first year) */
    private int season;
    private LocalDateTime date;
    private String state = OFFERED;
    /** the bundle key of why it was called off, or null */
    private String reason;
    /** the offer letter's id (the player's club), or null */
    private Long letter;
    private List<Trialist> trialists = new ArrayList<>();
    private int firstGoals;
    private int reserveGoals;
    /** TS-02b: the paying crowd; 0 = none (a free crowd, or not counted yet) */
    private int crowd;
    /** TS-02b: the gate taken in pounds; zero until TS-02b */
    private BigDecimal gatePounds = BigDecimal.ZERO;
    /** the observers who were there (exposure keys) */
    private List<String> observers = new ArrayList<>();
    /** the trainer's report: the score, then one line per trialist */
    private List<String> report = new ArrayList<>();

    public TrialMatch() {
    }

    public TrialMatch(Long club, int season, LocalDateTime date) {
        this.club = club;
        this.season = season;
        this.date = date;
    }

    public Long getClub() {
        return club;
    }

    public int getSeason() {
        return season;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public String getState() {
        return state != null ? state : OFFERED;
    }

    public void setState(String state) {
        this.state = state;
    }

    public boolean isOffered() {
        return OFFERED.equals(getState());
    }

    public boolean isArranged() {
        return ARRANGED.equals(getState());
    }

    public boolean isPlayed() {
        return PLAYED.equals(getState());
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Long getLetter() {
        return letter;
    }

    public void setLetter(Long letter) {
        this.letter = letter;
    }

    public List<Trialist> getTrialists() {
        if (trialists == null) {
            trialists = new ArrayList<>();
        }
        return trialists;
    }

    /** @return the man's entry, or null */
    public Trialist trialist(Long player) {
        for (Trialist t : getTrialists()) {
            if (player != null && player.equals(t.getPlayer())) {
                return t;
            }
        }
        return null;
    }

    public int getFirstGoals() {
        return firstGoals;
    }

    public int getReserveGoals() {
        return reserveGoals;
    }

    public void setScore(int first, int reserves) {
        this.firstGoals = first;
        this.reserveGoals = reserves;
    }

    public int getCrowd() {
        return crowd;
    }

    public void setCrowd(int crowd) {
        this.crowd = crowd;
    }

    public BigDecimal getGatePounds() {
        return gatePounds != null ? gatePounds : BigDecimal.ZERO;
    }

    public void setGatePounds(BigDecimal gatePounds) {
        this.gatePounds = gatePounds;
    }

    public List<String> getObservers() {
        if (observers == null) {
            observers = new ArrayList<>();
        }
        return observers;
    }

    public List<String> getReport() {
        if (report == null) {
            report = new ArrayList<>();
        }
        return report;
    }
}
