package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.BidTalk;
import com.rndmodgames.futtoboru.data.BoardBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.TransferBudget;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** FIX-COUNCIL-REFUND (D31): a transfer the FA Council refuses costs neither club anything, the player's or an AI one. */
@Tag("slow") // builds a world
class CouncilRefundTests extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1894, 10, 6, 12, 0);
    private static final int FEE = 240 * 40;

    private EngineTestWorld world;
    private Club buyer;
    private Club seller;
    private Player man;

    @BeforeEach
    void world() {
        application.setSeed(1965L);
        world = new EngineTestWorld(application, 2);
        buyer = world.club(0);
        seller = world.club(1);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(buyer.getId());
        world.game.setOwner(owner);
        world.game.setGameDate(DAY);
        for (Club c : new Club[] { buyer, seller }) {
            BoardBook b = new BoardBook();
            b.setChairmanTrait("ambitious");
            b.setManagerTrait("cautious");
            c.setBoard(b);
            c.setClubBalance(new BigDecimal("500"));
            for (Player p : c.getPlayers()) {
                p.setId(world.game.getIdAllocator().nextId());
                PlayerContract pc = new PlayerContract(p.getId(), c.getId(), 12);
                pc.setSeason(1894);
                pc.setWeeklyWage(BigDecimal.ONE);
                pc.setIsActive(true);
                c.addPlayerContract(pc);
            }
        }
        man = seller.getPlayers().get(5);
    }

    private BigDecimal purse(Club c) {
        return TransferBudget.purse(world.game, c, DatabaseLoader.getInstance().getGameData()).left();
    }

    /** a root whose Council refuses {@code man} */
    private RandomSource refusing(Registration r) {
        for (long seed = 1; seed < 500; seed++) {
            if (!Registrations.councilConsents(RandomSource.seeded(seed), r.getPlayer(), r.getClub(), r.getSeason())) {
                return RandomSource.seeded(seed);
            }
        }
        throw new AssertionError("no refusal in 500 draws");
    }

    private Registration agree(boolean offer) {
        Approach a = Poaching.make(world.game, buyer, seller, man, 240, DAY, FEE);
        a.setOffer(offer);
        assertFalse(OpenBid.register(world.game, a, buyer, seller, man, DAY), "he waits for the Council");
        return world.game.getRegistrations().get(world.game.getRegistrations().size() - 1);
    }

    private void councilDay(Registration r) {
        LocalDateTime day = r.getApproval().plusHours(9);
        world.game.setGameDate(day);
        Registrations.daily(world.game, day, refusing(r));
        assertEquals(Registration.REFUSED, r.getStatus());
        assertTrue(seller.getPlayers().contains(man) && !buyer.getPlayers().contains(man), "he stays");
    }

    @Test
    void aRefusedSigningGivesBackThePurseThePresentAndTheTalks() {
        BigDecimal mine = purse(buyer);
        BigDecimal theirs = purse(seller);
        BigDecimal balance = buyer.getClubBalance();
        Registration r = agree(false);
        BidTalk talk = BidTalks.of(world.game, buyer, man);
        talk.setFee(FEE);
        talk.setDone(true);
        talk.setSigningOnPaid(2400);
        Shortlists.pay(buyer, Shortlists.pounds(2400), DAY, com.rndmodgames.futtoboru.data.ClubExpenses::setAdministrativeExpenses);
        assertTrue(purse(buyer).compareTo(mine) < 0, "the fee is off the purse while the Council sits");
        councilDay(r);
        assertEquals(0, mine.compareTo(purse(buyer)), "the buyer's purse: " + mine + " v " + purse(buyer));
        assertEquals(0, theirs.compareTo(purse(seller)), "the seller's purse: " + theirs + " v " + purse(seller));
        assertEquals(0, balance.compareTo(buyer.getClubBalance()), "the signing-on present came back");
        assertNull(BidTalks.find(world.game, buyer, man), "the talks are over, not done");
    }

    @Test
    void anAiClubsRefusedBidGivesBackItsPurse() {
        BigDecimal mine = purse(buyer);
        BigDecimal theirs = purse(seller);
        councilDay(agree(true));
        assertEquals(0, mine.compareTo(purse(buyer)));
        assertEquals(0, theirs.compareTo(purse(seller)));
    }
}
