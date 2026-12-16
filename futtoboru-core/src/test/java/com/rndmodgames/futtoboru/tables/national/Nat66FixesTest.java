package com.rndmodgames.futtoboru.tables.national;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.jobs.SecretaryFame;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.person.PersonDisplay;

/** REV-NAT66: a national manager's post reads as the side's manager, his name does not fade as idle, a competition shows its name. */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class Nat66FixesTest extends ScreenHarness {

    @Test
    void aNationalManagerIsNotASecretaryOutOfWork() {
        application.setSeed(1966L);
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1966, 6, 1, 4, 0));
        NationalJob.appoint(game, "england", LocalDate.of(1966, 6, 1), true, null);
        String post = PersonDisplay.postName(game.getOwner(), game.getOwner(), game);
        assertTrue(post.contains("England"), post);
        int before = game.getOwner().getFameLog().size();
        SecretaryFame.monthly(game);
        assertEquals(before, game.getOwner().getFameLog().size(), "no idle line for a national manager");
        String name = NationalUx.competitionName("british-home-championship");
        assertNotEquals("british-home-championship", name);
        assertFalse(name.isBlank());
    }
}
