package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * SAME-MAN-B (D108): {@code core/people/same_man_links.json} folds a man's per-club-season records onto his kept one
 * when their packs are loaded: Irusta of San Lorenzo (1965 pack and 1967 pack) is one person with one number; a link
 * whose ids stand in one squad, or whose kept man no pack holds, is an error and not applied; an old save that holds
 * the dropped record binds to the kept man.
 */
@Tag("slow")
class SameManLinksTests {

    private static final String KEPT = "agustin-enrique-irusta-1942";
    private static final String DROPPED = "agustin-enrique-irusta-san-lorenzo-de-almagro-1967";
    /** the shortened print of the 1967 line-ups, already an alias of the dropped id in season-1967/aliases.json */
    private static final String PRINTED = "agustin-irusta-san-lorenzo-de-almagro-1967";

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void irustaOf1965And1967IsOnePerson() {
        GameData data = GameData.loadDefault();

        assertFalse(data.getReport().hasErrors(), data.getReport().errorsText());
        assertEquals(KEPT, data.resolve(GameData.PERSON, DROPPED));
        assertEquals(KEPT, data.resolve(GameData.PERSON, PRINTED), "an older alias follows the link too");
        assertSame(data.get(GameData.PERSON, KEPT), data.get(GameData.PERSON, DROPPED));
        assertEquals("1942-07-19", data.get(GameData.PERSON, DROPPED).str("born"), "the kept man's sourced birth");
        assertEquals(Long.valueOf(212335), data.numberOf(GameData.PERSON, KEPT), "the kept man keeps his number");
        assertEquals(data.numberOf(GameData.PERSON, KEPT), data.numberOf(GameData.PERSON, DROPPED));
        assertTrue(data.all(GameData.PERSON).stream().noneMatch(r -> DROPPED.equals(r.id())), "one record, not two");
        assertEquals(List.of("san-lorenzo-de-almagro"), data.squadClubsOf(KEPT, "1967"), "his 1967 club");
        assertEquals(List.of("san-lorenzo-de-almagro"), data.squadClubsOf(KEPT, "1965"), "his 1965 club");
    }

    @Test
    void twoIdsInOneSquadAreTwoMenAndTheLinkFails() {
        GameData shipped = GameData.loadDefault();
        List<String> sanLorenzo = shipped.records("squad", "1967").stream()
                .filter(sq -> "san-lorenzo-de-almagro".equals(sq.ref("club"))).findFirst().orElseThrow().refs("players");
        assertTrue(sanLorenzo.contains(KEPT), "the kept man stands in the 1967 squad");
        String other = sanLorenzo.stream().filter(p -> !p.equals(KEPT) && p.endsWith("-1967")).findFirst().orElseThrow();

        // the 1967 Irusta record and a team-mate of the same squad: two men, whatever the reads say
        GameData data = withLinks("{\"id\": \"same-man-bad\", \"people\": [\"" + DROPPED + "\", \"" + other + "\"],"
                + " \"basis\": \"two-reads\", \"confidence\": \"low\", \"note\": \"test\", \"evidence\": ["
                + "{\"source\": \"a\", \"prints\": \"p\", \"printsTie\": false},"
                + " {\"source\": \"b\", \"prints\": \"p\", \"printsTie\": false}]}");

        assertTrue(data.getReport().errorsText().contains("same-man-bad`: two of its ids stand in one squad"),
                data.getReport().errorsText());
        assertEquals(other, data.resolve(GameData.PERSON, other), "the bad link is not applied");
        List<String> without = data.records("squad", "1967").stream()
                .filter(sq -> "san-lorenzo-de-almagro".equals(sq.ref("club"))).findFirst().orElseThrow().refs("players");
        assertTrue(without.contains(DROPPED), "without the Irusta link his 1967 record stands apart");
        assertEquals(sanLorenzo.size(), without.size(), "the link moves no man in or out of the squad");
    }

    @Test
    void aKeptManNoPackHoldsIsAnErrorAndAnInferredLinkIsRefused() {
        GameData data = withLinks("{\"id\": \"same-man-nobody\", \"people\": [\"nobody-1900\", \"" + DROPPED + "\"],"
                + " \"basis\": \"two-reads\", \"confidence\": \"low\", \"note\": \"test\", \"evidence\": ["
                + "{\"source\": \"a\", \"prints\": \"p\", \"printsTie\": false},"
                + " {\"source\": \"b\", \"prints\": \"p\", \"printsTie\": false}]},"
                + "{\"id\": \"same-man-guess\", \"people\": [\"" + KEPT + "\", \"" + DROPPED + "\"],"
                + " \"basis\": \"two-reads\", \"confidence\": \"low\", \"note\": \"test\", \"evidence\": ["
                + "{\"source\": \"a\", \"prints\": \"p\", \"printsTie\": false}]}");

        String errors = data.getReport().errorsText();
        assertTrue(errors.contains("kept person `nobody-1900` is in no loaded pack"), errors);
        assertTrue(errors.contains("same-man-guess`: needs a printed tie or two reads"), errors);
        assertEquals(DROPPED, data.resolve(GameData.PERSON, DROPPED), "neither link applies");
    }

    @Test
    void anOldSaveHoldingTheDroppedRecordBindsToTheKeptMan() {
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(1967L));
        DatabaseLoader db = DatabaseLoader.getInstance();
        Person fresh = db.getPersonByDataId(KEPT);
        assertNotNull(fresh);
        assertSame(fresh, db.getPersonByDataId(DROPPED), "the database holds him once");

        // a save written before SAME-MAN-B: his 1967 record under its own number (713826, season-1967/ids.json)
        Person saved = new Person();
        saved.setId(713826L);
        saved.setDataId(DROPPED);
        saved.setName("Agustín Enrique");
        saved.setLastname("Irusta");
        db.bindGame(List.of(), List.of(saved), List.of(), null);

        assertSame(saved, db.getPersonByDataId(DROPPED));
        assertSame(saved, db.getPersonByDataId(KEPT), "the saved man is the kept man, not a stranger beside him");
        assertNull(db.getPersons().stream().filter(p -> p == fresh).findFirst().orElse(null), "no second Irusta");
    }

    /** SAME-MAN-24-APPLY: a 1967 start looks Savoy up by the 1967 id: the kept man (the 1865 stub is in no pack, its id is ignored). */
    @Test
    void savoyOfTheNewRowsResolvesFrom1967AndTheIntercontinentalStub() {
        GameData data = GameData.loadDefault();
        assertFalse(data.getReport().hasErrors(), data.getReport().errorsText());
        String kept = "raul-savoy-1940";
        String joined = "raul-armando-savoy-club-atletico-independiente-1967";
        assertEquals(kept, data.resolve(GameData.PERSON, joined), joined);
        assertSame(data.get(GameData.PERSON, kept), data.get(GameData.PERSON, joined));
        assertEquals("1940-11-11", data.get(GameData.PERSON, kept).str("born"));
        assertEquals(List.of("club-atletico-independiente"), data.squadClubsOf(kept, "1967"), "his 1967 club");
    }

    /** The shipped data with the same-man file holding only these links. */
    private static GameData withLinks(String links) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        String file = "{\"version\": 1, \"rule\": \"D108\", \"links\": [" + links + "]}";
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                if (path.equals("season-1967/" + GameData.SAME_MAN_FILE)) { // NATARG-10's links: not in this test
                    return "{\"version\": 1, \"rule\": \"D108\", \"links\": []}";
                }
                return path.equals("core/" + GameData.SAME_MAN_FILE) ? file : base.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
    }
}
