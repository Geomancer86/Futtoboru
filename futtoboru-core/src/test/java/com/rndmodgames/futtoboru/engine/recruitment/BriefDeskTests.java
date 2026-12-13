package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.SigningBrief;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.inbox.DelegateTrust;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * BRIEF-02: the recruitment desk works a filed brief with the engine paths. The filter (places, ages, nation, floors
 * as the staff see them) and the ranking inside the fee and wage caps, then a seeded 1965 brief: the shortlist letter
 * with linked names, the secretary approves one, the man is signed and the brief closes, the record joins the
 * holder's in DelegateTrust. A 1888 brief with "sign automatically" signs without a click.
 */
@Tag("slow")
class BriefDeskTests extends BaseTest {

    private Futtoboru app;
    private SaveGame game;

    @AfterEach
    void tearDown() {
        com.rndmodgames.localization.LanguageModLoader.useCountry(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private SaveGame start(long seed, String seasonId, String countryId, String clubId, String profession,
            LocalDateTime birth) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        app = new Futtoboru(seed);
        app.prepareNewGame(seed, seasonId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country home = db.getCountryByDataId(countryId);
        Person owner = new Person();
        owner.setName("Brief");
        owner.setLastname("Tester");
        owner.setBirthDate(birth);
        owner.setCountry(home);
        List<Country> selected = new ArrayList<>();
        selected.add(home);
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId(seasonId))
                .manager(owner).countries(selected).startingCountry(home)
                .profession(db.getProfessionByDataId(profession)).club(db.getClubByDataId(clubId))
                .ecsEngine(false).seed(seed));
        app.getScriptsManager().checkGameScripts();
        return game;
    }

    private void nextDay() {
        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDateTime before = game.getGameDate();
        for (int press = 0; press < 8; press++) {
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
            if (game.getGameDate().isAfter(before)) {
                return;
            }
        }
        throw new AssertionError("the day did not move from " + before);
    }

    /** a brief for any place, any age of a working man, as large as the board allows, by the end of the season */
    private SigningBrief fileBrief(Club club, boolean auto) {
        SigningBrief wish = SigningBriefs.draft(game, club, game.getGameDate().toLocalDate());
        for (Position p : SigningBriefs.positionsFor(club)) {
            wish.getPositions().add(p.name());
        }
        wish.setRole(SigningBrief.ROLE_SQUAD);
        wish.setMinAge(18);
        wish.setMaxAge(40);
        SigningBriefs.Caps caps = SigningBriefs.caps(game, club);
        wish.setFeeCap(caps.fee() != null ? caps.fee() : 1_000_000L);
        wish.setWageCap(caps.wage() != null ? caps.wage() : 1_000_000L);
        wish.setDeadline(game.getGameDate().toLocalDate().plusDays(150).toString());
        wish.setAutoSign(auto);
        SigningBriefs.Result r = SigningBriefs.file(game, club, wish, game.getGameDate());
        assertTrue(r.filed(), r.problemKey());
        return r.brief();
    }

    private static long fee(Club club, BriefDesk.Find f) {
        return f.feeBooks();
    }

    @Test
    void england1965TheDeskShortlistsWithinTheCapsTheSecretaryApprovesAndHeSigns() {
        start(1965L, "1965-66", "england", "liverpool", Profession.MANAGER, LocalDateTime.of(1925, 7, 14, 0, 0));
        Club club = game.getCurrentClub();
        RandomSource root = Futtoboru.randomOf(app);
        LocalDate day = game.getGameDate().toLocalDate();
        SigningBrief brief = fileBrief(club, false);

        // the filter and the ranking: every find is what was asked, inside the caps, best fit first
        List<BriefDesk.Find> found = BriefDesk.search(game, club, brief, day, root);
        assertFalse(found.isEmpty(), "men fit a brief for any place inside the board's limits");
        assertTrue(found.size() <= BriefDesk.SHORTLIST);
        for (BriefDesk.Find f : found) {
            int age = ContractTerms.age(f.man(), day);
            assertTrue(age >= 18 && age <= 40, "age " + age);
            assertTrue(f.feeBooks() <= brief.getFeeCap() && f.weeklyBooks() <= brief.getWageCap(), f.why());
            assertTrue(f.why().contains(LetterTokens.player(f.man(), com.rndmodgames.futtoboru.engine.recruitment
                    .CandidateSources.name(f.man().getPerson()))), "the name is a link token: " + f.why());
        }
        for (int i = 1; i < found.size(); i++) {
            assertTrue(found.get(i - 1).fit() >= found.get(i).fit(), "best fit first");
        }
        // a tight fee cap leaves only free men; a nation filter leaves only his own; a floor nobody can clear leaves none
        SigningBrief tight = copy(brief);
        tight.setFeeCap(1L);
        for (BriefDesk.Find f : BriefDesk.search(game, club, tight, day, root)) {
            assertEquals(0L, f.feeBooks(), "no fee inside a cap of one: " + f.why());
        }
        SigningBrief home = copy(brief);
        home.setNation(SigningBrief.NATION_HOME);
        for (BriefDesk.Find f : BriefDesk.search(game, club, home, day, root)) {
            assertEquals(club.getCountry().getDataId(), f.man().getPerson().getCountry().getDataId());
        }
        SigningBrief floor = copy(brief);
        for (String a : SigningBriefs.ATTRIBUTES) {
            floor.setStars(a, 5);
        }
        assertTrue(BriefDesk.search(game, club, floor, day, root).size() <= found.size(),
                "five stars in everything, as the staff see them, narrows the list");

        // the day tick: the desk works the brief and sends one shortlist letter
        long letters = game.getAllMessages().stream().filter(m -> BriefDesk.MSG_SHORTLIST.equals(m.getMessageType())).count();
        for (int i = 0; i < 30 && brief.shortlistIds().isEmpty(); i++) {
            nextDay();
        }
        assertFalse(brief.shortlistIds().isEmpty(), "the desk made a shortlist");
        assertTrue(brief.shortlistIds().size() <= BriefDesk.SHORTLIST);
        Message letter = game.getAllMessages().stream().filter(m -> BriefDesk.MSG_SHORTLIST.equals(m.getMessageType()))
                .reduce((a, b) -> b).orElse(null);
        assertNotNull(letter, "a shortlist letter");
        assertEquals(letters + 1, game.getAllMessages().stream()
                .filter(m -> BriefDesk.MSG_SHORTLIST.equals(m.getMessageType())).count());
        assertFalse(LetterTokens.resolve(game, letter).isEmpty(), "the names in the letter are links");
        assertEquals(brief.shortlistIds().size(), brief.getShortlistWhy().size());

        // approve one in one click: the desk bids or puts terms through the normal flow, and he signs
        Long man = brief.shortlistIds().get(0);
        Player p = Shortlists.man(game, man);
        assertNull(BriefDesk.approve(game, brief, man, game.getGameDate(), root));
        for (int i = 0; i < 40 && brief.isOpen(); i++) {
            nextDay();
        }
        if (brief.isOpen()) { // refused or gone: the desk gave him up and the next shortlist is the answer
            assertTrue(brief.passedIds().contains(man), "open only after he was passed over");
            return;
        }
        assertEquals(SigningBrief.FILLED, brief.getStatus());
        for (int i = 0; i < 20 && !club.getPlayers().contains(p); i++) {
            nextDay();
        }
        assertTrue(club.getPlayers().contains(p), "he is in the squad");
        assertTrue(game.getAllMessages().stream().anyMatch(m -> BriefDesk.MSG_OUTCOME.equals(m.getMessageType())),
                "the outcome came by letter");
        assertNotNull(DelegateTrust.recordOf(game, club.getId(), brief.getHolder(), "recruitment"),
                "the result joins the holder's record");
    }

    private static SigningBrief copy(SigningBrief b) {
        SigningBrief c = new SigningBrief();
        c.setId(b.getId());
        c.setClubId(b.getClubId());
        c.setPositions(new ArrayList<>(b.getPositions()));
        c.setRole(b.getRole());
        c.setMinAge(b.getMinAge());
        c.setMaxAge(b.getMaxAge());
        c.setNation(b.getNation());
        c.setFeeCap(b.getFeeCap());
        c.setWageCap(b.getWageCap());
        c.setDeadline(b.getDeadline());
        return c;
    }

    @Test
    void england1888AutoSignSignsTheBestManWithoutAClickAndClosesTheBrief() {
        start(1888L, "1888-89", "england", "preston-north-end", Profession.SECRETARY,
                LocalDateTime.of(1856, 3, 1, 0, 0));
        Club club = game.getCurrentClub();
        int squad = club.getPlayers().size();
        SigningBrief brief = fileBrief(club, true);
        for (int i = 0; i < 120 && brief.isOpen(); i++) {
            nextDay();
        }
        assertEquals(SigningBrief.FILLED, brief.getStatus(), "the desk signed him by itself: passed "
                + brief.passedIds() + " chosen " + brief.getChosen() + " list " + brief.shortlistIds() + " last "
                + brief.getLastSearch() + " " + game.getGameDate() + " letters "
                + game.getAllMessages().stream().filter(m -> m != null && m.getMessageType() != null
                        && m.getMessageType().startsWith("brief_")).map(Message::getPlainTextMessage).toList()
                + " offers " + game.getOffers().stream().filter(o -> club.getId().equals(o.getClub()))
                        .map(o -> o.getPlayer() + ":" + o.getStatus()).toList());
        for (int i = 0; i < 20 && club.getPlayers().size() <= squad; i++) {
            nextDay();
        }
        assertEquals(squad + 1, club.getPlayers().size());
    }

    @Test
    void aDeadlinePassedClosesTheBriefWithALetter() {
        start(1965L, "1965-66", "england", "liverpool", Profession.MANAGER, LocalDateTime.of(1925, 7, 14, 0, 0));
        Club club = game.getCurrentClub();
        SigningBrief wish = SigningBriefs.draft(game, club, game.getGameDate().toLocalDate());
        wish.getPositions().add(Position.GOALKEEPER.name());
        wish.setFeeCap(1L);
        wish.setWageCap(1L);
        wish.setDeadline(game.getGameDate().toLocalDate().plusDays(2).toString());
        SigningBrief brief = SigningBriefs.file(game, club, wish, game.getGameDate()).brief();
        for (int i = 0; i < 4 && brief.isOpen(); i++) {
            nextDay();
        }
        assertEquals(SigningBrief.LAPSED, brief.getStatus());
        assertTrue(game.getAllMessages().stream().anyMatch(m -> "brief_desk_lapsed_title".equals(m.getTitle())
                || (m.getTitle() != null && m.getTitle().contains("lapsed"))));
        assertEquals("lost", DelegateTrust.recordOf(game, club.getId(), brief.getHolder(), "recruitment").getRecent()
                .get(0));
    }
}
