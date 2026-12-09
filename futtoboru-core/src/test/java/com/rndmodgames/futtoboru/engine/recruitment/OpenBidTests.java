package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * GP-01b: the open market's haggle. Meeting the ask is accepted, a low bid is countered once or refused by how far
 * below it is and by the seller's money, a "will not sell" holds, and an AI club's fee is read from the asking price.
 */
class OpenBidTests extends BaseTest {

    private static final LocalDate OCT_1965 = LocalDate.of(1965, 10, 1);

    private final SaveGame game = new SaveGame();

    private Club club(String name) {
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
        l.setLevel(1);
        l.setLeagueClubs(new ArrayList<>(java.util.List.of(c)));
        c.setCurrentLeague(l);
        game.getAllClubs().add(c);
        return c;
    }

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
        Position[] shape = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.HALF_BACK,
                Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
                Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };
        p.setPosition(shape[(at.getPlayers().size() + 7) % shape.length]); // a side that can be fielded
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
    void theHaggleAcceptsCountersOnceOrRefusesByHowFarBelowAndByTheSellersMoney() {
        int ask = 240 * 10000;
        int[] counter = new int[1];
        assertEquals(OpenBid.Outcome.ACCEPTED, OpenBid.haggle(ask, ask, OpenBid.Mood.STEADY, counter));
        assertEquals(OpenBid.Outcome.COUNTER, OpenBid.haggle(ask, ask * 8 / 10, OpenBid.Mood.STEADY, counter));
        assertTrue(counter[0] > ask * 8 / 10 && counter[0] < ask, "a figure between: " + counter[0]);
        assertEquals(OpenBid.Outcome.REFUSED, OpenBid.haggle(ask, ask * 5 / 10, OpenBid.Mood.STEADY, counter));
        // a seller short of money takes less; one with money to spare holds out
        assertEquals(OpenBid.Outcome.ACCEPTED, OpenBid.haggle(ask, ask * 88 / 100, OpenBid.Mood.NEEDY, counter));
        assertEquals(OpenBid.Outcome.COUNTER, OpenBid.haggle(ask, ask * 88 / 100, OpenBid.Mood.STEADY, counter));
        assertEquals(OpenBid.Outcome.REFUSED, OpenBid.haggle(ask, ask * 62 / 100, OpenBid.Mood.FLUSH, counter));
        assertEquals(OpenBid.Outcome.COUNTER, OpenBid.haggle(ask, ask * 62 / 100, OpenBid.Mood.NEEDY, counter));
    }

    @Test
    void aBidMeetsTheAskIsCounteredOnceAndAKeyManIsNotForSale() {
        Club everton = club("Everton");
        Club leeds = club("Leeds United");
        Player star = man(everton, 18f, 1945);
        Player regular = null;
        for (int i = 0; i < 12; i++) {
            Player p = man(everton, 15f - i * 0.2f, 1938 + i % 4);
            if (i == 4) {
                regular = p;
            }
        }
        for (int i = 0; i < 11; i++) {
            man(everton, 8f, 1940); // cover in every place, so he can be spared
        }
        for (int i = 0; i < 12; i++) {
            man(leeds, 15f, 1940);
        }
        LocalDateTime now = OCT_1965.atTime(10, 0);
        int ask = AskingPrice.of(game, everton, regular, OCT_1965).pence();

        // the key man: "will not sell" whatever the fee, and it holds
        OpenBid.Answer no = OpenBid.bid(game, leeds, everton, star, ask * 3, null, now);
        assertEquals(OpenBid.Outcome.WILL_NOT_SELL, no.outcome(), no.why());
        assertTrue(no.why().contains("will not sell him"), no.why());
        assertEquals(OpenBid.Outcome.WILL_NOT_SELL, OpenBid.bid(game, leeds, everton, star, ask * 3, null,
                now.plusDays(10)).outcome());

        // far below: refused with a why in words
        OpenBid.Answer low = OpenBid.bid(game, leeds, everton, regular, ask / 4, null, now);
        assertTrue(low.outcome() == OpenBid.Outcome.REFUSED || low.outcome() == OpenBid.Outcome.CANNOT_PAY, low.why());
        assertTrue(!low.why().contains("gp01b_"), low.why());

        // a little below: a counter once, then that figure is taken and a lower one is not
        OpenBid.Answer near = OpenBid.bid(game, leeds, everton, regular, ask * 8 / 10, null, now);
        if (near.outcome() == OpenBid.Outcome.COUNTER) {
            assertNotNull(near.counter());
            assertTrue(near.counter() > ask * 8 / 10 && near.counter() <= ask);
            assertEquals(OpenBid.Outcome.REFUSED, OpenBid.bid(game, leeds, everton, regular, near.counter() - 240,
                    near.counter(), now).outcome());
        }
    }

    @Test
    void anAiClubsFeeIsReadFromTheAskingPriceAndMeetsTheSameHaggle() {
        Club everton = club("Everton");
        Club leeds = club("Leeds United");
        Player p = null;
        for (int i = 0; i < 12; i++) {
            Player x = man(everton, 15f - i * 0.2f, 1938 + i % 4);
            if (i == 4) {
                p = x;
            }
        }
        int ask = AskingPrice.of(game, everton, p, OCT_1965).pence();
        Integer fee = OpenBid.aiFee(game, leeds, everton, p, OCT_1965, RandomSource.seeded(7));
        assertNotNull(fee);
        assertTrue(fee > 0 && fee >= ask * 8 / 10 && fee <= ask, "the fee " + fee + " is near the ask " + ask);
        assertEquals(fee, OpenBid.aiFee(game, leeds, everton, p, OCT_1965, RandomSource.seeded(7)), "same stream, same fee");
        assertEquals(null, OpenBid.aiFee(game, leeds, everton, p, LocalDate.of(1890, 10, 1), RandomSource.seeded(7)),
                "before retain and transfer no fee");
    }
}
