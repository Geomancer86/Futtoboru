package com.rndmodgames.futtoboru.tables.match.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.report.MatchWhy;
import com.rndmodgames.futtoboru.tables.match.preview.OppositionData.Card;
import com.rndmodgames.futtoboru.tables.match.preview.OppositionData.Text;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * MD-01b: the opposition card's data, headless on a hand-made club: form in words, results, the last why line, the
 * men to fear and the men out, read from what the club holds (no draw, the same card twice) and every text a real
 * sentence (no raw key). Without judges every man is "no opinion"; the spread with judges is in
 * {@code OppositionKnowledgeTests}.
 */
class OppositionDataTests {

    private static final long THEM = 1L;
    private static final Map<Long, String> NAMES = Map.of(1L, "Preston North End", 2L, "Bolton Wanderers", 3L,
            "Everton");

    private static Player man(long id, String first, String last) {
        Player p = new Player();
        p.setId(id);
        Person person = new Person();
        person.setName(first);
        person.setLastname(last);
        p.setPerson(person);
        return p;
    }

    private static Match played(int day, long home, long away, int hg, int ag) {
        Match m = new Match();
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setIsPlayed(true);
        m.setMatchDateTime(LocalDateTime.of(1888, 9, 8, 15, 30).plusDays(day));
        return m;
    }

    /** Preston: 12 men, Goodall scores 3 (one last season), Ross suspended, five results to tell */
    private static Club preston() {
        Club c = new Club();
        c.setId(THEM);
        c.setName("Preston North End");
        List<Player> men = new ArrayList<>();
        for (long i = 1; i <= 12; i++) {
            men.add(man(100 + i, "Man", "No" + i));
        }
        men.set(9, man(110, "John", "Goodall"));
        men.set(4, man(105, "Nick", "Ross"));
        men.get(4).setSuspendedUntil(LocalDateTime.of(1888, 12, 1, 0, 0));
        c.setPlayers(men);
        List<Match> ms = new ArrayList<>();
        Match old = played(-120, 1, 2, 1, 0); // last season: not counted in the goals
        old.setHomeScorerIds(new ArrayList<>(List.of(110L)));
        ms.add(old);
        Match a = played(0, 1, 2, 3, 1); // W at home
        a.setHomeScorerIds(new ArrayList<>(List.of(110L, 110L, 103L)));
        ms.add(a);
        ms.add(played(7, 3, 1, 2, 2)); // D away
        Match b = played(14, 2, 1, 0, 1); // W away
        b.setAwayScorerIds(new ArrayList<>(List.of(110L)));
        ms.add(b);
        Match last = played(21, 1, 3, 4, 0); // W at home, with a why line
        last.setHomeWhy(new ArrayList<>(List.of(MatchWhy.STRONGER, MatchWhy.REGULAR_MISSING + ":105")));
        ms.add(last);
        c.setPlayedMatches(ms);
        return c;
    }

    private static Match nextMatch() {
        Match m = new Match();
        m.setHomeClubId(9L);
        m.setAwayClubId(THEM);
        m.setMatchDateTime(LocalDateTime.of(1888, 10, 13, 15, 30));
        return m;
    }

    private static TeamSheet sheet(Club c) {
        TeamSheet s = new TeamSheet(c.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int i = 0; i < 11; i++) {
            s.setPlayerId(i, c.getPlayers().get(i).getId());
        }
        return s;
    }

    private static Card card(Club c) {
        return OppositionData.of(null, nextMatch(), c, sheet(c), NAMES::get, p -> p.getId() == 103L ? 3 : 1);
    }

    @Test
    void formInWords() {
        assertEquals("opp_form_none", OppositionData.form(List.of()).key());
        assertEquals(Text.of("opp_form_all_won", "4"), OppositionData.form(List.of('W', 'W', 'W', 'W')));
        assertEquals(Text.of("opp_form_unbeaten", "4"), OppositionData.form(List.of('L', 'W', 'D', 'W', 'W')));
        assertEquals(Text.of("opp_form_winless", "3"), OppositionData.form(List.of('W', 'W', 'L', 'D', 'L')));
        assertEquals(Text.of("opp_form_record", "2", "1", "2", "5"),
                OppositionData.form(List.of('W', 'L', 'D', 'L', 'W')));
    }

    @Test
    void theCardReadsTheClub() {
        Card card = card(preston());
        assertEquals(TeamShape.TWO_THREE_FIVE, card.shape());
        assertEquals(ClubStyle.COMBINATION, card.style());
        assertEquals(11, card.eleven().size());
        assertEquals(Text.of("opp_form_unbeaten", "5"), card.form(), "W W D W W: unbeaten in five, not all won");
        assertEquals(5, card.results().size());
        assertEquals(Text.of("opp_result_won_home", "4", "0", "Everton"), card.results().get(0), "newest first");
        assertEquals(Text.of("opp_result_drawn_away", "2", "2", "Everton"), card.results().get(2));
        assertNotNull(card.why());
        assertEquals("opp_why", card.why().key());
        assertEquals("Everton", card.why().args().get(0));
        assertTrue(card.why().args().get(1).toString().contains("Nick Ross"), "the regular missing is named");
        assertEquals(Text.of("opp_fear_scorer", "John Goodall", "3"), card.toFear().get(0),
                "this season's goals only (one last season)");
        assertEquals(Text.of("opp_fear_favourite", "Man No3", Text.of("fan_tier_3")), card.toFear().get(1));
        assertEquals(List.of(Text.of("opp_out_line", "Nick Ross", Text.of("availability_suspended"))), card.out());
    }

    @Test
    void theMenTheLinesNameAreOnTheCardForTheirLinks() { // POL-25
        Card card = card(preston());
        List<String> names = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.Player p : card.named()) {
            names.add(com.rndmodgames.futtoboru.engine.team.TeamSheets.nameOf(p));
        }
        assertEquals(List.of("John Goodall", "Man No3", "Nick Ross"), names,
                "the scorer, the crowd's favourite and the man out, each once, in the order of the lines");
    }

    @Test
    void withoutJudgesNobodyIsSeen() {
        for (OppositionData.Man m : card(preston()).eleven()) {
            assertFalse(m.view().seen());
            assertEquals(PerceptionStars.NONE, m.stars());
            assertEquals("perceive_no_opinion", m.wordKey());
        }
    }

    @Test
    void aNewClubHasNothingToFearAndNobodyOut() {
        Club c = new Club();
        c.setId(5L);
        c.setName("Newcomers");
        List<Player> men = new ArrayList<>();
        for (long i = 1; i <= 11; i++) {
            men.add(man(500 + i, "A", "B" + i));
        }
        c.setPlayers(men);
        Card card = OppositionData.of(null, nextMatch(), c, null, NAMES::get, p -> 0);
        assertEquals("opp_form_none", card.form().key());
        assertTrue(card.results().isEmpty());
        assertNull(card.why());
        assertEquals(List.of(Text.of("opp_fear_none")), card.toFear());
        assertEquals(List.of(Text.of("opp_out_none")), card.out());
        assertTrue(card.eleven().isEmpty(), "no sheet: no eleven");
        assertEquals("hub_other_side_line", card.hubLine().key());
    }

    @Test
    void stable() {
        Club c = preston();
        assertEquals(card(c), card(c), "the same game, the same card: nothing drawn");
    }

    @Test
    void noRawKeys() {
        for (String line : card(preston()).lines()) {
            assertFalse(line.isBlank(), "a blank line");
            assertFalse(line.contains("{") || line.contains("}"), "an unfilled value: " + line);
            assertFalse(line.matches(".*\\b(opp|hub|perceive|fan_tier|availability|style|position)_[a-z_]+.*"),
                    "a raw key: " + line);
        }
        assertFalse(OppositionData.render(Text.of("hub_other_side_none")).startsWith("hub_"));
        assertEquals(Perception.UNSEEN, card(preston()).eleven().get(0).view());
    }
}
