package com.rndmodgames.futtoboru.system.generators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerFame.Facts;

/** RG-2: the fame function (monotone, deterministic, low default by band) and a build over the 1888-89 squads. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class PlayerFameTests {

    private static Facts facts(int apps, int goals, int caps, List<String> honours) {
        return new Facts(apps, goals, 0, caps, honours, false);
    }

    @Test
    void noEvidenceGivesTheLowBandDefault() {
        int league = PlayerFame.reputation(ContractBand.LEAGUE, null, null);
        int amateur = PlayerFame.reputation(ContractBand.AMATEUR, Facts.NONE, null);
        assertEquals(40, league);
        assertEquals(30, amateur);
        assertTrue(league <= 45 && amateur < league, "never famous by accident, higher bands know more");
    }

    @Test
    void fameRisesWithCapsAppsGoalsAndHonours() {
        String b = ContractBand.LEAGUE;
        int last = -1;
        for (int caps = 0; caps <= 12; caps += 2) {
            int r = PlayerFame.reputation(b, facts(20, 5, caps, List.of()), 0.5);
            assertTrue(r >= last, "caps");
            last = r;
        }
        assertTrue(PlayerFame.reputation(b, facts(30, 0, 0, List.of()), null)
                > PlayerFame.reputation(b, facts(5, 0, 0, List.of()), null));
        assertTrue(PlayerFame.reputation(b, facts(10, 9, 0, List.of()), null)
                > PlayerFame.reputation(b, facts(10, 0, 0, List.of()), null));
        assertTrue(PlayerFame.reputation(b, facts(10, 0, 0, List.of("champion", "cup-winner")), null)
                > PlayerFame.reputation(b, facts(10, 0, 0, List.of("cup-finalist")), null));
        assertTrue(PlayerFame.reputation(b, facts(10, 0, 0, List.of("cup-finalist")), null)
                > PlayerFame.reputation(b, facts(10, 0, 0, List.of()), null));
        assertTrue(PlayerFame.reputation(b, Facts.NONE, 1.0) > PlayerFame.reputation(b, Facts.NONE, 0.0));
    }

    @Test
    void anInternationalTitleWinnerBeatsADivisionFourMan() {
        int star = PlayerFame.reputation(ContractBand.LEAGUE,
                facts(40, 15, 25, List.of("champion", "international-trophy")), 1.0);
        int filler = PlayerFame.reputation(ContractBand.OTHER, Facts.NONE, null);
        assertTrue(star >= 85, "star " + star);
        assertTrue(star - filler >= 50, "star " + star + " filler " + filler);
        assertTrue(star <= PlayerFame.MAX);
    }

    @Test
    void deterministic() {
        Facts f = facts(22, 12, 9, List.of("cup-finalist"));
        assertEquals(PlayerFame.reputation(ContractBand.LEAGUE, f, 1.0),
                PlayerFame.reputation(ContractBand.LEAGUE, f, 1.0));
    }

    @Test
    void build1888PrestonStarsRankAboveUnratedMen() {
        GameData data = GameData.loadDefault();
        Map<String, Integer> fame = new LinkedHashMap<>();
        List<Integer> unrated = new ArrayList<>();
        for (DataRecord sq : data.records("squad", "1888-89")) {
            boolean preston = sq.ref("club").startsWith("preston");
            Map<String, GameData.SquadRating> ratings = data.squadRatings(sq);
            for (String id : sq.refs("players")) {
                Person p = new Person();
                GameData.SquadRating r = ratings.get(id);
                DatabaseLoader.applyFame(p, ContractBand.LEAGUE, r);
                if (preston && r != null) {
                    fame.put(id, p.getReputation());
                } else if (r == null) {
                    unrated.add(p.getReputation());
                }
            }
        }
        int dewhurst = fame.get("fred-dewhurst-1863");
        assertTrue(dewhurst >= 65, "Dewhurst " + dewhurst + " is well known (tier 5 and captain)");
        assertTrue(dewhurst > fame.get("george-drummond-1865"));
        assertTrue(fame.get("george-drummond-1865") > fame.get("jack-edwards-1867"));
        assertTrue(unrated.stream().allMatch(x -> x == 40), "unrated League men sit at the band base");
    }
}
