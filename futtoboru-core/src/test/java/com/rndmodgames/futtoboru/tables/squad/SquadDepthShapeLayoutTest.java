package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POS-b (D31), headless: the squad depth chart at 960x540 reads the club's own shape: a 4-2-4 club shows a defence
 * of full backs and centre-halves, a midfield and an attack (one card per line of the shape), a 2-3-5 club the four
 * lines of 1888; everything fits the panel and every man is a player link.
 */
@Tag("slow") // boots the headless application (~3 s)
class SquadDepthShapeLayoutTest extends ScreenHarness {

    private static final float[] SMALL = { 960, 540, 1 };

    private static long nextId = 9_000_000L;

    private static Player at(Position pos) {
        Player p = new Player();
        p.setId(nextId++);
        p.setPosition(pos);
        return p;
    }

    private static Club club(TeamShape shape, Position... positions) {
        Club c = new Club();
        c.setId(nextId++);
        List<Player> men = new ArrayList<>();
        for (Position pos : positions) {
            men.add(at(pos));
        }
        c.setPlayers(men);
        c.setTeamSheet(new TeamSheet(c.getId(), shape, ClubStyle.COMBINATION));
        return c;
    }

    @Test
    void aFourTwoFourDepthChartFitsAt960x540() {
        GameOptions.reset();
        Club club = club(TeamShape.FOUR_TWO_FOUR, Position.GOALKEEPER, Position.GOALKEEPER, Position.FULL_BACK,
                Position.FULL_BACK, Position.FULL_BACK, Position.CENTRE_HALF, Position.WING_HALF, Position.WING_HALF,
                Position.HALF_BACK, Position.RIGHT_WING, Position.STRIKER, Position.STRIKER, Position.INSIDE_LEFT);
        String shown = layOut(club, "4-2-4 depth");
        assertTrue(shown.contains("4-2-4"), "the intro names the club's shape");
        for (Position.Line line : Position.Line.values()) {
            String name = LanguageModLoader.getValue(SquadDepthTable.lineNameKey(line, TeamShape.FOUR_TWO_FOUR));
            assertTrue(shown.contains(name), "the " + line + " line is named (" + name + ")");
        }
        assertTrue(shown.contains(LanguageModLoader.getValue(Position.CENTRE_HALF.labelKey())),
                "the defence names its centre-half place");
        assertTrue(shown.contains(LanguageModLoader.getValue(Position.FULL_BACK.labelKey())),
                "the defence names its full-back place");
    }

    @Test
    void aTwoThreeFiveDepthChartKeepsTheFourLinesOf1888() {
        GameOptions.reset();
        Club club = club(TeamShape.TWO_THREE_FIVE, Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
                Position.FULL_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING,
                Position.INSIDE_RIGHT, Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING);
        String shown = layOut(club, "2-3-5 depth");
        for (Position.Line line : Position.Line.values()) {
            String name = LanguageModLoader.getValue(SquadDepthTable.lineNameKey(line));
            assertTrue(shown.contains(name), "the " + line + " line is named (" + name + ")");
        }
    }

    /** lays the chart out at 960x540, checks it fits, one card per line, one link per man; @return its text */
    private String layOut(Club club, String what) {
        Stage stage = stage();
        try {
            SquadDepthTable depth = new SquadDepthTable(application);
            depth.show(club);
            place(stage, SMALL, depth);
            String where = where(what, SMALL);
            assertFits(stage, depth, where);
            long cards = collect(depth, VisTable.class).stream()
                    .filter(t -> SquadDepthTable.DEPTH_LINE_CARD.equals(t.getName())).count();
            assertEquals(4, cards, where + ": one card per line of the shape");
            long links = collect(depth, EntityLink.class).stream()
                    .filter(l -> SquadDepthTable.DEPTH_MAN_LINK.equals(l.getName())).count();
            assertEquals(club.getPlayers().size(), links, where + ": one player link per man");
            return text(depth);
        } finally {
            stage.dispose();
        }
    }
}
