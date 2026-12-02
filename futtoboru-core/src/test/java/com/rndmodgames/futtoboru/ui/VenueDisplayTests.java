package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * PT1-14: a friendly at Chatham Town showed a coloured square beside the venue. Grounds without a picture (Chatham's
 * Lines and every other non-League host's) fell back to a panel drawn with the skin's {@code border}, the orange
 * highlight. Every club of the 1888-89 world must show a real ground name, a kit colour, and no coloured box.
 */
class VenueDisplayTests extends BaseTest {

    private static final LocalDate KICK_OFF = LocalDate.of(1888, 9, 22);

    @Test
    void everyClubOfThe1888WorldHasANamedGroundAndAKit() {
        List<Club> clubs = DatabaseLoader.getInstance().getClubs();
        assertTrue(clubs.size() >= 35, "the 1888-89 world: " + clubs.size() + " clubs");
        List<String> missing = new ArrayList<>();
        for (Club club : clubs) {
            Stadium ground = club.getStadium();
            String id = GroundArt.groundId(ground);
            if (id == null) {
                missing.add(club.getDataId() + ": no ground");
                continue;
            }
            if (DatabaseLoader.getInstance().getGroundByDataId(id) == null) {
                missing.add(club.getDataId() + ": unknown ground " + id);
            }
            String name = GroundArt.venueName(ground, club);
            if (name == null || name.isBlank() || !name.equals(ground.getName())) {
                missing.add(club.getDataId() + ": ground name fell back to `" + name + "`");
            }
            String kit = MatchPreviewData.kitPath(club, KICK_OFF);
            if (kit == null || !Gdx.files.internal(kit).exists()) {
                missing.add(club.getDataId() + ": no kit (" + kit + ")");
            }
        }
        assertTrue(missing.isEmpty(), "venue display gaps: " + missing);
    }

    @Test
    void chathamPlaysOnTheLines() {
        Club chatham = DatabaseLoader.getInstance().getClubByDataId("chatham-town");
        assertNotNull(chatham);
        assertEquals("great-lines-chatham", GroundArt.groundId(chatham));
        assertEquals("The Lines", GroundArt.venueName(chatham.getStadium(), chatham));
    }

    @Test
    void missingPictureIsNeverAColouredBox() {
        assertNull(GroundArt.placeholderDrawable(true), "a thumbnail without a picture is an empty space");
        String panel = GroundArt.placeholderDrawable(false);
        assertFalse(panel.startsWith("border"), "the border drawables are the highlight/warning colours: " + panel);
        assertFalse(panel.contains("red") || panel.contains("blue") || panel.contains("error"), panel);
    }

    @Test
    void missingGroundFallsBackToTheHomeClubsGround() {
        Club home = new Club();
        home.setName("Chatham Town");
        assertEquals(LanguageModLoader.format("ground_of_club", "Chatham Town"), GroundArt.venueName(null, home));
        assertTrue(GroundArt.venueName(new Stadium(), home).contains("Chatham Town"));
        assertEquals(LanguageModLoader.getValue("match_unknown_ground"), GroundArt.venueName(null, null));
    }
}
