package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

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
        String kind = cards.get(0).kind();
        assertTrue(Inheritance.isKind(kind));
        assertFalse(Inheritance.HEIR.equals(kind), "heirs wait for SUCC-15");

        SecretaryMove line = game.getSecretaryMoves().get(game.getSecretaryMoves().size() - 1);
        assertEquals(old.getId(), line.getSucceeded(), "the paper has its 'X follows Y' line");
        assertEquals(0, new SecretaryMoves(game, staff, null, root).movesInWeekOf(day), "a succession is not a move");
    }

    /** the player's choose() and the AI's nameAiSuccessor() both reach Inheritance.apply through one door */
    @Test
    void bothPathsGoThroughInheritanceApplyOnce() throws Exception {
        // a Windows checkout reads CRLF: the method ends are found on "\n    }\n"
        String src = Files.readString(Path.of("src/main/java/com/rndmodgames/futtoboru/engine/jobs/Succession.java"))
                .replace("\r\n", "\n");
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
