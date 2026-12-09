package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SCOT-PRO2: the committee's one-time letter that points an English player's club at the Scots, from the 1890-91
 * preseason while the SFA ban stands; its button opens Candidates on a Scottish region.
 */
class ScotchPointerTests extends BaseTest {

    static final LocalDateTime AUG_1890 = LocalDateTime.of(1890, 8, 4, 4, 0);

    private static Club club(long id, String country) {
        Country c = new Country();
        c.setDataId(country);
        Club club = new Club("Club " + id);
        club.setId(id);
        club.setCountry(c);
        club.setClubBalance(new BigDecimal("500"));
        return club;
    }

    private static SaveGame game(Club mine) {
        SaveGame g = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
        List<Club> clubs = new ArrayList<>();
        clubs.add(mine);
        g.setAllClubs(clubs);
        g.setGameDate(AUG_1890);
        g.setContractsSeason(1890);
        return g;
    }

    private static long pointers(SaveGame g) {
        return g.getAllMessages().stream().filter(m -> ScotchProfessors.MSG_POINTER.equals(m.getMessageType())).count();
    }

    @Test
    void anEnglishClubGetsTheLetterOnceFromThe1890Preseason() {
        SaveGame g = game(club(1, "england"));
        assertNull(ScotchProfessors.pointer(g, LocalDateTime.of(1890, 7, 28, 4, 0)), "not before the 1890-91 preseason");
        Message m = ScotchProfessors.pointer(g, AUG_1890);
        assertNotNull(m, "the letter in August 1890");
        assertEquals(GameScreenId.CANDIDATES, m.getActionScreen(), "its button opens Candidates");
        String region = ScotchProfessors.scottishRegion();
        assertNotNull(region, "a Scottish pool region in the data");
        assertEquals(region, m.getActionData(), "on a Scottish region");
        assertTrue(m.getPlainTextMessage().length() > 40, "the committee says why");
        assertNull(ScotchProfessors.pointer(g, AUG_1890.plusDays(7)), "once per career");
        assertEquals(1, pointers(g));
        assertTrue(g.isScotchPointerSent());
    }

    @Test
    void aCareerStartedLaterStillGetsItBefore1893ButNotAfter() {
        SaveGame g = game(club(1, "england"));
        assertNotNull(ScotchProfessors.pointer(g, LocalDateTime.of(1892, 8, 1, 4, 0)), "1892-93: the ban stands");
        SaveGame late = game(club(1, "england"));
        assertNull(ScotchProfessors.pointer(late, LocalDateTime.of(1893, 8, 1, 4, 0)), "Scotland allows professionals");
        assertEquals(0, pointers(late));
    }

    @Test
    void aScottishClubGetsNoLetter() {
        SaveGame g = game(club(2, "scotland"));
        assertNull(ScotchProfessors.pointer(g, AUG_1890));
        assertEquals(0, pointers(g));
    }

    @Test
    void theDayPostsIt() {
        SaveGame g = game(club(1, "england"));
        ScotchProfessors.daily(g, AUG_1890, null);
        assertEquals(1, pointers(g), "the day sends the pointer");
    }
}
