package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;

/**
 * FIX-STARTPOST (D31): the New Game card names the post the game then gives. In 1925-26 (England's manager rung from
 * 1921) and 1888-89 (the secretary-manager from 1884): unsourced clubs reach a rung a seeded few years
 * later, bigger grounds earlier; every League club's previewed rung
 * equals the rung it latches at the start, and the player's own post equals his card.
 */
@Tag("slow")
class StartPostPreviewAgreementTests extends BaseTest {

    private static final long SEED = 1925L;

    @AfterAll
    static void reset() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theCardAndTheGameAgreeInATransitionYear() {
        List<String> wrong = new ArrayList<>();
        for (long seed : new long[] { SEED, 7L }) {
            for (WorldMode mode : List.of(WorldMode.HISTORICAL, WorldMode.LIVING_HISTORY)) {
                wrong.addAll(agree("1925-26", "huddersfield-town", mode, seed));
                wrong.addAll(agree("1888-89", "preston-north-end", mode, seed));
            }
        }
        assertTrue(wrong.isEmpty(), "the card names another post than the game gives: " + wrong);
    }

    private static List<String> agree(String seasonId, String clubId, WorldMode mode, long seed) {
        Futtoboru app = new Futtoboru(seed);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season offered = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if (seasonId.equals(o.season().getDataId())) {
                offered = o.season();
            }
        }
        assertNotNull(offered, seasonId + " is offered");
        Season season = builder.useSeason(offered);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country england = db.getCountryByDataId("england");
        Profession manager = db.getProfessionByDataId(Profession.MANAGER);

        // the card of every English club, before the game exists
        Map<String, String> previewed = new LinkedHashMap<>();
        for (Club club : db.getClubsByCountry(england)) {
            if (club != null && club.getDataId() != null) {
                NewCareerChoices card = new NewCareerChoices().season(season).profession(manager).club(club)
                        .seed(seed).worldMode(mode);
                previewed.put(club.getDataId(), builder.startPost(card).rung());
            }
        }
        assertTrue(previewed.size() >= 20, "English clubs previewed: " + previewed.size());
        assertTrue(new java.util.HashSet<>(previewed.values()).size() > 1,
                seasonId + " is a transition year (two rungs at once): " + previewed);

        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1885, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        NewCareerChoices choices = new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(manager).club(db.getClubByDataId(clubId)).seed(seed)
                .worldMode(mode);
        String card = builder.startPost(choices).rung();
        SaveGame game = builder.start(choices);

        List<String> wrong = new ArrayList<>();
        String tag = seasonId + " " + mode + " seed " + seed + ": ";
        if (!java.util.Objects.equals(card, game.getOwner().getContractTitle())) {
            wrong.add(tag + "player card " + card + ", game " + game.getOwner().getContractTitle());
        }
        Map<String, String> latched = new LinkedHashMap<>();
        for (Club club : game.getAllClubs()) {
            if (club != null && previewed.containsKey(club.getDataId())) {
                latched.put(club.getDataId(), club.getRung());
                // the dates alone, on the started world (every stature set), give the card's rung too: the agreement
                // does not hang on which start step latched first
                String held = club.getRung();
                club.setRung(null);
                String dated = RoleTitles.roles(game).rungOf(club, game.getGameDate().toLocalDate());
                club.setRung(held);
                if (!java.util.Objects.equals(previewed.get(club.getDataId()), dated)) {
                    wrong.add(tag + club.getDataId() + " card " + previewed.get(club.getDataId()) + ", dated " + dated);
                }
            }
        }
        assertTrue(latched.size() >= 20, "English clubs in the game: " + latched.size());
        latched.forEach((id, rung) -> {
            if (!java.util.Objects.equals(previewed.get(id), rung)) {
                wrong.add(tag + id + " card " + previewed.get(id) + ", game " + rung);
            }
        });
        return wrong;
    }
}
