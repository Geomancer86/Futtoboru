package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Family;
import com.rndmodgames.futtoboru.data.Kin;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.generators.NameSex;

/** SUCC-14 (D83): a child leaves school at the data's age for the country and date, takes a path; events in order. */
class FamilyKidsTests extends BaseTest {

    private static Person father() {
        Person man = new Person();
        man.setId(77L);
        man.setName("Tom");
        man.setLastname("Watson");
        return man;
    }

    /** runs the 1st of each month from the child's 5th birthday to his 30th */
    private static List<Message> live(String country, Kin child, Family f, int bornYear) {
        List<Message> out = new ArrayList<>();
        RandomSource root = RandomSource.seeded(1888L);
        Person man = father();
        for (LocalDate d = LocalDate.of(bornYear + 5, 1, 1); d.getYear() <= bornYear + 30; d = d.plusMonths(1)) {
            out.addAll(FamilyKids.step(man, f, child, country, d, root));
        }
        return out;
    }

    private static Kin son(int year) {
        return new Kin(Kin.CHILD, "John", "Watson", LocalDate.of(year, 3, 10), NameSex.MALE);
    }

    @Test
    void leavesSchoolAtTheDatasAgeEngland1900() {
        Kin child = son(1900 - 12); // 12 on 10 March 1900
        live("england", child, new Family(), 1888);
        assertNotNull(child.getPath());
        assertTrue(FamilyKids.PATHS.contains(child.getPath()));
        assertEquals(FamilyRules.leaveSchoolAge("england", 1900),
                child.ageOn(child.getLeftSchoolOn()));
        assertEquals(12, FamilyRules.leaveSchoolAge("england", 1900));
    }

    @Test
    void leavesSchoolAtTheDatasAgeArgentina1965() {
        int age = FamilyRules.leaveSchoolAge("argentina", 1965);
        assertEquals(14, age);
        Kin child = son(1965 - age);
        live("argentina", child, new Family(), 1965 - age);
        assertNotNull(child.getPath());
        assertEquals(age, child.ageOn(child.getLeftSchoolOn()));
    }

    @Test
    void notBeforeTheLeavingAge() {
        Kin child = son(1895);
        FamilyKids.step(father(), new Family(), child, "england", LocalDate.of(1900, 1, 1), RandomSource.seeded(1L));
        assertNull(child.getPath()); // five years old
    }

    @Test
    void aDaughterNeverPlaysFootball() {
        for (int i = 0; i < 60; i++) {
            Kin girl = new Kin(Kin.CHILD, "Anne", "Watson", LocalDate.of(1888, 1, 1), NameSex.FEMALE);
            assertTrue(!FamilyKids.FOOTBALL.equals(
                    FamilyKids.path(girl, "england", 1900, RandomSource.seeded(i))));
        }
    }

    @Test
    void eventsShowInDateOrderAndTheRunIsRepeatable() {
        List<String> first = lifeLines();
        assertEquals(first, lifeLines());
        Family f = new Family();
        Kin a = son(1880);
        live("england", a, f, 1880);
        f.getChildren().add(a);
        List<FamilyEvents.Event> events = FamilyEvents.of(f);
        assertTrue(events.size() >= 2); // birth and leaving school at least
        for (int i = 1; i < events.size(); i++) {
            assertTrue(!events.get(i - 1).date().isBefore(events.get(i).date()), "newest first");
        }
    }

    private static List<String> lifeLines() {
        Kin c = son(1880);
        List<String> out = new ArrayList<>();
        live("england", c, new Family(), 1880).forEach(m -> out.add(m.getMessageTime() + m.getTitle()));
        out.add(c.getPath() + c.getFirstMatchOn() + c.getMarriedOn());
        return out;
    }
}
