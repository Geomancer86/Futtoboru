package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;

/**
 * POS-91: a squad position may name the forward line only ({@code forward}: the game gives the man the least-held
 * forward slot of his squad) and may name its source page directly (an http(s) link).
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class Pos91PositionTests {

    private static final String SQUADS = "core/seasons/1888-89/squads.json";
    private static final String DEWHURST = "\"fred-dewhurst-1863\": { \"position\": \"inside-right\", \"source\": \"players-1888-89-line\" }";
    private static final String ROSS = "\"jimmy-ross-1866\": { \"position\": \"inside-left\", \"source\": \"players-1888-89-line\" }";

    @Test
    void lineForwardsTakeTheLeastHeldForwardSlotsAndLinksAreSources() {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        String text = base.read(SQUADS);
        assertTrue(text.contains(DEWHURST) && text.contains(ROSS), "fixture lines moved");
        String squads = text
                .replace(DEWHURST, "\"fred-dewhurst-1863\": { \"position\": \"forward\", \"source\": \"https://en.wikipedia.org/wiki/Fred_Dewhurst\" }")
                .replace(ROSS, "\"jimmy-ross-1866\": { \"position\": \"forward\", \"source\": \"https://en.wikipedia.org/wiki/Jimmy_Ross\" }");
        GameData data = GameData.load(withSquads(base, squads));
        assertEquals("", data.getReport().errorsText());
        Map<String, Position> positions = data.squadPositions(data.squadOf("preston-north-end"));
        // Preston's other forwards hold IR 1, IL 0, CF 2, RW 2, LW 2: Dewhurst (first in the squad) takes the inside
        // left, then Ross the inside right (IR and IL tie at 1; the inside right comes first)
        assertEquals(Position.INSIDE_LEFT, positions.get("fred-dewhurst-1863"));
        assertEquals(Position.INSIDE_RIGHT, positions.get("jimmy-ross-1866"));
        assertEquals(Position.GOALKEEPER, positions.get("james-trainer-1863"), "slot entries unchanged");
    }

    @Test
    void anUnknownSourceOrPositionIsStillAnError() {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        String squads = base.read(SQUADS)
                .replace(DEWHURST, "\"fred-dewhurst-1863\": { \"position\": \"wizard\", \"source\": \"players-1888-89-line\" }")
                .replace(ROSS, "\"jimmy-ross-1866\": { \"position\": \"forward\", \"source\": \"en.wikipedia.org/wiki/Jimmy_Ross\" }");
        String errors = GameData.load(withSquads(base, squads)).getReport().errorsText();
        assertTrue(errors.contains("wizard"), errors); // TAC65-01: striker is a v2 place now
        assertTrue(errors.contains("en.wikipedia.org/wiki/Jimmy_Ross"), errors);
    }

    private static GameData.Source withSquads(GameData.Source base, String squads) {
        return new GameData.Source() {
            @Override
            public String read(String path) {
                return path.equals(SQUADS) ? squads : base.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        };
    }
}
