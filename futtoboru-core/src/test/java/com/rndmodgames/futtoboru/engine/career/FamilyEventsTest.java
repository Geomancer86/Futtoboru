package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Family;
import com.rndmodgames.futtoboru.data.Kin;
import com.rndmodgames.futtoboru.system.generators.NameSex;

/** SUCC-13: the family event list is newest first, a wedding after a birth of the same day. */
class FamilyEventsTest {

    @Test
    void newestFirstAndWeddingLastOnATie() {
        Family f = new Family();
        f.setSpouse(new Kin(Kin.SPOUSE, "Anne", "W", LocalDate.of(1865, 1, 1), NameSex.FEMALE));
        f.setMarriedOn(LocalDate.of(1890, 5, 1));
        f.getChildren().add(new Kin(Kin.CHILD, "B", "W", LocalDate.of(1893, 2, 2), NameSex.MALE));
        f.getChildren().add(new Kin(Kin.CHILD, "A", "W", LocalDate.of(1890, 5, 1), NameSex.FEMALE));
        f.getChildren().add(new Kin(Kin.CHILD, "C", "W", LocalDate.of(1891, 3, 3), NameSex.MALE));
        List<FamilyEvents.Event> events = FamilyEvents.of(f);
        assertEquals(List.of("B", "C", "A", "Anne"), events.stream().map(e -> e.who().getName()).toList());
        assertEquals(FamilyEvents.MARRIAGE, events.get(3).kind());
        assertEquals(0, FamilyEvents.of(null).size());
    }
}
