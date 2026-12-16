package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeTrades;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.officials.Official;
import com.rndmodgames.futtoboru.engine.officials.OfficialsPool;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-ARGREV-01 (ARGREV-01, ARGREV-12): an Argentine club's generated people carry Argentine names and trades, its
 * referees are the men of their era, and the player's club starts with staff like an AI club's; England keeps its own.
 */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class FixArgrev01Tests extends BaseTest {

    static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void bocaCommitteeHasArgentineNamesAndTrades() {
        Club boca = run.game.getCurrentClub();
        assertNotNull(boca.getCommittee());
        Country england = DatabaseLoader.getInstance().getCountryByDataId("england");
        Set<String> english = new HashSet<>(DatabaseLoader.getInstance().getLastNames(england));
        Set<String> trades = new HashSet<>(CommitteeTrades.tradesOf("argentina", run.game.getGameDate().getYear()));
        assertFalse(trades.isEmpty(), "Argentina has dated trades in data");
        try {
            LanguageModLoader.useCountry("argentina");
            for (CommitteeMember m : boca.getCommittee().getMembers()) {
                assertFalse(english.contains(m.getLastname()), "an English surname: " + m.getFullName());
                assertTrue(trades.contains(m.getOccupation()), "an English trade: " + m.getOccupation());
                String label = LanguageModLoader.getValue(Committee.occupationKey(m.getOccupation()));
                assertFalse(label.startsWith("committee_occupation_"), "no label for " + m.getOccupation());
                assertFalse(Set.of("Shopkeeper", "Clergyman", "Colliery agent", "Solicitor", "Mill owner", "Publican")
                        .contains(label), label);
            }
        } finally {
            LanguageModLoader.useCountry(null);
        }
    }

    @Test
    void generatedStaffOfAnArgentineClubHaveArgentineNames() {
        Club boca = run.game.getCurrentClub();
        Country england = DatabaseLoader.getInstance().getCountryByDataId("england");
        Set<String> english = new HashSet<>(DatabaseLoader.getInstance().getLastNames(england));
        int seen = 0;
        for (String post : StaffPosts.offeredPosts(run.game, boca)) {
            Person man = StaffPosts.holderOf(run.game, boca, post);
            assertNotNull(man, "the player's club starts with a " + post);
            assertFalse(english.contains(man.getLastname()), post + ": " + man.getName() + " " + man.getLastname());
            assertEquals("argentina", man.getCountry().getDataId());
            seen++;
        }
        assertTrue(seen >= 1, "1965 offers coaching posts: " + seen);
        Person trainer = StaffPosts.holderOf(run.game, boca, "trainer");
        assertNotNull(trainer, "a trainer on day one");
        assertFalse(english.contains(trainer.getLastname()), trainer.getName() + " " + trainer.getLastname());
    }

    @Test
    void refereesOfThe1960sAreNotTheBritishCommunityOfThe1890s() {
        OfficialsPool ar = OfficialsPool.forCountry("argentina");
        for (Official o : ar.onYear(1965).referees()) {
            assertTrue(o.id().contains("1960") || o.id().contains("-1965"), o.id());
        }
        for (Official o : ar.onYear(1965).umpires()) {
            assertTrue(o.id().contains("1960") || o.id().contains("-1965"), o.id());
        }
        for (Official o : ar.onYear(1895).referees()) {
            assertFalse(o.id().contains("1960") || o.id().contains("-1965"), o.id());
        }
        assertTrue(ar.onYear(1965).referees().size() >= 5);
    }

    @Test
    void anArgentineLandlordIsSrAndAnEnglishOneStaysMr() {
        com.rndmodgames.futtoboru.data.GroundLease lease = new com.rndmodgames.futtoboru.data.GroundLease();
        lease.setLandlordKind(com.rndmodgames.futtoboru.data.GroundLease.BREWER);
        lease.setLandlordName("Ashworth");
        try {
            LanguageModLoader.useCountry("argentina");
            String text = com.rndmodgames.futtoboru.engine.grounds.GroundLeases.landlordText(lease);
            assertFalse(text.contains("Mr"), text);
            assertTrue(text.startsWith("Sr. Ashworth"), text);
            assertEquals("Sr.", LanguageModLoader.getValue("form_of_address_title"));
            LanguageModLoader.useCountry("england");
            assertTrue(com.rndmodgames.futtoboru.engine.grounds.GroundLeases.landlordText(lease).startsWith("Mr Ashworth"));
            assertEquals("Mr", LanguageModLoader.getValue("form_of_address_title"));
        } finally {
            LanguageModLoader.useCountry(null);
        }
    }

    @Test
    void englandKeepsItsOwnNamesAndTrades() {
        assertTrue(CommitteeTrades.tradesOf("england", 1888).isEmpty(), "England keeps the built-in trades");
        Country england = DatabaseLoader.getInstance().getCountryByDataId("england");
        String[] flat = NameGenerator.generateName(england, RandomSource.seeded(7L));
        String[] viaClub = NameGenerator.generateForCountry(england, 1838, RandomSource.seeded(7L));
        assertArrayEquals(flat, viaClub);
        assertEquals("committee_occupation_mill_owner", Committee.occupationKey("mill_owner"));
    }
}
