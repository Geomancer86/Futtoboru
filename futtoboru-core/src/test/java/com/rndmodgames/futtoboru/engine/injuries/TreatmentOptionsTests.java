package com.rndmodgames.futtoboru.engine.injuries;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Treatment;
import com.rndmodgames.futtoboru.engine.injuries.Treatments.Option;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-TREAT65: the treatments of an era come from the data; a 1965 club is not offered a bone-setter. */
class TreatmentOptionsTests extends BaseTest {

    private static Treatment hurt(LocalDate day, InjuryKind kind, int base, double luck) {
        Treatment t = new Treatment();
        t.setKind(kind.dataId());
        t.setBaseDays(base);
        t.setLuck(luck);
        t.setHurtOn(LocalDateTime.of(day, java.time.LocalTime.NOON).toLocalDate().atStartOfDay());
        return t;
    }

    private static String name(Treatment t, Option o) {
        return LanguageModLoader.getValue(Treatments.nameKey(t, o));
    }

    @Test
    void the1888SetKeepsItsWordsAndHasNoCortisoneOrOperation() {
        LocalDate day = LocalDate.of(1889, 10, 5);
        assertEquals(List.of(Option.REST, Option.DOCTOR, Option.PLAY), Treatments.options(day));
        Treatment t = hurt(day, InjuryKind.CARRIED_OFF, 30, 0.0);
        assertEquals(List.of(Option.REST, Option.DOCTOR, Option.PLAY), Treatments.options(t),
                "an operation is not offered in 1889, knee or not");
        assertTrue(name(t, Option.DOCTOR).contains("bone-setter"));
        assertTrue(name(t, Option.REST).contains("Sponge"));
    }

    @Test
    void a1965ClubIsOfferedNoBoneSetter() {
        LocalDate day = LocalDate.of(1965, 10, 2);
        List<Option> offered = Treatments.options(day);
        assertTrue(offered.contains(Option.REST) && offered.contains(Option.DOCTOR));
        assertTrue(offered.contains(Option.CORTISONE), "cortisone is offered in 1965");
        assertFalse(offered.contains(Option.PLAY), "the plain 'play him through it' is the 1888 option");
        Treatment t = hurt(day, InjuryKind.PASSENGER, 20, 0.5);
        for (Option o : Treatments.options(t)) {
            String words = name(t, o).toLowerCase();
            assertFalse(words.contains("bone-setter") || words.contains("sponge"), words);
            assertFalse(words.contains("treat_"), "no raw key: " + words);
            assertFalse(Treatments.whyLine(t, o).contains("treat_"));
        }
        assertTrue(name(t, Option.DOCTOR).contains("club doctor"));
        assertEquals(0, Treatments.effect(t, Option.CORTISONE).days(), "cortisone: no days off");
        assertTrue(Treatments.effect(t, Option.CORTISONE).risk() > 0, "...with a risk of it giving way");
        assertTrue(Treatments.effect(t, Option.CORTISONE).wrongDays() > 20);
    }

    @Test
    void theCartilageOperationIsOnlyForAKneeThatKeepsHimOutLong() {
        LocalDate day = LocalDate.of(1965, 10, 2);
        // luck 0.0 -> digits 0 -> a knee; luck 0.0001 -> not a knee
        Treatment knee = hurt(day, InjuryKind.CARRIED_OFF, 30, 0.0);
        Treatment notKnee = hurt(day, InjuryKind.CARRIED_OFF, 30, 0.0001);
        Treatment shortKnee = hurt(day, InjuryKind.CARRIED_OFF, 10, 0.0);
        Treatment knock = hurt(day, InjuryKind.KNOCK, 30, 0.0);
        assertTrue(Treatments.isKnee(knee) && !Treatments.isKnee(notKnee) && !Treatments.isKnee(knock));
        assertTrue(Treatments.options(knee).contains(Option.OPERATION));
        assertFalse(Treatments.options(notKnee).contains(Option.OPERATION));
        assertFalse(Treatments.options(shortKnee).contains(Option.OPERATION), "too short for an operation");
        assertFalse(Treatments.options(knock).contains(Option.OPERATION));
        Treatments.Effect op = Treatments.effect(knee, Option.OPERATION);
        assertTrue(op.cost().signum() > 0, "a fee");
        assertTrue(op.cost().compareTo(Treatments.effect(knee, Option.DOCTOR).cost()) > 0, "dearer than the doctor");
        assertTrue(op.wrongDays() > op.days());
    }

    @Test
    void anOldSaveWithAnOldChoiceStillReads() {
        assertEquals(Option.DOCTOR, Option.ofSaved("DOCTOR"));
        assertEquals(Option.PLAY, Option.ofSaved("PLAY"));
        assertEquals(Option.REST, Option.ofSaved("something-else"));
        assertEquals(Option.PLAY, Option.CORTISONE.behaviour());
        assertEquals(Option.DOCTOR, Option.OPERATION.behaviour());
        // a 1888 man whose choice was saved as DOCTOR: his numbers are the 1888 ones
        Treatment old = hurt(LocalDate.of(1889, 1, 5), InjuryKind.PASSENGER, 20, 0.9);
        assertEquals(12, Treatments.effect(old, Option.DOCTOR).days());
    }
}
