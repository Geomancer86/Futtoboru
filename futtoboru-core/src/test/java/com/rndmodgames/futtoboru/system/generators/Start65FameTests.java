package com.rndmodgames.futtoboru.system.generators;

import static org.junit.jupiter.api.Assertions.assertFalse;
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

/**
 * START65-15 (GAFFER-26 item 3): the sourced caps and honours of the 1965-66 and 1965 packs reach RG-2's PlayerFame, so
 * the England '66 squad and the Argentine stars start famous and the generated men do not.
 */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class Start65FameTests {

    /** fame of every man of a season's squads, the way the loader scores him (League band, rating or fame table);
     *  `filler` collects the men with a generated rating and no sourced caps or honours */
    private static Map<String, Integer> fameOf(GameData data, String season, List<Integer> filler) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (DataRecord sq : data.records("squad", season)) {
            Map<String, GameData.SquadRating> ratings = data.squadRatings(sq);
            Map<String, GameData.Evidence> fame = data.squadFame(sq);
            for (String id : sq.refs("players")) {
                Person p = new Person();
                GameData.SquadRating r = ratings.get(id);
                DatabaseLoader.applyFame(p, ContractBand.LEAGUE, r, fame.get(id));
                out.put(id, p.getReputation());
                if (r != null && r.evidence() == null && !fame.containsKey(id)) {
                    filler.add(p.getReputation());
                }
            }
        }
        return out;
    }

    @Test
    void england1966StarsStartFamousAndGeneratedMenDoNot() {
        GameData data = GameData.loadDefault();
        List<Integer> filler = new ArrayList<>();
        Map<String, Integer> fame = fameOf(data, "1965-66", filler);
        int charlton = fame.get("bobby-charlton-1937");
        int moore = fame.get("bobby-moore-1941");
        int greaves = fame.get("jimmy-greaves-1940");
        assertTrue(charlton >= 80, "Charlton " + charlton);
        assertTrue(moore >= 75, "Moore " + moore);
        assertTrue(greaves >= 75, "Greaves " + greaves);
        assertFalse(filler.isEmpty());
        int top = filler.stream().mapToInt(Integer::intValue).max().getAsInt();
        assertTrue(Math.min(moore, Math.min(greaves, charlton)) > top,
                "the named stars sit above every rated filler (top filler " + top + ")");
    }

    /** ARG65-02b: the sourced 1965 stars are in their clubs' squads and outrank every generated man of the club. */
    @Test
    void argentina1965StarsAreInTheirSquadsAndOutrankTheirClubsFillers() {
        GameData data = GameData.loadDefault();
        Map<String, List<String>> stars = Map.of(
                "boca-juniors", List.of("antonio-rattin-1937", "antonio-roma-1932", "silvio-marzolini-1940"),
                "river-plate-buenos-aires", List.of("ermindo-onega-1940", "amadeo-carrizo-1926", "jose-ramos-delgado-1935"),
                "racing-club-avellaneda", List.of("roberto-perfumo-1942"),
                "velez-sarsfield", List.of("rogelio-dominguez-1931"));
        int seen = 0;
        for (DataRecord sq : data.records("squad", "1965")) {
            List<String> men = sq.refs("players");
            assertTrue(men.size() >= 20, sq.str("club") + " has " + men.size());
            Map<String, GameData.SquadRating> ratings = data.squadRatings(sq);
            Map<String, GameData.Evidence> famed = data.squadFame(sq);
            int topFiller = 0;
            Map<String, Integer> rep = new LinkedHashMap<>();
            for (String id : men) {
                Person p = new Person();
                GameData.SquadRating r = ratings.get(id);
                DatabaseLoader.applyFame(p, ContractBand.LEAGUE, r, famed.get(id));
                rep.put(id, p.getReputation());
                if (r != null && r.evidence() == null && !famed.containsKey(id)) {
                    topFiller = Math.max(topFiller, p.getReputation());
                }
            }
            for (String star : stars.getOrDefault(sq.str("club"), List.of())) {
                assertTrue(men.contains(star), star + " is in " + sq.str("club"));
                assertTrue(rep.get(star) > topFiller, star + " " + rep.get(star) + " above the top filler " + topFiller);
                seen++;
            }
        }
        assertTrue(seen == 8, "all named stars checked: " + seen);
    }

    @Test
    void argentina1965FerreiroOutranksHalfTheGeneratedMen() {
        GameData data = GameData.loadDefault();
        List<Integer> filler = new ArrayList<>();
        Map<String, Integer> fame = fameOf(data, "1965", filler);
        int ferreiro = fame.get("roberto-ferreiro-1935");
        assertTrue(ferreiro >= 50, "Ferreiro " + ferreiro);
        long below = filler.stream().filter(x -> x < ferreiro).count();
        assertTrue(below * 2 >= filler.size(), "Ferreiro " + ferreiro + " above half the generated men: " + below + "/" + filler.size());
    }
}
