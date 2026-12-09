package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Family;
import com.rndmodgames.futtoboru.data.Kin;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.jobs.SuccessionCare;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.NameSex;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.inbox.DoctorLetterActions;

/** SUCC-14R (D83): the schooling letter decides a player's child's path; football sons join the boys; the doctor's button. */
@Tag("slow")
class SuccKidsReconcileTest extends ScreenHarness {

    private SaveGame save;
    private Person owner;
    private LocalDate today;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        owner = save.getOwner();
        today = save.getGameDate().toLocalDate();
        if (owner.getFamily() == null) {
            owner.setFamily(new Family());
        }
    }

    private Kin child(NameSex sex) {
        Kin k = new Kin(Kin.CHILD, "John", "Watson", today.minusYears(13), sex);
        owner.getFamily().getChildren().add(k);
        return k;
    }

    @Test
    void aPlayersChildWhoseLetterChoseTradeTakesTrade() {
        Kin k = child(NameSex.MALE);
        k.setSchooling("trade");
        FamilyKids.step(owner, owner.getFamily(), k, "england", today, RandomSource.seeded(3L), true);
        assertEquals(FamilyKids.TRADE, k.getPath());
    }

    @Test
    void aPlayersChildWaitsForTheLetterAndAGroundStaffLapseMeansFootball() {
        Kin k = child(NameSex.MALE);
        FamilyKids.step(owner, owner.getFamily(), k, "england", today, RandomSource.seeded(3L), true);
        assertNull(k.getPath());
        k.setSchooling("ground-staff");
        FamilyKids.step(owner, owner.getFamily(), k, "england", today, RandomSource.seeded(3L), true);
        assertEquals(FamilyKids.FOOTBALL, k.getPath());
    }

    @Test
    void aSiblingsChildTakesASeededPath() {
        Kin k = child(NameSex.MALE);
        FamilyKids.step(owner, owner.getFamily(), k, "england", today, RandomSource.seeded(3L));
        assertNotNull(k.getPath());
        assertTrue(FamilyKids.PATHS.contains(k.getPath()));
    }

    @Test
    void aFootballSonEntersTheClubsBoys() {
        Kin k = child(NameSex.MALE);
        k.setSchooling("ground-staff");
        int before = save.getBoys().size();
        FamilyKids.step(owner, owner.getFamily(), k, "england", today, RandomSource.seeded(3L), true);
        Boy b = FamilyKids.joinBoys(save, owner, k, today, RandomSource.seeded(4L));
        assertNotNull(b);
        assertEquals(before + 1, save.getBoys().size());
        assertTrue(b.getFollowedBy().contains(owner.getCurrentClubId()));
        assertNotNull(k.getPersonId());
        assertEquals("John", b.getPlayer().getPerson().getName());
    }

    @Test
    void theDoctorButtonOpensTheChoiceScreen() {
        owner.setBirthDate(save.getGameDate().minusYears(66).minusDays(10));
        Message letter = new Message();
        letter.setMessageType(SuccessionCare.MSG_DOCTOR);
        AtomicInteger opened = new AtomicInteger();
        VisTable t = DoctorLetterActions.of(save, letter, () -> {
        }, opened::incrementAndGet);
        assertNotNull(t);
        com.badlogic.gdx.scenes.scene2d.Actor b = t.findActor(DoctorLetterActions.BUTTON_NAME);
        assertNotNull(b);
        b.fire(new ChangeListener.ChangeEvent());
        assertNotNull(save.getSuccession());
        assertEquals(1, opened.get());
        assertFalse(SuccessionCare.canHandOver(save));
    }
}
