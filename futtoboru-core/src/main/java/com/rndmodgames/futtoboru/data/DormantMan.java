package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * LD-09 (D73, LEAGUE_DETAIL section 3.4 "Squads to Scores", Q4): a man of a league compacted down to Scores, kept in
 * the compact dormant pool ({@code SaveGame.dormantMen}): who he is, his rating and his last club. A later rise of
 * the league draws him back into his last club's squad before any new man is generated
 * ({@code engine.foreign.DetailMaterialiser}). Optional on the save (no version bump).
 */
public class DormantMan implements Serializable {

    private static final long serialVersionUID = 1L;

    /** the league he was compacted out of and the season it happened (data ids) */
    private String league;
    private String season;
    /** his last club's data id */
    private String clubId;
    /** the man as his squad held him */
    private AiSquadMan man;

    public DormantMan() {
    }

    public DormantMan(String league, String season, String clubId, AiSquadMan man) {
        this.league = league;
        this.season = season;
        this.clubId = clubId;
        this.man = man;
    }

    public String getLeague() {
        return league;
    }

    public String getSeason() {
        return season;
    }

    public String getClubId() {
        return clubId;
    }

    public AiSquadMan getMan() {
        return man;
    }

    @Override
    public String toString() {
        return clubId + " " + league + " " + season + " " + man;
    }
}
