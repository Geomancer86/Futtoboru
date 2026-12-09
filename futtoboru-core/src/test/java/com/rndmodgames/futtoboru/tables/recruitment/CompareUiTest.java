package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.squad.PlayersListTable;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CMP-UI-01: the general two-man comparison. The model shows our man fully and another club's man only as the judges
 * see him (what only his own club knows stays unknown); the dialog opens from a squad row and from a player mention
 * at 1280x720 and 2560x1440, fits, and Esc closes it.
 */
@Tag("slow") // loads the autumn save
class CompareUiTest extends ScreenHarness {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";

    private SaveGame game;
    private Club mine;
    private Player ours;
    private Player theirs;

    private void load() throws IOException {
        String text;
        try (InputStream raw = getClass().getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        game = result.getGame();
        NewGameFixture.bind(application, game);
        GameOptions.reset();
        mine = game.getCurrentClub();
        ours = mine.getPlayers().stream().filter(p -> p != null && p.getPerson() != null).findFirst().orElseThrow();
        for (Club c : game.getAllClubs()) {
            if (c != mine && c.getPlayers() != null) {
                theirs = c.getPlayers().stream().filter(p -> p != null && p.getPerson() != null).findFirst()
                        .orElse(null);
                if (theirs != null) {
                    break;
                }
            }
        }
        assertNotNull(theirs, "another club has a man");
    }

    @Test
    void ownManIsKnownAnotherClubsManIsNotBeyondTheJudges() throws IOException {
        load();
        LocalDateTime today = game.getGameDate();
        PlayerComparison.Side a = PlayerComparison.side(game, application.random(), ours, today);
        PlayerComparison.Side b = PlayerComparison.side(game, application.random(), theirs, today);
        assertTrue(a.own());
        assertNotNull(a.condition(), "our man's condition is known");
        assertNotNull(a.spirits(), "our man's spirits are known");
        assertFalse(b.own());
        assertNull(b.wage(), "another club's wage stays unknown");
        assertNull(b.contract(), "another club's contract stays unknown");
        assertNull(b.condition(), "another club's fitness stays unknown");
        assertNull(b.spirits(), "another club's spirits stay unknown");
        assertFalse(b.words().isEmpty(), "the judges still have words (or 'not seen yet')");
        assertNotNull(b.stars());
        assertFalse(b.position().isEmpty());
    }

    @Test
    void pickerOffersLastViewedFirstAndNeverTheManHimself() throws IOException {
        load();
        List<Player> men = CompareDialog.candidates(game, ours, theirs);
        assertFalse(men.isEmpty());
        assertEquals(theirs, men.get(0), "the last man viewed comes first");
        assertFalse(men.contains(ours));
        assertEquals(men.size(), new ArrayList<>(new java.util.LinkedHashSet<>(men)).size(), "no repeats");
    }

    @Test
    void fromASquadRowAt1280x720() throws IOException {
        fromASquadRow(SIZES[0]);
    }

    @Test
    void fromASquadRowAt2560x1440() throws IOException {
        fromASquadRow(SIZES[1]);
    }

    @Test
    void fromAPlayerMentionAt1280x720() throws IOException {
        fromAMention(SIZES[0]);
    }

    @Test
    void fromAPlayerMentionAt2560x1440() throws IOException {
        fromAMention(SIZES[1]);
    }

    private void fromASquadRow(float[] size) throws IOException {
        load();
        Stage stage = stage();
        try {
            PlayersListTable list = new PlayersListTable(application);
            list.setCurrentPlayers(new ArrayList<>(mine.getPlayers()));
            list.updateDynamicComponents();
            place(stage, size, list);
            TextButton row = null;
            for (TextButton b : collect(list, TextButton.class)) {
                if (b.getName() != null && b.getName().equals(PlayersListTable.COMPARE_ROW + ours.getId())) {
                    row = b;
                }
            }
            assertNotNull(row, "the squad row of our man has a compare button");
            press(row);
            assertDialogFlow(stage, size, where("squad row compare", size));
        } finally {
            UiDialogs.closeOpen();
            stage.dispose();
        }
    }

    private void fromAMention(float[] size) throws IOException {
        load();
        Stage stage = stage();
        try {
            EntityLink link = EntityLink.mention(null, application, ours, "A man");
            Table holder = new Table();
            holder.add(link);
            place(stage, size, holder);
            assertTrue(link.compare(), "a player mention has the compare action");
            assertDialogFlow(stage, size, where("player mention compare", size));
        } finally {
            UiDialogs.closeOpen();
            stage.dispose();
        }
    }

    /** the picker is open on the stage: pick another club's man, read both, fit, Esc closes */
    private void assertDialogFlow(Stage stage, float[] size, String where) {
        assertTrue(UiDialogs.isOpenOn(stage), where + ": the picker opened");
        CompareDialog dialog = collect(stage.getRoot(), CompareDialog.class).get(0);
        settle(stage);
        fitsStage(stage, dialog, where + " picker");
        // our men fill the picker; pick the first one offered
        TextButton pick = null;
        for (TextButton b : collect(dialog, TextButton.class)) {
            if (b.getName() != null && b.getName().startsWith(CompareDialog.PICK_PREFIX)) {
                pick = b;
                break;
            }
        }
        assertNotNull(pick, where + ": the picker lists men");
        press(pick);
        settle(stage);
        fitsStage(stage, dialog, where + " comparison");
        assertFits(stage, dialog, where);
        String shown = text(dialog);
        assertTrue(shown.contains(LanguageModLoader.getValue("squad_col_wage")), where + ": wage row");
        assertNotNull(buttonLabelled(dialog, LanguageModLoader.getValue("compare_choose_another")));
        // a second man of another club: his wage is not ours to know
        PlayerComparison.Side other = PlayerComparison.side(game, application.random(), theirs,
                game.getGameDate());
        assertNull(other.wage());
        // Esc closes it
        com.badlogic.gdx.scenes.scene2d.InputEvent esc = new com.badlogic.gdx.scenes.scene2d.InputEvent();
        esc.setType(com.badlogic.gdx.scenes.scene2d.InputEvent.Type.keyDown);
        esc.setKeyCode(Input.Keys.ESCAPE);
        dialog.fire(esc);
        // handled by the card (never reaches the screen behind) and the card starts to hide: its fade-out is queued
        // (a headless stage does not run the actions, so the removal itself is not waited for)
        assertTrue(esc.isHandled() && esc.isStopped(), where + ": Esc is the card's own");
        assertTrue(!dialog.hasParent() || dialog.getActions().size > 1, where + ": Esc closes the card");
        UiDialogs.closeOpen();
        assertFalse(UiDialogs.isOpenOn(stage), where + ": the card is gone");
    }

    private static void fitsStage(Stage stage, CompareDialog dialog, String where) {
        float[] b = bounds(dialog);
        assertTrue(b[0] >= -EPS && b[1] >= -EPS && b[2] <= stage.getWidth() + EPS && b[3] <= stage.getHeight() + EPS,
                where + ": the card " + b[0] + "," + b[1] + ".." + b[2] + "," + b[3] + " is past the stage "
                        + stage.getWidth() + "x" + stage.getHeight());
    }
}
