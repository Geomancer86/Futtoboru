package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.era.AmateurExpenses;
import com.rndmodgames.futtoboru.engine.era.Amateurism;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SCOT-PLAY-2 slices 2 and 3: the warning letter's why line says how the committee rates the man (D46 words and
 * stars, ranked by the club's own view of its men, the team sheet's figure), never by the hidden ability, and adds the
 * expenses the club pays him; the English AI goes north more often while the Scots are strictly amateur.
 */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class ScotchWhyLineTests extends BaseTest {

    static final LocalDateTime JAN_1891 = LocalDateTime.of(1891, 1, 5, 4, 0);

    private SaveGame game;
    private Club english;
    private Club scot;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        english = game.getCurrentClub();
        english.setClubBalance(new BigDecimal("500"));
        scot = new Club("Test Thistle");
        scot.setId(game.getIdAllocator().nextId());
        scot.setCountry(DatabaseLoader.getInstance().getCountryByDataId("scotland"));
        scot.setClubBalance(new BigDecimal("50"));
        for (int i = 0; i < 14; i++) {
            Person person = new Person();
            person.setId(game.getIdAllocator().nextId());
            person.setName("Jock");
            person.setLastname("Scot" + i);
            person.setCountry(scot.getCountry());
            Player p = new Player();
            p.setId(game.getIdAllocator().nextId());
            p.setPerson(person);
            p.setPosition(i == 0 ? Position.GOALKEEPER : Position.CENTRE_FORWARD);
            float level = 6f + i; // man i rates higher in his place than man i-1
            p.setKicking(level); p.setLongShots(level); p.setHeading(level); p.setTrickShots(level);
            p.setDribbling(level); p.setPassing(level); p.setSpeed(level); p.setAcceleration(level);
            p.setShotStopping(level); p.setStrength(level); p.setStamina(level); p.setPositioning(level);
            scot.getPlayers().add(p);
            PlayerContract pc = new PlayerContract(p.getId(), scot.getId(), 12);
            pc.setSeason(1890);
            pc.setWeeklyWage(BigDecimal.ZERO);
            pc.setIsActive(true);
            scot.addPlayerContract(pc);
        }
        List<Club> clubs = new ArrayList<>(game.getAllClubs());
        clubs.add(scot);
        game.setAllClubs(clubs);
        game.setGameDate(JAN_1891);
        game.getOwner().setCurrentClubId(scot.getId()); // the player runs the Scottish club
    }

    @Test
    void theWhyLineGivesTheCommitteesViewInWordsAndStars() {
        Player p = scot.getPlayers().get(10);
        double view = ScotchProfessors.clubView(p);
        assertTrue(view > 0, "he is rated in his own place");
        int rank = 1;
        for (Player o : scot.getPlayers()) {
            rank += o != p && ScotchProfessors.clubView(o) > view ? 1 : 0;
        }
        String why = ScotchProfessors.noticeWhy(game, scot, p, 600, JAN_1891.toLocalDate());
        String standing = PerceptionStars.withText(LanguageModLoader.getValue(ScotchProfessors.standingKey(view)),
                PerceptionStars.exact((float) view));
        assertTrue(why.contains(standing), "the committee's words and stars (" + standing + "): " + why);
        assertTrue(why.contains(" " + rank + " "), "ranked by the club's own view (" + rank + "): " + why);
        assertTrue(Amateurism.strict(game, scot, JAN_1891.toLocalDate()));
        assertTrue(why.contains(LanguageModLoader.getValue("scotplay2_policy_why_strict")), "the expenses policy: " + why);
        AmateurExpenses.choose(game, scot, AmateurExpenses.GENEROUS);
        String generous = ScotchProfessors.noticeWhy(game, scot, p, 600, JAN_1891.toLocalDate());
        assertTrue(generous.contains(LanguageModLoader.getValue("scotplay2_policy_why_generous")), generous);
        assertFalse(why.contains("{"), "every placeholder filled: " + why);
    }

    @Test
    void theRankFollowsTheTeamSheetsFigureNotTheHiddenAbility() {
        Player best = scot.getPlayers().get(13);
        String why = ScotchProfessors.noticeWhy(game, scot, best, 600, JAN_1891.toLocalDate());
        assertTrue(why.contains(" 1 "), "the best in his place ranks first: " + why);
        // a goalkeeper rated in his own place ranks by his keeping, as the team sheet has it
        Player keeper = scot.getPlayers().get(0);
        assertEquals(com.rndmodgames.futtoboru.engine.team.TeamRatings.inSlot(keeper, Position.GOALKEEPER),
                ScotchProfessors.clubView(keeper));
    }

    @Test
    void theLetterOfAnApproachCarriesTheWhyLine() {
        Player p = scot.getPlayers().get(12);
        ScotchProfessors.make(game, english, p, scot, 600, JAN_1891, RandomSource.seeded(3L));
        Message notice = null;
        for (Message m : game.getAllMessages()) {
            if (ScotchProfessors.MSG_NOTICE.equals(m.getMessageType())) {
                notice = m;
            }
        }
        assertNotNull(notice);
        String standing = LanguageModLoader.getValue(ScotchProfessors.standingKey(ScotchProfessors.clubView(p)));
        assertTrue(notice.getPlainTextMessage().contains(standing), notice.getPlainTextMessage());
    }

    @Test
    void englandGoesNorthMoreOftenWhileTheScotsAreAmateur() {
        assertTrue(ScotchProfessors.AI_A_WEEK_AMATEUR > ScotchProfessors.AI_A_WEEK);
        assertTrue(Amateurism.strictCountry("scotland", JAN_1891.toLocalDate()));
        assertFalse(Amateurism.strictCountry("scotland", LocalDate.of(1893, 5, 1)), "May 1893: professionals allowed");
    }
}
