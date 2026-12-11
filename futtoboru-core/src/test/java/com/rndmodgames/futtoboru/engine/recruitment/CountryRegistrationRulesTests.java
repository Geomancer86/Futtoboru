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

import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.RegistrationRule;
import com.rndmodgames.futtoboru.data.recruitment.RegistrationRule.Kind;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.RecruitmentData;
import com.rndmodgames.futtoboru.tables.authority.AuthorityOverview;
import com.rndmodgames.futtoboru.tables.recruitment.RegistrationEligibility;

/**
 * FIX-1211a (D80): {@code recruitment/rules.json} rows name their country. A Boca Juniors 1965 career reads the AFA's
 * registration and pase and none of the FA's or the League's (no Council consent, no League wait, no residence rule,
 * no maximum wage); a Liverpool 1965 one reads the FA's and the League's. AI clubs read their own country's rules by
 * the same calls; the home nations borrow England's (countries.json registrationRulesFrom, a placeholder).
 */
@Tag("slow")
class CountryRegistrationRulesTests {

    @AfterEach
    void end() {
        Career1965.finish();
    }

    private static String id(RegistrationRule r) {
        return r == null ? null : r.getDataId();
    }

    private static List<String> ids(List<RegistrationRule> rows) {
        List<String> out = new ArrayList<>();
        for (RegistrationRule r : rows) {
            out.add(r.getDataId());
        }
        return out;
    }

    private static Club otherOf(SaveGame game, Club own, String country) {
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != own && c.getId() != null && country.equals(Registrations.countryOf(c)) && c.getPlayers().size() > 1) {
                return c;
            }
        }
        return null;
    }

    @Test
    void boca1965ReadsArgentinesRulesNeverEnglands() {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        SaveGame game = run.game;
        Club boca = game.getCurrentClub();
        LocalDate day = game.getGameDate().toLocalDate();
        assertEquals("argentina", Registrations.countryOf(boca));

        assertEquals("afa-professional-registration-1931", id(Registrations.rule(Kind.REGISTRATION, day, true, boca)));
        assertEquals("afa-pase-1931", id(Registrations.rule(Kind.RETAIN_AND_TRANSFER, day, true, boca)));
        assertNull(Registrations.rule(Kind.SECOND_REGISTRATION_CONSENT, day, true, boca), "no FA Council in Argentina");
        assertNull(Registrations.rule(Kind.REGISTRATION_WAIT, day, true, boca), "no League wait");
        assertNull(Registrations.rule(Kind.RESIDENCE, day, true, boca), "no birth-or-residence rule");
        assertNull(Registrations.rule(Kind.MAX_WAGE, day, true, boca), "no wage cap");
        assertTrue(Registrations.professionalsAllowed(game, boca, day));
        assertFalse(Registrations.freeBetweenSeasons("argentina", day), "the pase holds him");
        assertEquals(0, Registrations.retainingFeePence("argentina", day));
        assertEquals(Registrations.FA_DAYS, Registrations.newcomerWaitDays(game, boca, day));

        RecruitmentData data = DatabaseLoader.getInstance().getRecruitmentData();
        List<String> shown = ids(AuthorityOverview.rules(data, day, "argentina"));
        assertEquals(List.of("afa-professional-registration-1931", "afa-pase-1931"), shown, "the Authority screen");

        // an AI club of Argentina reads the same rows: a second registration is no Council matter
        Club ai = otherOf(game, boca, "argentina");
        assertNotNull(ai);
        Player man = ai.getPlayers().get(0);
        Registration r = Registrations.register(game, ai, man, true, boca.getId(), game.getGameDate());
        assertFalse(r.isConsent(), "no FA Council consent for an AFA club");
        assertEquals(day.plusDays(Registrations.FA_DAYS), r.getApproval().toLocalDate());

        RegistrationEligibility.Day d = RegistrationEligibility.of(game, boca, day);
        assertTrue(d.professionals());
        assertEquals("OPEN", d.foreignImport(), "1965-72: no foreign cap printed (markets.json)");
        assertEquals(boca.getPlayers().size(), d.men().size());
    }

    @Test
    void liverpool1965ReadsTheFaAndTheLeague() {
        Career1965 run = Career1965.start();
        SaveGame game = run.game;
        Club liverpool = game.getCurrentClub();
        LocalDate day = game.getGameDate().toLocalDate();
        assertEquals("england", Registrations.countryOf(liverpool));

        assertEquals("fa-professional-registration-1885", id(Registrations.rule(Kind.REGISTRATION, day, true, liverpool)));
        assertEquals("fa-council-second-registration-1888",
                id(Registrations.rule(Kind.SECOND_REGISTRATION_CONSENT, day, true, liverpool)));
        assertEquals("league-registration-wait-1890", id(Registrations.rule(Kind.REGISTRATION_WAIT, day, true, liverpool)));
        assertEquals("league-retain-and-transfer-1893",
                id(Registrations.rule(Kind.RETAIN_AND_TRANSFER, day, true, liverpool)));
        assertNull(Registrations.rule(Kind.MAX_WAGE, day, true, liverpool), "abolished in January 1961");
        assertFalse(Registrations.freeBetweenSeasons("england", day));
        RecruitmentData data = DatabaseLoader.getInstance().getRecruitmentData();
        List<String> shown = ids(AuthorityOverview.rules(data, day, "england"));
        assertFalse(shown.contains("afa-professional-registration-1931"), shown.toString());
        assertTrue(shown.contains("league-registration-wait-1890"), shown.toString());

        // an English AI club's second registration asks the Council; a Scottish club borrows England's rules
        Club ai = otherOf(game, liverpool, "england");
        assertNotNull(ai);
        Registration r = Registrations.register(game, ai, ai.getPlayers().get(0), true, liverpool.getId(),
                LocalDateTime.of(day, java.time.LocalTime.MIDNIGHT));
        assertTrue(r.isConsent());
        Club scots = otherOf(game, liverpool, "scotland");
        if (scots != null) {
            assertEquals("fa-professional-registration-1885", id(Registrations.rule(Kind.REGISTRATION, day, true, scots)));
        }
    }

    @Test
    void datedRowsByCountry() {
        Career1965 run = Career1965.start();
        assertNotNull(run.game);
        RecruitmentData data = DatabaseLoader.getInstance().getRecruitmentData();
        LocalDate dec1930 = LocalDate.of(1930, 12, 1);
        assertFalse(Registrations.professionalsAllowed("argentina", dec1930), "amateur to 1931");
        assertTrue(Registrations.professionalsAllowed("argentina", LocalDate.of(1931, 6, 1)));
        assertTrue(Registrations.freeBetweenSeasons("argentina", LocalDate.of(1893, 6, 1)), "no retain before 1931");
        assertEquals("fa-maximum-wage-1901", id(data.rule(Kind.MAX_WAGE, LocalDate.of(1950, 1, 1), "england")));
        // a country with no rows of its own and no borrowing: no such rule, professionals left to its body
        assertTrue(data.rulesInForce(LocalDate.of(1965, 9, 1), "italy").isEmpty());
        assertTrue(Registrations.professionalsAllowed("italy", LocalDate.of(1965, 9, 1)));
        // the SFA ban still reaches the Scots whatever the club's country, and opens the Scotch professors' season
        assertTrue(Registrations.scottishBan(LocalDate.of(1890, 1, 1)));
        assertTrue(ScotchProfessors.season(LocalDate.of(1890, 9, 1)));
        assertFalse(ScotchProfessors.season(LocalDate.of(1893, 6, 1)));
    }
}
