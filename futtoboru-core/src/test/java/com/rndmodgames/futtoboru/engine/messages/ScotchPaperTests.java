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
import com.rndmodgames.futtoboru.data.recruitment.ScotchApproach;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SCOT-PRO2: the weekly paper prints one line per Scot settled in the week between AI clubs' doings: lured south by an
 * English AI club, or kept by his Scottish AI club's counter-offer; capped per number. The player's own journeys and
 * refusals are not printed.
 */
@Tag("slow")
class ScotchPaperTests extends BaseTest {

    static final LocalDate MONDAY = LocalDate.of(1891, 1, 12);
    static final Function<String, String> TEXT = k -> k + ":{0}:{1}:{2}";

    private long ids = 1000;

    private Club club(long id, String country, int men) {
        Country c = new Country();
        c.setDataId(country);
        Club club = new Club("C" + id);
        club.setId(id);
        club.setCountry(c);
        club.setClubBalance(new BigDecimal("500"));
        for (int i = 0; i < men; i++) {
            Person person = new Person();
            person.setId(id * 100 + i);
            person.setName("Jock");
            person.setLastname("M" + (id * 100 + i));
            Player p = new Player();
            p.setId(id * 100 + i);
            p.setPerson(person);
            club.getPlayers().add(p);
        }
        return club;
    }

    private ScotchApproach settled(SaveGame g, Club eng, Club scot, Player p, String status, LocalDateTime due) {
        ScotchApproach a = new ScotchApproach(eng.getId(), scot.getId(), p.getId(), 600, due.minusDays(5), due);
        a.setId(ids++);
        a.setStatus(status);
        g.getScotchApproaches().add(a);
        return a;
    }

    @Test
    void aiLuresAndAiKeepsArePrintedOneLineEachAndCapped() {
        Club mine = club(1, "england", 2);
        Club ai = club(2, "england", 2);
        Club scot = club(3, "scotland", 8);
        Club scotMine = club(4, "scotland", 2);
        SaveGame g = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
        g.setAllClubs(new ArrayList<>(List.of(mine, ai, scot, scotMine)));
        List<Player> s = scot.getPlayers();
        LocalDateTime tue = LocalDateTime.of(1891, 1, 6, 0, 0);
        LocalDateTime thu = LocalDateTime.of(1891, 1, 8, 0, 0);

        settled(g, ai, scot, s.get(0), ScotchApproach.REFUSED, tue); // not news
        settled(g, mine, scot, s.get(1), ScotchApproach.SIGNED, tue); // the player's own: a letter, not the paper
        settled(g, ai, scot, s.get(2), ScotchApproach.SIGNED, LocalDateTime.of(1891, 1, 2, 0, 0)); // last week
        settled(g, ai, scot, s.get(3), ScotchApproach.SIGNED, thu);
        settled(g, mine, scot, s.get(4), ScotchApproach.KEPT, tue); // our man came home empty: kept by an AI club
        List<String> lines = WeeklyPaper.scotchLines(g, MONDAY, TEXT);
        assertEquals(List.of("scotpro2_paper_kept:M304:C3:C1", "scotpro2_paper_signed:M303:C3:C2"), lines,
                "earliest first, one line per event");

        settled(g, ai, scot, s.get(5), ScotchApproach.SIGNED, tue);
        settled(g, ai, scot, s.get(6), ScotchApproach.KEPT, tue);
        assertEquals(WeeklyPaper.SCOT_LINES, WeeklyPaper.scotchLines(g, MONDAY, TEXT).size(), "capped per number");
    }

    @Test
    void ourOwnScotKeptIsNotPrinted() {
        Club mine = club(4, "scotland", 2);
        Club ai = club(2, "england", 2);
        SaveGame g = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
        g.setAllClubs(new ArrayList<>(List.of(mine, ai)));
        settled(g, ai, mine, mine.getPlayers().get(0), ScotchApproach.KEPT, LocalDateTime.of(1891, 1, 7, 0, 0));
        assertEquals(List.of(), WeeklyPaper.scotchLines(g, MONDAY, TEXT), "the player's Scottish club has the letter");
    }
}
