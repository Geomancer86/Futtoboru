package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * CARRY-90 (Season 3, gate G4): a career saved in 1889-90 loads and rolls into 1890-91 on the season-1890-91 pack. The
 * v0.6.1 autumn save is played by the bot into 1889-90, saved and loaded there (the player's 1889-90 save), and
 * played on through the 1 May 1890 rollover to October 1890: the pack's calendar (League from 6
 * September 1890), wage bands (League top 100s), economy (League admission 6d) and FA Cup format (at most four qualifying
 * rounds) are in effect, the Irish League is in the paper, and the player's club, squad and money carried.
 */
@Tag("slow")
class SavedGameInto1890Test {

    static final LocalDate SAVED_ON = LocalDate.of(1889, 12, 2);
    static final LocalDate STOP = LocalDate.of(1890, 10, 8); // past the 1890-91 cup opening (4 October)
    static final LocalDate OPENING = LocalDate.of(1890, 9, 6);

    @TempDir
    static Path folder;

    private static Futtoboru app;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        app = new Futtoboru(1888);
        new HeadlessApplication(app, config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
    }

    @Test
    void anEighteenEightyNineSaveWalksIntoEighteenNinety() throws Exception {
        SaveGame fixture = SavedGameThroughRolloverTest.load();
        // DC-03c: a league is founded only in a career that ticked its country; the 1888 fixture predates Ireland's tick
        List<com.rndmodgames.futtoboru.data.Country> ticked = new ArrayList<>(fixture.getSelectedCountries());
        ticked.add(com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getCountryByDataId("ireland"));
        fixture.setSelectedCountries(ticked);
        PlayerBot bot = PlayerBot.loaded(app, fixture, 1888);
        List<String> errors = new ArrayList<>();
        Log.ErrorListener listener = (category, tag, message, error) -> errors
                .add(category + "/" + tag + ": " + message + (error != null ? " (" + error + ")" : ""));
        Log.addErrorListener(listener);
        try {
            play(bot, SAVED_ON, errors);

            // the player's Save Game in 1889-90, and his Load
            SaveGame saved = bot.game();
            String clubData = saved.getCurrentClub().getDataId();
            BigDecimal balance = saved.getCurrentClub().getClubBalance();
            int squad = saved.getCurrentClub().getPlayers().size();
            String text = SaveCodec.encode(saved, "CARRY-90 1889-90", saved.getGameDate());
            app.getGameEngine().getAutosave().setEnabled(false);
            app.awaitAutosave();
            LoadResult r = SaveCodec.decode(text);
            assertTrue(r.isLoaded(), r.toString());
            bot = PlayerBot.loaded(app, r.getGame(), 1889);
            Club loaded = bot.game().getCurrentClub();
            assertEquals(clubData, loaded.getDataId(), "the club after load");
            assertEquals(0, balance.compareTo(loaded.getClubBalance()), "the balance after load");
            assertEquals(squad, loaded.getPlayers().size(), "the squad after load");

            play(bot, LocalDate.of(1890, 4, 30), errors);
            BigDecimal before = bot.game().getCurrentClub().getClubBalance();
            play(bot, LocalDate.of(1890, 5, 2), errors);
            BigDecimal after = bot.game().getCurrentClub().getClubBalance();
            assertEquals(1890, app.getGameEngine().getContractManager().runningSeason(bot.game()), "1890-91 runs");
            assertTrue(after.subtract(before).abs().compareTo(new BigDecimal("600")) < 0,
                    "the money carries over the 1890 rollover (" + before + " -> " + after + ")");
            play(bot, STOP, errors);
        } finally {
            Log.removeErrorListener(listener);
            app.getGameEngine().getAutosave().setEnabled(false);
            app.awaitAutosave();
        }
        check(bot.game());
    }

    private static void play(PlayerBot bot, LocalDate stop, List<String> errors) {
        while (bot.today().isBefore(stop)) {
            LocalDate today = bot.today();
            String w = today.toString();
            bot.playDay();
            assertTrue(errors.isEmpty(), w + " errors logged: " + errors);
            assertEquals(today.plusDays(1), bot.today(), w);
            SaveGame g = bot.game();
            GameInvariants.noDeadEnd(w, g, app.getGameEngine().getNextGameAction());
            if (bot.today().getDayOfWeek() == DayOfWeek.MONDAY) {
                GameInvariants.oneClubPerMan(w, g);
                GameInvariants.oneLeaguePerClub(w, g);
                GameInvariants.tables(w, g);
                GameInvariants.oneEditionPerSeason(w, g);
                GameInvariants.contracts(w, g, app.getGameEngine().getContractManager().runningSeason(g));
            }
        }
    }

    /** the new season is 1890-91 by the pack: calendar, wages, money, cup, the Irish League in the paper */
    private static void check(SaveGame g) {
        Club mine = g.getCurrentClub();
        assertNotNull(mine, "the player still has his club");
        assertTrue(mine.getPlayers().size() >= 11, "an eleven: " + mine.getPlayers().size());
        for (Player p : mine.getPlayers()) {
            assertEquals(mine.getId(), p.getPerson().getCurrentClubId(), p.getPerson().getLastname() + " is the club's");
        }
        assertNotNull(mine.getClubBalance(), "a balance");

        // the calendar: no League match of 1890-91 before 6 September 1890, and some played by the 16th
        League fl = Leagues.byDataId(g, "football-league");
        assertNotNull(fl, "the Football League");
        int played = 0;
        Set<Long> seen = new HashSet<>();
        for (Club c : fl.getLeagueClubs()) {
            for (Match m : all(c)) {
                if (m.getMatchType() == null || m.getMatchType() != Match.LEAGUE_MATCH || m.getMatchDateTime() == null
                        || m.getMatchDateTime().toLocalDate().isBefore(LocalDate.of(1890, 5, 1)) || !seen.add(m.getId())) {
                    continue;
                }
                assertFalse(m.getMatchDateTime().toLocalDate().isBefore(OPENING),
                        "a 1890-91 League match before the real opening: " + m.getMatchDateTime());
                if (m.getMatchDateTime().toLocalDate().isBefore(STOP)) {
                    played++;
                }
            }
        }
        assertTrue(played > 0, "the 1890-91 League opened");

        // wages and money of the pack (a League club: the band top 100s, admission 6d)
        Club league = fl.getLeagueClubs().get(0);
        ContractBand band = ContractManager.bandOf(g, league, 1890);
        assertEquals(100, ContractBand.shillings(band.getSeasonWageMax()), "the 1890-91 League top wage, shillings");
        assertEquals(6, ClubEconomies.of(g, league, STOP).getLeagueAdmissionPence(), "the 1890-91 League admission");

        // the FA Cup of 1890-91 by the pack's format
        CompetitionEdition cup = null;
        for (Competition c : g.getAllCups()) {
            if ("fa-cup".equals(c.getDataId())) {
                for (CompetitionEdition e : c.getEditions()) {
                    if (e.getName() != null && e.getName().endsWith("1890-91") && e.getDataId() == null) {
                        cup = e;
                    }
                }
            }
        }
        assertNotNull(cup, "the 1890-91 FA Cup is opened");
        // the pack's format caps the rounds at four for 32 clubs proper with 22 exempt; the save's own world sizes them
        assertTrue(cup.getQualifyingRounds() >= 1 && cup.getQualifyingRounds() <= 4,
                "qualifying rounds in 1890-91: " + cup.getQualifyingRounds());
        assertTrue(cup.getExemptClubsIds().size() <= 22, "exempt in 1890-91: " + cup.getExemptClubsIds().size());

        // the Irish League: founded, playing, in the paper
        League irish = Leagues.byDataId(g, "irish-league");
        assertNotNull(irish, "the Irish League is founded");
        assertEquals(8, irish.getLeagueClubs().size(), "eight founders");
        boolean inPaper = false;
        for (Message m : g.getAllMessages()) {
            if (WeeklyPaper.MSG_TYPE.equals(m.getMessageType()) && m.getPlainTextMessage() != null
                    && m.getPlainTextMessage().contains(irish.getName())) {
                inPaper = true;
            }
        }
        assertTrue(inPaper, "the Irish League table is in the paper");
    }

    private static List<Match> all(Club c) {
        List<Match> out = new ArrayList<>(c.getScheduledMatches());
        out.addAll(c.getPlayedMatches());
        return out;
    }
}
