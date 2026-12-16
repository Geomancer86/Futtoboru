package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.SecretaryMove;
import com.rndmodgames.futtoboru.engine.career.Inheritance;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;

/**
 * SUCC-10 (D83, D31): an AI club whose top-post man retires, dies or hands over names a successor of a weighted kind
 * through the same {@link Inheritance#apply} the player's succession takes.
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class AiSuccessionTests extends JobGameTestBase {

    @Test
    void anAiClubsRetiredManagerIsFollowedByAWeightedKindWithInheritedSkills() {
        LocalDateTime day = game.getGameDate().withDayOfMonth(1);
        game.setGameDate(day);
        RandomSource root = Futtoboru.randomOf(application);
        Club seat = null;
        for (Club c : new java.util.LinkedHashSet<>(game.getAllClubs())) {
            if (c != game.getCurrentClub()) {
                seat = c;
                break;
            }
        }
        assertNotNull(seat);
        Person old = staff.appointCandidate(seat, manager, root.fork("seat"));
        Club club = game.getClubById(old.getCurrentClubId());
        Long post = old.getPrimaryProfession().getId();
        old.setBirthDate(day.minusYears(Succession.FORCED_AT + 2).minusDays(10));

        assertTrue(Succession.retireAi(game, old, day, root, staff));

        Long holder = club.getStaffId(post);
        assertNotNull(holder, "the post is not left vacant");
        assertFalse(holder.equals(old.getId()));
        Person man = game.getAllPersons().stream().filter(p -> holder.equals(p.getId())).findFirst().orElseThrow();
        assertNotSame(old, man);
        assertEquals(club.getId(), man.getCurrentClubId());
        assertEquals(old.getId(), man.getPredecessorId());
        assertEquals(man.getId(), old.getSuccessorId());
        assertFalse(man.getLanguages().isEmpty(), "languages came through Inheritance.apply");

        // the pick is the first card of the same weighted draw the player's committee gets
        RandomSource rng = root.fork("succession-ai-successor:" + old.getId() + ":" + day.getYear() + "-" + day.getMonthValue());
        List<SuccessionChoices.Choice> cards = SuccessionKinds.candidates(game, club, old, day, rng.fork("kinds"));
        assertFalse(cards.isEmpty());
        String kind = SuccessionKinds.aiPick(cards, com.rndmodgames.futtoboru.engine.country.CountryContext.of(club),
                com.rndmodgames.futtoboru.engine.committee.CommitteeManager.seasonOf(game, day), rng.fork("ai-pick")).kind();
        assertTrue(Inheritance.isKind(kind));


        SecretaryMove line = game.getSecretaryMoves().get(game.getSecretaryMoves().size() - 1);
        assertEquals(old.getId(), line.getSucceeded(), "the paper has its 'X follows Y' line");
        assertEquals(0, new SecretaryMoves(game, staff, null, root).movesInWeekOf(day), "a succession is not a move");
    }

    /** SUCC-15: an AI man's family is drawn by the data, kept, seeded, and the player's own family is not touched */
    @Test
    void anAiManagerGetsAFamilyByTheDataAndHisSonCanBeNamedHeir() {
        LocalDateTime day = game.getGameDate().withDayOfMonth(1);
        game.setGameDate(day);
        RandomSource root = Futtoboru.randomOf(application);
        Club club = null;
        for (Club c : new java.util.LinkedHashSet<>(game.getAllClubs())) {
            if (c != game.getCurrentClub()) {
                club = c;
                break;
            }
        }
        Person old = new Person();
        old.setId(987654L);
        old.setName("Archibald");
        old.setLastname("Tester");
        old.setBirthDate(day.minusYears(60));
        int ownerSiblings = game.getOwner().family().getSiblings().size();
        String country = com.rndmodgames.futtoboru.engine.country.CountryContext.of(club);

        com.rndmodgames.futtoboru.data.Family f = com.rndmodgames.futtoboru.engine.career.FamilyLife.ensureAi(game, old,
                country, day.toLocalDate());
        assertNotNull(f);
        assertTrue(f.isSiblingsDrawn());
        int kids = f.getChildren().size();
        assertSame(f, com.rndmodgames.futtoboru.engine.career.FamilyLife.ensureAi(game, old, country, day.toLocalDate()));
        assertEquals(kids, f.getChildren().size(), "drawn once");
        assertEquals(ownerSiblings, game.getOwner().family().getSiblings().size(), "the player's family is unchanged");

        f.getChildren().add(new com.rndmodgames.futtoboru.data.Kin(com.rndmodgames.futtoboru.data.Kin.CHILD, "Hugh",
                "Tester", day.toLocalDate().minusYears(30), com.rndmodgames.futtoboru.system.generators.NameSex.MALE));
        f.getSiblings().clear(); // no nephews: his son is the only heir kin
        List<SuccessionChoices.Choice> cards = SuccessionKinds.candidates(game, club, old, day, root.fork("c"));
        SuccessionChoices.Choice heir = cards.stream().filter(c -> Inheritance.HEIR.equals(c.kind())).findFirst().orElse(null);
        assertNotNull(heir, "his son is an heir card");
        boolean named = false;
        for (int i = 0; i < 300 && !named; i++) {
            SuccessionChoices.Choice pick = SuccessionKinds.aiPick(cards, country,
                    com.rndmodgames.futtoboru.engine.committee.CommitteeManager.seasonOf(game, day), root.fork("p" + i));
            named = Inheritance.HEIR.equals(pick.kind());
        }
        assertTrue(named, "the data's heir weight lets a son be named");
        assertTrue(cards.stream().anyMatch(c -> "family_son".equals(SuccessionKinds.heirRelationKey(c))), "his son is on the list");
    }

    /** the player's choose() and the AI's nameAiSuccessor() both reach Inheritance.apply through one door */
    @Test
    void bothPathsGoThroughInheritanceApplyOnce() throws Exception {
        String src = Files.readString(Path.of("src/main/java/com/rndmodgames/futtoboru/engine/jobs/Succession.java")).replace("\r\n", "\n");
        assertEquals(1, count(src, "Inheritance.apply("), "one call site in Succession");
        int ai = src.indexOf("static Person nameAiSuccessor(");
        int choose = src.indexOf("public static Person choose(SaveGame game, RandomSource root, Person man, String kind");
        int door = src.indexOf("static Inheritance.Preview applyInheritance(Person old, Person man, String kind, Inheritance.Rules rules)");
        assertTrue(ai > 0 && choose > 0 && door > 0);
        assertTrue(src.indexOf("Inheritance.apply(", door) > door, "the one call sits in the door");
        int aiEnd = src.indexOf("\n    }\n", ai), chooseEnd = src.indexOf("\n    }\n", choose);
        assertTrue(src.substring(ai, aiEnd).contains("applyInheritance("), "the AI path takes the door");
        assertTrue(src.substring(choose, chooseEnd).contains("applyInheritance("), "the player's path takes the door");
    }

    private static int count(String s, String what) {
        int n = 0;
        for (int i = s.indexOf(what); i >= 0; i = s.indexOf(what, i + 1)) {
            n++;
        }
        return n;
    }
}
