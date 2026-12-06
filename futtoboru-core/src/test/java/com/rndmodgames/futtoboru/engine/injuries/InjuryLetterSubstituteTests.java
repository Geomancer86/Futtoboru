package com.rndmodgames.futtoboru.engine.injuries;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUB-04 (D73, ERA_RULES_1946_1966 6.3): the injury letter's substitutes line is conditional: "there are no
 * substitutes" only while the rules of the day allow none; who came on for whom when the substitute was used.
 */
class InjuryLetterSubstituteTests {

    private static final LocalDateTime PREWAR = LocalDateTime.of(1964, 9, 5, 15, 0);
    private static final LocalDateTime POSTWAR = LocalDateTime.of(1965, 9, 4, 15, 0);

    @AfterEach
    void restore() {
        EraTestOverride.clear();
    }

    private static Player player(long id, String first, String last) {
        Person person = new Person();
        person.setId(id + 1000);
        person.setName(first);
        person.setLastname(last);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        return p;
    }

    private static Club club() {
        Club c = new Club();
        c.setId(7L);
        c.getPlayers().add(player(1, "Keith", "Peacock"));
        c.getPlayers().add(player(2, "Mike", "Bailey"));
        return c;
    }

    @Test
    void noSubstitutesLineOnlyBeforeTheRule() {
        Club club = club();
        Match match = new Match();
        assertEquals(LanguageModLoader.getValue("msg_injury_no_substitutes"),
                InjuryManager.substituteLine(null, match, club, PREWAR), "1964: there are no substitutes");
        assertEquals(LanguageModLoader.getValue("msg_injury_no_substitutes"),
                InjuryManager.substituteLine(null, match, club, LocalDateTime.of(1965, 8, 20, 15, 0)),
                "the day before the League's rule (21 Aug 1965)");

        EraTestOverride.load(EraTestOverride.withSubstitutes(1, "INJURY"));
        assertEquals(LanguageModLoader.getValue("msg_injury_sub_none"),
                InjuryManager.substituteLine(null, match, club, POSTWAR), "allowed, none came on");
        assertEquals(LanguageModLoader.getValue("msg_injury_no_substitutes"),
                InjuryManager.substituteLine(null, match, club, PREWAR), "before the override's date");
    }

    @Test
    void theSubstituteUsedIsNamed() {
        EraTestOverride.load(EraTestOverride.withSubstitutes(1, "INJURY"));
        Club club = club();
        Match match = new Match();
        match.addSubstitution(new Substitution(99L, 30, 5L, 6L, Substitution.Reason.INJURY)); // the other side's
        match.addSubstitution(new Substitution(7L, 45, 2L, 1L, Substitution.Reason.INJURY));
        String line = InjuryManager.substituteLine(null, match, club, POSTWAR);
        assertEquals(LanguageModLoader.format("msg_injury_sub_on", "Keith Peacock", "Mike Bailey", 45), line);
        assertTrue(line.contains("Peacock") || line.contains("msg_injury_sub_on"), line);
    }
}
