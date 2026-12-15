package com.rndmodgames.futtoboru.engine.officials;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.engine.injuries.InjuryManagerAccess;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.match.watch.OfficialLabels;
import com.rndmodgames.futtoboru.tables.match.preview.OfficialsCard;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-MATCHREV: neutral linesmen's words (MATCHREV-01), the passenger who was replaced (MATCHREV-04). */
class FixMatchrevTests {

    private static final LocalDateTime SAT_1965 = LocalDateTime.of(1965, 8, 28, 15, 0);
    private static final LocalDateTime DAY_1888 = LocalDateTime.of(1888, 12, 8, 15, 0);
    private static final LocalDateTime DAY_1891 = LocalDateTime.of(1891, 10, 3, 15, 30);

    private static Club club(long id, String name) {
        Club c = new Club(name);
        c.setId(id);
        return c;
    }

    private static MatchOfficials.Crew crew(LocalDateTime day) {
        Match m = new Match();
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setMatchDateTime(day);
        return MatchOfficials.of(m, club(1, "Manchester United"), club(2, "Liverpool"));
    }

    @Test
    void theCrewIsNeutralOnlyUnderTheEraRule() {
        assertTrue(crew(SAT_1965).neutral());
        assertTrue(crew(SAT_1965).linesmen());
        assertFalse(crew(DAY_1888).neutral(), "1888: club umpires");
        assertFalse(crew(DAY_1891).neutral(), "1891: club linesmen");
        assertFalse(crew(DAY_1891).homeUmpire().fromClub() && crew(DAY_1891).neutral());
        Match m = new Match();
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setMatchDateTime(SAT_1965);
        Club a = club(1, "Manchester United");
        Club b = club(2, "Liverpool");
        m.setOfficials(MatchOfficials.encode(MatchOfficials.of(m, a, b)));
        assertTrue(MatchOfficials.of(m, a, b).neutral(), "a recorded match keeps it");
    }

    @Test
    void neutralTextNamesNoClubForTheLinesmen() {
        MatchOfficials.Crew c = crew(SAT_1965);
        java.util.Properties en = bundle();
        MatchFacts facts = facts("Manchester United", "Liverpool");
        List<MatchVoices.Line> feed = OfficialsText.feed(c, facts, false, en::getProperty);
        String kickoff = feed.get(0).text();
        assertTrue(kickoff.contains(c.homeUmpire().surname()) && kickoff.contains(c.awayUmpire().surname()), kickoff);
        assertFalse(kickoff.contains("for Manchester United") || kickoff.contains("Liverpool"), kickoff);
        assertFalse(kickoff.contains("{") || kickoff.contains("voices_"), kickoff);
        String report = OfficialsText.reportSentence(c, "Manchester United", "Liverpool", Boolean.TRUE, en::getProperty);
        assertFalse(report.contains("Manchester United") || report.contains("Liverpool"), report);
        assertTrue(report.contains(c.homeUmpire().name()) && report.contains(c.awayUmpire().name()), report);
        for (String token : List.of("referee_appeal_stood_ln_1", "referee_appeal_stood_ln_2",
                "referee_appeal_denied_ln_1", "referee_appeal_denied_ln_2")) {
            String line = en.getProperty("voices_" + token);
            assertFalse(line.contains("umpire") || line.contains("{1}'s") || line.contains("for {1}"), line);
        }
        // the 1891 club linesmen and the 1888 umpires keep their club wording
        assertTrue(OfficialsText.reportSentence(crew(DAY_1891), "Preston", "Villa", null, en::getProperty)
                .contains("Preston"));
        assertTrue(OfficialsText.reportSentence(crew(DAY_1888), "Preston", "Villa", null, en::getProperty)
                .contains("umpire"));
    }

    @Test
    void labelsAreNeutralToo() {
        MatchOfficials.Crew c = crew(SAT_1965);
        java.util.Properties en = bundle();
        assertEquals("First linesman", OfficialLabels.role(c, 1, "Manchester United", "Liverpool", en::getProperty));
        assertEquals("Second linesman", OfficialLabels.role(c, 2, "Manchester United", "Liverpool", en::getProperty));
        assertEquals("Referee", OfficialLabels.role(c, 0, "Manchester United", "Liverpool", en::getProperty));
        assertEquals("Second linesman", OfficialsCard.umpireLabel(club(2, "Liverpool"), c, 2));
        assertEquals("Liverpool's linesman", OfficialsCard.umpireLabel(club(2, "Liverpool"), crew(DAY_1891), 2));
        assertEquals("Liverpool's umpire", OfficialsCard.umpireLabel(club(2, "Liverpool"), crew(DAY_1888), 2));
    }

    @Test
    void aPassengerWhoWasReplacedIsToldSo() {
        Club club = club(7L, "Liverpool");
        Person person = new Person();
        person.setId(1001L);
        Player hunt = new Player();
        hunt.setId(1L);
        hunt.setPerson(person);
        club.getPlayers().add(hunt);
        Match match = new Match();
        assertFalse(InjuryManagerAccess.replaced(match, club, hunt, InjuryKind.PASSENGER));
        match.addSubstitution(new Substitution(7L, 57, 1L, 2L, Substitution.Reason.INJURY));
        assertTrue(InjuryManagerAccess.replaced(match, club, hunt, InjuryKind.PASSENGER));
        assertFalse(InjuryManagerAccess.replaced(match, club, hunt, InjuryKind.KNOCK));
        assertEquals("was replaced", LanguageModLoader.getValue("injury_kind_passenger_replaced"));
    }

    private static MatchFacts facts(String home, String away) {
        return new MatchFacts("1-2@1965-08-28", 1965L, home, away, 1, 0, List.of(new MatchFacts.Goal(12, true, "Hunt")),
                true, 0, null, 0, 0, false, false, null, 0, SAT_1965.toLocalDate(), null, null);
    }

    private static java.util.Properties bundle() {
        return com.rndmodgames.localization.BundleFragments.builtIn("en_uk");
    }
}
