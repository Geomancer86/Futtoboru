package com.rndmodgames.futtoboru.engine.season;

import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ER66-07: the Football League swaps history pinned at the annual meeting: in the June after the 1969-70 season
 * Bradford Park Avenue lose their place and Cambridge United take it; after 1971-72 Barrow go and Hereford United
 * come in (Wikipedia, "Re-election (Football League)", {@code verify}). History wins in those years: the pinned club
 * goes out and the pinned club is a candidate with the members' favour; every other year is the seeded vote. When the
 * incoming club has no record in the game data, the vote's own best applicant (the existing non-League path, the
 * same for AI clubs and the player) takes the place instead.
 */
public final class ReElectionHistory {

    /** A pinned swap: the season it closes (start year) and the clubs' data ids. */
    public record Swap(int seasonStartYear, String outDataId, String inDataId) {
    }

    public static final List<Swap> SWAPS = List.of(
            new Swap(1969, "bradford-park-avenue", "cambridge-united"),
            new Swap(1971, "barrow", "hereford-united"));

    private ReElectionHistory() {
    }

    /** @return the swap pinned for the season starting in this year, or null */
    public static Swap of(int seasonStartYear) {
        for (Swap s : SWAPS) {
            if (s.seasonStartYear() == seasonStartYear) {
                return s;
            }
        }
        return null;
    }

    /** @return the club with this data id in the save, or null (no record) */
    public static Club find(SaveGame game, String dataId) {
        if (game == null || dataId == null || game.getAllClubs() == null) {
            return null;
        }
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }
}
