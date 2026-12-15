package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.AiLeanings;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TAC66AI-07: with a real SaveGame (the club's judges are real, most of the other side's men unseen) the AI still
 * names a marker on a clearly better danger man; before the fix every unseen man counted at one flat default and no
 * star could stand out (the 1/600 of the harness).
 */
@Tag("slow")
class AiModernMarkerTests extends BaseTest {

    @Test
    void aClearDangerManIsMarkedWithARealSaveGame() {
        SaveGame game = NewGameFixture.newGame(application);
        List<Club> clubs = game.getAllClubs().stream().filter(c -> c != null && c.getPlayers().size() >= 14)
                .limit(2).collect(Collectors.toList());
        Club us = clubs.get(0);
        Club them = clubs.get(1);
        Player star = null;
        for (Player p : TeamSheets.available(them)) {
            if (p.getPosition() != com.rndmodgames.futtoboru.data.Position.GOALKEEPER && star == null) {
                star = p;
            }
        }
        assertNotNull(star);
        for (Player p : TeamSheets.available(them)) {
            float v = p == star ? 23f : 8f;
            p.setAcceleration(v); p.setSpeed(v); p.setStamina(v); p.setStrength(v); p.setPassing(v);
            p.setKicking(v); p.setDribbling(v); p.setTackling(v); p.setHeading(v); p.setPositioning(v);
            p.setTeamwork(v); p.setDetermination(v); p.setFootballIq(v);
        }
        assertEquals(star, AiModern.dangerMan(game, us, them), "the star stands out to a real club's judges");

        List<Player> fit = TeamSheets.available(us);
        TeamSheet sheet = TeamSelector.pick(us.getId(), TeamShape.FOUR_FOUR_TWO,
                com.rndmodgames.futtoboru.data.ClubStyle.COMBINATION, fit, null);
        Map<Long, Player> squad = fit.stream().collect(Collectors.toMap(Player::getId, p -> p, (a, b) -> a));
        AiLeanings.Identity marking = new AiLeanings.Identity(null, Map.of(), true, List.of(), List.of(), null);
        assertTrue(AiModern.marker(game, us, them, marking, sheet, squad, 1966, "england"), "a marker is named");
        assertEquals(star.getId(), sheet.getSetPieceTakers().getMarkTargetId());
        assertNotNull(sheet.getSetPieceTakers().getMarkerId());
    }
}
