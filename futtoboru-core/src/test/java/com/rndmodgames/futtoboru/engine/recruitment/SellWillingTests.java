package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.language.LanguageSkill;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * POL-08 (D46, D31): the one "will his club sell?" check with its reason: a willing club, each refusal reason, and its
 * agreement with the offer path ({@link Poaching#approachAbroad}) and the Abroad list's "willing only" filter.
 */
class SellWillingTests extends BaseTest {

    private static final LocalDate OCT_1965 = LocalDate.of(1965, 10, 1);

    private static final Position[] LINE_UP = { Position.CENTRE_FORWARD, Position.GOALKEEPER, Position.FULL_BACK,
            Position.FULL_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING,
            Position.INSIDE_RIGHT, Position.INSIDE_LEFT, Position.LEFT_WING, Position.CENTRE_FORWARD };

    private final SaveGame game = new SaveGame();

    private void mine(Club c) {
        Person owner = new Person();
        owner.setId(game.getIdAllocator().nextId());
        owner.setCurrentClubId(c.getId());
        game.setOwner(owner);
    }

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        return c;
    }

    private Club club(String name, String countryId) {
        Club c = new Club();
        c.setId(game.getIdAllocator().nextId());
        c.setDataId(name);
        c.setName(name);
        c.setCountry(country(countryId));
        c.setClubBalance(new BigDecimal("100000"));
        game.getAllClubs().add(c);
        return c;
    }

    private Player man(Club at, String nationality, int born) {
        Player p = new Player();
        p.setId(game.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Omar");
        person.setLastname("Sivo");
        person.setBirthDate(LocalDateTime.of(born, 1, 1, 0, 0));
        person.setCountry(country(nationality));
        p.setPerson(person);
        p.setPosition(LINE_UP[at.getPlayers().size() % LINE_UP.length]); // a side his club can still field
        at.getPlayers().add(p);
        PlayerContract c = new PlayerContract();
        c.setId(game.getIdAllocator().nextId());
        c.setPlayerId(p.getId());
        c.setClubId(at.getId());
        c.setContractType(ContractType.PROFESSIONAL);
        c.setWeeklyWage(BigDecimal.valueOf(20));
        c.setSummerWage(BigDecimal.ZERO);
        c.setIsActive(true);
        at.addPlayerContract(c);
        return p;
    }

    private Club[] world() {
        Club milan = club("Milan", "italy");
        Club river = club("River Plate", "argentina");
        mine(milan);
        com.rndmodgames.futtoboru.system.newgame.WorldOptions.recordLeagueDetail(game,
                com.rndmodgames.futtoboru.system.newgame.DetailPresets.TIERS,
                java.util.Map.of("argentina", com.rndmodgames.futtoboru.system.newgame.Detail.SQUADS));
        return new Club[] { milan, river };
    }

    private Player fill(Club at) {
        Player first = man(at, "argentina", 1938);
        for (int i = 0; i < 12; i++) {
            man(at, "argentina", 1936 + i % 5);
        }
        return first;
    }

    @Test
    void aListedManIsWillingAndAnUnlistedOneIsRefusedFromTheFeeEra() {
        Club[] w = world();
        Player omar = fill(w[1]);
        assertTrue(Poaching.feeAsked(game, w[0], w[1], OCT_1965), "1965: a fee is asked");
        SellWilling.Result r = SellWilling.check(game, w[0], w[1], omar, OCT_1965);
        assertEquals(SellWilling.Reason.FEE_REFUSED, r.reason());
        assertFalse(r.willing());
        assertTrue(r.why().contains("River Plate") && !r.why().contains("pol08_"), r.why());
        assertEquals("Will not sell", r.word());
        w[1].getContractForPlayer(omar.getId()).setOpenToOffers(true);
        SellWilling.Result listed = SellWilling.check(game, w[0], w[1], omar, OCT_1965);
        assertTrue(listed.willing() && listed.why() == null);
        assertEquals("Will sell", listed.word());
    }

    @Test
    void beforeTheFeeEraNoClubHasAFeeToRefuse() {
        Club[] w = world();
        Player omar = fill(w[1]);
        LocalDate day = LocalDate.of(1890, 10, 1);
        assertFalse(Poaching.feeAsked(game, w[0], w[1], day));
        assertTrue(SellWilling.check(game, w[0], w[1], omar, day).willing());
    }

    @Test
    void aGateARefusalAndAMenNotOnTheMarketAreEachNamed() {
        Club[] w = world();
        Club dynamo = club("Dynamo", "soviet-union");
        Player soviet = fill(dynamo);
        SellWilling.Result gate = SellWilling.check(game, w[0], dynamo, soviet, OCT_1965);
        assertEquals(SellWilling.Reason.GATE, gate.reason());
        assertEquals(TransferGates.refusal(soviet, dynamo, w[0], OCT_1965), gate.why());

        Player omar = fill(w[1]);
        Poaching.make(game, w[0], w[1], omar, 60 * 12, LocalDateTime.of(1965, 9, 6, 4, 0));
        assertEquals(SellWilling.Reason.NOT_ON_MARKET, SellWilling.check(game, w[0], w[1], omar, OCT_1965).reason());
        assertEquals(Signings.GONE, Poaching.approachAbroad(game, w[0], w[1], omar, OCT_1965.atStartOfDay(),
                RandomSource.seeded(1L)));
    }

    @Test
    void aClubThatCannotSpareHimWillNotSell() {
        Club[] w = world();
        Player only = man(w[1], "argentina", 1938); // a club of one: eleven men must stay
        assertEquals(SellWilling.Reason.CANNOT_SPARE, SellWilling.check(game, w[0], w[1], only, OCT_1965).reason());
    }

    @Test
    void theClubsAnswerToAnApproachAgreesWithTheCheck() {
        Club[] w = world();
        Player omar = fill(w[1]);
        Player listed = man(w[1], "argentina", 1939);
        w[1].getContractForPlayer(listed.getId()).setOpenToOffers(true);
        LocalDateTime now = OCT_1965.atStartOfDay();
        for (Player p : new Player[] { omar, listed }) {
            boolean willing = SellWilling.check(game, w[0], w[1], p, OCT_1965).willing();
            // the approach carries a fee exactly when one is asked, as approachAbroad makes it
            Approach a = Poaching.make(game, w[0], w[1], p, 60 * 12, now, Poaching.feeAsked(game, w[0], w[1], OCT_1965) ? 1200 : null);
            Poaching.answerAsClub(game, a, w[1], p, now);
            assertEquals(!willing, Approach.STAYED.equals(a.getStatus()), "his club refuses exactly when the check says so");
        }
    }

    @Test
    void theWillingOnlyFilterLeavesOutRefusalsBeforeTheLimit() {
        Club[] w = world();
        Player omar = fill(w[1]);
        Player listed = man(w[1], "argentina", 1939);
        w[1].getContractForPlayer(listed.getId()).setOpenToOffers(true);
        List<Poaching.AbroadMan> all = Poaching.abroad(game, w[0], OCT_1965, RandomSource.seeded(1L), 99);
        assertTrue(all.stream().anyMatch(m -> m.man() == omar && !m.sale().willing()), "the unlisted man is listed, refusing");
        List<Poaching.AbroadMan> willing = Poaching.abroad(game, w[0], OCT_1965, RandomSource.seeded(1L), 99, true);
        assertEquals(1, willing.size());
        assertSame(listed, willing.get(0).man());
        assertEquals(1, Poaching.abroad(game, w[0], OCT_1965, RandomSource.seeded(1L), 1, true).size(),
                "the limit is cut after the filter");
    }
}
