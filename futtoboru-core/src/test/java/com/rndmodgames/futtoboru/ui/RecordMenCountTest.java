package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Provenance;
import com.rndmodgames.localization.LanguageModLoader;

/** HON-b: the "N of M men from the record" rule against the real data: sourced, generated, placeholder, no record, the switch. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class RecordMenCountTest {

    private static GameData data;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
    }

    private static Player player(String dataId) {
        Person person = new Person();
        person.setDataId(dataId);
        Player p = new Player();
        p.setPerson(person);
        return p;
    }

    private static String firstPerson(boolean madeUp) {
        for (DataRecord r : data.all(GameData.PERSON)) {
            if (Provenance.madeUp(data, r.id()) == madeUp) {
                return r.id();
            }
        }
        return null;
    }

    @Test
    void sourcedMenCountGeneratedPlaceholderAndRecordlessDoNot() {
        String sourced = firstPerson(false);
        String placeholder = firstPerson(true);
        assertNotNull(sourced);
        assertNotNull(placeholder, "core has made-up men");
        List<Player> squad = new ArrayList<>(List.of(player(sourced), player(sourced), player(placeholder), player(null)));
        assertEquals(new RecordMarks.Men(2, 4), RecordMarks.men(data, squad));
    }

    @Test
    void aSquadOfFillersCountsNoneAndAnEmptySquadHasNoLine() {
        String filler = firstPerson(true);
        assertEquals(new RecordMarks.Men(0, 2), RecordMarks.men(data, List.of(player(filler), player(null))));
        assertNull(RecordMarks.menLine(RecordMarks.men(data, List.of()), true));
    }

    @Test
    void theLineReadsTheCountAndTheSwitchOffHidesIt() {
        RecordMarks.Men men = new RecordMarks.Men(15, 20);
        assertEquals(LanguageModLoader.format("record_men_line", 15, 20), RecordMarks.menLine(men, true));
        assertTrue(RecordMarks.menLine(men, true).contains("15 of 20"));
        assertNull(RecordMarks.menLine(men, false));
    }

    @Test
    void theTooltipKeyResolves() {
        assertNotEquals("record_men_tip", LanguageModLoader.getValue("record_men_tip"));
    }
}
