package com.rndmodgames.futtoboru.engine.fans;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/** ARGD-04: the sourced Argentine clasicos are in the club data both ways round, so the derby rules (gate, press, G-10) see them. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class ArgentineRivalsDataTests {

    private static GameData DATA = GameData.loadDefault();

    private static final String[][] PAIRS = {
            {"boca-juniors", "river-plate-buenos-aires"},
            {"club-atletico-independiente", "racing-club-avellaneda"},
            {"newells-old-boys", "rosario-central"},
            {"club-atletico-huracan", "san-lorenzo-de-almagro"},
            {"estudiantes-la-plata", "gimnasia-y-esgrima-la-plata"},
            {"ferro-carril-oeste", "velez-sarsfield"},
            {"club-atletico-atlanta", "chacarita-juniors"},
            {"banfield-athletic-club", "club-atletico-lanus"},
            {"all-boys", "nueva-chicago"},
            {"platense", "club-atletico-tigre"},
            {"club-atletico-union-santa-fe", "colon-santa-fe"},
            {"club-atletico-belgrano", "talleres-cordoba"},
            {"gimnasia-y-esgrima-de-mendoza", "club-sportivo-independiente-rivadavia"},
            {"club-atletico-temperley", "club-atletico-los-andes"}};

    @Test
    void everySourcedClasicoIsListedBothWaysRound() {
        assertNotNull(DATA);
        for (String[] p : PAIRS) {
            assertTrue(lists(p[0], p[1]), p[0] + " lists " + p[1]);
            assertTrue(lists(p[1], p[0]), p[1] + " lists " + p[0]);
        }
    }

    private static boolean lists(String club, String other) {
        DataRecord rec = DATA.get(GameData.CLUB, club);
        assertNotNull(rec, club);
        String o = DATA.resolve(GameData.CLUB, other);
        for (String r : rec.refs("rivals")) {
            if (o != null && o.equals(DATA.resolve(GameData.CLUB, r))) {
                return true;
            }
        }
        return false;
    }
}
