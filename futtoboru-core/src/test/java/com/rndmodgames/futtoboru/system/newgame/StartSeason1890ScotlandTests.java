package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.recruitment.ScotchApproach;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.cup.CharityCupData;
import com.rndmodgames.futtoboru.engine.era.Amateurism;
import com.rndmodgames.futtoboru.engine.recruitment.ScotchProfessors;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * SCOT-PLAY-1 (D58 rails, Scotland 1890 content): New Career offers 1890-91 as a Scottish start (season.json
 * {@code startCountries}: only Scotland may be the starting country). A Dumbarton career from 1 April 1890: the club is
 * in the world on day one, strictly amateur under the SFA (no wages, the band of a body with {@code amateurUntil}); the
 * Scottish League is founded on 30 April 1890 with Dumbarton, opens in August and plays; the Scottish Cup joins; the
 * charity cups are defined; friendlies are played. An English club's man comes north after a Dumbarton man: the
 * secretary gets the letter with its why line and pleads his loyalty; English AI clubs approach AI Scottish clubs alike
 * (D31). The save loads back into the 1890-91 world.
 */
@Tag("slow")
class StartSeason1890ScotlandTests extends BaseTest {

    private static final long SEED = 1890L;
    private static final String SEASON = "1890-91";
    private static final String CLUB = "dumbarton";
    private static final LocalDate STOP = LocalDate.of(1890, 10, 1);

    static List<String> startCountries = new ArrayList<>();
    static List<String> offered = new ArrayList<>();
    static LocalDateTime gameStart;
    static String currentClub;
    static boolean inWorldAtStart;
    static boolean strictAtStart;
    static String bodyName;
    static int paidAtStart;
    static int paidAiScotsAtStart;
    static int paidEnglishAtStart;
    static boolean englishStrict;
    static boolean leagueFounded;
    static boolean clubInLeague;
    static int leagueFixtures;
    static int leagueMatchesPlayed;
    static int friendliesPlayed;
    static boolean scottishCupInGame;
    static boolean charityCupsDefined;
    static boolean strictInOctober;
    static int paidInOctober;
    static String approachResult;
    static String letterBody;
    static boolean pleaKept;
    static String pleaStatus;
    static final Set<Long> aiScotApproaches = new HashSet<>();
    static final Set<Long> aiPleas = new HashSet<>();
    static String save;
    static String aiResult;
    static String aiStatus;
    static boolean aiAnswered;
    static boolean aiLetter;
    static java.math.BigDecimal menExpensesBooked = java.math.BigDecimal.ZERO;
    static int aiGenerous;
    static int aiStrictPolicy;

    @BeforeAll
    static void start() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            offered.add(o.season().getDataId());
            if (SEASON.equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, SEASON + " is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertEquals(SEASON, db.getStartSeason(), "the world is built for " + SEASON);
        for (Country c : builder.startCountries(season)) {
            startCountries.add(c.getDataId());
        }
        List<NewCareerBuilder.CountryOption> options = builder.countries(season);
        List<Country> selected = builder.defaultCountries(season, options);
        List<Country> starting = builder.startingCountries(season, selected);
        assertEquals(1, starting.size(), "only Scotland may be the starting country: " + starting);
        Country scotland = starting.get(0);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1858, 5, 2, 0, 0));
        owner.setCountry(scotland);
        Club pick = db.getClubByDataId(CLUB);
        assertTrue(builder.clubsFor(db.getProfessionByDataId(Profession.SECRETARY), scotland).contains(pick),
                "Dumbarton is a starting club");
        SaveGame game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(scotland).profession(db.getProfessionByDataId(Profession.SECRETARY)).club(pick)
                .seed(SEED).ecsEngine(false));
        gameStart = game.getGameStartDate();
        Club club = game.getCurrentClub();
        currentClub = club != null ? club.getDataId() : null;
        inWorldAtStart = club != null && game.getClubById(club.getId()) != null;
        LocalDate day = gameStart.toLocalDate();
        strictAtStart = Amateurism.strict(game, club, day);
        bodyName = Amateurism.bodyName(game, club);
        paidAtStart = paid(club);
        for (Club c : game.getAllClubs()) {
            if (c == club || c.getCountry() == null) {
                continue;
            }
            if ("scotland".equals(c.getCountry().getDataId())) {
                paidAiScotsAtStart += paid(c);
            } else if ("england".equals(c.getCountry().getDataId())) {
                paidEnglishAtStart += paid(c);
                englishStrict |= Amateurism.strict(game, c, day);
            }
        }

        // the professors from the other side: Preston sends a man north for Dumbarton's best man
        Club preston = null;
        for (Club c : game.getAllClubs()) {
            if ("preston-north-end".equals(c.getDataId())) {
                preston = c;
            }
        }
        Player best = null;
        for (Player p : club.getPlayers()) {
            if (best == null || com.rndmodgames.futtoboru.engine.contracts.ContractTerms.ability(p)
                    > com.rndmodgames.futtoboru.engine.contracts.ContractTerms.ability(best)) {
                best = p;
            }
        }
        preston.setClubBalance(preston.getClubBalance().add(java.math.BigDecimal.valueOf(100)));
        approachResult = ScotchProfessors.approach(game, preston, best, club, game.getGameDate(),
                Futtoboru.randomOf(app));
        ScotchApproach mine = ScotchProfessors.openFor(game, best);
        assertNotNull(mine, "the approach is open: " + approachResult);
        Message letter = null;
        for (Message m : game.getAllMessages()) {
            if (m != null && ScotchProfessors.MSG_NOTICE.equals(m.getMessageType())) {
                letter = m;
            }
        }
        letterBody = letter != null ? letter.getPlainTextMessage() : null;
        ScotchProfessors.plead(game, mine);
        pleaKept = mine.isPlea();
        // D31: an AI Scottish club faces the same approach (Everton's man after Celtic's best) and answers by itself
        Club everton = null;
        Club celtic = null;
        for (Club c : game.getAllClubs()) {
            if ("everton".equals(c.getDataId())) {
                everton = c;
            } else if ("celtic".equals(c.getDataId())) {
                celtic = c;
            }
        }
        Player theirs = null;
        for (Player p : celtic.getPlayers()) {
            if (theirs == null || com.rndmodgames.futtoboru.engine.contracts.ContractTerms.ability(p)
                    > com.rndmodgames.futtoboru.engine.contracts.ContractTerms.ability(theirs)) {
                theirs = p;
            }
        }
        everton.setClubBalance(everton.getClubBalance().add(java.math.BigDecimal.valueOf(100)));
        aiResult = ScotchProfessors.approach(game, everton, theirs, celtic, game.getGameDate(), Futtoboru.randomOf(app));
        ScotchApproach ai = ScotchProfessors.openFor(game, theirs);
        assertNotNull(ai, "the AI approach is open: " + aiResult);
        for (Message m : game.getAllMessages()) {
            aiLetter |= m != null && ScotchProfessors.MSG_NOTICE.equals(m.getMessageType()) && m != letter;
        }

        FuttoboruGameEngine engine = app.getGameEngine();
        for (int step = 0; step < 400 && game.getGameDate().toLocalDate().isBefore(STOP); step++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
            for (ScotchApproach a : game.getScotchApproaches()) {
                Club scot = game.getClubById(a.getScotClub());
                if (scot != null && scot != club) {
                    aiScotApproaches.add(a.getId());
                    if (a.isPlea()) {
                        aiPleas.add(a.getId());
                    }
                }
            }
        }
        pleaStatus = mine.getStatus();
        aiStatus = ai.getStatus();
        aiAnswered = ai.isPlea() || ScotchApproach.KEPT.equals(aiStatus) || ScotchApproach.SIGNED.equals(aiStatus)
                || ScotchApproach.REFUSED.equals(aiStatus);
        League scottish = null;
        for (League l : game.getMainAuthority().getLeagues()) {
            if ("scottish-league".equals(l.getDataId())) {
                scottish = l;
            }
        }
        leagueFounded = scottish != null;
        if (scottish != null) {
            CompetitionEdition first = scottish.getEditions().get(0);
            clubInLeague = first.getParticipantClubsIds().contains(club.getId());
        }
        Set<Long> seen = new HashSet<>();
        for (Club c : game.getAllClubs()) {
            if (c.getCountry() == null || !"scotland".equals(c.getCountry().getDataId())) {
                continue;
            }
            for (Match m : c.getPlayedMatches()) {
                if (m.getMatchType() == Match.LEAGUE_MATCH && seen.add(m.getId())) {
                    leagueMatchesPlayed++;
                }
            }
            for (Match m : c.getScheduledMatches() != null ? c.getScheduledMatches() : List.<Match>of()) {
                if (m.getMatchType() == Match.LEAGUE_MATCH && seen.add(m.getId())) {
                    leagueFixtures++;
                }
            }
        }
        leagueFixtures += leagueMatchesPlayed;
        for (Match m : club.getPlayedMatches()) {
            if (m.getMatchType() == Match.FRIENDLY_MATCH) {
                friendliesPlayed++;
            }
        }
        for (Competition c : game.getAllCups()) {
            scottishCupInGame |= "scottish-cup".equals(c.getDataId());
        }
        charityCupsDefined = CharityCupData.defs(db.getGameData(), 1890).stream()
                .anyMatch(d -> "glasgow-charity-cup".equals(d.id()));
        strictInOctober = Amateurism.strict(game, club, game.getGameDate().toLocalDate());
        // SCOT-PLAY-2: the men's expenses booked week by week, and the AI Scots' policies by October (D31)
        for (com.rndmodgames.futtoboru.data.ClubExpenses e : club.getExpensesHistory()) {
            menExpensesBooked = menExpensesBooked.add(e.getMenExpenses());
        }
        for (Club c : game.getAllClubs()) {
            if (c != club && com.rndmodgames.futtoboru.engine.era.AmateurExpenses.applies(game, c,
                    game.getGameDate().toLocalDate())) {
                if (com.rndmodgames.futtoboru.engine.era.AmateurExpenses.GENEROUS.equals(
                        com.rndmodgames.futtoboru.engine.era.AmateurExpenses.policyOf(game, c))) {
                    aiGenerous++;
                } else {
                    aiStrictPolicy++;
                }
            }
        }
        paidInOctober = paid(club);
        save = SaveCodec.encode(game, "Scotland 1890-91 (SCOT-PLAY-1)", LocalDateTime.of(1890, 10, 1, 0, 0));
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** the men of the club on a weekly wage */
    static int paid(Club c) {
        int n = 0;
        for (PlayerContract pc : c.getPlayerContracts()) {
            if (pc.getWeeklyWage() != null && pc.getWeeklyWage().signum() > 0) {
                n++;
            }
        }
        return n;
    }

    @Test
    void newCareerOffers1890AsAScottishStart() {
        assertTrue(offered.contains(SEASON), "the 1890-91 card: " + offered);
        assertEquals(List.of("scotland"), startCountries, "Scotland is its only starting country");
        assertEquals(LocalDateTime.of(1890, 4, 1, 4, 0), gameStart, "the career starts on 1 April 1890");
        assertEquals(CLUB, currentClub, "the secretary of Dumbarton");
        assertTrue(inWorldAtStart, "the club is in the world on day one");
    }

    @Test
    void scottishClubsAreAmateurUnderTheSfa() {
        assertTrue(strictAtStart, "Dumbarton's body allows no professionals in 1890");
        assertNotNull(bodyName, "the body is named");
        assertTrue(bodyName.startsWith("S"), "a Scottish body: " + bodyName);
        assertEquals(0, paidAtStart, "no man of Dumbarton is on a wage");
        assertEquals(0, paidAiScotsAtStart, "no man of an AI Scottish club is on a wage (D31)");
        assertTrue(paidEnglishAtStart > 0, "English clubs pay wages as before");
        assertFalse(englishStrict, "English clubs are not under the amateur rule");
        assertTrue(strictInOctober, "still amateur in October 1890");
        assertEquals(0, paidInOctober, "still no wages in October 1890");
    }

    /** SCOT-PLAY-2: the expenses are a real weekly line; the AI Scots pick their policy by standing and means */
    @Test
    void theMensExpensesAreBookedAndTheAiScotsChoose() {
        assertTrue(menExpensesBooked.signum() > 0, "Dumbarton paid its men expenses: " + menExpensesBooked);
        assertTrue(aiGenerous > 0, "League clubs in funds pay generously: " + aiGenerous);
        assertTrue(aiStrictPolicy > 0, "others keep to true travel: " + aiStrictPolicy);
    }

    @Test
    void theSeasonPlaysLeagueCupAndFriendlies() {
        assertTrue(leagueFounded, "the Scottish League is founded on 30 April 1890");
        assertTrue(clubInLeague, "Dumbarton is a founder");
        assertEquals(110, leagueFixtures, "eleven clubs, home and away");
        assertTrue(leagueMatchesPlayed > 0, "the league has opened by October: " + leagueMatchesPlayed);
        assertTrue(scottishCupInGame, "the Scottish Cup is in the career");
        assertTrue(charityCupsDefined, "the Glasgow Charity Cup is defined for 1890-91");
        assertTrue(friendliesPlayed > 0, "Dumbarton played friendlies: " + friendliesPlayed);
    }

    @Test
    void englishClubsApproachThePlayersMenAndTheAiScotsAlike() {
        assertEquals(ScotchProfessors.SENT, approachResult, "Preston's man goes north");
        assertNotNull(letterBody, "the secretary gets a letter");
        assertTrue(letterBody.contains("expenses"), "its why line says we can pay expenses only: " + letterBody);
        assertTrue(pleaKept, "the secretary pleaded his loyalty");
        assertFalse(ScotchApproach.OPEN.equals(pleaStatus), "he answered on the day: " + pleaStatus);
        assertEquals(ScotchProfessors.SENT, aiResult, "Everton's man goes north for a Celtic man (D31)");
        assertFalse(aiLetter, "an AI club's approach writes no letter to the secretary");
        assertFalse(ScotchApproach.OPEN.equals(aiStatus), "the Celtic man answered on the day: " + aiStatus);
        assertTrue(aiAnswered, "Celtic answered as an amateur club: a job, a plea, or he went: " + aiStatus);
    }

    @Test
    void theSaveLoadsBackIntoThe1890World() {
        LoadResult back = SaveCodec.decode(save);
        assertTrue(back.isLoaded(), back.toString());
        assertEquals(SEASON, DatabaseLoader.getInstance().getStartSeason(), "the world is rebuilt for 1890-91");
        SaveGame game = back.getGame();
        assertEquals(CLUB, game.getCurrentClub().getDataId());
        assertTrue(Amateurism.strict(game, game.getCurrentClub(), game.getGameDate().toLocalDate()),
                "still amateur after the load");
        boolean plea = false;
        for (ScotchApproach a : game.getScotchApproaches()) {
            plea |= a.isPlea();
        }
        assertTrue(plea, "the plea is kept in the save");
    }
}
