package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable;
import com.rndmodgames.futtoboru.tables.recruitment.CandidatesScreenTable;

/**
 * FIX-ARG-WORLD, headless: an Argentine club's Authority screen lists the AAFL (not the Football League, the FA and
 * IFAB) and no League committee or FA council offices; its Candidates screen says why it shows British pools (no
 * pool for its country; ARG-POOL: Argentina has one now, a Uruguayan club still sees the line). Both fit the window. An English club's pages keep the three bodies and the offices card.
 */
@Tag("slow")
class ArgentineDeskLayoutTest extends ScreenHarness {

    private SaveGame save;
    private Club english;
    private Club lomas;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        english = save.getCurrentClub();
        save.setGameDate(LocalDateTime.of(1893, 1, 1, 4, 0));
        Country argentina = new Country();
        argentina.setDataId("argentina");
        argentina.setCommonName("Argentina");
        lomas = new Club("Test Lomas");
        lomas.setId(save.getIdAllocator().nextId());
        lomas.setCountry(argentina);
        List<Club> clubs = new ArrayList<>(save.getAllClubs());
        clubs.add(lomas);
        save.setAllClubs(clubs);
    }

    @Test
    void anArgentineClubSeesItsOwnBodyAndNoBritishOffices() {
        save.getOwner().setCurrentClubId(lomas.getId());
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                AuthorityScreenTable screen = new AuthorityScreenTable(application);
                place(stage, size, screen);
                String where = where("authority, Argentina", size);
                assertNotNull(screen.findActor(AuthorityScreenTable.BODY_ROW_PREFIX + "aafl"), where + ": the AAFL");
                assertNull(screen.findActor(AuthorityScreenTable.BODY_ROW_PREFIX + "football-league"), where);
                assertNull(screen.findActor(AuthorityScreenTable.BODY_ROW_PREFIX + "fa"), where);
                assertNull(screen.findActor(AuthorityScreenTable.OFFICES_CARD_NAME), where + ": no British offices");
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
            stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(lomas);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("candidates, Argentina", size);
                // ARG-POOL: Argentina has its own pool regions now: no "these are the British regions" line
                assertNull(screen.findActor(CandidatesScreenTable.NO_HOME_POOL_NAME), where + ": its own pool");
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
            stage = stage();
            try {
                // a country with no pool region still gets the why line
                Country uruguay = new Country();
                uruguay.setDataId("uruguay");
                uruguay.setCommonName("Uruguay");
                Club montevideo = new Club("Test Montevideo");
                montevideo.setId(save.getIdAllocator().nextId());
                montevideo.setCountry(uruguay);
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(montevideo);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("candidates, Uruguay", size);
                assertNotNull(screen.findActor(CandidatesScreenTable.NO_HOME_POOL_NAME), where + ": the why line");
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void anEnglishClubKeepsTheThreeBodiesAndTheOffices() {
        save.getOwner().setCurrentClubId(english.getId());
        Stage stage = stage();
        try {
            AuthorityScreenTable screen = new AuthorityScreenTable(application);
            place(stage, SIZES[0], screen);
            for (String body : List.of("football-league", "fa", "ifab")) {
                assertNotNull(screen.findActor(AuthorityScreenTable.BODY_ROW_PREFIX + body), body);
            }
            assertNotNull(screen.findActor(AuthorityScreenTable.OFFICES_CARD_NAME), "the offices card");
            CandidatesScreenTable candidates = new CandidatesScreenTable(application);
            candidates.setCurrentClub(english);
            candidates.updateDynamicComponents();
            assertNull(candidates.findActor(CandidatesScreenTable.NO_HOME_POOL_NAME), "England has its pools");
        } finally {
            stage.dispose();
        }
    }
}
