package com.rndmodgames.futtoboru.tables.match.preview;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.matchday.OppositionWatchTrip;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.team.RivalView;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/** OPP-PUBLIC (D31): the player's opposition card shows only public absences unless the club watched the rival. */
@Tag("slow")
class OppPublicTests extends ScreenHarness {

    private static void hurt(Player p, int days) {
        p.setInjury(new PlayerInjury(InjuryKind.KNOCK, LocalDateTime.of(1888, 9, 1, 0, 0), days, null));
    }

    private static boolean names(List<OppositionData.Text> out, Player p) {
        return out.stream().anyMatch(t -> t.args().contains(TeamSheets.nameOf(p)));
    }

    private static long lines(List<OppositionData.Text> out) {
        return out.stream().filter(t -> t.key().equals("opp_out_line")).count();
    }

    @Test
    void aTrainingKnockIsHiddenUntilWatchedButALongLayoffIsAlwaysShown() {
        application.setSeed(1888L);
        SaveGame save = NewGameFixture.newGame(application);
        Club mine = save.getCurrentClub();
        Club rival = save.getAllClubs().stream().filter(c -> c != mine && c.getId() != null && c.getPlayers() != null
                && c.getPlayers().size() > 12).findFirst().orElseThrow();
        List<Player> men = rival.getPlayers().stream().filter(TeamSheets::isAvailable).limit(2).toList();
        Player knock = men.get(0);
        Player layoff = men.get(1);
        hurt(knock, 5);
        hurt(layoff, 40);

        List<OppositionData.Text> hidden = OppositionData.out(rival, false);
        assertFalse(names(hidden, knock), "a training knock is not in the papers");
        assertTrue(names(hidden, layoff), "a long layoff is public");
        assertTrue(hidden.stream().anyMatch(t -> t.key().equals("opp_out_private")), "a why line says some are hidden");
        assertTrue(RivalView.publicAbsence(knock, Availability.Reason.SUSPENDED), "a suspension is public");
        assertTrue(RivalView.publicAbsence(knock, Availability.Reason.FA_SUSPENDED), "an FA ban is public");

        // watched within seven days: the same flag the screens read turns true and the card is exact
        LocalDateTime when = save.getGameDate();
        Match ours = new Match();
        ours.setId(987654L);
        ours.setMatchDateTime(when);
        mine.getScheduledMatches().add(ours);
        assertFalse(RivalView.scouted(save, mine, rival, when));
        OppositionWatchTrip trip = new OppositionWatchTrip(mine.getId(), rival.getId(), ours.getId(), null, "k",
                "trainer", "x", when, 0);
        trip.setSeen(true);
        save.getOppositionWatches().add(trip);
        assertTrue(RivalView.scouted(save, mine, rival, when));
        List<OppositionData.Text> exact = OppositionData.out(rival, true);
        assertTrue(names(exact, knock));
        assertTrue(names(exact, layoff));
        assertFalse(exact.stream().anyMatch(t -> t.key().equals("opp_out_private")));
        assertTrue(lines(exact) > lines(hidden));
    }
}
