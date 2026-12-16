package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.tables.recruitment.NegotiationView;

/**
 * SIGN-E2E (D31, producer 10 Dec: "we never signed a player"): the player signs a man the way the screens do it, in
 * three careers. Find a man (the shortlist), approach his club (the bid form: {@link OpenBid#bid}) or put terms to a
 * free man (the shortlist's offer form: {@link Signings#send}), the fee agreed, registered, then he is in the squad
 * and selectable for the team sheet, the money moved and the letters sent. An AI rival goes for the same man too.
 */
@Tag("slow")
class SigningE2ETests extends BaseTest {

    private Futtoboru app;
    private SaveGame game;

    @AfterEach
    void tearDown() {
        com.rndmodgames.localization.LanguageModLoader.useCountry(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private SaveGame start(long seed, String seasonId, String countryId, String clubId, String profession,
            LocalDateTime birth) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        app = new Futtoboru(seed);
        app.prepareNewGame(seed, seasonId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country home = db.getCountryByDataId(countryId);
        Person owner = new Person();
        owner.setName("Sign");
        owner.setLastname("Tester");
        owner.setBirthDate(birth);
        owner.setCountry(home);
        List<Country> selected = new ArrayList<>();
        selected.add(home);
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId(seasonId))
                .manager(owner).countries(selected).startingCountry(home)
                .profession(db.getProfessionByDataId(profession)).club(db.getClubByDataId(clubId))
                .ecsEngine(false).seed(seed));
        app.getScriptsManager().checkGameScripts();
        return game;
    }

    /** presses Continue (the day's match played from its preview) until the date moves on */
    private void nextDay() {
        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDateTime before = game.getGameDate();
        for (int press = 0; press < 8; press++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
            if (game.getGameDate().isAfter(before)) {
                return;
            }
        }
        throw new AssertionError("the day did not move from " + before);
    }

    private LocalDateTime now() {
        return game.getGameDate();
    }

    private LocalDate today() {
        return game.getGameDate().toLocalDate();
    }

    /** the first day on or after today the club's window and the man's club's are open (at most 200 days on) */
    private void toOpenWindow(Club buyer, Club seller) {
        for (int i = 0; i < 200 && TransferWindow.closed(game, buyer, seller, today()); i++) {
            nextDay();
        }
        assertFalse(TransferWindow.closed(game, buyer, seller, today()), "a window opens by " + today());
    }

    /**
     * the man the player looks for on another club's books: a fee asked and his club willing, the gates open, not his
     * club's best (a club that "will not sell" him is a real answer, not what this flow tests)
     */
    private Player findMan(Club buyer, LocalDate day) {
        for (Club seller : ContractManager.uniqueClubs(game)) {
            if (seller.getId() == null || seller.getId().equals(buyer.getId()) || seller.getCountry() == null
                    || buyer.getCountry() == null
                    || !seller.getCountry().getDataId().equals(buyer.getCountry().getDataId())) {
                continue;
            }
            List<Player> men = new ArrayList<>(seller.getPlayers());
            men.sort((a, b) -> Long.compare(a.getId(), b.getId()));
            for (Player p : men) {
                if (p.getPerson() == null || !TransferGates.allowed(p, seller, buyer, day)
                        || (seller.getPlayers().size() < 20 && men.indexOf(p) < 14) // his club's regulars it keeps
                        || !Poaching.canLose(seller, p)
                        // the FA Council refuses one such registration in five (CouncilRefundTests): not this man's
                        || !Registrations.councilConsents(Futtoboru.randomOf(app), p.getId(), buyer.getId(),
                                CandidatePools.poolSeason(game, day))) {
                    continue;
                }
                // a man the buyer's committee could pay (its means): a small club cannot meet a big club's wage
                int wage = com.rndmodgames.futtoboru.data.ContractBand.shillings(seller.getContractForPlayer(p.getId()).getWeeklyWage());
                int offered = TransferMoney.shillings(seller, buyer, (int) Math.ceil(Math.max(1, wage) * Poaching.RAISE_MIN));
                if (!Poaching.canPay(game, buyer, offered, day)) {
                    continue;
                }
                AskingPrice.Ask ask = AskingPrice.answer(game, seller, p, day.atTime(10, 0));
                if (ask.pence() != null && !ask.willNotSell() && ask.pence() < 240 * 30000) {
                    return p;
                }
            }
        }
        return null;
    }

    private Club clubOf(Player p) {
        return game.getClubById(p.getPerson().getCurrentClubId());
    }

    private static BigDecimal balance(Club c) {
        return c.getClubBalance() != null ? c.getClubBalance() : BigDecimal.ZERO;
    }

    private long lettersAbout(Club club, String type) {
        return game.getAllMessages().stream().filter(m -> m != null && type.equals(m.getMessageType())
                && club.getId().equals(m.getActionData())).count();
    }

    /** the transfer-market route of the bid form: shortlist, bid at the ask, he moves; money and letter checked */
    private void bidAndSign(Club buyer) {
        Player man = findMan(buyer, today());
        assertNotNull(man, "a man on another club's books can be bid for on " + today());
        Club seller = clubOf(man);
        toOpenWindow(buyer, seller);
        assertTrue(Shortlists.add(game, buyer, man, now()), "the Candidates/Player page adds him to the shortlist");
        assertTrue(Shortlists.listed(game, buyer).stream().anyMatch(e -> man.getId().equals(e.getPlayer())));
        // the shortlist's Offer button on another club's man says why not and where to go (the bid form)
        String why = Signings.whyNot(game, buyer, man, today());
        assertTrue(Signings.WHY_ELSEWHERE.equals(why) || Signings.WHY_PASE.equals(why), why);
        // pressing it anyway sends no terms to a man engaged elsewhere (he would sit in two squads)
        Offer draft = Signings.redraft(game, buyer, man, null, now());
        NegotiationView.applyDefault(game, buyer, man, draft, null, now());
        assertNotEquals(Signings.SENT, Signings.send(game, buyer, draft, now(), Futtoboru.randomOf(app)),
                "terms put straight to another club's man");

        BigDecimal buyerBefore = balance(buyer);
        BigDecimal sellerBefore = balance(seller);
        long letters = lettersAbout(buyer, Poaching.MSG_OUTCOME);
        int ask = AskingPrice.answer(game, seller, man, now()).pence();
        OpenBid.Answer a = OpenBid.bid(game, buyer, seller, man, ask, null, now());
        assertEquals(OpenBid.Outcome.ACCEPTED, a.outcome(), a.why());
        assertEquals(letters + 1, lettersAbout(buyer, Poaching.MSG_OUTCOME), "the answer comes as a letter");

        // SIGN-FIX decision 7: the fee is agreed, but nothing moves until the terms with the man are agreed
        assertNotNull(BidTalks.agreed(game, buyer, man), "his terms are owed");
        assertTrue(seller.getPlayers().contains(man), "he is still the seller's");
        assertEquals(buyerBefore, balance(buyer), "no money moved on the fee alone");
        assertTrue(BidTalks.pendingLine(game, buyer, man) != null, "the pending line says terms wait");
        Offer terms = Signings.draft(game, buyer, man, now());
        FairOffer.fairTerms(game, buyer, man, terms, today());
        RandomSource root = Futtoboru.randomOf(app);
        OpenBid.TermsAnswer ta = OpenBid.terms(game, buyer, man, terms, now(), root);
        if (Offer.ASKED.equals(ta.status())) { // he asks for more: the secretary meets his figure
            terms.setWeeklyPence(ta.askedPence());
            ta = OpenBid.terms(game, buyer, man, terms, now(), root);
        }
        assertEquals(Offer.ACCEPTED, ta.status(), ta.why());
        assertNull(BidTalks.agreed(game, buyer, man), "the terms are agreed");

        // registered (at once, or after the council's days) and in the squad
        for (int i = 0; i < 20 && !buyer.getPlayers().contains(man); i++) {
            nextDay();
        }
        assertTrue(buyer.getPlayers().contains(man), "he is in the buyer's squad");
        assertFalse(seller.getPlayers().contains(man), "and gone from the seller's");
        assertNotNull(buyer.getContractForPlayer(man.getId()), "engaged to the buyer");
        assertEquals(0, Shortlists.pounds(terms.getWeeklyPence()).compareTo(
                buyer.getContractForPlayer(man.getId()).getWeeklyWage()),
                "his wage is the agreed terms, not a silent 1.15x of his old wage");
        assertNull(seller.getContractForPlayer(man.getId()), "no longer engaged to the seller");
        assertEquals(buyer.getId(), man.getPerson().getCurrentClubId());
        assertTrue(TeamSheets.squadById(buyer).containsKey(man.getId()), "the team sheet can pick him");
        assertTrue(buyerBefore.compareTo(balance(buyer)) > 0, "the fee left the buyer's books");
        assertTrue(sellerBefore.compareTo(balance(seller)) < 0, "and reached the seller's");
        Registration reg = game.getRegistrations().stream()
                .filter(r -> man.getId().equals(r.getPlayer()) && buyer.getId().equals(r.getClub()))
                .reduce((x, y) -> y).orElse(null);
        assertNotNull(reg, "a registration for him");
        assertEquals(Registration.APPROVED, reg.getStatus());
    }

    @Test
    void england1965TheManagerBuysAManFromAnotherClub() {
        start(1965L, "1965-66", "england", "liverpool", Profession.MANAGER, LocalDateTime.of(1925, 7, 14, 0, 0));
        bidAndSign(game.getCurrentClub());
    }

    @Test
    void argentina1967TheManagerBuysAManFromAnotherClub() {
        // ECO-ARG-MEANS: Boca opens within its means (the gates reckoned at the price the gate charges), so its
        // committee passes a new wage at start
        start(1967L, "1967", "argentina", "boca-juniors", Profession.MANAGER, LocalDateTime.of(1930, 7, 14, 0, 0));
        bidAndSign(game.getCurrentClub());
    }

    @Test
    void england1888TheSecretaryEngagesAFreeManThroughTheCommittee() {
        start(1888L, "1888-89", "england", "preston-north-end", Profession.SECRETARY,
                LocalDateTime.of(1856, 3, 1, 0, 0));
        Club club = game.getCurrentClub();
        Player man = freeMan(club);
        assertNotNull(man, "a free man the club may engage");
        final Player target = man;
        assertTrue(Shortlists.add(game, club, target, now()));
        int squad = club.getPlayers().size();
        long answers = lettersAbout(club, Signings.MSG_OFFER);
        Offer last = null;
        for (int round = 0; round < 6 && !club.getPlayers().contains(target); round++) {
            Offer draft = Signings.redraft(game, club, target, last, now());
            NegotiationView.applyDefault(game, club, target, draft, last, now());
            String sent = Signings.send(game, club, draft, now(), Futtoboru.randomOf(app));
            assertEquals(Signings.SENT, sent, "round " + round + ": " + Signings.terms(draft));
            for (int i = 0; i < 30 && Signings.openOffer(game, club.getId(), target.getId()) != null; i++) {
                nextDay();
            }
            last = Signings.lastOffer(game, club.getId(), target.getId());
            if (Offer.REFUSED.equals(last.getStatus())) {
                break;
            }
            for (int i = 0; i < 20 && Offer.ACCEPTED.equals(last.getStatus()) && !club.getPlayers().contains(target); i++) {
                nextDay();
            }
        }
        assertTrue(lettersAbout(club, Signings.MSG_OFFER) > answers, "his answer came as a letter");
        assertEquals(Offer.ACCEPTED, last.getStatus(), "he signed: " + Signings.status(last));
        assertTrue(club.getPlayers().contains(target), "he is in the squad");
        assertEquals(squad + 1, club.getPlayers().size());
        assertNotNull(club.getContractForPlayer(target.getId()));
        assertTrue(TeamSheets.squadById(club).containsKey(target.getId()), "the team sheet can pick him");
        assertFalse(game.getFreeAgents().contains(target), "no longer a free agent");
    }

    /** the Candidates screen: a free man of the club's home region it may engage, not a gentleman amateur */
    private Player freeMan(Club club) {
        String region = CandidatePools.homeRegionOf(game, club).dataId();
        List<Candidate> pool = CandidatePools.inRegion(game, region);
        assertFalse(pool.isEmpty(), "candidates in " + region);
        for (Candidate c : pool) {
            Player p = c.getPlayer();
            if (p != null && p.getPerson() != null && Signings.whyNot(game, club, p, today()) == null
                    && !Signings.gentleman(game, p)) {
                return p;
            }
        }
        return null;
    }

    /** every club whose squad holds him */
    private List<Club> squadsHolding(Player man) {
        List<Club> out = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getPlayers().contains(man)) {
                out.add(c);
            }
        }
        return out;
    }

    @Test
    void england1888AnAiRivalPutsTermsToTheSameFreeManAndHeSignsForOneClubOnly() {
        start(1888L, "1888-89", "england", "preston-north-end", Profession.SECRETARY,
                LocalDateTime.of(1856, 3, 1, 0, 0));
        Club club = game.getCurrentClub();
        Player man = freeMan(club);
        assertNotNull(man);
        Club rival = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != club && c.getId() != null && c.getCountry() != null
                    && "england".equals(c.getCountry().getDataId()) && Signings.whyNot(game, c, man, today()) == null) {
                rival = c;
                break;
            }
        }
        assertNotNull(rival, "an AI club that may engage him");
        RandomSource root = Futtoboru.randomOf(app);
        Offer mine = Signings.redraft(game, club, man, null, now());
        NegotiationView.applyDefault(game, club, man, mine, null, now());
        assertEquals(Signings.SENT, Signings.send(game, club, mine, now(), root));
        Offer theirs = Signings.draft(game, rival, man, now());
        theirs.setWeeklyPence(mine.getWeeklyPence() + 120); // the rival's terms suit him at least as well
        assertEquals(Signings.SENT, Signings.send(game, rival, theirs, now(), root));
        theirs.setDue(mine.getDue()); // both answered the same day: the worst case
        for (int i = 0; i < 40 && (mine.isOpen() || theirs.isOpen()); i++) {
            nextDay();
        }
        for (int i = 0; i < 20; i++) {
            nextDay(); // registrations due
        }
        List<Club> holding = squadsHolding(man);
        assertTrue(holding.size() <= 1, "he sits in " + holding.size() + " squads: " + holding.stream()
                .map(Club::getName).toList() + " (mine " + mine.getStatus() + ", theirs " + theirs.getStatus() + ")");
        assertFalse(Offer.ACCEPTED.equals(mine.getStatus()) && Offer.ACCEPTED.equals(theirs.getStatus()),
                "both clubs' terms accepted");
        if (!holding.isEmpty()) {
            Club at = holding.get(0);
            assertEquals(at.getId(), man.getPerson().getCurrentClubId());
            assertNotNull(at.getContractForPlayer(man.getId()));
        }
    }

    @Test
    void england1965AnAiRivalBuysTheManWhileThePlayerHagglesAndTheLateBidFindsHimGone() {
        start(1965L, "1965-66", "england", "liverpool", Profession.MANAGER, LocalDateTime.of(1925, 7, 14, 0, 0));
        Club buyer = game.getCurrentClub();
        Player man = findMan(buyer, today());
        assertNotNull(man);
        Club seller = clubOf(man);
        toOpenWindow(buyer, seller);
        Club rival = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != buyer && c != seller && c.getId() != null && c.getCountry() != null
                    && "england".equals(c.getCountry().getDataId()) && !c.getPlayers().isEmpty()) {
                rival = c;
                break;
            }
        }
        assertNotNull(rival);
        int ask = AskingPrice.answer(game, seller, man, now()).pence();
        OpenBid.Answer low = OpenBid.bid(game, buyer, seller, man, ask * 80 / 100, null, now());
        assertTrue(low.outcome() == OpenBid.Outcome.COUNTER || low.outcome() == OpenBid.Outcome.REFUSED, low.why());
        // the rival's fee is agreed between AI clubs at once (AiOffers' settle path); he moves at once or when the
        // Council consents
        OpenBid.complete(game, rival, seller, man, 12 * 60, ask, now());
        BigDecimal buyerBefore = balance(buyer);
        OpenBid.Answer late = OpenBid.bid(game, buyer, seller, man, ask, low.counter(), now());
        assertEquals(OpenBid.Outcome.GONE, late.outcome(), late.why());
        assertTrue(late.why().contains(rival.getName()), late.why());
        assertEquals(0, buyerBefore.compareTo(balance(buyer)), "no fee paid for a man agreed elsewhere");
        for (int i = 0; i < 20 && !rival.getPlayers().contains(man); i++) {
            nextDay();
        }
        // the Council's consent may be refused (he stays): either way he sits in one squad, never the player's
        List<Club> holding = squadsHolding(man);
        assertEquals(1, holding.size(), holding.stream().map(Club::getName).toList().toString());
        assertFalse(buyer.getPlayers().contains(man));
    }
}
