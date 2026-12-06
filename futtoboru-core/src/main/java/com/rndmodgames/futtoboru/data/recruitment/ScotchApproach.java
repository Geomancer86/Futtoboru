package com.rndmodgames.futtoboru.data.recruitment;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * SCOT-PRO: an English club's man sent north to lure a Scot south before Scotland allows professionals (May 1893). The
 * man decides on {@link #due}: he comes (and the SFA bars him), his club keeps him with an under-the-counter "job", or
 * he refuses for fear of the ban. Saved in {@code SaveGame.scotchApproaches} (optional, no save version bump).
 */
public class ScotchApproach implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String OPEN = "open";
    /** he came south and signed professional forms */
    public static final String SIGNED = "signed";
    /** his Scottish club kept him (a job found, money under the counter) */
    public static final String KEPT = "kept";
    /** he would not risk the SFA's ban */
    public static final String REFUSED = "refused";
    /** he was gone, or a side was missing, on the day */
    public static final String LAPSED = "lapsed";

    private Long id;
    /** the English club */
    private Long club;
    /** his Scottish club */
    private Long scotClub;
    private Long player;
    /** the weekly wage offered (pence) */
    private int offeredPence;
    private LocalDateTime made;
    private LocalDateTime due;
    private String status = OPEN;
    /** the letter to a human Scottish club, or null */
    private Long letter;
    /** a human Scottish club's choice: true = a job found for him, false = let it ride, null = not answered */
    private Boolean counter;
    /** SCOT-PLAY-1: the Scottish club pleaded his loyalty (free: his fear of leaving grows); false when not */
    private boolean plea;

    public ScotchApproach() {
    }

    public ScotchApproach(Long club, Long scotClub, Long player, int offeredPence, LocalDateTime made,
            LocalDateTime due) {
        this.club = club;
        this.scotClub = scotClub;
        this.player = player;
        this.offeredPence = offeredPence;
        this.made = made;
        this.due = due;
    }

    public boolean isOpen() {
        return OPEN.equals(status);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClub() {
        return club;
    }

    public Long getScotClub() {
        return scotClub;
    }

    public Long getPlayer() {
        return player;
    }

    public int getOfferedPence() {
        return offeredPence;
    }

    public LocalDateTime getMade() {
        return made;
    }

    public LocalDateTime getDue() {
        return due;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getLetter() {
        return letter;
    }

    public void setLetter(Long letter) {
        this.letter = letter;
    }

    public Boolean getCounter() {
        return counter;
    }

    public void setCounter(Boolean counter) {
        this.counter = counter;
    }

    public boolean isPlea() {
        return plea;
    }

    public void setPlea(boolean plea) {
        this.plea = plea;
    }
}
