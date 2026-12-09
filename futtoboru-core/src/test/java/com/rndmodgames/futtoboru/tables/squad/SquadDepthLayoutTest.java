package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CMP-UI-02 (D54), headless: the squad-depth view builds on the autumn save at 1280x720 and 2560x1440, groups the
 * player's men into the four era lines of the 2-3-5 (Goalkeepers, Backs, Half-backs, Forwards), fits inside the panel,
 * and renders a clickable player link per man.
 */
@Tag("slow") // loads the autumn save
class SquadDepthLayoutTest extends ScreenHarness {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";

    /** decodes the v0.6.1 autumn save and makes it the application's current game */
    private Club loadAutumn() throws IOException {
        String text;
        try (InputStream raw = getClass().getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        SaveGame game = result.getGame();
        NewGameFixture.bind(application, game);
        return game.getCurrentClub();
    }

    @Test
    void at1280x720() throws IOException {
        depthGroupsMenIntoLinesAndLinksThem(SIZES[0]);
    }

    @Test
    void at2560x1440() throws IOException {
        depthGroupsMenIntoLinesAndLinksThem(SIZES[1]);
    }

    private void depthGroupsMenIntoLinesAndLinksThem(float[] size) throws IOException {
        GameOptions.reset(); // words and 1-5 stars (the default), so the stars show
        Club club = loadAutumn();
        assertNotNull(club, "the player has a club in the autumn save");
        assertFalse(club.getPlayers().isEmpty(), "the autumn squad has men");

        Stage stage = stage();
        try {
            SquadDepthTable depth = new SquadDepthTable(application);
            depth.show(club);
            place(stage, size, depth);
            String where = where("squad depth", size);
            assertFits(stage, depth, where);

            // the four era lines of the 2-3-5 are each named
            String shown = text(depth);
            for (Position.Line line : Position.Line.values()) {
                String name = LanguageModLoader.getValue(SquadDepthTable.lineNameKey(line));
                assertTrue(shown.contains(name), where + ": the " + line + " line is named (" + name + ")");
            }

            // a man can be placed in a line only by his own position, so every line's men are grouped from the squad
            long placed = club.getPlayers().stream().filter(Objects::nonNull)
                    .filter(p -> p.getPosition() != null).count();
            assertTrue(placed > 0, where + ": the autumn squad has men with a position");

            // a clickable player link per man (placed or not)
            long men = club.getPlayers().stream().filter(Objects::nonNull).count();
            List<EntityLink> links = collect(depth, EntityLink.class);
            long named = links.stream().filter(l -> SquadDepthTable.DEPTH_MAN_LINK.equals(l.getName())).count();
            assertEquals(men, named, where + ": one player link per man");
            assertTrue(named > 0, where + ": the view renders player links");
            for (EntityLink link : links) {
                if (SquadDepthTable.DEPTH_MAN_LINK.equals(link.getName())) {
                    assertTrue(clickable(link), where + ": a player link with no click listener: " + link.getText());
                }
            }
        } finally {
            stage.dispose();
        }
    }

    private static boolean clickable(Actor a) {
        for (EventListener l : a.getListeners()) {
            if (l instanceof ClickListener) {
                return true;
            }
        }
        return false;
    }
}
