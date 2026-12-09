package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.committee.ComisionElections;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * MGR-12 (D46 headless): the block under a comision directiva's election letters (the opposition's strength; the
 * margin, the confidence, the why line and the paper's line, each judged item a word with stars) builds and fits at
 * 1280x720 and 960x540; another letter gets none.
 */
@Tag("slow")
class ComisionElectionCardLayoutTest extends ScreenHarness {

    private static final float[][] FIT_SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

    private SaveGame save;
    private Club lomas;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        save.setGameDate(LocalDateTime.of(1893, 3, 1, 4, 0));
        Country argentina = new Country();
        argentina.setDataId("argentina");
        lomas = new Club("Test Lomas");
        lomas.setId(save.getIdAllocator().nextId());
        lomas.setCountry(argentina);
        lomas.setClubBalance(new BigDecimal(200));
        List<Club> clubs = new ArrayList<>(save.getAllClubs());
        clubs.add(lomas);
        save.setAllClubs(clubs);
        save.getOwner().setCurrentClubId(lomas.getId());
        CommitteeManager.ensure(save, lomas, RandomSource.seeded(5L));
    }

    private Message letter(String type) {
        for (Message m : save.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                return m;
            }
        }
        return null;
    }

    @Test
    void theNoticeAndTheResultFit() {
        LocalDate when = ComisionElections.dateOf(lomas, 1893);
        RandomSource root = RandomSource.seeded(2L);
        for (LocalDateTime day = save.getGameDate(); !day.toLocalDate().isAfter(when); day = day.plusDays(1)) {
            save.setGameDate(day);
            ComisionElections.day(save, lomas, lomas.getCommittee(), day, root, null);
        }
        Message notice = letter(ComisionElections.MSG_NOTICE);
        Message result = letter(ComisionElections.MSG_RESULT);
        assertNotNull(notice, "the notice came");
        assertNotNull(result, "the result came");
        for (float[] size : FIT_SIZES) {
            for (Message m : new Message[] { notice, result }) {
                Stage stage = stage();
                try {
                    VisTable card = ComisionElectionCard.of(save, m);
                    assertNotNull(card, m.getMessageType());
                    place(stage, size, card);
                    assertFits(stage, card, where(m.getMessageType(), size));
                } finally {
                    stage.dispose();
                }
            }
        }
        VisTable card = ComisionElectionCard.of(save, result);
        assertNotNull(card.findActor("comision-margin"), "the margin, a word with stars");
        assertNotNull(card.findActor("comision-confidence"));
        assertNotNull(card.findActor("comision-why"));
        assertNotNull(card.findActor("comision-press"));
        assertTrue(text(card).contains(lomas.getName()), text(card));
        assertNotNull(ComisionElectionCard.of(save, notice).findActor("comision-threat"));
        Message other = new Message();
        other.setMessageType("LEAGUE_COMPLETE");
        assertNull(ComisionElectionCard.of(save, other));
        assertEquals(1, save.getAllMessages().stream()
                .filter(m -> ComisionElections.MSG_RESULT.equals(m.getMessageType())).count());
    }
}
