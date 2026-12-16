package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.career.Inheritance;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** SUCC-03 (D83): the successor kinds offer 3 to 5 men by country and date, real men first, seeded and repeatable. */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class SuccessionKindsTests extends JobGameTestBase {

    private static final Set<String> KINDS = Set.of(Inheritance.PROTEGE, Inheritance.EX_PLAYER, Inheritance.LOCAL,
            Inheritance.STRANGER);

    private List<SuccessionChoices.Choice> offer(Club club, LocalDateTime day, RandomSource root) {
        return SuccessionKinds.candidates(game, club, owner, day, root);
    }

    private Person retiredOf(Club club, int age, LocalDateTime day) {
        Person p = new Person();
        p.setName("Old");
        p.setLastname("Player");
        p.setBirthDate(day.minusYears(age));
        p.setRetiredSeason(1888);
        p.setPreviousClubId(club.getId());
        p.setReputation(40);
        game.assignId(p);
        game.getAllPersons().add(p);
        return p;
    }

    private Person outOfWork(int age, LocalDateTime day) {
        Person p = new Person();
        p.setName("Free");
        p.setLastname("Secretary");
        p.setBirthDate(day.minusYears(age));
        p.setReputation(80);
        p.setPrimaryProfession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY));
        game.assignId(p);
        game.getAllPersons().add(p);
        return p;
    }

    private void check(List<SuccessionChoices.Choice> cards) {
        assertTrue(cards.size() >= SuccessionKinds.MIN_MEN && cards.size() <= SuccessionKinds.MAX_MEN, "3-5 men: " + cards.size());
        Set<String> kinds = new HashSet<>();
        for (SuccessionChoices.Choice c : cards) {
            assertTrue(KINDS.contains(c.kind()), "kind " + c.kind());
            assertNotNull(c.man());
            assertFalse(c.why(game).isBlank());
            assertTrue(c.title(game).contains(c.man().getLastname()));
            kinds.add(c.kind());
        }
        assertTrue(kinds.size() >= 2, "more than one kind: " + kinds);
    }

    @Test
    void anEnglishClubOf1890AndAnArgentineClubOf1965EachOfferThreeToFiveMen() {
        RandomSource root = Futtoboru.randomOf(application);
        Club club = game.getCurrentClub();
        LocalDateTime d1890 = LocalDateTime.of(1890, 9, 1, 0, 0);
        game.setGameDate(d1890);
        retiredOf(club, 40, d1890);
        check(offer(club, d1890, root));

        assertNotNull(CountryContext.country("argentina"));
        club.setCountry(CountryContext.country("argentina"));
        LocalDateTime d1965 = LocalDateTime.of(1965, 9, 1, 0, 0);
        game.setGameDate(d1965);
        retiredOf(club, 38, d1965);
        check(offer(club, d1965, root));
    }

    @Test
    void theStrangerListPrefersARealOutOfWorkMan() {
        RandomSource root = Futtoboru.randomOf(application);
        Club club = game.getCurrentClub();
        LocalDateTime day = LocalDateTime.of(1890, 9, 1, 0, 0);
        game.setGameDate(day);
        Person real = outOfWork(40, day);
        int strangers = 0;
        for (int i = 0; i < 20; i++) {
            boolean first = true;
            for (SuccessionChoices.Choice c : offer(club, day, root.fork("seed" + i))) {
                if (Inheritance.STRANGER.equals(c.kind())) {
                    strangers++;
                    if (first) {
                        assertNotNull(c.man().getId(), "the first stranger is a real man out of work");
                        assertTrue(game.getAllPersons().contains(c.man()));
                    }
                    first = false;
                }
            }
        }
        assertTrue(strangers > 0, "strangers are offered");
        game.getAllPersons().removeIf(p -> p.getCurrentClubId() == null && p != owner && p.getPrimaryProfession() != null
                && (p.getPrimaryProfession().is(Profession.SECRETARY) || p.getPrimaryProfession().is(Profession.MANAGER)));
        boolean generated = false;
        for (SuccessionChoices.Choice c : offer(club, day, root)) {
            if (Inheritance.STRANGER.equals(c.kind())) {
                assertNull(c.man().getId(), "generated fill is not in the world");
                generated = true;
            }
        }
        assertTrue(generated || offer(club, day, root.fork("again")).size() >= 3);
    }

    @Test
    void theDrawsAreSeededAndRepeatable() {
        RandomSource root = Futtoboru.randomOf(application);
        Club club = game.getCurrentClub();
        LocalDateTime day = LocalDateTime.of(1890, 9, 1, 0, 0);
        game.setGameDate(day);
        retiredOf(club, 41, day);
        List<String> a = describe(offer(club, day, root));
        List<String> b = describe(offer(club, day, root));
        assertEquals(a, b);
        assertFalse(a.isEmpty());
        boolean differs = false;
        for (int i = 0; i < 10 && !differs; i++) {
            differs = !a.equals(describe(offer(club, day, root.fork("other" + i))));
        }
        assertTrue(differs, "another seed gives another list");
    }

    @Test
    void takingARealManDoesNotDuplicateHimInTheWorld() {
        RandomSource root = Futtoboru.randomOf(application);
        owner.setBirthDate(game.getGameDate().minusYears(Succession.FORCED_AT + 1));
        Succession.monthly(game, root, staff);
        assertNotNull(game.getSuccession());
        Person real = outOfWork(40, game.getGameDate());
        SuccessionChoices.Choice pick = null;
        RandomSource used = root;
        for (int i = 0; i < 30 && pick == null; i++) {
            used = root.fork("try" + i);
            for (SuccessionChoices.Choice c : new SuccessionKinds().choices(game, used)) {
                if (c.man() == real) {
                    pick = c;
                }
            }
        }
        assertNotNull(pick, "the real man out of work is offered");
        assertSame(real, pick.take(game, used, null));
        assertSame(real, game.getOwner());
        assertEquals(1, game.getAllPersons().stream().filter(p -> p == real).count());
    }

    private List<String> describe(List<SuccessionChoices.Choice> cards) {
        List<String> out = new ArrayList<>();
        for (SuccessionChoices.Choice c : cards) {
            out.add(c.kind() + ":" + c.man().getName() + " " + c.man().getLastname() + ":" + c.man().getBirthDate());
        }
        return out;
    }

    @Test
    void anOverAgeCommitteeManNeverBecomesALocalCard() {
        Club club = game.getCurrentClub();
        LocalDateTime day = LocalDateTime.of(1965, 9, 1, 0, 0);
        game.setGameDate(day);
        com.rndmodgames.futtoboru.data.CommitteeMember old = new com.rndmodgames.futtoboru.data.CommitteeMember();
        old.setName("Ezra");
        old.setLastname("Cooper");
        old.setBirthYear(1900); // 65
        club.getCommittee().getMembers().add(old);
        for (int i = 0; i < 60; i++) {
            for (SuccessionChoices.Choice c : offer(club, day, RandomSource.seeded(i))) {
                if (Inheritance.LOCAL.equals(c.kind())) {
                    assertFalse("Cooper".equals(c.man().getLastname()), "a 65-year-old committee man is not a local card");
                    int age = day.getYear() - c.man().getBirthDate().getYear();
                    assertTrue(age <= SuccessionKinds.LOCAL_MAX_AGE, "local age " + age);
                }
            }
        }
    }
}
