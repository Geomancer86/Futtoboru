package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * TRF-11 (D73, TRANSFERS_ABROAD 8): an approach between countries. The man weighs wage, language and distance with a
 * why line (an Italian club and an Argentine man); a pair a gate refuses is never listed nor approached; the Abroad
 * list holds only men the gates let come; the player's own approach abroad gets its answer letter (D31).
 */
class ForeignApproachTests extends BaseTest {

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

    @Test
    void anItalianClubApproachesAnArgentineManWhoWeighsWageLanguageAndDistance() {
        Club juventus = club("Juventus", "italy");
        Club river = club("River Plate", "argentina");
        Player omar = man(river, "argentina", 1935);
        // twice his wage, no Italian, an ocean away: the wage pulls, the other two weigh against it
        ForeignAnswer.Answer a = ForeignAnswer.of(omar, juventus, river, 2 * 240, 240, OCT_1965);
        assertEquals(2.0, a.wageRatio(), 1e-9);
        assertFalse(a.speaks(), "Spanish at home, not Italian");
        assertFalse(a.near(), "Italy is across the sea from Argentina");
        assertEquals(ForeignAnswer.LANGUAGE_NONE * ForeignAnswer.DISTANCE_FAR, a.factor(), 1e-9);
        assertTrue(a.why().contains("Omar Sivo") && a.why().contains("Juventus"), a.why());
        assertTrue(a.why().contains("strong pull") && a.why().contains("2.0"), a.why());
        assertTrue(a.why().contains("no Italian"), a.why());
        assertTrue(a.why().contains("across the sea"), a.why());
        assertFalse(a.why().contains("trf11_"), "no raw key: " + a.why());
        assertTrue(a.weigh(0.8) < 0.8, "language and distance lower the chance he goes");
        assertEquals(1.0, ForeignAnswer.of(omar, club("Real Madrid", "spain"), river, 480, 240, OCT_1965).factor()
                / ForeignAnswer.DISTANCE_FAR, 1e-9, "a Spanish club: his language, still an ocean away");

        // an oriundo speaks Italian at home; a man who learnt it speaks it too
        omar.getPerson().setParentsOrigin("italy");
        assertTrue(ForeignAnswer.of(omar, juventus, river, 480, 240, OCT_1965).speaks());
        Player learnt = man(river, "argentina", 1936);
        learnt.getPerson().setHomeLanguage("spanish");
        learnt.getPerson().getLanguages().add(new LanguageSkill("italian", 3, 3, 2));
        ForeignAnswer.Answer known = ForeignAnswer.of(learnt, juventus, river, 240, 240, OCT_1965);
        assertTrue(known.speaks() && known.why().contains("speaks Italian"), known.why());
        assertTrue(known.why().contains("no better"), "the same wage: " + known.why());

        // a man of Europe asked to Italy is not far from home
        Club benfica = club("Benfica", "portugal");
        assertTrue(ForeignAnswer.of(man(benfica, "portugal", 1940), juventus, benfica, 480, 240, OCT_1965).near());
    }

    @Test
    void aPairAGateRefusesIsNeverListedNorApproached() {
        Club milan = club("Milan", "italy");
        Club dynamo = club("Dynamo", "soviet-union");
        Club river = club("River Plate", "argentina");
        Club torino = club("Torino", "italy");
        mine(milan);
        // LD-12: a 1965 world where Argentina's league holds men (Squads); at Scores nobody is listed (AbroadDetailTests)
        com.rndmodgames.futtoboru.system.newgame.WorldOptions.recordLeagueDetail(game,
                com.rndmodgames.futtoboru.system.newgame.DetailPresets.TIERS,
                java.util.Map.of("argentina", com.rndmodgames.futtoboru.system.newgame.Detail.SQUADS));
        Player soviet = man(dynamo, "soviet-union", 1935);
        for (int i = 0; i < 11; i++) {
            man(dynamo, "soviet-union", 1936 + i % 5);
        }
        Player omar = man(river, "argentina", 1938);
        for (int i = 0; i < 11; i++) {
            man(river, "argentina", 1936 + i % 5);
        }
        man(torino, "italy", 1940); // domestic: never on the Abroad list
        // 1965: state football lets no man out; the FIGC is still open
        List<Poaching.AbroadMan> men = Poaching.abroad(game, milan, OCT_1965, RandomSource.seeded(1L), 99);
        assertTrue(men.stream().noneMatch(m -> m.club() == dynamo), "no Soviet man: the exit gate refuses");
        assertTrue(men.stream().noneMatch(m -> m.club() == torino), "an Italian club is not abroad");
        assertTrue(men.stream().anyMatch(m -> m.man() == omar), "the Argentine man may come");
        assertTrue(men.stream().allMatch(m -> m.answer().why() != null && m.answer().why().contains("weighed")));

        int before = game.getApproaches().size();
        String result = Poaching.approachAbroad(game, milan, dynamo, soviet,
                OCT_1965.atStartOfDay(), RandomSource.seeded(1L));
        assertEquals(TransferGates.refusal(soviet, dynamo, milan, OCT_1965), result, "the gate's why line");
        assertEquals(before, game.getApproaches().size(), "no approach made");

        // 1966-67: the FIGC closes its doors; nobody abroad may come to Milan
        assertTrue(Poaching.abroad(game, milan, LocalDate.of(1966, 10, 1), RandomSource.seeded(1L), 99).isEmpty());
    }

    @Test
    void thePlayersApproachAbroadIsAnsweredToUs() {
        Club milan = club("Milan", "italy");
        Club river = club("River Plate", "argentina");
        mine(milan);
        Player omar = man(river, "argentina", 1938);
        LocalDateTime made = LocalDateTime.of(1965, 9, 6, 4, 0);
        Approach a = Poaching.make(game, milan, river, omar, 60 * 12, made);
        Poaching.letGo(a);
        Poaching.resolve(game, made.plusDays(Poaching.ANSWER_DAYS), RandomSource.seeded(5L));
        assertFalse(a.isOpen());
        Message answer = game.getAllMessages().stream()
                .filter(m -> Poaching.MSG_OUTCOME.equals(m.getMessageType())).findFirst().orElse(null);
        assertTrue(answer != null && milan.getId().equals(answer.getActionData()), "the answer comes to the buyer");
        String body = answer.getPlainTextMessage();
        assertTrue(body.contains("River Plate") && body.contains("weighed the offer from Milan"), body);
        assertTrue(Approach.LEFT.equals(a.getStatus()) ? body.contains("accepts") : body.contains("turns down"), body);
    }

    @Test
    void aDomesticApproachIsWeighedOnTheWageAlone() {
        Club arsenal = club("Arsenal", "england");
        Club villa = club("Aston Villa", "england");
        mine(villa);
        Player p = man(villa, "england", 1935);
        LocalDateTime made = LocalDateTime.of(1965, 9, 6, 4, 0);
        Approach a = Poaching.make(game, arsenal, villa, p, 30 * 12, made);
        Poaching.resolve(game, made.plusDays(Poaching.ANSWER_DAYS), RandomSource.seeded(5L));
        String body = game.getAllMessages().stream().filter(m -> Poaching.MSG_OUTCOME.equals(m.getMessageType()))
                .findFirst().get().getPlainTextMessage();
        assertFalse(body.contains("weighed"), "no abroad line at home: " + body);
        assertFalse(a.isOpen());
    }
}
