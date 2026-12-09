package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * RG-14 (REGENS.md §12, P5 youth): a boy of 14-16 noted before he reaches the pools at 17. He is a regen made by
 * {@code Regens.Door} (template, ceiling, name pool as ever) whose current attributes are scaled to his age; the stored
 * man (same id, same body) is what {@code CandidatePools} takes at 17 (RG-17). Kept in the save
 * ({@code SaveGame.boys}, optional, no version bump). Nobody is signed younger than 17 in this phase.
 */
public class Boy implements Serializable {

    private static final long serialVersionUID = 1L;

    /** our status on him (REGENS.md §12): not followed, kept an eye on, written to his schoolmaster or father */
    public static final String NONE = "none";
    public static final String NOTED = "noted";
    public static final String WRITTEN = "written";

    /** the man (a Player of a Person, one shared id; his {@code regenOf} names the template) */
    private Player player;
    /** his age on the day he was noted (14-16) and the year (first year of the season) */
    private int age;
    private int yearNoted;
    /** where he lives: country data id and area */
    private String homeCountry;
    private String homeArea;
    /** the clubs (ids) that follow him; the player's club is among them when {@link #status} is not {@link #NONE} */
    private List<Long> followedBy = new ArrayList<>();
    private String status = NONE;
    /**
     * RG-16: the small chance (0 = none) added to his picking our club at 17 after we wrote to his schoolmaster; set
     * once, seeded, for RG-17 to read. It costs no money (Q-P5-3).
     */
    private double schoolmasterBonus;

    /** RG-19: true when the date his region's intake opened on is a placeholder, not sourced (false in older saves) */
    private boolean placeholderDate;

    public boolean isPlaceholderDate() {
        return placeholderDate;
    }

    public void setPlaceholderDate(boolean placeholderDate) {
        this.placeholderDate = placeholderDate;
    }

    /** the save codec (libGDX Json) builds it empty */
    public Boy() {
    }

    /** @return the boy's id: the shared id of his player and person, or null for an empty record */
    public Long getId() {
        return player == null ? null : player.getId();
    }

    public Player getPlayer() {
        return player;
    }

    public void setPlayer(Player player) {
        this.player = player;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public int getYearNoted() {
        return yearNoted;
    }

    public void setYearNoted(int yearNoted) {
        this.yearNoted = yearNoted;
    }

    public String getHomeCountry() {
        return homeCountry;
    }

    public void setHomeCountry(String homeCountry) {
        this.homeCountry = homeCountry;
    }

    public String getHomeArea() {
        return homeArea;
    }

    public void setHomeArea(String homeArea) {
        this.homeArea = homeArea;
    }

    /** @return the clubs following him (never null) */
    public List<Long> getFollowedBy() {
        if (followedBy == null) {
            followedBy = new ArrayList<>();
        }
        return followedBy;
    }

    public void setFollowedBy(List<Long> followedBy) {
        this.followedBy = followedBy;
    }

    public String getStatus() {
        return status == null ? NONE : status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public double getSchoolmasterBonus() {
        return schoolmasterBonus;
    }

    public void setSchoolmasterBonus(double schoolmasterBonus) {
        this.schoolmasterBonus = schoolmasterBonus;
    }
}
