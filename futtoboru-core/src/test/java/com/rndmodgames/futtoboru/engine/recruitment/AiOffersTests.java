package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * GP-01c: an AI club bids for the player's man with a why; accepting moves him and pays the fee, "will not sell"
 * holds and stops further bids for him, and a bid for an AI club's man is settled at once by the same haggle.
 */
class AiOffersTests extends BaseTest {

    private static final LocalDateTime NOW = LocalDate.of(1965, 10, 4).atTime(10, 0);

    private final SaveGame game = new SaveGame();

    private Club club(String name) {
        Club c = new Club();
        c.setId(game.getIdAllocator().nextId());
        c.setDataId(name.toLowerCase().replace(' ', '-'));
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

    private Player man(Club at, float skill, Position place) {
        Player p = new Player();
        p.setId(game.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Bobby");
        person.setLastname("Collins" + p.getId());
        person.setBirthDate(LocalDateTime.of(1940, 5, 12, 0, 0));
        person.setCurrentClubId(at.getId());
        p.setPerson(person);
        p.setPosition(place);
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
        c.setWeeklyWage(BigDecimal.ONE);
        c.setSeason(1965);
        c.setIsActive(true);
        at.addPlayerContract(c);
        return p;
    }

    private static final Position[] SHAPE = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };

    /** a squad of two sides: a first eleven of {@code skill} and a reserve eleven a little weaker */
    private void squad(Club c, float skill) {
        for (int i = 0; i < 22; i++) {
            man(c, i < 11 ? skill - i * 0.1f : skill - 3f - i * 0.05f, SHAPE[i % SHAPE.length]);
        }
    }

    /** Leeds: a weak side with no inside forwards (POS-c: in 1965 both inside forwards read as the attacking midfielder) */
    private Club leeds() {
        Club leeds = club("Leeds United");
        for (Position p : SHAPE) {
            if (p != Position.INSIDE_LEFT && p != Position.INSIDE_RIGHT) {
                man(leeds, 6f, p);
            }
        }
        return leeds;
    }

    @Test
    void anAiClubBidsForThePlayersManWithAWhyAcceptMovesHimAndWillNotSellBlocksReBids() {
        Club everton = club("Everton");
        squad(everton, 15f);
        Person owner = new Person();
        owner.setCurrentClubId(everton.getId());
        game.setOwner(owner);
        Club leeds = leeds();

        Approach a = AiOffers.bid(game, leeds, NOW, RandomSource.seeded(3), RandomSource.seeded(4));
        assertNotNull(a, "a weak side bids for a better man");
        assertTrue(a.isOffer() && a.isOpen() && a.getFeePence() != null && a.getFeePence() > 0);
        assertEquals(everton.getId(), a.getOwnClub());
        assertEquals(NOW.toLocalDate().plusDays(AiOffers.LAPSE_DAYS), a.getDue().toLocalDate(), "lapses on its day");
        assertTrue(a.getWhy().startsWith("Leeds United offer "), a.getWhy());
        assertTrue(a.getWhy().contains("they "), a.getWhy());
        Message letter = null;
        for (Message m : game.getAllMessages()) {
            if (m.getId().equals(a.getLetter())) {
                letter = m;
            }
        }
        assertNotNull(letter, "a dated offer letter");
        assertFalse(letter.getPlainTextMessage().contains("gp01c_"), letter.getPlainTextMessage());

        // accept: he moves by the existing path, the fee comes into the books
        Player sold = Registrations.findMan(game, a.getPlayer());
        BigDecimal before = everton.getClubBalance();
        String said = AiOffers.accept(game, a, NOW);
        assertFalse(said.contains("gp01c_"), said);
        assertEquals(Approach.LEFT, a.getStatus());
        assertGoes(sold, leeds, everton, before, said);

        // will not sell: the bid is declined, the answer held, and no club bids for him meanwhile
        Approach b = AiOffers.bid(game, leeds, NOW.plusDays(7), RandomSource.seeded(5), RandomSource.seeded(6));
        assertNotNull(b);
        Player kept = Registrations.findMan(game, b.getPlayer());
        AiOffers.willNotSell(game, b, NOW.plusDays(7));
        assertEquals(Approach.STAYED, b.getStatus());
        assertTrue(everton.getPlayers().contains(kept));
        LocalDate later = NOW.toLocalDate().plusDays(30);
        assertTrue(AskingPrice.heldOn(everton, kept, later));
        ClubJudges judges = ClubJudges.of(game, leeds, RandomSource.seeded(4));
        for (AiOffers.Target t : AiOffers.targets(game, leeds, judges, later)) {
            assertFalse(t.man() == kept, "no bid for a man his club will not sell");
        }
        assertFalse(AskingPrice.heldOn(everton, kept, NOW.toLocalDate().plusDays(7 + AskingPrice.HOLD_DAYS + 1)),
                "the answer holds for its days only");
    }

    /** GAPS-1: a youth-minded manager prefers the younger of two equal targets; a cautious one goes by id */
    @Test
    void aYouthMindedManagerPrefersTheYoungerOfTwoEqualTargets() {
        Club everton = club("Everton");
        Player old = man(everton, 12f, Position.INSIDE_LEFT);
        Player young = man(everton, 12f, Position.INSIDE_LEFT);
        old.getPerson().setBirthDate(LocalDateTime.of(1930, 1, 1, 0, 0));
        young.getPerson().setBirthDate(LocalDateTime.of(1946, 1, 1, 0, 0));
        Club leeds = leeds();
        leeds.setBoard(new com.rndmodgames.futtoboru.data.BoardBook());
        java.util.List<AiOffers.Target> ts = new ArrayList<>(java.util.List.of(
                new AiOffers.Target(old, everton, AiOffers.Need.GAP, Position.INSIDE_LEFT, 0.5),
                new AiOffers.Target(young, everton, AiOffers.Need.GAP, Position.INSIDE_LEFT, 0.5)));
        leeds.getBoard().setManagerTrait("cautious");
        AiOffers.rank(leeds, ts, NOW.toLocalDate());
        assertEquals(old, ts.get(0).man(), "no lean: the lower id first");
        leeds.getBoard().setManagerTrait(AiOffers.YOUTH_MINDED);
        AiOffers.rank(leeds, ts, NOW.toLocalDate());
        assertEquals(young, ts.get(0).man(), "a youth-minded manager takes the younger man");
    }

    @Test
    void aBidBetweenAiClubsIsSettledAtOnceByTheSameHaggle() {
        Club arsenal = club("Arsenal");
        squad(arsenal, 15f);
        Club leeds = leeds();
        BigDecimal before = arsenal.getClubBalance();
        Approach a = AiOffers.bid(game, leeds, NOW, RandomSource.seeded(3), RandomSource.seeded(4));
        assertNotNull(a);
        assertEquals(Approach.LEFT, a.getStatus(), "no letter: settled at once");
        assertTrue(a.getFeePence() > 0 && a.getFeePence() <= AskingPrice.of(game, arsenal,
                Registrations.findMan(game, a.getPlayer()), NOW.toLocalDate()).pence(), "never above his asking price");
        assertGoes(Registrations.findMan(game, a.getPlayer()), leeds, arsenal, before, a.getWhy());
    }

    /** he moved and the fee was paid, or (the council's consent the rule) his registration waits for it */
    private void assertGoes(Player p, Club to, Club from, BigDecimal before, String said) {
        com.rndmodgames.futtoboru.data.recruitment.Registration r = Registrations.pendingOf(game, p.getId());
        if (r != null) {
            assertEquals(to.getId(), r.getClub(), said);
            assertEquals(from.getId(), r.getFromClub(), said);
            return;
        }
        assertTrue(to.getPlayers().contains(p) && !from.getPlayers().contains(p), said);
        assertTrue(from.getClubBalance().compareTo(before) > 0, "the fee is paid: " + said);
    }
}
