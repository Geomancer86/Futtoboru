package com.rndmodgames.futtoboru.data.matchday;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * GP-03a: an order a club gave its chief scout, to watch a named man or the club's next opponent. He files a dated
 * report every few days ({@code engine.recruitment.ScoutOrders}); each report adds ninety minutes to what he has seen,
 * so the club's stars of those men narrow. Saved in {@code SaveGame.scoutOrders} (optional; an older save reads none).
 */
public class ScoutOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String MAN = "man";
    public static final String OPPONENT = "opponent";

    /** one report: its day, the shape and form of an opponent, the men he fears, how sure the scout is */
    public static class Report implements Serializable {
        private static final long serialVersionUID = 1L;
        private LocalDateTime day;
        private String shape;
        private String style;
        private String form;
        private List<Long> dangerIds = new ArrayList<>();
        private String confidenceKey;

        public Report() {
        }

        public Report(LocalDateTime day, String shape, String style, String form, List<Long> dangerIds,
                String confidenceKey) {
            this.day = day;
            this.shape = shape;
            this.style = style;
            this.form = form;
            this.dangerIds = dangerIds != null ? new ArrayList<>(dangerIds) : new ArrayList<>();
            this.confidenceKey = confidenceKey;
        }

        public LocalDateTime getDay() {
            return day;
        }

        /** the opponent's shape (a {@code TeamShape} name), null for a man report */
        public String getShape() {
            return shape;
        }

        /** the opponent's style (a {@code ClubStyle} name), null when none */
        public String getStyle() {
            return style;
        }

        /** their form, W/D/L oldest first */
        public String getForm() {
            return form;
        }

        public List<Long> getDangerIds() {
            return dangerIds != null ? dangerIds : new ArrayList<>();
        }

        public String getConfidenceKey() {
            return confidenceKey;
        }
    }

    private Long club;
    private String kind;
    /** the man (kind man) */
    private Long player;
    /** the opponent club and our match (kind opponent) */
    private Long opponent;
    private Long forMatch;
    private String scout;
    private String scoutName;
    private LocalDateTime ordered;
    private LocalDateTime nextReport;
    private int reports;
    private boolean done;
    private List<Report> filed = new ArrayList<>();

    public ScoutOrder() {
    }

    public ScoutOrder(Long club, String kind, Long player, Long opponent, Long forMatch, String scout,
            String scoutName, LocalDateTime ordered, LocalDateTime nextReport) {
        this.club = club;
        this.kind = kind;
        this.player = player;
        this.opponent = opponent;
        this.forMatch = forMatch;
        this.scout = scout;
        this.scoutName = scoutName;
        this.ordered = ordered;
        this.nextReport = nextReport;
    }

    public Long getClub() {
        return club;
    }

    public String getKind() {
        return kind;
    }

    public Long getPlayer() {
        return player;
    }

    public Long getOpponent() {
        return opponent;
    }

    public Long getForMatch() {
        return forMatch;
    }

    /** the scout's exposure key */
    public String getScout() {
        return scout;
    }

    public String getScoutName() {
        return scoutName;
    }

    public LocalDateTime getOrdered() {
        return ordered;
    }

    public LocalDateTime getNextReport() {
        return nextReport;
    }

    public void setNextReport(LocalDateTime nextReport) {
        this.nextReport = nextReport;
    }

    public int getReports() {
        return reports;
    }

    public boolean isDone() {
        return done;
    }

    public void setDone(boolean done) {
        this.done = done;
    }

    public List<Report> getFiled() {
        if (filed == null) {
            filed = new ArrayList<>();
        }
        return filed;
    }

    /** files a report (counted) */
    public void file(Report r) {
        getFiled().add(r);
        reports++;
    }

    /** @return the latest report, or null */
    public Report latest() {
        return getFiled().isEmpty() ? null : getFiled().get(getFiled().size() - 1);
    }
}
