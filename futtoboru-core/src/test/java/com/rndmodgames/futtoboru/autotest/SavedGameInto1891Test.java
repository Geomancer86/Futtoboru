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
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * CARRY-91 (Season 4, gate G4): a career saved in 1890-91 loads and rolls into 1891-92 on the season-1891-92 pack. The
 * v0.6.1 autumn save is played by the bot into 1890-91, saved and loaded there (the player's 1890-91 save), and played
 * on through the 1 May 1891 rollover to October 1891: the pack's calendar (League from 5 September 1891), a League of
 * 14 filled by the game's own vote, wage bands (League top 100s), economy (League admission 6d) and FA Cup format (at
 * most four qualifying rounds, 22 exempt) are in effect; the 1891 laws (penalty kick, referee and linesmen, goal nets)
 * are announced and hold; the League's five-guinea levy of 19 September 1891 is booked once by every member; the
 * player's club, squad and money carried.
 */
@Tag("slow")
class SavedGameInto1891Test {

    static final LocalDate SAVED_ON = LocalDate.of(1890, 12, 1);
    static final LocalDate STOP = LocalDate.of(1891, 10, 7); // past the levy (19 Sep) and the cup opening (3 Oct)
    static final LocalDate OPENING = LocalDate.of(1891, 9, 5);
    static final LocalDate LEVY_DAY = LocalDate.of(1891, 9, 19);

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
    void anEighteenNinetySaveWalksIntoEighteenNinetyOne() throws Exception {
        PlayerBot bot = PlayerBot.loaded(app, SavedGameThroughRolloverTest.load(), 1888);
        List<String> errors = new ArrayList<>();
        Log.ErrorListener listener = (category, tag, message, error) -> errors
                .add(category + "/" + tag + ": " + message + (error != null ? " (" + error + ")" : ""));
        Log.addErrorListener(listener);
        try {
            play(bot, SAVED_ON, errors);

            // the player's Save Game in 1890-91, and his Load
            SaveGame saved = bot.game();
            assertEquals(1890, app.getGameEngine().getContractManager().runningSeason(saved), "saved in 1890-91");
            String clubData = saved.getCurrentClub().getDataId();
            BigDecimal balance = saved.getCurrentClub().getClubBalance();
            int squad = saved.getCurrentClub().getPlayers().size();
            String text = SaveCodec.encode(saved, "CARRY-91 1890-91", saved.getGameDate());
            app.getGameEngine().getAutosave().setEnabled(false);
            app.awaitAutosave();
            LoadResult r = SaveCodec.decode(text);
            assertTrue(r.isLoaded(), r.toString());
            bot = PlayerBot.loaded(app, r.getGame(), 1890);
            Club loaded = bot.game().getCurrentClub();
            assertEquals(clubData, loaded.getDataId(), "the club after load");
            assertEquals(0, balance.compareTo(loaded.getClubBalance()), "the balance after load");
            assertEquals(squad, loaded.getPlayers().size(), "the squad after load");

            play(bot, LocalDate.of(1891, 4, 30), errors);
            BigDecimal before = bot.game().getCurrentClub().getClubBalance();
            play(bot, LocalDate.of(1891, 5, 2), errors);
            BigDecimal after = bot.game().getCurrentClub().getClubBalance();
            assertEquals(1891, app.getGameEngine().getContractManager().runningSeason(bot.game()), "1891-92 runs");
            assertTrue(after.subtract(before).abs().compareTo(new BigDecimal("600")) < 0,
                    "the money carries over the 1891 rollover (" + before + " -> " + after + ")");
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

    /** the new season is 1891-92 by the pack: calendar, League of 14, wages, money, cup, laws, levy */
    private static void check(SaveGame g) {
        Club mine = g.getCurrentClub();
        assertNotNull(mine, "the player still has his club");
        assertTrue(mine.getPlayers().size() >= 11, "an eleven: " + mine.getPlayers().size());
        for (Player p : mine.getPlayers()) {
            assertEquals(mine.getId(), p.getPerson().getCurrentClubId(), p.getPerson().getLastname() + " is the club's");
        }
        assertNotNull(mine.getClubBalance(), "a balance");

        // the League of 14 and its calendar: no League match of 1891-92 before 5 September 1891, some by October
        League fl = Leagues.byDataId(g, "football-league");
        assertNotNull(fl, "the Football League");
        assertEquals(14, fl.getLeagueClubs().size(), "the League of 14 in 1891-92");
        int played = 0;
        Set<Long> seen = new HashSet<>();
        for (Club c : fl.getLeagueClubs()) {
            for (Match m : all(c)) {
                if (m.getMatchType() == null || m.getMatchType() != Match.LEAGUE_MATCH || m.getMatchDateTime() == null
                        || m.getMatchDateTime().toLocalDate().isBefore(LocalDate.of(1891, 5, 1)) || !seen.add(m.getId())) {
                    continue;
                }
                assertFalse(m.getMatchDateTime().toLocalDate().isBefore(OPENING),
                        "a 1891-92 League match before the real opening: " + m.getMatchDateTime());
                if (m.getMatchDateTime().toLocalDate().isBefore(STOP)) {
                    played++;
                }
            }
        }
        assertTrue(played > 0, "the 1891-92 League opened");
        assertEquals(14 * 13, seen.size(), "a double round robin of 14");

        // wages and money of the pack (a League club: the band top 100s, admission 6d)
        Club league = fl.getLeagueClubs().get(0);
        ContractBand band = ContractManager.bandOf(g, league, 1891);
        assertEquals(100, ContractBand.shillings(band.getSeasonWageMax()), "the 1891-92 League top wage, shillings");
        assertEquals(6, ClubEconomies.of(g, league, STOP).getLeagueAdmissionPence(), "the 1891-92 League admission");

        // the FA Cup of 1891-92 by the pack's format
        CompetitionEdition cup = null;
        for (Competition c : g.getAllCups()) {
            if ("fa-cup".equals(c.getDataId())) {
                for (CompetitionEdition e : c.getEditions()) {
                    if (e.getName() != null && e.getName().endsWith("1891-92") && e.getDataId() == null) {
                        cup = e;
                    }
                }
            }
        }
        assertNotNull(cup, "the 1891-92 FA Cup is opened");
        assertTrue(cup.getQualifyingRounds() >= 1 && cup.getQualifyingRounds() <= 4,
                "qualifying rounds in 1891-92: " + cup.getQualifyingRounds());
        assertTrue(cup.getExemptClubsIds().size() <= 22, "exempt in 1891-92: " + cup.getExemptClubsIds().size());

        // the 1891 laws, announced and in force (a Historical career)
        for (String id : List.of("ifab-1891-penalty-kick", "ifab-1891-referee-linesmen", "league-1891-goal-nets",
                "league-1891-fourteen-clubs", "press-1891-league-meeting-nets-levy-blackburn-fine")) {
            assertTrue(g.getAnnouncedEraEvents().contains(id), id + " announced");
        }
        EraRules.useGame(g);
        assertTrue(EraRules.at(STOP).getBoolean("rules.penaltyKick"), "the penalty kick in 1891-92");
        assertTrue(EraRules.refereeOnField(STOP), "the referee on the field");
        assertTrue(EraRules.goalNets(STOP), "goal nets");

        // RULE-91: every League club paid the five-guinea levy once, on 19 September 1891
        BigDecimal fiveGuineas = new BigDecimal("5.25");
        for (Club c : fl.getLeagueClubs()) {
            Club own = g.getClubById(c.getId());
            long levies = own.getExpensesHistory().stream().filter(e -> isLevy(e, fiveGuineas)).count();
            assertEquals(1, levies, own.getName() + " paid the levy once");
        }
    }

    private static boolean isLevy(ClubExpenses e, BigDecimal amount) {
        return Shortlists.ONE_OFF.equals(e.getPeriodType()) && e.getPeriodStart() != null
                && LEVY_DAY.equals(e.getPeriodStart().toLocalDate()) && e.getAdministrativeExpenses() != null
                && amount.compareTo(e.getAdministrativeExpenses()) == 0;
    }

    private static List<Match> all(Club c) {
        List<Match> out = new ArrayList<>(c.getScheduledMatches());
        out.addAll(c.getPlayedMatches());
        return out;
    }
}
