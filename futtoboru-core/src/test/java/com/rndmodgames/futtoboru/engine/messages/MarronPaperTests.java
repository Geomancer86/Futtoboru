package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.UnderTheTable;
import com.rndmodgames.futtoboru.engine.recruitment.AmateurismoMarron;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG-PLAY-3 (D71 Q4): the weekly paper hints at a man paid under the table (only a case drawn as hinted, settled in
 * the week) and prints the AAFL's verdicts of the week, earliest first, capped per number.
 */
@Tag("slow")
class MarronPaperTests extends BaseTest {

    static final LocalDate MONDAY = LocalDate.of(1893, 6, 12);
    static final Function<String, String> TEXT = k -> k + ":{0}:{1}:{2}";

    private long ids = 5000;

    private Club club(long id, int men) {
        Country c = new Country();
        c.setDataId("argentina");
        Club club = new Club("C" + id);
        club.setId(id);
        club.setCountry(c);
        club.setClubBalance(new BigDecimal("500"));
        for (int i = 0; i < men; i++) {
            Person person = new Person();
            person.setId(id * 100 + i);
            person.setName("Juan");
            person.setLastname("M" + (id * 100 + i));
            Player p = new Player();
            p.setId(id * 100 + i);
            p.setPerson(person);
            club.getPlayers().add(p);
        }
        return club;
    }

    private UnderTheTable lure(SaveGame g, Club payer, Club his, Player p, LocalDateTime due, boolean hinted) {
        UnderTheTable c = new UnderTheTable(payer.getId(), his.getId(), p.getId(), UnderTheTable.LURE,
                UnderTheTable.MONEY, AmateurismoMarron.MONEY_PENCE, due.minusDays(5));
        c.setId(ids++);
        c.setDue(due);
        c.setStatus(UnderTheTable.REFUSED);
        c.setHinted(hinted);
        g.getUnderTheTable().add(c);
        return c;
    }

    @Test
    void hintsAndVerdictsOfTheWeekArePrintedAndCapped() {
        Club mine = club(1, 2);
        Club a = club(2, 6);
        Club b = club(3, 2);
        SaveGame g = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
        g.setAllClubs(new ArrayList<>(List.of(mine, a, b)));
        LocalDateTime tue = LocalDateTime.of(1893, 6, 6, 0, 0);
        LocalDateTime thu = LocalDateTime.of(1893, 6, 8, 0, 0);
        List<Player> men = a.getPlayers();

        lure(g, b, a, men.get(0), tue, false); // no talk of it
        lure(g, b, a, men.get(1), LocalDateTime.of(1893, 5, 30, 0, 0), true); // last week
        lure(g, b, a, men.get(2), thu, true);
        UnderTheTable ruled = lure(g, b, a, men.get(3), LocalDateTime.of(1893, 5, 1, 0, 0), false);
        ruled.setInquiry(tue);
        ruled.setVerdict(UnderTheTable.POINTS);
        assertEquals(List.of("marron_paper_verdict_points:AAFL:C3:M203", "marron_paper_hint:M202:C3:AAFL"),
                WeeklyPaper.marronLines(g, MONDAY, TEXT), "earliest first: the verdict, then the talk");

        lure(g, b, a, men.get(4), tue, true);
        lure(g, b, a, men.get(5), tue, true);
        assertEquals(AmateurismoMarron.PAPER_LINES, WeeklyPaper.marronLines(g, MONDAY, TEXT).size(),
                "capped per number");
    }
}
