package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RULE-FEE (D61): retain and transfer from 1 September 1893 (a fee his club must accept, fee bargaining, a refused
 * retained man held) and the £350 limit of 1908 (withdrawn 1909), read by date from the era events; AI clubs follow
 * the same rules; nothing moves in 1888-92 (no fee, no draw, no hold).
 */
@Tag("slow") // D111: 22 s, over the 2 s of a per-merge test
class TransferFeeTests extends BaseTest {

    private static final int CAP = 350 * 240;
    private static final LocalDateTime MON_1894 = LocalDateTime.of(1894, 11, 5, 4, 0);
    private static final LocalDateTime MON_1908 = LocalDateTime.of(1908, 3, 2, 4, 0);

    private SaveGame game;
    private Club mine;
    private Club rival;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        rival = ContractManager.uniqueClubs(game).stream().filter(c -> !Shortlists.isHuman(game, c)).findFirst()
                .orElseThrow();
        rival.setClubBalance(BigDecimal.valueOf(5000));
    }

    private Player man(Club club) {
        for (Player p : club.getPlayers()) {
            PlayerContract c = p.getId() != null ? club.getContractForPlayer(p.getId()) : null;
            if (c != null) {
                c.setContractType(ContractType.PROFESSIONAL);
                c.setWeeklyWage(BigDecimal.valueOf(2));
                return p;
            }
        }
        throw new AssertionError("no man under engagement at " + club.getName());
    }

    @Test
    void theRulesAreReadByDateFromTheEraEvents() {
        for (LocalDate d = LocalDate.of(1888, 9, 1); d.isBefore(LocalDate.of(1893, 9, 1)); d = d.plusDays(7)) {
            assertFalse(TransferFees.retainAndTransfer(d), d + ": men move freely before retain and transfer");
            assertNull(TransferFees.capPence(d), d + ": no fee limit");
        }
        assertFalse(TransferFees.retainAndTransfer(LocalDate.of(1893, 8, 31)));
        assertTrue(TransferFees.retainAndTransfer(LocalDate.of(1893, 9, 1)), "1893-94: retain and transfer");
        assertNull(TransferFees.capPence(LocalDate.of(1907, 12, 31)));
        assertEquals(CAP, TransferFees.capPence(LocalDate.of(1908, 1, 1)), "1908: £350");
        assertEquals(CAP, TransferFees.capPence(LocalDate.of(1908, 12, 31)));
        assertNull(TransferFees.capPence(LocalDate.of(1909, 1, 1)), "1909: withdrawn");
        for (int season = 1888; season <= 1892; season++) {
            assertFalse(TransferFees.holdsAtRollover(season), season + ": a man not re-engaged is free");
        }
        assertTrue(TransferFees.holdsAtRollover(1893), "from the May 1894 rollover a retained man is held");
    }

    @Test
    void feeBargainingExistsOnlyFrom1893() {
        Player p = man(mine);
        RandomSource root = RandomSource.seeded(5L);
        assertNull(Poaching.fee(rival, p, 600, LocalDate.of(1890, 6, 2), root), "1890: no fee");
        Approach before = Poaching.make(game, rival, mine, p, 600, LocalDateTime.of(1890, 6, 2, 4, 0));
        assertNull(before.getFeePence());
        assertEquals(TransferFees.NO_FEE, Poaching.askFee(before, 24000, LocalDate.of(1890, 6, 3)));
        assertNull(before.getAskedFeePence());
        game.getApproaches().remove(before);

        Integer fee = Poaching.fee(rival, p, 600, MON_1894.toLocalDate(), root);
        assertNotNull(fee, "1894: a fee for his registration");
        assertTrue(fee > 0 && fee % 240 == 0, "whole pounds: " + fee);
        Approach a = Poaching.make(game, rival, mine, p, 600, MON_1894, fee);
        String letter = letter(a);
        assertTrue(letter.contains(LanguageModLoader.format("fee_offer_body", rival.getName(), Signings.money(fee))),
                "the letter names the fee and the rule: " + letter);
        int ask = TransferFees.askStep(fee);
        assertTrue(ask > fee);
        assertEquals(TransferFees.ASKED, Poaching.askFee(a, ask, MON_1894.toLocalDate()));
        assertEquals(ask, a.getAskedFeePence());
    }

    private String letter(Approach a) {
        for (com.rndmodgames.futtoboru.data.Message m : game.getAllMessages()) {
            if (m.getId().equals(a.getLetter())) {
                return m.getPlainTextMessage();
            }
        }
        throw new AssertionError("no letter");
    }

    @Test
    void withoutHisClubsConsentHeStaysAndAnAcceptedOrMetFeePasses() {
        Player p = man(mine);
        RandomSource root = RandomSource.seeded(9L);
        // refused by default: the day comes, he stays whatever the rival offers
        Approach a = Poaching.make(game, rival, mine, p, 6000, MON_1894, 24000);
        Poaching.resolve(game, MON_1894.plusDays(Poaching.ANSWER_DAYS), root);
        assertEquals(Approach.STAYED, a.getStatus());
        assertTrue(mine.getPlayers().contains(p));

        // an asked fee within the rival's stretch is met: the move goes ahead at the asked fee
        Approach b = Poaching.make(game, rival, mine, p, 600, MON_1894.plusWeeks(2), 24000);
        assertEquals(TransferFees.ASKED, Poaching.askFee(b, 30000, MON_1894.toLocalDate()));
        Poaching.resolve(game, MON_1894.plusWeeks(2).plusDays(Poaching.ANSWER_DAYS), root);
        assertEquals(Approach.LEFT, b.getStatus());
        assertEquals(30000, b.getFeePence());

        // an ask past the stretch: the rival withdraws and he stays
        Player q = otherMan(mine, p);
        Approach c = Poaching.make(game, rival, mine, q, 600, MON_1894.plusWeeks(4), 24000);
        Poaching.askFee(c, 24000 * 2, MON_1894.toLocalDate());
        Poaching.resolve(game, MON_1894.plusWeeks(4).plusDays(Poaching.ANSWER_DAYS), root);
        assertEquals(Approach.STAYED, c.getStatus());

        // the fee passes between the clubs at the move
        Approach d = Poaching.make(game, rival, mine, q, 600, MON_1894.plusWeeks(6), 24000);
        Poaching.letGo(d);
        BigDecimal ours = mine.getClubBalance();
        BigDecimal theirs = rival.getClubBalance();
        com.rndmodgames.futtoboru.data.recruitment.Registration r = new com.rndmodgames.futtoboru.data.recruitment.Registration(
                q.getId(), rival.getId(), 1894, MON_1894);
        LocalDateTime when = MON_1894.plusWeeks(7);
        int retaining = Registrations.retainingFeePence(when.toLocalDate());
        Poaching.move(game, mine, rival, q, r, when);
        assertEquals(0, ours.add(Shortlists.pounds(24000 + retaining)).compareTo(mine.getClubBalance()), "we receive it");
        assertEquals(0, theirs.subtract(Shortlists.pounds(24000 + retaining)).compareTo(rival.getClubBalance()),
                "they pay it");
        assertTrue(rival.getPlayers().contains(q));
    }

    private Player otherMan(Club club, Player not) {
        for (Player p : club.getPlayers()) {
            if (p != not && p.getId() != null && club.getContractForPlayer(p.getId()) != null) {
                club.getContractForPlayer(p.getId()).setContractType(ContractType.PROFESSIONAL);
                return p;
            }
        }
        throw new AssertionError("no second man");
    }

    @Test
    void theLimitCapsEveryFeeIn1908AndAnAskAboveItIsRefusedNamingTheRule() {
        Player p = man(mine);
        RandomSource root = RandomSource.seeded(3L);
        int high = TransferFees.openingFeePence(rival, p.getId(), 240 * 60, MON_1908.toLocalDate(), root);
        assertEquals(CAP, high, "a rival never offers above £350 in 1908");
        int after = TransferFees.openingFeePence(rival, p.getId(), 240 * 60, LocalDate.of(1909, 3, 1), root);
        assertTrue(after > CAP, "1909: no limit, " + after);
        Approach a = Poaching.make(game, rival, mine, p, 600, MON_1908, CAP);
        String result = Poaching.askFee(a, CAP + 240, MON_1908.toLocalDate());
        assertEquals(TransferFees.OVER_CAP, result);
        assertNull(a.getAskedFeePence(), "nothing asked");
        String why = Poaching.askAnswer(result, CAP + 240, MON_1908.toLocalDate());
        assertTrue(why.contains(Signings.money(CAP)) && why.contains(TransferFees.capLine(MON_1908.toLocalDate())),
                "the why line names the £350 rule: " + why);
        assertTrue(letter(a).contains(TransferFees.capLine(MON_1908.toLocalDate())), "the letter names it too");
        assertEquals(TransferFees.ASKED, Poaching.askFee(a, CAP, MON_1908.toLocalDate()), "at the limit is fine");
    }

    @Test
    void aiClubsFollowTheSameRules() {
        List<Club> ai = ContractManager.uniqueClubs(game).stream().filter(c -> !Shortlists.isHuman(game, c)).toList();
        Club seller = ai.stream().filter(c -> c != rival && ContractManager.retainsAtRollover(game, c, 1893))
                .findFirst().orElseThrow();
        Player listed = man(seller);
        Player kept = otherMan(seller, listed);
        OpenToOffers.set(seller, listed, true);
        Approach a = Poaching.make(game, rival, seller, listed, 600, MON_1894, 24000);
        Poaching.answerAsClub(game, a, seller, listed, MON_1894);
        assertTrue(a.isReleased(), "an AI club accepts the fee for a man it lists");
        Approach b = Poaching.make(game, rival, seller, kept, 600, MON_1894, 24000);
        Poaching.answerAsClub(game, b, seller, kept, MON_1894);
        assertEquals(Approach.STAYED, b.getStatus(), "and refuses it for one it keeps");
        // a rival never offers above the limit, and one that cannot pay a fee does not ask
        assertTrue(TransferFees.openingFeePence(rival, listed.getId(), 240 * 80, MON_1908.toLocalDate(),
                RandomSource.seeded(1L)) <= CAP);
        Club poor = ai.stream().filter(x -> x != rival && x != seller).findFirst().orElseThrow();
        poor.setClubBalance(BigDecimal.ZERO);
        assertEquals(-1, Poaching.fee(poor, listed, 600, MON_1894.toLocalDate(), RandomSource.seeded(1L)));
        // the rollover holds every League club's refusing retained man alike
        PlayerContract c = seller.getContractForPlayer(kept.getId());
        c.setRetain(PlayerContract.Retain.RETAINED);
        c.setAnswer(PlayerContract.Answer.DECLINED);
        assertTrue(ContractManager.heldByRetain(game, seller, c, 1893), "an AI League club holds him");
        assertEquals(ContractManager.retainsAtRollover(game, mine, 1893),
                ContractManager.heldByRetain(game, mine, retainedRefusing(mine), 1893), "the player's club alike");
        assertFalse(ContractManager.heldByRetain(game, seller, c, 1892), "not before 1893-94");
    }

    private PlayerContract retainedRefusing(Club club) {
        PlayerContract c = club.getContractForPlayer(man(club).getId());
        c.setRetain(PlayerContract.Retain.RETAINED);
        c.setAnswer(PlayerContract.Answer.DECLINED);
        return c;
    }

    @Test
    void nothingChangesIn1888To92NoFeeNoDrawNoHold() {
        // the seeded 1888-92 results stay: approaches carry no fee, the fee stream is never forked, nobody is held
        List<String> forks = new ArrayList<>();
        RandomSource root = recording(RandomSource.seeded(11L), forks);
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (!Shortlists.isHuman(game, c)) {
                OpenToOffers.set(c, c.getPlayers().get(c.getPlayers().size() - 1), true);
            }
        }
        for (int year = 1889; year <= 1893; year++) {
            for (LocalDateTime d = LocalDateTime.of(year, 5, 6, 4, 0); d.getMonthValue() < 9; d = d.plusDays(1)) {
                Poaching.daily(game, d, root);
            }
        }
        assertFalse(game.getApproaches().isEmpty(), "the close seasons had approaches");
        for (Approach a : game.getApproaches()) {
            assertNull(a.getFeePence(), "no fee before 1893: " + a);
        }
        assertTrue(forks.stream().noneMatch(f -> f.startsWith("recruit:fee:")), "no fee draw before 1893");
        PlayerContract c = retainedRefusing(mine);
        for (int season = 1888; season <= 1892; season++) {
            assertFalse(ContractManager.heldByRetain(game, mine, c, season), season + ": he leaves, as before");
        }
    }

    /** a source that records every stream forked from it or its children */
    private static RandomSource recording(RandomSource inner, List<String> forks) {
        return (RandomSource) Proxy.newProxyInstance(RandomSource.class.getClassLoader(),
                new Class<?>[] { RandomSource.class }, (proxy, m, args) -> {
                    if ("fork".equals(m.getName())) {
                        forks.add((String) args[0]);
                        return recording(inner.fork((String) args[0]), forks);
                    }
                    return m.invoke(inner, args);
                });
    }
}
