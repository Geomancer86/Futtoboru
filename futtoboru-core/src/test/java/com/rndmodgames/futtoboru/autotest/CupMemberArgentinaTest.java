package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.cup.NationalCups;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * FIX-CUP-MEMBER (D31): an Argentine 1965 career (River Plate) with England and Scotland ticked: no Argentine club is
 * an entrant of any FA Cup edition, and River Plate gets no FA Cup entry or draw letter (playtest 7 Dec).
 */
@Tag("slow")
class CupMemberArgentinaTest extends BaseTest {

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void noArgentineClubEntersTheFaCupAndRiverHearsNothingOfIt() {
        Career1965 run = Career1965.start("1965", "argentina", "river-plate-buenos-aires",
                List.of("argentina", "england", "scotland"), false);
        run.playTo(run.today().plusDays(30));

        List<String> found = new ArrayList<>();
        int faEditions = 0;
        for (Competition cup : run.game.getAllCups()) {
            if (cup == null || cup.getName() == null || !cup.getName().contains("FA Cup")) {
                continue;
            }
            for (CompetitionEdition e : cup.getEditions()) {
                if (!DatabaseLoader.getInstance().isPlayEdition(e)) {
                    continue;
                }
                faEditions++;
                for (Long id : e.getParticipantClubsIds()) {
                    Club c = run.game.getClubById(id);
                    if (c != null && c.getCountry() != null && !"england".equals(c.getCountry().getDataId())
                            && !"wales".equals(c.getCountry().getDataId())) {
                        found.add(e.getName() + ": " + c.getName() + " (" + c.getCountry().getDataId() + ")");
                    }
                }
            }
        }
        assertFalse(!found.isEmpty(), "FA Cup entrants from another association: " + found);
        System.out.println("FIX-CUP-MEMBER run to " + run.today() + ", FA Cup editions checked: " + faEditions);

        // membership by rule: River out; the Welsh clubs of England's leagues in (1965: Cardiff, Swansea...)
        Competition fa = null;
        for (Competition cup : run.game.getAllCups()) {
            if (cup != null && "fa-cup".equals(cup.getDataId())) {
                fa = cup;
            }
        }
        if (fa == null) { // FIX-COMPANION-SEASON: England joins on 1 Apr 1965, its FA Cup is added then; the rule is checked on the record
            fa = DatabaseLoader.getInstance().getCompetitionByDataId("fa-cup");
        }
        assertNotNull(fa, "the FA Cup record");
        assertFalse(NationalCups.member(run.game, fa, run.game.getCurrentClub()), "River Plate is no FA member");
        for (Club c : run.game.getAllClubs()) {
            if (c.getCountry() != null && "argentina".equals(c.getCountry().getDataId())) {
                assertFalse(NationalCups.member(run.game, fa, c), c.getName() + " is no FA member");
            }
        }
        // a Welsh club of an English league (Cardiff, Swansea in 1965) is a member by its league; England's leagues
        // are not in this January 1965 world yet, so a small one is built (the rule, not the calendar, is checked)
        com.rndmodgames.futtoboru.data.Country wales = DatabaseLoader.getInstance().getCountryByDataId("wales");
        Club cardiff = new Club("Cardiff City");
        cardiff.setId(9_999_001L);
        cardiff.setCountry(wales);
        League second = new League();
        second.setName("Second Division");
        second.setCountryDataId("england");
        second.setLeagueClubs(new ArrayList<>(List.of(cardiff)));
        com.rndmodgames.futtoboru.system.SaveGame small = new com.rndmodgames.futtoboru.system.SaveGame();
        com.rndmodgames.futtoboru.data.Authority fa1965 = new com.rndmodgames.futtoboru.data.Authority();
        fa1965.getLeagues().add(second);
        small.setMainAuthority(fa1965);
        small.getAllClubs().add(cardiff);
        small.setGameDate(java.time.LocalDateTime.of(1965, 9, 1, 0, 0));
        assertTrue(NationalCups.member(small, fa, cardiff), "a Welsh club of the Football League enters the FA Cup");
        Club river = new Club("River Plate");
        river.setId(9_999_002L);
        river.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        small.getAllClubs().add(river);
        assertFalse(NationalCups.member(small, fa, river), "an Argentine club never does");
        assertFalse(NationalCups.admittedCountries(fa, 1965).contains("argentina"));
        for (Message m : run.game.getAllMessages()) {
            String text = (m.getTitle() == null ? "" : m.getTitle()) + " / " + m.getPlainTextMessage();
            // the week's results from England's grounds are news (England ticked); entry and draw letters are not
            boolean cupLetter = m.getCategory() == com.rndmodgames.futtoboru.data.MessageCategory.CUP
                    || (m.getTitle() != null && m.getTitle().startsWith("Cup entry"));
            assertFalse(text.contains("FA Cup") && (cupLetter || text.contains("River Plate")),
                    "River Plate hears of the FA Cup: " + text);
        }
    }
}
