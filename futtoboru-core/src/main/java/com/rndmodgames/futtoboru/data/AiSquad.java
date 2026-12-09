package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * W65-10 (WORLD_1965 §5.2 "L1 AI club", LEAGUE_DETAIL LD-07): the squad of an AI-only club ({@code aiOnly: true} in
 * clubs.json), made by {@code engine.foreign.AiSquads} when its league first runs at Squads detail and then saved:
 * a load never makes it again (men move, age and transfer from here on). Its club strength is derived from the men
 * ({@code AiSquads.strength}). Owned by {@code SaveGame.aiSquads}; optional on the save (no version bump).
 */
public class AiSquad implements Serializable {

    private static final long serialVersionUID = 1L;

    /** the club's data id (clubs.json) */
    private String clubId;
    /** the league and season it was made for (the fork {@code detail:<league>:<season>:squads}) */
    private String league;
    private String season;
    private List<AiSquadMan> men = new ArrayList<>();
    /** LD-08: the club's wealth band id ({@code engine.foreign.WealthBand}), null until first read; optional */
    private String wealthBand;
    /**
     * LD-09: true when the league went down to Scores and only the men tied to the player stayed (the rest went to
     * the dormant pool); a rise fills the squad again, dormant men first. Optional.
     */
    private boolean compacted;

    public AiSquad() {
    }

    public AiSquad(String clubId, String league, String season) {
        this.clubId = clubId;
        this.league = league;
        this.season = season;
    }

    public String getClubId() {
        return clubId;
    }

    public String getLeague() {
        return league;
    }

    public String getSeason() {
        return season;
    }

    /** never null */
    public List<AiSquadMan> getMen() {
        if (men == null) {
            men = new ArrayList<>();
        }
        return men;
    }

    public String getWealthBand() {
        return wealthBand;
    }

    public void setWealthBand(String wealthBand) {
        this.wealthBand = wealthBand;
    }

    public boolean isCompacted() {
        return compacted;
    }

    public void setCompacted(boolean compacted) {
        this.compacted = compacted;
    }

    @Override
    public String toString() {
        return clubId + " " + league + " " + season + " " + men + (compacted ? " compacted" : "");
    }
}
