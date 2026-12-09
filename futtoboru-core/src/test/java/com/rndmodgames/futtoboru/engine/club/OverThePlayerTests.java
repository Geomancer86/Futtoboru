package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.committee.CommitteeSelection;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.club.WhoDecidesPanel;

/**
 * MGR-07b (D31): a player who refuses the new post no longer holds its powers. The man appointed over him holds the
 * club's top post (a real staff post, {@link StaffRoles#topPostOf}); at a manager-rung club he picks the side,
 * settles the retained list and engages the trainer as an AI club's top post would; the player keeps his lower post
 * and its title. The accept path is unchanged; the post survives a save.
 */
@Tag("slow")
class OverThePlayerTests extends BaseTest {

    private SaveGame game;
    private Club mine;
    private LocalDateTime day;

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance(); // the new game mutated the shared database's clubs
    }

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        day = game.getGameDate();
        StaffRoles.ensure(game, day, application.random());
        mine.setClubBalance(new BigDecimal("500"));
    }

    private void nextDay() {
        day = day.plusDays(1);
        game.setGameDate(day);
        StaffRoles.ensure(game, day, application.random());
        TrainerHiring.daily(game, day, application.random());
    }

    /** the player is offered the manager's post (Sandbox rung) and answers */
    private void offeredManager(boolean accept) {
        WorldOptions.recordWorldMode(game, WorldMode.SANDBOX);
        game.getWorld().put(ClubRoles.SANDBOX_RUNG_KEY + mine.getDataId(), "manager");
        nextDay();
        Message letter = null;
        for (Message m : game.getAllMessages()) {
            if (m != null && Handover.MSG_LETTER.equals(m.getMessageType())) {
                letter = m;
            }
        }
        assertNotNull(letter, "the handover letter");
        assertTrue(Handover.answer(game, letter, accept));
    }

    @Test
    void afterRefusalTheAppointedManHoldsTheTopPostAndThePlayerKeepsHisOwn() {
        String title = game.getOwner().getContractTitle();
        offeredManager(false);
        Person over = Handover.appointedOf(game, mine);
        assertNotNull(over);
        assertSame(over, StaffRoles.topPostOf(game, mine), "the man appointed over him holds the top post");
        assertSame(over, StaffRoles.appointedOver(game, mine));
        assertSame(game.getOwner(), StaffRoles.secretaryOf(game, mine), "the player keeps the secretary's post");
        assertFalse(ClubPowers.playerIsTopPost(game, mine));
        for (String power : new String[] { CommitteeSelection.POWER, ClubPowers.STAFF, ClubPowers.RETAINED_LIST }) {
            assertTrue(ClubPowers.overThePlayer(game, mine, power), power + " is the appointed man's");
        }
        assertFalse(ClubPowers.overThePlayer(game, mine, ClubPowers.FEE), "the board keeps the fee");
        assertEquals(title, game.getOwner().getContractTitle());
        // RoleTitles: the player reads his own post, the man over him the club's
        assertEquals(RoleTitles.shown(game, mine), RoleTitles.shownFor(game, mine, over));
        assertNotEquals(RoleTitles.shown(game, mine), RoleTitles.shownFor(game, mine, game.getOwner()));
        // the Who decides panel names him for the powers of the post
        String name = WhoDecidesPanel.overName(game, mine);
        assertNotNull(name);
        assertTrue(name.contains(over.getLastname()), name);
        boolean named = false;
        for (WhoDecidesPanel.Line line : WhoDecidesPanel.lines(ClubPowers.roles(game), mine, day.toLocalDate(),
                null, name)) {
            if (CommitteeSelection.POWER.equals(line.power())) {
                assertTrue(line.text().contains(over.getLastname()), line.text());
                assertFalse(line.why().contains("who_"), line.why());
                named = true;
            }
        }
        assertTrue(named);
        // AI clubs: nobody is "over the player" there
        for (Club c : game.getAllClubs()) {
            if (c != null && c != mine) {
                assertFalse(ClubPowers.overThePlayer(game, c, ClubPowers.STAFF), c.getName());
            }
        }
    }

    @Test
    void acceptLeavesThePowersWithThePlayer() {
        offeredManager(true);
        assertSame(game.getOwner(), StaffRoles.topPostOf(game, mine));
        assertNull(StaffRoles.appointedOver(game, mine));
        assertTrue(ClubPowers.playerIsTopPost(game, mine));
        assertFalse(ClubPowers.overThePlayer(game, mine, CommitteeSelection.POWER));
        assertTrue(TeamSheets.playerPicks(mine, game, day));
        assertNull(WhoDecidesPanel.overName(game, mine));
        assertEquals(RoleTitles.shown(game, mine), RoleTitles.shownFor(game, mine, game.getOwner()));
    }

    /** a sheet with the weakest man left out put at right back: a pick of his own nobody else would make */
    private Player oddSheet() {
        TeamSheet sheet = TeamSheets.bestSuggestion(mine);
        Player weakest = TeamSheets.available(mine).stream().filter(p -> !sheet.isSelected(p.getId()))
                .min(Comparator.comparingDouble(p -> TeamRatings.inSlot(p, sheet.position(1)))).orElseThrow();
        sheet.setPlayerId(1, weakest.getId());
        mine.setTeamSheet(sheet);
        return weakest;
    }

    private Match friendly() {
        Club other = game.getAllClubs().stream().filter(c -> c != null && !c.getId().equals(mine.getId()))
                .findFirst().orElseThrow();
        Match m = new Match();
        m.setId(9_000_001L);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(mine.getId());
        m.setAwayClubId(other.getId());
        m.setMatchDateTime(day);
        return m;
    }

    @Test
    void afterRefusalTheAppointedManPicksTheSide() {
        offeredManager(false);
        Player weakest = oddSheet();
        TeamSheet standing = mine.getTeamSheet();
        Match m = friendly();
        assertFalse(TeamSheets.playerPicks(mine, game, day));
        assertNotSame(standing, TeamSheets.preview(m, mine, true, game, application.random()),
                "the preview is his pick, not the player's sheet");
        TeamSheets.kickOff(m, mine, true, game, application.random());
        assertFalse(m.getHomeSheet().isSelected(weakest.getId()), "the player's pick does not stand");
    }

    @Test
    void afterAcceptThePlayersSheetStands() {
        offeredManager(true);
        Player weakest = oddSheet();
        Match m = friendly();
        assertSame(mine.getTeamSheet(), TeamSheets.preview(m, mine, true, game, application.random()));
        TeamSheets.kickOff(m, mine, true, game, application.random());
        assertTrue(m.getHomeSheet().isSelected(weakest.getId()), "his pick stands: no committee at the manager rung");
    }

    @Test
    void afterRefusalTheAppointedManEngagesTheTrainerWithNoLetterToThePlayer() {
        offeredManager(false);
        assertNotNull(TrainerHiring.dismiss(game, mine, day));
        assertTrue(TrainerHiring.advertise(game, mine, day));
        for (int i = 0; i < 30 && !TrainerHiring.searchOf(game, mine).isApplicantsIn(); i++) {
            nextDay();
        }
        TrainerSearch s = TrainerHiring.searchOf(game, mine);
        assertNotNull(s);
        assertTrue(s.isApplicantsIn());
        assertNotNull(s.getEngaged(), "the man over him engaged one of the applicants");
        for (Message msg : game.getAllMessages()) {
            assertNotEquals(TrainerHiring.MSG_APPLICANTS, msg.getMessageType(), "no applicants letter to the player");
        }
        for (Long id : s.getApplicants()) {
            assertNotEquals(TrainerHiring.Result.ENGAGED, TrainerHiring.engage(game, mine, id, day).result(),
                    "the player can no longer engage a man");
        }
    }

    @Test
    void afterRefusalTheAppointedManSettlesTheRetainedList() {
        offeredManager(false);
        ContractManager contracts = application.getGameEngine().getContractManager();
        LocalDateTime april = LocalDateTime.of(1889, 4, 16, 4, 0);
        game.setGameDate(april);
        com.rndmodgames.futtoboru.engine.season.ClubArrivals.daily(new com.rndmodgames.futtoboru.engine.season
                .ClubArrivals.Context(game, DatabaseLoader.getInstance(), application.random(), null), april);
        contracts.afterDay(april);
        assertTrue(ClubPowers.overThePlayer(game, mine, ClubPowers.RETAINED_LIST));
        List<PlayerContract> ending = contracts.endingContracts(mine);
        assertTrue(ending.size() > 3);
        List<Player> marked = new ArrayList<>();
        for (PlayerContract c : ending) {
            marked.add(playerOf(mine, c));
            contracts.release(c); // the player marks every man to go: the marks are not his to make
        }
        LocalDateTime may = LocalDateTime.of(1889, 5, 1, 4, 0);
        game.setGameDate(may);
        contracts.afterDay(may);
        assertEquals(Integer.valueOf(1889), game.getContractsSeason());
        int kept = 0;
        for (Player p : marked) {
            kept += mine.getPlayers().contains(p) ? 1 : 0;
        }
        assertTrue(kept > 0, "the man over him kept men the player marked to go");
    }

    @Test
    void theAppointedMansPostSurvivesASave() {
        offeredManager(false);
        Person over = StaffRoles.topPostOf(game, mine);
        LoadResult r = SaveCodec.decode(SaveCodec.encode(game, "MGR-07b", day));
        assertTrue(r.isLoaded(), r.toString());
        SaveGame again = r.getGame();
        Club club = again.getCurrentClub();
        assertEquals(Handover.REFUSE, club.getHandover().getAnswer());
        Person top = StaffRoles.topPostOf(again, club);
        assertNotNull(top);
        assertEquals(over.getId(), top.getId());
        assertNotEquals(again.getOwner().getId(), top.getId());
        assertFalse(ClubPowers.playerIsTopPost(again, club));
    }

    @Test
    void aSaveWithTheManOnTheRecordAloneSeatsHimInThePost() {
        offeredManager(false);
        Person over = StaffRoles.topPostOf(game, mine);
        Long manager = DatabaseLoader.getInstance().getProfessionByDataId(
                com.rndmodgames.futtoboru.data.Profession.MANAGER).getId();
        mine.setStaffId(manager, null); // as MGR-07 left it
        assertSame(game.getOwner(), StaffRoles.topPostOf(game, mine));
        nextDay();
        assertSame(over, StaffRoles.topPostOf(game, mine), "the next day seats him in the manager's post");
    }

    private static Player playerOf(Club club, PlayerContract c) {
        for (Player p : club.getPlayers()) {
            if (p.getId().equals(c.getPlayerId())) {
                return p;
            }
        }
        return null;
    }
}
