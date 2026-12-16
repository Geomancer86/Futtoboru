package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * WHYNOT (2026-12-03 playtest, "say quickly why I cannot sign them"): the read-only resolver
 * {@link Signings#whyNot} / {@link Signings#whyNoProfessional} returns the right plain reason for each blocked case,
 * or null when the club may offer the man terms. It changes no eligibility: it only surfaces the checks
 * {@link Signings#send} and the FA registration rules already make.
 */
@Tag("slow") // D111: 26 s, over the 2 s of a per-merge test
class OfferWhyNotTests extends BaseTest {

    private SaveGame game;
    private Club mine;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
    }

    private LocalDate today() {
        return game.getGameDate().toLocalDate();
    }

    private Club aiClub() {
        return ContractManager.uniqueClubs(game).stream().filter(c -> c != mine && !c.getPlayers().isEmpty())
                .findFirst().orElseThrow();
    }

    /** a man in no squad, no registration and of age: the club may offer him terms */
    private Player freeMan() {
        Person person = new Person();
        person.setId(777001L);
        person.setName("Test");
        person.setLastname("Man");
        person.setBirthDate(LocalDateTime.of(1868, 1, 1, 0, 0)); // twenty in 1888
        Player p = new Player();
        p.setId(777001L);
        p.setPerson(person);
        return p;
    }

    @Test
    void anOwnManSaysHeIsAlreadyOurs() {
        Player own = mine.getPlayers().get(0);
        assertEquals(Signings.WHY_OWN, Signings.whyNot(game, mine, own, today()));
    }

    @Test
    void anotherClubsRegisteredManSaysSo() {
        Player stranger = aiClub().getPlayers().get(0);
        assertEquals(Signings.WHY_ELSEWHERE, Signings.whyNot(game, mine, stranger, today()));
    }

    @Test
    void aFreeManOfAgeMayBeOffered() {
        assertNull(Signings.whyNot(game, mine, freeMan(), today()));
    }

    @Test
    void aManTooYoungSaysSo() {
        Player boy = freeMan();
        boy.getPerson().setBirthDate(today().minusYears(15).atStartOfDay());
        assertEquals(Signings.WHY_TOO_YOUNG, Signings.whyNot(game, mine, boy, today()));
    }

    @Test
    void aManWithOurTermsAlreadyOutSaysWait() {
        Player free = freeMan();
        Offer o = new Offer();
        o.setId(900100L);
        o.setClub(mine.getId());
        o.setPlayer(free.getId());
        o.setKind(Offer.AMATEUR);
        o.setStatus(Offer.SENT);
        o.setMade(game.getGameDate());
        o.setDue(today().plusDays(2).atStartOfDay());
        game.getOffers().add(o);
        assertEquals(Signings.WHY_WAITING, Signings.whyNot(game, mine, free, today()));
    }

    @Test
    void professionalTermsCarryTheEraRule() {
        assertNull(Signings.whyNoProfessional(today()), "professionals are engaged from 20 July 1885");
        assertEquals(Signings.WHY_NO_PROFESSIONALS, Signings.whyNoProfessional(LocalDate.of(1884, 6, 1)));
    }

    @Test
    void everyWhyNotKeyReadsAsWords() throws Exception {
        for (String key : new String[] { Signings.WHY_GONE, Signings.WHY_OWN, Signings.WHY_TOO_YOUNG,
                Signings.WHY_WAITING, Signings.WHY_ELSEWHERE, Signings.WHY_NO_PROFESSIONALS, "signing_why_may_offer" }) {
            LanguageBundleKeysTest.assertKeyInAllBundles(key);
            String text = LanguageModLoader.getValue(key);
            assertFalse(text.equals(key), key + " has no text");
            assertTrue(text.trim().split("\\s+").length >= 3, key + " reads as a bare word: '" + text + "'");
        }
    }
}
