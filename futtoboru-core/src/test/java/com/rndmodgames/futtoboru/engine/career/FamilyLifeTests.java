package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Family;
import com.rndmodgames.futtoboru.data.Kin;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.NameSex;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** SUCC-05 (D83): the marriage letter is the player's choice; children keep the data's spacing and cap; save 14. */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class FamilyLifeTests extends BaseTest {

    private static SaveGame bachelorGame(LocalDate born, LocalDate today) {
        Person man = new Person();
        man.setId(4242L);
        man.setName("Tom");
        man.setLastname("Watson");
        man.setBirthDate(born.atStartOfDay());
        SaveGame game = new SaveGame();
        game.setSeed(1888L);
        game.setOwner(man);
        game.setGameDate(today.atStartOfDay());
        return game;
    }

    private static List<Message> run(SaveGame game, LocalDate from, LocalDate to) {
        List<Message> out = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            game.setGameDate(d.atStartOfDay());
            int before = game.getAllMessages().size();
            FamilyLife.daily(game, d.atStartOfDay(), null);
            out.addAll(game.getAllMessages().subList(before, game.getAllMessages().size()));
        }
        return out;
    }

    private static Message only(List<Message> letters, String type) {
        Message found = null;
        for (Message m : letters) {
            if (type.equals(m.getMessageType())) {
                assertNull(found, "one letter of " + type);
                found = m;
            }
        }
        return found;
    }

    @Test
    void marriageComesOnlyWhenThePlayerAccepts() {
        SaveGame game = bachelorGame(LocalDate.of(1860, 3, 1), LocalDate.of(1888, 4, 1));
        Person man = game.getOwner();
        // a year with no answer: one letter, it lapses to "not yet", he is not married
        Message first = only(run(game, LocalDate.of(1888, 4, 1), LocalDate.of(1889, 2, 28)), FamilyLife.MSG_MARRIAGE);
        assertNotNull(first);
        assertTrue(first.getNeedsReply());
        assertTrue(first.getPlainTextMessage().contains("Why:"), "a why line");
        assertFalse(man.getFamily().isMarried());
        assertEquals(FamilyLife.NOT_YET, man.getFamily().getMarriageAnswer());
        assertFalse(FamilyLife.answer(game, first, FamilyLife.MARRY), "a lapsed letter takes no answer");
        assertFalse(man.getFamily().isMarried());
        // next year's letter, after his birthday; the player says yes
        Message second = only(run(game, LocalDate.of(1889, 3, 1), LocalDate.of(1889, 3, 1)), FamilyLife.MSG_MARRIAGE);
        assertNotNull(second);
        String bride = man.getFamily().getProposed().fullName();
        assertFalse(man.getFamily().isMarried(), "a letter alone marries no one");
        assertTrue(FamilyLife.answer(game, second, FamilyLife.MARRY));
        assertTrue(man.getFamily().isMarried());
        assertEquals(bride, man.getFamily().getSpouse().fullName());
        assertEquals(NameSex.FEMALE, man.getFamily().getSpouse().getSex());
        assertEquals(LocalDate.of(1889, 3, 1), man.getFamily().getMarriedOn());
        assertTrue(FamilyLife.answered(game, second));
        // no more marriage letters once married
        assertNull(only(run(game, LocalDate.of(1890, 3, 1), LocalDate.of(1890, 3, 2)), FamilyLife.MSG_MARRIAGE));
    }

    @Test
    void notForMeEndsTheLetters() {
        SaveGame game = bachelorGame(LocalDate.of(1860, 3, 1), LocalDate.of(1888, 4, 1));
        Message m = only(run(game, LocalDate.of(1888, 4, 1), LocalDate.of(1888, 4, 1)), FamilyLife.MSG_MARRIAGE);
        assertTrue(FamilyLife.answer(game, m, FamilyLife.NEVER));
        assertNull(only(run(game, LocalDate.of(1889, 1, 1), LocalDate.of(1891, 12, 31)), FamilyLife.MSG_MARRIAGE));
        assertFalse(game.getOwner().getFamily().isMarried());
    }

    @Test
    void childrenKeepTheDataSpacingAndCap() {
        SaveGame game = bachelorGame(LocalDate.of(1860, 3, 1), LocalDate.of(1888, 4, 1));
        String country = FamilyLife.countryOf(game);
        Message m = only(run(game, LocalDate.of(1888, 4, 1), LocalDate.of(1888, 4, 1)), FamilyLife.MSG_MARRIAGE);
        assertTrue(FamilyLife.answer(game, m, FamilyLife.MARRY));
        List<Message> letters = run(game, LocalDate.of(1888, 4, 2), LocalDate.of(1912, 12, 31));
        Family f = game.getOwner().getFamily();
        int cap = FamilyRules.childCap(country, 1890);
        int min = FamilyRules.childSpacingMin(country, 1890) * 12;
        int max = FamilyRules.childSpacingMax(country, 1890) * 12;
        assertFalse(f.getChildren().isEmpty());
        assertTrue(f.getChildren().size() <= cap, f.getChildren().size() + " > cap " + cap);
        LocalDate prev = f.getMarriedOn();
        for (Kin child : f.getChildren()) {
            long gap = ChronoUnit.MONTHS.between(prev, child.getBirthDate());
            assertTrue(gap >= min && gap <= max, "gap " + gap + " months outside " + min + ".." + max);
            assertTrue(f.getSpouse().ageOn(child.getBirthDate()) <= FamilyRules.motherAgeMax(country, 1890));
            assertEquals(Kin.CHILD, child.getRelation());
            assertEquals("Watson", child.getLastname());
            assertFalse(child.getName().isEmpty());
            prev = child.getBirthDate();
        }
        int births = 0;
        for (Message l : letters) {
            births += FamilyLife.MSG_BIRTH.equals(l.getMessageType()) ? 1 : 0;
        }
        assertEquals(f.getChildren().size(), births, "a letter for each child");
        // seeded: the same game gives the same children
        SaveGame again = bachelorGame(LocalDate.of(1860, 3, 1), LocalDate.of(1888, 4, 1));
        FamilyLife.answer(again, only(run(again, LocalDate.of(1888, 4, 1), LocalDate.of(1888, 4, 1)),
                FamilyLife.MSG_MARRIAGE), FamilyLife.MARRY);
        run(again, LocalDate.of(1888, 4, 2), LocalDate.of(1912, 12, 31));
        assertEquals(names(f.getChildren()), names(again.getOwner().getFamily().getChildren()));
    }

    @Test
    void aVersion13SaveLoadsWithAFamilyAndACurrentSaveIsLeftAlone() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        game.getOwner().setBirthDate(LocalDateTime.of(1850, 6, 1, 0, 0)); // 37 or 38: of marriage age
        String current = SaveCodec.encode(game, "SUCC-05", LocalDateTime.of(2000, 1, 1, 0, 0));
        String v13 = current.replaceFirst("\"saveVersion\"\\s*:\\s*" + SaveCodec.SAVE_VERSION, "\"saveVersion\": 13");
        LoadResult old = SaveCodec.decode(v13);
        assertTrue(old.isLoaded(), old.toString());
        Family f = old.getGame().getOwner().getFamily();
        assertNotNull(f, "the owner gets a family");
        assertTrue(f.isSiblingsDrawn());
        assertTrue(f.isMarried());
        assertEquals(FamilyLife.MARRY, f.getMarriageAnswer());
        String country = FamilyLife.countryOf(old.getGame());
        assertTrue(f.getChildren().size() <= FamilyRules.childCap(country, 1888));
        for (Kin k : f.getChildren()) {
            assertFalse(k.getBirthDate().isAfter(old.getGame().getGameDate().toLocalDate()));
        }
        // seeded: a second load of the same old save gives the same family; saved again it keeps it
        Family again = SaveCodec.decode(v13).getGame().getOwner().getFamily();
        assertEquals(f.getSpouse().fullName(), again.getSpouse().fullName());
        assertEquals(names(f.getChildren()), names(again.getChildren()));
        String resaved = SaveCodec.encode(old.getGame(), "SUCC-05", LocalDateTime.of(2000, 1, 1, 0, 0));
        Family kept = SaveCodec.decode(resaved).getGame().getOwner().getFamily();
        assertEquals(f.getSpouse().fullName(), kept.getSpouse().fullName());
        assertEquals(f.getSpouse().getBirthDate(), kept.getSpouse().getBirthDate());
        assertEquals(names(f.getChildren()) + names(f.getSiblings()), names(kept.getChildren()) + names(kept.getSiblings()));
        // a current save is not backfilled
        assertNull(SaveCodec.decode(current).getGame().getOwner().getFamily());
    }

    @Test
    void anArgentineOwnersFamilyTakesArgentineNamesAndBothSurnames() {
        Person man = new Person();
        man.setId(77L);
        man.setName("Juan");
        man.setLastname("Pérez");
        man.setBirthDate(LocalDateTime.of(1930, 5, 10, 0, 0));
        LocalDate today = LocalDate.of(1965, 8, 1);
        RandomSource root = RandomSource.seeded(1965L);
        FamilyLife.drawSiblings(man, "argentina", today, root);
        FamilyLife.backfillMarriage(man, "argentina", today, root.fork("b"));
        Family f = man.getFamily();
        assertTrue(f.isMarried());
        assertTrue(f.getSiblings().size() <= FamilyRules.siblingsMax("argentina", 1930));

        DataRecord arg = pool("argentina");
        Set<String> women = names(arg, "female", "firstNames");
        Set<String> men = names(arg, "decades", "firstNames");
        Set<String> last = names(arg, "decades", "lastNames");
        assertTrue(women.contains(f.getSpouse().getName()), f.getSpouse().getName());
        assertTrue(last.contains(f.getSpouse().getLastname()), f.getSpouse().getLastname());
        assertFalse(f.getChildren().isEmpty());
        for (Kin k : f.getChildren()) {
            Set<String> pool = k.getSex() == NameSex.FEMALE ? women : men;
            assertTrue(pool.contains(k.getName()), k.getName());
            String mother = f.getSpouse().getLastname().split(" ")[0];
            assertEquals("Pérez " + mother, k.getLastname(), "both surnames in Argentina");
        }
        for (Kin s : f.getSiblings()) {
            assertTrue((s.getSex() == NameSex.FEMALE ? women : men).contains(s.getName()), s.getName());
            assertEquals("Pérez", s.getLastname());
            assertTrue(Math.abs(ChronoUnit.YEARS.between(man.getBirthDate().toLocalDate(), s.getBirthDate()))
                    <= FamilyRules.siblingAgeGap("argentina", 1930));
        }
    }

    private static String names(List<Kin> kin) {
        StringBuilder sb = new StringBuilder();
        for (Kin k : kin) {
            sb.append(k.fullName()).append('@').append(k.getBirthDate()).append(';');
        }
        return sb.toString();
    }

    private static DataRecord pool(String country) {
        GameData data = GameData.load(new GameData.ClasspathSource("gamedata"));
        for (DataRecord r : data.records("name_pool", null)) {
            if (country.equals(r.ref("country"))) {
                return r;
            }
        }
        throw new AssertionError("no pool " + country);
    }

    private static Set<String> names(DataRecord r, String list, String field) {
        Set<String> out = new HashSet<>();
        for (JsonValue d = r.raw(list).child; d != null; d = d.next) {
            for (JsonValue n = d.get(field).child; n != null; n = n.next) {
                out.add(n.name);
            }
        }
        return out;
    }

    @Test
    void aNewCareerManOfFiftyStartsWithAdultKinSoHeirsExist() {
        int withHeirs = 0;
        for (long seed = 1; seed <= 20; seed++) {
            LocalDate today = LocalDate.of(1965, 8, 1);
            SaveGame game = bachelorGame(LocalDate.of(1912, 3, 3), today);
            game.setSeed(seed);
            FamilyLife.atNewGame(game);
            Family f = game.getOwner().getFamily();
            assertTrue(f.isMarried(), "a man of 53 has his marriage behind him");
            if (!Heirs.kin(game.getOwner(), null, 1965, today.plusYears(15), RandomSource.seeded(seed)).isEmpty()) {
                withHeirs++;
            }
        }
        assertTrue(withHeirs > 0, "a career played to retirement can offer an heir");
        SaveGame young = bachelorGame(LocalDate.of(1945, 3, 3), LocalDate.of(1965, 8, 1));
        FamilyLife.atNewGame(young);
        assertFalse(young.getOwner().getFamily().isMarried(), "a man of 20 is not married by the builder");
    }
}
