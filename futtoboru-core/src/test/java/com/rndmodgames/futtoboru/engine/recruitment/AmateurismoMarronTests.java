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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
import com.rndmodgames.futtoboru.data.recruitment.UnderTheTable;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG-PLAY-3 (D71 Q4): "amateurismo marron". Under a strictly amateur body (the AAFL) a club slips a man of another
 * club of its league money or a clerkship: the cost at once, a seeded answer on the day (he joins as a member, his
 * club keeps him, or he refuses), a seeded inquiry (fine, points, ban), letters, AI clubs on both sides (D31). Never
 * open to an English club; no transfer fee passes under the AAFL while England's fee draw is unchanged.
 */
class AmateurismoMarronTests extends BaseTest {

    static final LocalDateTime MAY_1893 = LocalDateTime.of(1893, 5, 1, 4, 0); // a Monday
    static final Position[] SHAPE = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING, Position.FULL_BACK, Position.HALF_BACK,
            Position.CENTRE_FORWARD };

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        return c;
    }

    private static Player man(long id, float level, String country) {
        Person person = new Person();
        person.setId(id);
        person.setName("Juan");
        person.setLastname("M" + id);
        person.setCountry(country(country));
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(SHAPE[(int) (id % 100 % SHAPE.length)]);
        Float r = level;
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setConcentration(r); p.setCourage(r); p.setAcceleration(r); p.setSpeed(r);
        p.setStamina(r); p.setStrength(r); p.setPassing(r); p.setKicking(r); p.setDribbling(r); p.setTackling(r);
        p.setHeading(r); p.setPositioning(r); p.setTeamwork(r); p.setDetermination(r); p.setMarking(r);
        p.setEndurance(r);
        return p;
    }

    static Club club(long id, String country, int men, float level) {
        Club c = new Club("Club " + id);
        c.setId(id);
        c.setCountry(country(country));
        c.setClubBalance(new BigDecimal("500"));
        c.setPoints(10);
        for (int i = 0; i < men; i++) {
            Player p = man(id * 100 + i, level, country);
            c.getPlayers().add(p);
            PlayerContract pc = new PlayerContract(p.getId(), id, 12);
            pc.setSeason(1893);
            pc.setContractType(ContractType.AMATEUR);
            pc.setWeeklyWage(BigDecimal.ZERO);
            pc.setIsActive(true);
            c.addPlayerContract(pc);
        }
        return c;
    }

    private static SaveGame game(Club mine, Club... others) {
        SaveGame g = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
        List<Club> clubs = new ArrayList<>();
        clubs.add(mine);
        clubs.addAll(List.of(others));
        g.setAllClubs(clubs);
        g.setGameDate(MAY_1893);
        g.setContractsSeason(1893);
        return g;
    }

    @Test
    void theLeverIsOpenOnlyUnderAnAmateurBody() {
        Club lomas = club(1, "argentina", 14, 10f);
        Club flores = club(2, "argentina", 14, 15f);
        Club england = club(3, "england", 14, 15f);
        SaveGame g = game(lomas, flores, england);
        LocalDate day = MAY_1893.toLocalDate();
        assertTrue(AmateurismoMarron.openTo(g, lomas, day));
        assertFalse(AmateurismoMarron.openTo(g, england, day), "England allows professionals: nothing to hide");
        assertFalse(AmateurismoMarron.openTo(g, lomas, LocalDate.of(1934, 11, 3)), "professional from the merger"); // TRF-13 re-pin: in no league, the amateur association to 1934
        List<AmateurismoMarron.Target> targets = AmateurismoMarron.targets(g, lomas, day);
        assertEquals(14, targets.size(), "the men of the other AAFL club only, none English, none ours");
        for (AmateurismoMarron.Target t : targets) {
            assertEquals(flores, t.club());
        }
        assertEquals(AmateurismoMarron.NOT_SAME_BODY, AmateurismoMarron.whyNot(g, lomas, england.getPlayers().get(0),
                england, UnderTheTable.MONEY, day));
        assertEquals(AmateurismoMarron.CLOSED, AmateurismoMarron.whyNot(g, england, flores.getPlayers().get(0),
                flores, UnderTheTable.MONEY, day));
        assertTrue(AmateurismoMarron.targets(g, england, day).isEmpty());
    }

    @Test
    void aLureCostsAtOnceAndIsAnsweredOnTheDay() {
        Club lomas = club(1, "argentina", 14, 10f);
        Club flores = club(2, "argentina", 14, 15f);
        SaveGame g = game(lomas, flores);
        RandomSource root = RandomSource.seeded(7L);
        Player p = flores.getPlayers().get(0);
        BigDecimal before = lomas.getClubBalance();
        assertEquals(AmateurismoMarron.SENT,
                AmateurismoMarron.lure(g, lomas, p, flores, UnderTheTable.JOB, MAY_1893, root));
        assertEquals(0, before.subtract(lomas.getClubBalance())
                .compareTo(Shortlists.pounds(AmateurismoMarron.JOB_PENCE)), "the clerkship's cost at once");
        UnderTheTable c = AmateurismoMarron.openLure(g, p);
        assertNotNull(c);
        long days = c.getDue().toLocalDate().toEpochDay() - MAY_1893.toLocalDate().toEpochDay();
        assertTrue(days >= AmateurismoMarron.ANSWER_MIN_DAYS && days <= AmateurismoMarron.ANSWER_MAX_DAYS);
        assertEquals(AmateurismoMarron.BUSY,
                AmateurismoMarron.lure(g, lomas, p, flores, UnderTheTable.MONEY, MAY_1893, root), "one word per man");
        assertEquals(13, AmateurismoMarron.targets(g, lomas, MAY_1893.toLocalDate()).size());
    }

    @Test
    void theAnswersAreSeededAndEveryOutcomeHappens() {
        Set<String> seen = new HashSet<>();
        for (long seed = 1; seed <= 60; seed++) {
            String first = outcome(seed, UnderTheTable.MONEY);
            assertEquals(first, outcome(seed, UnderTheTable.MONEY), "same seed, same answer");
            seen.add(first);
            seen.add(outcome(seed, UnderTheTable.JOB));
        }
        assertTrue(seen.contains(UnderTheTable.JOINED), "some join: " + seen);
        assertTrue(seen.contains(UnderTheTable.KEPT), "some are kept by their club: " + seen);
        assertTrue(seen.contains(UnderTheTable.REFUSED), "some will not leave: " + seen);
    }

    private String outcome(long seed, String kind) {
        Club lomas = club(1, "argentina", 14, 10f);
        Club flores = club(2, "argentina", 14, 15f);
        SaveGame g = game(lomas, flores);
        RandomSource root = RandomSource.seeded(seed);
        Player p = flores.getPlayers().get(3);
        AmateurismoMarron.lure(g, lomas, p, flores, kind, MAY_1893, root);
        UnderTheTable c = AmateurismoMarron.openLure(g, p);
        AmateurismoMarron.resolve(g, c.getDue(), root);
        assertFalse(c.isOpen());
        assertTrue(g.getAllMessages().stream().anyMatch(m -> AmateurismoMarron.MSG_OUTCOME.equals(m.getMessageType())),
                "the player's club hears the answer");
        if (UnderTheTable.JOINED.equals(c.getStatus())) {
            assertTrue(lomas.getPlayers().contains(p) && !flores.getPlayers().contains(p), "he joined");
            PlayerContract pc = lomas.getContractForPlayer(p.getId());
            assertNotNull(pc);
            assertTrue(pc.isAmateur(), "a member: registration only");
            assertEquals(0, pc.getWeeklyWage().signum(), "no wage on the books");
            assertNull(flores.getContractForPlayer(p.getId()));
        } else {
            assertTrue(flores.getPlayers().contains(p));
        }
        if (UnderTheTable.KEPT.equals(c.getStatus())) {
            assertNotNull(AmateurismoMarron.answered(g, c), "his AI club paid to keep him (D31)");
        }
        return c.getStatus();
    }

    @Test
    void theBodysInquiryIsSeededAndEveryVerdictHappens() {
        Set<String> verdicts = new HashSet<>();
        int inquiries = 0;
        int cases = 0;
        for (long seed = 1; seed <= 120; seed++) {
            Club lomas = club(1, "argentina", 14, 10f);
            Club flores = club(2, "argentina", 14, 15f);
            SaveGame g = game(lomas, flores);
            RandomSource root = RandomSource.seeded(seed);
            UnderTheTable c = AmateurismoMarron.makeLure(g, lomas, flores.getPlayers().get(2), flores,
                    UnderTheTable.MONEY, MAY_1893, root);
            cases++;
            AmateurismoMarron.resolve(g, c.getDue(), root);
            if (c.getInquiry() == null) {
                continue;
            }
            inquiries++;
            assertTrue(c.getInquiry().isAfter(c.getDue()), "the inquiry comes after the answer");
            Player p = AmateurismoMarron.man(g, c);
            BigDecimal before = lomas.getClubBalance();
            AmateurismoMarron.inquiries(g, c.getInquiry().minusDays(1), root);
            assertNull(c.getVerdict(), "not before its day");
            AmateurismoMarron.inquiries(g, c.getInquiry(), root);
            assertNotNull(c.getVerdict());
            verdicts.add(c.getVerdict());
            switch (c.getVerdict()) {
                case UnderTheTable.FINE -> assertEquals(0, before.subtract(lomas.getClubBalance())
                        .compareTo(Shortlists.pounds(AmateurismoMarron.FINE_PENCE)), "fined");
                case UnderTheTable.POINTS -> assertEquals(10 - AmateurismoMarron.POINTS_OFF, lomas.getPoints());
                default -> assertNotNull(p.getFaBanUntil(), "the man banned");
            }
            assertTrue(g.getAllMessages().stream()
                    .anyMatch(m -> AmateurismoMarron.MSG_INQUIRY.equals(m.getMessageType())), "the verdict by letter");
        }
        assertTrue(inquiries > 0 && inquiries < cases, "a risk, not a certainty: " + inquiries + "/" + cases);
        assertEquals(Set.of(UnderTheTable.FINE, UnderTheTable.POINTS, UnderTheTable.BAN), verdicts);
    }

    /**
     * FIX-CAMBUSLANG (D31): an AI club's points verdict stays on record while the table it docked runs (to the end of
     * its season); a fine of the same age is pruned after PRUNE_DAYS as before.
     */
    @Test
    void aPointsVerdictStaysOnRecordToTheEndOfItsSeason() {
        Club human = club(1, "scotland", 14, 10f);
        Club cambuslang = club(2, "scotland", 14, 12f);
        Club renton = club(3, "scotland", 14, 12f);
        SaveGame g = game(human, cambuslang, renton);
        LocalDateTime ruled = LocalDateTime.of(1890, 9, 6, 0, 0); // 1890-91
        UnderTheTable points = new UnderTheTable(cambuslang.getId(), renton.getId(), 301L, UnderTheTable.LURE,
                UnderTheTable.MONEY, 100, ruled.minusDays(20));
        points.setStatus(UnderTheTable.JOINED);
        points.setInquiry(ruled);
        points.setVerdict(UnderTheTable.POINTS);
        UnderTheTable fine = new UnderTheTable(renton.getId(), cambuslang.getId(), 201L, UnderTheTable.LURE,
                UnderTheTable.MONEY, 100, ruled.minusDays(20));
        fine.setStatus(UnderTheTable.JOINED);
        fine.setInquiry(ruled);
        fine.setVerdict(UnderTheTable.FINE);
        g.getUnderTheTable().add(points);
        g.getUnderTheTable().add(fine);
        RandomSource root = RandomSource.seeded(1L);
        AmateurismoMarron.daily(g, LocalDateTime.of(1891, 3, 10, 4, 0), root); // a Tuesday, past PRUNE_DAYS
        assertTrue(g.getUnderTheTable().contains(points), "the points off stand in the 1890-91 table");
        assertFalse(g.getUnderTheTable().contains(fine), "an old fine is pruned");
        AmateurismoMarron.daily(g, LocalDateTime.of(1891, 5, 5, 4, 0), root); // the Scottish table runs into May
        assertTrue(g.getUnderTheTable().contains(points), "kept past the 1 May rollover while the table may run");
        AmateurismoMarron.daily(g, LocalDateTime.of(1891, 10, 14, 4, 0), root); // 1891-92 under way
        assertFalse(g.getUnderTheTable().contains(points), "pruned once its season is surely over");
    }

    @Test
    void aHumanClubIsWarnedAndMayKeepItsMan() {
        Club lomas = club(1, "argentina", 14, 10f);
        Club flores = club(2, "argentina", 14, 15f);
        SaveGame g = game(lomas, flores);
        RandomSource root = RandomSource.seeded(3L);
        Player p = lomas.getPlayers().get(2);
        UnderTheTable lure = AmateurismoMarron.makeLure(g, flores, p, lomas, UnderTheTable.MONEY, MAY_1893, root);
        Message notice = g.getAllMessages().stream()
                .filter(m -> AmateurismoMarron.MSG_NOTICE.equals(m.getMessageType())).findFirst().orElse(null);
        assertNotNull(notice, "the secretary hears of it");
        assertEquals(lure, AmateurismoMarron.ofLetter(g, notice.getId()));
        BigDecimal before = lomas.getClubBalance();
        UnderTheTable keep = AmateurismoMarron.keep(g, lure, UnderTheTable.JOB, MAY_1893, root);
        assertNotNull(keep);
        assertEquals(lure.getId(), keep.getAnswers());
        assertEquals(lomas.getId(), keep.getClub(), "we pay");
        assertEquals(0, before.subtract(lomas.getClubBalance())
                .compareTo(Shortlists.pounds(AmateurismoMarron.JOB_PENCE)));
        assertNull(AmateurismoMarron.keep(g, lure, UnderTheTable.MONEY, MAY_1893, root), "one answer");
        AmateurismoMarron.resolve(g, lure.getDue(), root);
        assertFalse(lure.isOpen());
    }

    @Test
    void aiClubsLureAndCounterButNeverInEngland() {
        Club human = club(1, "argentina", 14, 10f);
        Club a = club(2, "argentina", 14, 15f);
        Club b = club(3, "argentina", 14, 12f);
        Club c = club(4, "argentina", 14, 14f);
        SaveGame g = game(human, a, b, c);
        RandomSource root = RandomSource.seeded(12L);
        LocalDateTime monday = MAY_1893;
        for (int week = 0; week < 52; week++, monday = monday.plusDays(7)) {
            AmateurismoMarron.daily(g, monday, root);
            for (int d = 1; d < 7; d++) {
                AmateurismoMarron.daily(g, monday.plusDays(d), root);
            }
        }
        long aiLures = g.getUnderTheTable().stream()
                .filter(x -> x.isLure() && !x.getClub().equals(human.getId())).count();
        assertTrue(aiLures > 0, "AI clubs slip men money or jobs (D31)");
        // MGR-12 re-pin: AI hidden coaches take ids too, so the cases' streams moved (seed 11 -> 12)
        assertTrue(g.getUnderTheTable().stream().anyMatch(x -> UnderTheTable.KEEP.equals(x.getPurpose())),
                "AI clubs keep their men too");

        Club e1 = club(5, "england", 14, 10f);
        Club e2 = club(6, "england", 14, 15f);
        Club e3 = club(7, "england", 14, 15f);
        SaveGame eng = game(e1, e2, e3);
        LocalDateTime m = MAY_1893;
        for (int week = 0; week < 52; week++, m = m.plusDays(7)) {
            AmateurismoMarron.daily(eng, m, root);
        }
        assertTrue(eng.getUnderTheTable().isEmpty(), "England: nothing under the table to hide");
    }

    @Test
    void noTransferFeeUnderTheAaflAndEnglandsFeeIsUnchanged() {
        Club lomas = club(1, "argentina", 14, 10f);
        Club flores = club(2, "argentina", 14, 15f);
        Club own = club(3, "england", 14, 10f);
        Club rival = club(4, "england", 14, 15f);
        rival.setClubBalance(BigDecimal.valueOf(5000));
        flores.setClubBalance(BigDecimal.valueOf(5000));
        SaveGame g = game(own, rival, lomas, flores);
        LocalDate nov1894 = LocalDate.of(1894, 11, 5);
        RandomSource root = RandomSource.seeded(5L);
        assertNull(Poaching.fee(g, flores, lomas, lomas.getPlayers().get(0), 600, nov1894, root),
                "no transfer fees under amateurism");
        Player p = own.getPlayers().get(0);
        Integer english = Poaching.fee(g, rival, own, p, 600, nov1894, root);
        assertNotNull(english, "England 1894: a fee for his registration");
        // FIX-DEV2: since GP-01b (ec78351ba, merged with ws/GP-06 in 5b0125d80) an AI club's fee with the game and both
        // clubs known is read from the seller's asking price (fee_models.json; these league-less test clubs price at
        // the 5-pound floor, 1,200 engine pence), not the opening-fee draw of some 24 weeks' wage (60 pounds, 14,400),
        // which still serves a call without a game; the amateur gate leaves both figures as they are
        assertEquals(OpenBid.aiFee(g, rival, own, p, nov1894, root), english, "England's fee is the GP-01b figure");
        assertEquals(1200, english, "England 1894: the asking-price fee, unchanged");
        assertEquals(14400, Poaching.fee(rival, p, 600, nov1894, root), "the opening-fee draw without a game, unchanged");
    }
}
