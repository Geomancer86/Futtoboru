package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.NewGameClubs;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/**
 * U-20e: a new career started headless through {@link NewCareerBuilder} (what the New career screen's Start career
 * calls), the same game as the old NewGameOverviewScreen steps for the same seed, and the manager form's checks.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class NewCareerBuilderTests extends BaseTest {

    private static final long SEED = 1888L;

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Futtoboru freshApp(long seed) {
        Futtoboru app = new Futtoboru(seed);
        app.prepareNewGame(); // the main menu's New career (P2-10)
        return app;
    }

    private static Person manager() {
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(england());
        return owner;
    }

    private static Season season() {
        return DatabaseLoader.getInstance().getSeasonByDataId("1888-89");
    }

    private static Country england() {
        return DatabaseLoader.getInstance().getCountryByDataId("england");
    }

    private static Profession profession(String dataId) {
        return DatabaseLoader.getInstance().getProfessionByDataId(dataId);
    }

    private static NewCareerChoices choices(String professionId, String clubDataId) {
        List<Country> selected = new ArrayList<>();
        selected.add(england());
        return new NewCareerChoices().season(season()).manager(manager()).countries(selected)
                .startingCountry(england()).profession(profession(professionId))
                .club(clubDataId == null ? null : DatabaseLoader.getInstance().getClubByDataId(clubDataId));
    }

    private static Message welcome(SaveGame game) {
        for (Message m : game.getAllMessages()) {
            if ("WELCOME".equals(m.getMessageType())) {
                return m;
            }
        }
        return null;
    }

    @Test
    void aManagerOfPrestonStartsAt18880401WithHisClub() {
        Futtoboru app = freshApp(SEED);
        SaveGame game = new NewCareerBuilder(app).start(choices(Profession.MANAGER, "preston-north-end"));

        assertSame(game, app.getCurrentGame());
        assertEquals("Secretary", game.getOwner().getLastname());
        assertNotNull(game.getOwner().getId(), "the owner has a runtime id");
        assertTrue(game.getAllPersons().contains(game.getOwner()));
        assertEquals(LocalDateTime.of(1888, 4, 1, 4, 0), game.getGameDate());
        assertNotNull(game.getCurrentClub());
        assertEquals("preston-north-end", game.getCurrentClub().getDataId());
        assertTrue(game.getOwner().getPrimaryProfession().is(Profession.MANAGER));
        assertFalse(game.getAllLeagues().isEmpty());
        assertFalse(game.getAllCups().isEmpty());
        assertFalse(game.getPlayerAttributeSnapshots().isEmpty(), "initial snapshots");
        assertFalse(game.getGameScripts().isEmpty(), "season scripts");
        assertNotNull(app.getJobManager());
        assertNotNull(welcome(game), "the welcome letter");
        // DESK-PRESET: Secretary's desk by default, its minor desks handed to a committee man from the first day
        assertEquals(com.rndmodgames.futtoboru.engine.inbox.DeskPreset.SECRETARY,
                com.rndmodgames.futtoboru.engine.inbox.DeskPreset.of(game));
        assertEquals(3, game.getDelegationPolicies().size(), "trial letters, friendlies, petitions");
        for (com.rndmodgames.futtoboru.data.DelegationPolicy p : game.getDelegationPolicies()) {
            assertEquals(game.getCurrentClub().getId(), p.getClubId());
            assertEquals("committee", p.getRole());
        }
    }

    @Test
    void anUnattachedManagerAndARetiredPlayerStartWithoutAClub() {
        Futtoboru app = freshApp(SEED);
        SaveGame unattached = new NewCareerBuilder(app).start(choices(Profession.MANAGER, null));
        assertNull(unattached.getOwner().getCurrentClubId());
        assertNull(unattached.getCurrentClub());
        assertNotNull(welcome(unattached));
        assertTrue(unattached.getDelegationPolicies().isEmpty(), "no club, no desk to hand on");

        app = freshApp(SEED);
        // a background without a club ignores a club given to it
        SaveGame retired = new NewCareerBuilder(app).start(choices(Profession.RETIRED_PLAYER, "preston-north-end"));
        assertNull(retired.getCurrentClub());
        assertTrue(retired.getOwner().getPrimaryProfession().is(Profession.RETIRED_PLAYER));
    }

    @Test
    void theBuilderMakesTheSameGameAsTheOldStartButtonForTheSameSeed() {
        Futtoboru oldApp = freshApp(SEED);
        SaveGame old = oldStartButton(oldApp, manager(), "preston-north-end");
        Futtoboru app = freshApp(SEED);
        SaveGame built = new NewCareerBuilder(app).start(choices(Profession.MANAGER, "preston-north-end"));

        assertEquals(old.getOwner().getId(), built.getOwner().getId());
        assertEquals(old.getOwner().getCurrentClubId(), built.getOwner().getCurrentClubId());
        assertEquals(ids(old), ids(built));
        assertEquals(old.getPlayerAttributeSnapshots().size(), built.getPlayerAttributeSnapshots().size());
        assertEquals(old.getAllMessages().size(), built.getAllMessages().size());
        assertEquals(oldApp.getJobManager().getAvailableJobs().size(), app.getJobManager().getAvailableJobs().size());
        assertEquals(attributes(old), attributes(built), "every player's attributes, drawn from the same forks");
    }

    private static List<Long> ids(SaveGame game) {
        List<Long> ids = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            ids.add(c.getId());
        }
        return ids;
    }

    private static List<String> attributes(SaveGame game) {
        List<String> out = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            for (Player p : c.getPlayers()) {
                out.add(p.getId() + ":" + p.getAcceleration() + "/" + p.getDribbling() + "/" + p.getCourage() + "/" + p.getStamina());
            }
        }
        return out;
    }

    /** the old NewGameOverviewScreen Start button's steps, as they were (reference for the move) */
    private static SaveGame oldStartButton(Futtoboru app, Person owner, String clubDataId) {
        Season season = season();
        Country england = england();
        Profession secretary = profession(Profession.MANAGER);
        SaveGame game = new SaveGame();
        app.setCurrentGame(game);
        game.setOwner(owner);
        game.setMainAuthority(DatabaseLoader.getInstance().getMainAuthority().copyForGame());
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        game.setSelectedCountries(selected);
        owner.setId(null);
        game.assignId(owner);
        game.getAllPersons().add(owner);
        owner.setPrimaryProfession(secretary);
        owner.setCurrentCountry(england);
        game.setGameStartDate(season.getStartDate());
        game.setGameDate(season.getStartDate());
        game.setAllClubs(new ArrayList<>());
        NewGameClubs.addTo(game, DatabaseLoader.getInstance().getCompetitions(), selected);
        Club start = DatabaseLoader.getInstance().getClubByDataId(clubDataId);
        owner.setCurrentClubId(start.getId());
        game.getGameScripts().addAll(season.getSeasonScripts());
        app.initializeJobSystem();
        app.getJobManager().initializeJobOpenings();
        PlayerAttributeGenerator attributes = new PlayerAttributeGenerator();
        for (Club club : game.getAllClubs()) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getPerson() != null && p.getAcceleration() == null) {
                    attributes.generatePlayerAttributes(p, p.getPerson(), game.getGameDate(),
                            app.random().fork("attributes:" + p.getPerson().getId()));
                }
            }
        }
        for (Club club : game.getAllClubs()) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getPerson() != null && p.getPerson().getId() != null && p.getAcceleration() != null) {
                    PlayerAttributeSnapshot s = PlayerAttributeSnapshot.fromPlayer(p, game.getGameDate(), "INITIAL");
                    if (s != null) {
                        game.getPlayerAttributeSnapshots().add(s);
                    }
                }
            }
        }
        app.getGameEngine().getMessageManager().deliverMessage(app.getGameEngine().getMessageManager()
                .createWelcomeMessage(owner, secretary, england, start, game.getGameStartDate()));
        return game;
    }

    @Test
    void theManagerFormSaysWhatIsWrong() {
        LocalDateTime start = LocalDateTime.of(1888, 4, 1, 4, 0);
        assertEquals(List.of(NewCareerBuilder.ERROR_NAME_EMPTY),
                NewCareerBuilder.validateManager(new NewManagerForm(" ", "Sudell", "14/07/1850", null, null), start));
        assertEquals(List.of(NewCareerBuilder.ERROR_NAME_EMPTY, NewCareerBuilder.ERROR_LAST_NAME_EMPTY,
                NewCareerBuilder.ERROR_BIRTH_DATE_EMPTY),
                NewCareerBuilder.validateManager(new NewManagerForm(), start));
        assertEquals(List.of(NewCareerBuilder.ERROR_BIRTH_DATE_INVALID),
                NewCareerBuilder.validateManager(new NewManagerForm("W", "Sudell", "31/02/1850", null, null), start));
        assertEquals(List.of(NewCareerBuilder.ERROR_BIRTH_DATE_INVALID),
                NewCareerBuilder.validateManager(new NewManagerForm("W", "Sudell", "14 July 1850", null, null), start));
        assertEquals(List.of(NewCareerBuilder.ERROR_BIRTH_DATE_AFTER_START),
                NewCareerBuilder.validateManager(new NewManagerForm("W", "Sudell", "01/05/1888", null, null), start));
        assertTrue(NewCareerBuilder.validateManager(new NewManagerForm("W", "Sudell", "14/07/1850", null, null), start)
                .isEmpty());

        Person built = NewCareerBuilder.buildManager(new NewManagerForm(" William ", "Sudell", "14/07/1850",
                england(), null), start);
        assertEquals("William", built.getName());
        assertEquals(LocalDateTime.of(1850, 7, 14, 0, 0), built.getBirthDate());
        assertSame(england(), built.getCountry());
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> NewCareerBuilder.buildManager(new NewManagerForm("W", "", "x", null, null), start));
        assertEquals(NewCareerBuilder.ERROR_LAST_NAME_EMPTY, e.getMessage());
    }

    @Test
    void theWizardDataSeasonsCountriesBackgroundsAndClubs() throws IOException {
        Futtoboru app = freshApp(SEED);
        NewCareerBuilder builder = new NewCareerBuilder(app);

        assertTrue(builder.seasons().stream().anyMatch(s -> "1888-89".equals(s.season().getDataId())
                && s.startDate() != null));

        NewCareerBuilder.CountryOption england = builder.countries(season()).stream()
                .filter(c -> c.country() == england()).findFirst().orElseThrow();
        assertTrue(england.available());
        assertEquals(DatabaseLoader.getInstance().getClubsByCountry(england()).size(), england.clubs());
        assertEquals(1, england.leagues().size(), "the Football League");
        assertEquals(1, england.cups().size(), "the FA Cup");
        assertEquals(builder.estimatePlayers(List.of(england())), england.estimatedPlayers());
        assertEquals(england.clubs(), builder.clubCount(List.of(england())));

        assertFalse(builder.professions().isEmpty());
        for (Profession p : builder.professions()) {
            assertTrue(p.getPlayerSelectable());
            LanguageBundleKeysTest.assertKeyInAllBundles(NewCareerBuilder.backgroundKey(p));
            LanguageBundleKeysTest.assertKeyInAllBundles(NewCareerBuilder.backgroundKey(p) + "_hint");
        }
        assertEquals(england.clubs(), builder.clubsFor(profession(Profession.MANAGER), england()).size());
        assertEquals(england.clubs(), builder.clubsFor(profession(Profession.CLUB_OWNER), england()).size());
        assertTrue(builder.clubsFor(profession(Profession.AGENT), england()).isEmpty());
        assertTrue(builder.clubsFor(profession(Profession.RETIRED_PLAYER), england()).isEmpty());
    }

    @Test
    void startWithoutAManagerOrCountriesFails() {
        Futtoboru app = freshApp(SEED);
        NewCareerBuilder builder = new NewCareerBuilder(app);
        assertThrows(IllegalStateException.class, () -> builder.start(choices(Profession.MANAGER, null).manager(null)));
        assertThrows(IllegalStateException.class,
                () -> builder.start(choices(Profession.MANAGER, null).countries(new ArrayList<>())));
    }
}
