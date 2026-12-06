package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * PRESS-01 (D60 P5): what one club has with each regional paper: a relation (-100 sour to +100 warm) and how many
 * times a statement soured it, moved by what the secretary tells the press. Saved with the committee (optional: null
 * in older saves, read as "no standing with any paper").
 */
public class PressBook implements Serializable {

    private static final long serialVersionUID = 1L;

    /** One paper's standing with the club. */
    public static class Entry implements Serializable {

        private static final long serialVersionUID = 1L;

        private String paperId;
        private Integer relation;
        private Integer needled;

        public Entry() {
        }

        public Entry(String paperId) {
            this.paperId = paperId;
        }

        public String getPaperId() {
            return paperId;
        }

        public void setPaperId(String paperId) {
            this.paperId = paperId;
        }

        public int getRelation() {
            return relation != null ? relation : 0;
        }

        public void setRelation(Integer relation) {
            this.relation = relation;
        }

        /** @return how many statements soured this paper (the paper needles a club that does it often) */
        public int getNeedled() {
            return needled != null ? needled : 0;
        }

        public void setNeedled(Integer needled) {
            this.needled = needled;
        }
    }

    private List<Entry> papers = new ArrayList<>();
    /** the day of the last statement to any paper (once a week), or null */
    private LocalDateTime lastOn;
    private String lastPaperId;
    private String lastStatement;

    /** DEPTH-PRESS: the reporter's letter after a defeat: its id, the paper, the reply-by day and the answer given */
    private Long reporterLetter;
    private String reporterPaperId;
    private LocalDateTime reporterReplyBy;
    private String reporterAnswer;

    public PressBook() {
    }

    public Long getReporterLetter() {
        return reporterLetter;
    }

    public void setReporterLetter(Long reporterLetter) {
        this.reporterLetter = reporterLetter;
    }

    public String getReporterPaperId() {
        return reporterPaperId;
    }

    public void setReporterPaperId(String reporterPaperId) {
        this.reporterPaperId = reporterPaperId;
    }

    public LocalDateTime getReporterReplyBy() {
        return reporterReplyBy;
    }

    public void setReporterReplyBy(LocalDateTime reporterReplyBy) {
        this.reporterReplyBy = reporterReplyBy;
    }

    public String getReporterAnswer() {
        return reporterAnswer;
    }

    public void setReporterAnswer(String reporterAnswer) {
        this.reporterAnswer = reporterAnswer;
    }

    /** @return true while the reporter's letter waits for an answer */
    public boolean isReporterOpen() {
        return reporterLetter != null && reporterAnswer == null;
    }

    public List<Entry> getPapers() {
        if (papers == null) {
            papers = new ArrayList<>();
        }
        return papers;
    }

    /** @return the entry of a paper, or null when the club has never dealt with it */
    public Entry find(String paperId) {
        for (Entry e : getPapers()) {
            if (e.getPaperId() != null && e.getPaperId().equals(paperId)) {
                return e;
            }
        }
        return null;
    }

    /** DIFF-04: the relation every paper starts at (a "Silver tongue" pick: -10); optional, null = 0 */
    private Integer baseline;

    public int getBaseline() {
        return baseline != null ? baseline : 0;
    }

    public void setBaseline(Integer baseline) {
        this.baseline = baseline;
    }

    /** @return the entry of a paper, made when there is none */
    public Entry entry(String paperId) {
        Entry e = find(paperId);
        if (e == null) {
            e = new Entry(paperId);
            e.setRelation(getBaseline());
            getPapers().add(e);
        }
        return e;
    }

    public LocalDateTime getLastOn() {
        return lastOn;
    }

    public void setLastOn(LocalDateTime lastOn) {
        this.lastOn = lastOn;
    }

    public String getLastPaperId() {
        return lastPaperId;
    }

    public void setLastPaperId(String lastPaperId) {
        this.lastPaperId = lastPaperId;
    }

    public String getLastStatement() {
        return lastStatement;
    }

    public void setLastStatement(String lastStatement) {
        this.lastStatement = lastStatement;
    }
}
