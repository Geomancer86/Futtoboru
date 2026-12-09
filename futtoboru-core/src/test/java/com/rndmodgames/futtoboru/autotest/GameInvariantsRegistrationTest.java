package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-RED7: the "registered with two clubs" invariant asks for the FA Council's consent only where
 * {@code recruitment/rules.json} does (1888: a professional's second registration); an amateur let go in mid-season
 * may register with another club.
 */
class GameInvariantsRegistrationTest extends BaseTest {

    private static final LocalDateTime NOV = LocalDateTime.of(1888, 11, 15, 4, 0);
    private static final LocalDateTime APR = LocalDateTime.of(1889, 4, 10, 4, 0);

    private static SaveGame game(Registration... regs) {
        SaveGame game = new SaveGame();
        List<Club> clubs = new ArrayList<>();
        for (long id = 1; id <= 2; id++) {
            Club c = new Club("Club " + id);
            c.setId(id);
            clubs.add(c);
        }
        game.setAllClubs(clubs);
        game.getRegistrations().addAll(List.of(regs));
        return game;
    }

    private static Registration approved(long club, LocalDateTime signed, boolean professional) {
        Registration r = new Registration(7L, club, 1888, signed);
        r.setProfessional(professional);
        r.setApproval(signed);
        r.setStatus(Registration.APPROVED);
        return r;
    }

    @Test
    void anAmateursSecondRegistrationNeedsNoConsent() {
        SaveGame game = game(approved(1, NOV, false), approved(2, APR, false));
        assertDoesNotThrow(() -> GameInvariants.signingsAreSound("here", game));
    }

    @Test
    void aProfessionalsSecondRegistrationWithoutConsentFails() {
        SaveGame game = game(approved(1, NOV, false), approved(2, APR, true));
        AssertionError e = assertThrows(AssertionError.class, () -> GameInvariants.signingsAreSound("here", game));
        assertTrue(e.getMessage().contains("is registered with clubs 1 and 2 in 1888"), e.getMessage());
    }

    @Test
    void aConsentedProfessionalMoveIsSound() {
        Registration second = approved(2, APR, true);
        second.setConsent(true);
        second.setFromClub(1L);
        SaveGame game = game(approved(1, NOV, true), second);
        assertDoesNotThrow(() -> GameInvariants.signingsAreSound("here", game));
    }
}
