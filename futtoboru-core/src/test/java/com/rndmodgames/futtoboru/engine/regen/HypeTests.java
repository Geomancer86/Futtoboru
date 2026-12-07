package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.DetailPresets;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * RG-8 (D75, REGENS.md §5): hype claims on Perception. A claim's size is the voice's perceived ceiling, as close to the
 * truth as the voice is sharp; different voices on one man give different sizes inside their spreads; a claim names a
 * famous likeness of what the voice sees; caps hold; a claim grows while he plays, fades when he does not and is settled
 * at 24; the player's club and an AI club go through the same call; the same seed gives the same claims.
 */
class HypeTests extends BaseTest {

    private static final LocalDate MONDAY = LocalDate.of(1889, 9, 2);

    static {
        assertEquals(DayOfWeek.MONDAY, MONDAY.getDayOfWeek());
    }

    private static TreeMap<String, Double> shape() {
        TreeMap<String, Double> s = new TreeMap<>();
        String[] attrs = RegenProfiles.SHAPE_ATTRIBUTES;
        for (int i = 0; i < attrs.length; i++) {
            s.put(attrs[i], (double) ((i * 7) % 11 - 5));
        }
        return s;
    }

    private static RegenProfile star() {
        RegenProfile r = new RegenProfile();
        r.setId("A:star-1860");
        r.setSource(RegenProfile.RECORD);
        r.setLabel("Nick Star");
        r.setEra(1885);
        r.setPosition(Position.RIGHT_WING.name());
        r.setShape(shape());
        r.setPeakR(0.75);
        r.setPeakAge(26);
        r.setFame(80);
        return r;
    }

    /** a young right winger shaped like the star, ceiling given */
    private static Player youngMan(long id, int birthYear, double ceiling) {
        Person person = new Person();
        person.setId(id);
        person.setName("Young");
        person.setLastname("Man" + id);
        person.setBirthDate(LocalDateTime.of(birthYear, 3, 1, 0, 0));
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(Position.RIGHT_WING);
        for (var e : shape().entrySet()) {
            Regens.set(p, e.getKey(), (float) Math.max(3, Math.min(23, 11 + e.getValue())));
        }
        p.setCeiling(ceiling);
        return p;
    }

    private static Club club(long id, long manId, int judge) {
        Club c = new Club();
        c.setId(id);
        c.setName("Club " + id);
        List<Player> men = new ArrayList<>();
        men.add(youngMan(manId, 1871, 0.75));
        c.setPlayers(men);
        ClubCommittee committee = new ClubCommittee();
        CommitteeMember m = new CommitteeMember();
        m.setName("Joe");
        m.setLastname("Judge" + id);
        m.setJudgement(new StaffJudgement(judge, judge, judge, judge, null, List.of()));
        committee.getMembers().add(m);
        c.setCommittee(committee);
        return c;
    }

    /** two clubs, each with one young man its committee man has watched for ten matches */
    private static SaveGame world(boolean playerAtFirst) {
        SaveGame g = new SaveGame();
        List<RegenProfile> pool = new ArrayList<>();
        pool.add(star());
        g.setRegenProfiles(pool);
        List<Club> clubs = new ArrayList<>();
        clubs.add(club(1L, 101L, 15));
        clubs.add(club(2L, 102L, 15));
        g.setAllClubs(clubs);
        for (Club c : clubs) {
            for (Observers.Observer o : Observers.committee(c)) {
                Perception.watch(g, o.key(), c.getPlayers().get(0), 900f);
            }
        }
        if (playerAtFirst) {
            Person owner = new Person();
            owner.setId(9999L);
            owner.setCurrentClubId(1L);
            g.setOwner(owner); // no judgement: the player's own eye is not a voice here
        }
        return g;
    }

    private static Hype.Voice voice(String key, int skill) {
        return new Hype.Voice(new Observers.Observer(key, Observers.COMMITTEE, key,
                new StaffJudgement(skill, skill, skill, skill, null, List.of())), HypeClaim.BY_RIVAL, 7L, 0.0);
    }

    private static void mondays(SaveGame g, int weeks, long seed) {
        RandomSource root = RandomSource.seeded(seed);
        for (int w = 0; w < weeks; w++) {
            Hype.weekly(g, MONDAY.plusWeeks(w).atStartOfDay(), root);
        }
    }

    // ------------------------------------------------------------------------------------------- size by observer

    @Test
    void aSharpVoiceSitsCloserToTheTruthThanALooseOne() {
        RandomSource root = RandomSource.seeded(8L);
        Hype.Voice sharp = voice("sharp", 21);
        Hype.Voice loose = voice("loose", 4);
        double errSharp = 0;
        double errLoose = 0;
        double widthSharp = 0;
        double widthLoose = 0;
        for (long id = 1; id <= 300; id++) {
            Player p = youngMan(id, 1871, 0.4 + (id % 40) / 100.0);
            float truth = (float) (Hype.KEY_BASE + Hype.KEY_SPAN * p.getCeiling());
            Range s = Hype.perceivedCeiling(root, sharp, p, 180);
            Range l = Hype.perceivedCeiling(root, loose, p, 180);
            assertTrue(s.contains(truth) && l.contains(truth), "a range always holds the truth");
            errSharp += Math.abs(s.centre() - truth);
            errLoose += Math.abs(l.centre() - truth);
            widthSharp += s.width();
            widthLoose += l.width();
        }
        assertTrue(errSharp < errLoose * 0.6, "sharp " + errSharp + " loose " + errLoose);
        assertTrue(widthSharp < widthLoose, "a loose voice is less sure");
    }

    @Test
    void oneManDifferentVoicesDifferentSizesInsideTheirSpreads() {
        RandomSource root = RandomSource.seeded(3L);
        Player p = youngMan(55L, 1871, 0.7);
        float truth = (float) (Hype.KEY_BASE + Hype.KEY_SPAN * 0.7);
        Set<Float> sizes = new HashSet<>();
        for (int i = 0; i < 6; i++) {
            Range r = Hype.perceivedCeiling(root, voice("v" + i, 8), p, 180);
            assertTrue(r.contains(truth), "inside the spread: " + r);
            sizes.add(r.centre());
        }
        assertTrue(sizes.size() >= 5, "different voices, different sizes: " + sizes);
        // the same voice looks again: the same size (a fixed draw per voice and man)
        assertEquals(Hype.perceivedCeiling(root, voice("v0", 8), p, 180).centre(),
                Hype.perceivedCeiling(root, voice("v0", 8), p, 180).centre());
        // a press voice leans up: on average over many men its sizes sit above the truth
        double lean = 0;
        for (long id = 1; id <= 200; id++) {
            Player q = youngMan(id, 1871, 0.6);
            lean += Hype.perceivedCeiling(root, Hype.paper("england"), q, 450).centre()
                    - (Hype.KEY_BASE + Hype.KEY_SPAN * 0.6);
        }
        assertTrue(lean / 200 > 0.5, "the paper inflates: " + lean / 200);
        assertEquals(PerceptionStars.NONE.seen(), Hype.perceivedCeiling(root, voice("x", 8), p, 0).seen());
    }

    @Test
    void theStarsFollowTheVoice() {
        RandomSource root = RandomSource.seeded(4L);
        SaveGame g = world(false);
        Player p = g.getAllClubs().get(0).getPlayers().get(0);
        HypeClaim sharp = claimFrom(root, voice("sharp", 21), p, 900);
        HypeClaim loose = claimFrom(root, voice("loose", 3), p, 900);
        PerceptionStars.Rating s = Hype.stars(sharp);
        PerceptionStars.Rating l = Hype.stars(loose);
        assertTrue(s.seen() && l.seen());
        assertTrue(s.hi() - s.lo() < l.hi() - l.lo(), "sharp " + s + " loose " + l);
        assertFalse(l.exact(), "a loose voice is not sure of his stars");
    }

    private static HypeClaim claimFrom(RandomSource root, Hype.Voice v, Player p, double minutes) {
        Range r = Hype.perceivedCeiling(root, v, p, minutes);
        HypeClaim c = new HypeClaim();
        c.setSize(Hype.toR(r.centre()));
        c.setLo(Hype.toR(r.lo()));
        c.setHi(Hype.toR(r.hi()));
        return c;
    }

    // ------------------------------------------------------------------------------------------- raising

    @Test
    void aWatchedYoungManIsToutedAsTheNextStarWithinTheCaps() {
        SaveGame g = world(false);
        mondays(g, 30, 11L);
        List<HypeClaim> claims = g.getHypeClaims();
        assertFalse(claims.isEmpty(), "ten matches watched, a famous likeness: somebody talks");
        Set<String> voiceMan = new HashSet<>();
        for (HypeClaim c : claims) {
            assertEquals(HypeClaim.NEXT, c.getKind());
            assertEquals("A:star-1860", c.getComparedTo());
            assertEquals("Nick Star", c.getComparedLabel());
            assertTrue(c.getLo() <= c.getSize() && c.getSize() <= c.getHi(), c.toString());
            assertTrue(c.getSize() >= Hype.CLAIM_MIN_R, c.toString());
            assertTrue(voiceMan.add(c.getBy() + ":" + c.getSubject()), "one claim per voice and man: " + c);
        }
        // caps: one own claim and one rival claim per club per season, two live claims per man
        java.util.Map<String, Integer> perClubKind = new HashMap<>();
        java.util.Map<Long, Integer> live = new HashMap<>();
        for (HypeClaim c : claims) {
            perClubKind.merge(c.getClubId() + ":" + c.getByKind() + ":" + c.getSeason(), 1, Integer::sum);
            if (c.live()) {
                live.merge(c.getSubject(), 1, Integer::sum);
            }
        }
        perClubKind.values().forEach(n -> assertTrue(n <= 1, "cap: " + perClubKind));
        live.values().forEach(n -> assertTrue(n <= Hype.MAX_LIVE));
    }

    @Test
    void aPlainManWhoLooksNothingLikeAFamousOneIsNotCompared() {
        SaveGame g = world(false);
        for (Club c : g.getAllClubs()) {
            Player p = c.getPlayers().get(0);
            for (String a : RegenProfiles.SHAPE_ATTRIBUTES) {
                Regens.set(p, a, 11f - (float) (shape().get(a) * 1.0)); // the mirror image of the star
            }
        }
        mondays(g, 30, 11L);
        assertTrue(g.getHypeClaims().isEmpty(), g.getHypeClaims().toString());
    }

    @Test
    void aManWithAnOrdinaryCeilingIsNotHyped() {
        SaveGame g = world(false);
        for (Club c : g.getAllClubs()) {
            c.getPlayers().get(0).setCeiling(0.4);
        }
        mondays(g, 30, 11L);
        assertTrue(g.getHypeClaims().isEmpty());
    }

    // ------------------------------------------------------------------------------------------- fading, settling

    @Test
    void talkFadesWhenHeDoesNotPlayAndIsGoneAtZero() {
        SaveGame g = world(false);
        Club club = g.getAllClubs().get(0);
        Player p = club.getPlayers().get(0);
        HypeClaim c = staffClaim(g, club, p);
        RandomSource root = RandomSource.seeded(1L);
        Hype.settleAndFade(g, MONDAY.plusWeeks(1), root, java.util.Map.of(p.getId(), p),
                java.util.Map.of(p.getId(), club), new HashMap<>());
        assertEquals(Hype.START_CONFIDENCE - Hype.FADE, c.getConfidence(), 1e-9, "no match: the talk fades");
        int weeks = 1;
        while (c.live() && weeks < 40) {
            weeks++;
            Hype.settleAndFade(g, MONDAY.plusWeeks(weeks), root, java.util.Map.of(p.getId(), p),
                    java.util.Map.of(p.getId(), club), new HashMap<>());
        }
        assertFalse(c.live());
        assertNotNull(c.getFadedOn());
        assertEquals((int) Math.round(Hype.START_CONFIDENCE / Hype.FADE), weeks, "faded in confidence/FADE weeks");
        assertFalse(c.isSettled());
    }

    @Test
    void aClaimIsSettledAtTwentyFour() {
        SaveGame g = world(false);
        Club club = g.getAllClubs().get(0);
        Player p = club.getPlayers().get(0);
        HypeClaim c = staffClaim(g, club, p);
        p.getPerson().setBirthDate(LocalDateTime.of(1865, 1, 1, 0, 0)); // 24 by the next Monday
        Hype.settleAndFade(g, MONDAY.plusWeeks(1), RandomSource.seeded(1L), java.util.Map.of(p.getId(), p),
                java.util.Map.of(p.getId(), club), new HashMap<>());
        assertTrue(c.isSettled());
        assertFalse(c.live());
        assertNotNull(c.getLivedUp());
        assertFalse(c.getLivedUp(), "his R (about 0.2) never reached the star's peak 0.75");
    }

    @Test
    void aManWhoLeftTheGameEndsTheTalk() {
        SaveGame g = world(false);
        Club club = g.getAllClubs().get(0);
        Player p = club.getPlayers().get(0);
        HypeClaim c = staffClaim(g, club, p);
        Hype.settleAndFade(g, MONDAY.plusWeeks(1), RandomSource.seeded(1L), java.util.Map.of(),
                java.util.Map.of(), new HashMap<>());
        assertNotNull(c.getFadedOn());
    }

    private static HypeClaim staffClaim(SaveGame g, Club club, Player p) {
        Hype.Voice v = Hype.staff(g, club, HypeClaim.BY_OWN, RandomSource.seeded(1L)).get(0);
        HypeClaim c = new HypeClaim();
        c.setSubject(p.getId());
        c.setKind(HypeClaim.NEXT);
        c.setComparedTo("A:star-1860");
        c.setComparedLabel("Nick Star");
        c.setBy(v.key());
        c.setByKind(HypeClaim.BY_OWN);
        c.setClubId(club.getId());
        c.setDate(MONDAY);
        c.setSeason(1889);
        c.setSize(0.75);
        c.setLo(0.7);
        c.setHi(0.8);
        c.setConfidence(Hype.START_CONFIDENCE);
        g.getHypeClaims().add(c);
        return c;
    }

    // ------------------------------------------------------------------------------------------- D31, determinism

    @Test
    void thePlayersClubAndAnAiClubGoThroughTheSameCall() {
        SaveGame withPlayer = world(true);
        SaveGame allAi = world(false);
        assertNotNull(withPlayer.getCurrentClub());
        assertNull(allAi.getCurrentClub());
        mondays(withPlayer, 30, 11L);
        mondays(allAi, 30, 11L);
        assertFalse(allAi.getHypeClaims().isEmpty());
        assertEquals(allAi.getHypeClaims(), withPlayer.getHypeClaims(), "no special case for the player's club");
        Set<Long> clubsTalking = new HashSet<>();
        for (HypeClaim c : allAi.getHypeClaims()) {
            if (HypeClaim.BY_OWN.equals(c.getByKind())) {
                clubsTalking.add(c.getClubId());
            }
        }
        // an AI club reads a public or rival claim through its own judges (D31): narrower than a loose voice's word
        HypeClaim any = allAi.getHypeClaims().get(0);
        Range read = Hype.reading(allAi, allAi.getAllClubs().get(1), any, RandomSource.seeded(11L));
        assertTrue(read.seen());
        assertFalse(clubsTalking.isEmpty(), "own staff talk at an AI club too");
    }

    @Test
    void theSameSeedGivesTheSameClaims() {
        SaveGame a = world(false);
        SaveGame b = world(false);
        mondays(a, 30, 42L);
        mondays(b, 30, 42L);
        assertFalse(a.getHypeClaims().isEmpty());
        assertEquals(a.getHypeClaims(), b.getHypeClaims());
    }

    @Test
    void onlyMondaysTalk() {
        SaveGame g = world(false);
        RandomSource root = RandomSource.seeded(11L);
        for (int d = 1; d <= 6; d++) {
            for (int w = 0; w < 30; w++) {
                Hype.weekly(g, MONDAY.plusWeeks(w).plusDays(d).atStartOfDay(), root);
            }
        }
        assertTrue(g.getHypeClaims().isEmpty());
    }

    // ------------------------------------------------------------------------------------------- RG-7b

    @Test
    void hypeOffRaisesNothingAndOnIsUnchanged() {
        SaveGame on = world(false);
        mondays(on, 60, 21L);
        assertFalse(on.getHypeClaims().isEmpty(), "the default is On");
        SaveGame off = world(false);
        WorldOptions.recordHype(off, false);
        assertFalse(Hype.enabled(off));
        mondays(off, 60, 21L);
        assertTrue(off.getHypeClaims().isEmpty(), "Off: no claim raised");
        SaveGame same = world(false);
        WorldOptions.recordHype(same, true);
        mondays(same, 60, 21L);
        assertEquals(on.getHypeClaims(), same.getHypeClaims(), "On, recorded, is the unmarked default");
    }

    @Test
    void turningHypeOffFadesTheTalkAlreadyThere() {
        SaveGame g = world(false);
        RandomSource root = RandomSource.seeded(21L);
        int w = 0;
        while (w < 60 && g.getHypeClaims().stream().noneMatch(HypeClaim::live)) {
            Hype.weekly(g, MONDAY.plusWeeks(w++).atStartOfDay(), root);
        }
        assertTrue(g.getHypeClaims().stream().anyMatch(HypeClaim::live), "a claim is up");
        WorldOptions.recordHype(g, false);
        for (int k = 0; k < 20; k++) {
            Hype.weekly(g, MONDAY.plusWeeks(w + k).atStartOfDay(), root);
        }
        assertTrue(g.getHypeClaims().stream().noneMatch(HypeClaim::live), "every live claim has faded");
    }

    @Test
    void squadsLevelsSayNothingFullAndQuickDo() {
        // REGENS.md section 7: Full/Quick = everything; Squads = no hype; Scores/Names/Off simulate no men
        assertTrue(Hype.levelAllows(Detail.FULL));
        assertTrue(Hype.levelAllows(Detail.QUICK));
        assertFalse(Hype.levelAllows(Detail.SQUADS));
        assertFalse(Hype.levelAllows(Detail.SCORES));
        assertFalse(Hype.levelAllows(Detail.NAMES));
        assertFalse(Hype.levelAllows(Detail.OFF));
    }

    private static League league(SaveGame g, String dataId, int level, Club... clubs) {
        League l = new League();
        l.setId(g.getIdAllocator().nextId());
        l.setName(dataId);
        l.setDataId(dataId);
        l.setLevel(level);
        l.setLeagueClubs(new ArrayList<>());
        g.getMainAuthority().getLeagues().add(l);
        for (Club c : clubs) {
            Leagues.join(g, l, c);
        }
        return l;
    }

    /** RG-7b through the real club-to-league lookup: Full, Squads, Scores and Names levels, set as the game sets them */
    @Test
    void onlyAClubInAFullLeagueIsTalkedAboutAndAMoveIsCounted() {
        SaveGame g = world(false);
        g.setMainAuthority(new Authority());
        g.getMainAuthority().setLeagues(new ArrayList<>());
        List<Club> clubs = g.getAllClubs();
        Club full = clubs.get(0);
        Club squads = clubs.get(1);
        Club scores = club(3L, 103L, 15);
        Club names = club(4L, 104L, 15);
        clubs.add(scores);
        clubs.add(names);
        for (Club c : new Club[] { scores, names }) {
            for (Observers.Observer o : Observers.committee(c)) {
                Perception.watch(g, o.key(), c.getPlayers().get(0), 900f);
            }
        }
        league(g, "lg-full", 1, full);
        league(g, "lg-squads", 2, squads);
        league(g, "lg-scores", 3, scores);
        league(g, "lg-names", 4, names);
        WorldOptions.recordLeagueDetail(g, DetailPresets.TIERS, Map.of("lg-full", Detail.FULL,
                "lg-squads", Detail.SQUADS, "lg-scores", Detail.SCORES, "lg-names", Detail.NAMES));
        LocalDate day = MONDAY;
        assertEquals(1, Hype.young(g, full, day).size());
        assertTrue(Hype.young(g, squads, day).isEmpty(), "Squads: no hype");
        assertTrue(Hype.young(g, scores, day).isEmpty(), "Scores: no men talked about");
        assertTrue(Hype.young(g, names, day).isEmpty(), "Names: no men talked about");

        mondays(g, 80, 5L);
        Set<Long> subjects = new HashSet<>();
        for (HypeClaim c : g.getHypeClaims()) {
            subjects.add(c.getSubject());
        }
        assertFalse(subjects.isEmpty(), "the Full club's man is talked about");
        assertEquals(Set.of(101L), subjects, "claims only for the man at the Full club");

        // a man moved from the Squads club to the Full club is counted again
        Player moved = squads.getPlayers().remove(0);
        full.getPlayers().add(moved);
        assertEquals(2, Hype.young(g, full, day).size());
        assertTrue(Hype.young(g, squads, day).isEmpty());
    }
}
