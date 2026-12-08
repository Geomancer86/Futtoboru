package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * GP-01a (FUT-05 Q-4): an unlisted 1965 man has an asking price with its why line; a key man is not for sale (and the
 * answer holds once given); an AI buyer reads the very same price; before 1893 no fee is asked.
 */
class AskingPriceTests extends BaseTest {

    private static final LocalDate OCT_1965 = LocalDate.of(1965, 10, 1);

    private final SaveGame game = new SaveGame();

    private Club club(String name, int level) {
        Club c = new Club();
        c.setId(game.getIdAllocator().nextId());
        c.setDataId(name.toLowerCase());
        c.setName(name);
        Country england = new Country();
        england.setDataId("england");
        c.setCountry(england);
        c.setClubBalance(new BigDecimal("500000"));
        League l = new League();
        l.setName("Football League First Division");
        l.setLevel(level);
        l.setLeagueClubs(new ArrayList<>(java.util.List.of(c)));
        c.setCurrentLeague(l);
        game.getAllClubs().add(c);
        return c;
    }

    /** a man of {@code skill} on every attribute (3-23) */
    private Player man(Club at, float skill, int born) {
        Player p = new Player();
        p.setId(game.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Alan");
        person.setLastname("Ball");
        person.setBirthDate(LocalDateTime.of(born, 5, 12, 0, 0));
        person.setCurrentClubId(at.getId());
        p.setPerson(person);
        p.setPosition(Position.INSIDE_RIGHT);
        for (String a : new String[] { "Acceleration", "Speed", "Stamina", "Strength", "Passing", "Kicking",
                "Dribbling", "Tackling", "Heading", "Positioning", "Teamwork", "Determination", "FootballIq" }) {
            try {
                Player.class.getMethod("set" + a, Float.class).invoke(p, skill);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(a, e);
            }
        }
        at.getPlayers().add(p);
        PlayerContract c = new PlayerContract();
        c.setId(game.getIdAllocator().nextId());
        c.setPlayerId(p.getId());
        c.setClubId(at.getId());
        c.setContractType(ContractType.PROFESSIONAL);
        c.setWeeklyWage(BigDecimal.valueOf(40));
        c.setSeason(1965);
        c.setIsActive(true);
        at.addPlayerContract(c);
        return p;
    }

    @Test
    void anUnlistedManHasAPriceAKeyManIsNotForSaleAndAnAiBuyerReadsTheSamePrice() {
        Club everton = club("Everton", 1);
        Club leeds = club("Leeds United", 1);
        Player star = man(everton, 18f, 1945);
        Player regular = null;
        for (int i = 0; i < 12; i++) {
            Player p = man(everton, 15f - i * 0.2f, 1938 + i % 4);
            if (i == 4) {
                regular = p;
            }
        }
        assertFalse(everton.getContractForPlayer(regular.getId()).isOpenToOffers(), "he is not listed");

        AskingPrice.Ask ask = AskingPrice.of(game, everton, regular, OCT_1965);
        assertNotNull(ask.pence(), "1965: a fee is asked");
        assertTrue(ask.willSell(), ask.why());
        assertTrue(ask.pence() >= 240 * 1000 && ask.pence() % 240 == 0, "whole pounds, a 1960s sum: " + ask.pence());
        assertTrue(ask.why().startsWith("Everton value him at £") && ask.why().contains("a regular in the Football "
                + "League First Division") && !ask.why().contains("gp01a_"), ask.why());

        AskingPrice.Ask key = AskingPrice.of(game, everton, star, OCT_1965);
        assertEquals(AskingPrice.Refusal.KEY_MAN, key.refusal());
        assertFalse(key.willSell());
        assertEquals("Everton will not sell him: he is one of the first men of their side.", key.why());
        assertFalse(AskingPrice.aiMayBuy(game, leeds, everton, star, OCT_1965), "an AI club never buys him either");

        // the answer, once given, holds even when he is no longer a key man, until HOLD_DAYS run out
        AskingPrice.answer(game, everton, star, OCT_1965.atTime(10, 0));
        for (int i = 0; i < 3; i++) {
            man(everton, 22f, 1940); // three better men arrive: he is a key man no more
        }
        AskingPrice.Ask held = AskingPrice.of(game, everton, star, OCT_1965.plusDays(AskingPrice.HOLD_DAYS - 1));
        assertTrue(held.held() && held.refusal() == AskingPrice.Refusal.KEY_MAN, held.why());
        assertTrue(AskingPrice.of(game, everton, star, OCT_1965.plusDays(AskingPrice.HOLD_DAYS + 1)).willSell());

        // the AI side: the same price; a buyer who cannot pay it does not approach
        assertTrue(AskingPrice.aiMayBuy(game, leeds, everton, regular, OCT_1965));
        leeds.setClubBalance(new BigDecimal(ask.pence() / 240 - 1));
        assertFalse(AskingPrice.aiMayBuy(game, leeds, everton, regular, OCT_1965), "short of his price by a pound");

        // a lower club's man of the same kind is cheaper; before retain and transfer no fee at all
        Club second = club("Bury", 2);
        Player same = man(second, 15f - 4 * 0.2f, 1938);
        for (int i = 0; i < 12; i++) {
            man(second, 17f, 1940);
        }
        assertTrue(AskingPrice.of(game, second, same, OCT_1965).pence() < ask.pence());
        AskingPrice.Ask old = AskingPrice.of(game, everton, regular, LocalDate.of(1890, 10, 1));
        assertNull(old.pence());
        assertTrue(old.why().startsWith("No fee is asked"), old.why());
    }
}
