package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * FIX-APPLICANTS (D31, found in the 1888-93 career): close-season approaches were allowed while the club had men to
 * spare, then each consented move went through at the Council's approval and left the club with ten on 1 September
 * (Linfield, the bot's club after a dismissal, 1889). The approval now checks again, for every club: one that can no
 * longer spare the man objects and keeps him.
 */
class ConsentedMoveFloorTests extends BaseTest {

    @Test
    void aClubAtElevenMenKeepsAManWhoseConsentedMoveFallsDue() {
        LocalDateTime day = LocalDateTime.of(1889, 7, 31, 12, 0);
        for (long seed = 1; seed <= 20; seed++) {
            EngineTestWorld world = new EngineTestWorld(new com.rndmodgames.futtoboru.game.Futtoboru(seed), 2);
            Club from = world.club(0);
            Club to = world.club(1);
            for (Club c : world.clubs) {
                for (Player p : c.getPlayers()) {
                    p.setId(world.game.getIdAllocator().nextId());
                }
            }
            Player man = from.getPlayers().get(0);
            Registration r = new Registration(man.getId(), to.getId(), 1889, day.minusDays(14));
            r.setProfessional(true);
            r.setFromClub(from.getId());
            r.setConsent(true);
            r.setApproval(day);
            world.game.getRegistrations().add(r);

            Registrations.daily(world.game, day, RandomSource.seeded(seed));

            assertEquals(11, from.getPlayers().size(), "seed " + seed + ": the club kept eleven men");
            assertTrue(from.getPlayers().contains(man), "seed " + seed);
            assertFalse(to.getPlayers().contains(man), "seed " + seed);
            assertEquals(Registration.REFUSED, r.getStatus(), "seed " + seed);
        }
    }
}
