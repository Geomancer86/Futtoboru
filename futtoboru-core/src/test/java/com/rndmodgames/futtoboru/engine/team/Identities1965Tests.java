package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.ClubIdentities;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;

/**
 * TAC65-07 (D76, START_1965.md §5): identities are dated. The entry in force on the day is read; every 1965-66 top
 * division AI club (England and Scotland, as the season pack lists them) gets an era shape (a sourced 1965 entry, a
 * W-M holdover, or a seeded pick among the committee shapes); 1888 reads exactly as before.
 */
class Identities1965Tests {

    private static final LocalDateTime DAY_1965 = LocalDateTime.of(1965, 8, 21, 15, 0);
    private static final LocalDateTime DAY_1888 = LocalDateTime.of(1888, 9, 8, 15, 0);

    private static final String DATED = "{\"version\":1,\"clubs\":["
            + "{\"club\":\"a\",\"basis\":\"sourced\",\"shape\":\"TWO_THREE_FIVE\",\"settings\":{\"passing\":\"dribbling\"},"
            + "\"source\":{\"tag\":\"H\",\"ref\":\"r\"}},"
            + "{\"club\":\"a\",\"from\":\"1965-07-01\",\"basis\":\"sourced\",\"shape\":\"FOUR_TWO_FOUR\","
            + "\"settings\":{\"passing\":\"longShort\"},\"source\":{\"tag\":\"L\",\"ref\":\"r\"}},"
            + "{\"club\":\"b\",\"from\":\"1930-07-01\",\"basis\":\"sourced\",\"shape\":\"W_M\","
            + "\"settings\":{\"passing\":\"longShort\"},\"source\":{\"tag\":\"L\",\"ref\":\"r\"}}]}";

    @Test
    void theEntryInForceIsTheLatestOnOrBeforeTheDay() {
        ClubIdentities ids = ClubIdentities.parse(DATED);
        assertEquals(TeamShape.TWO_THREE_FIVE, ids.of("a").shape(), "undated: the first");
        assertEquals(TeamShape.TWO_THREE_FIVE, ids.of("a", DAY_1888).shape());
        assertEquals(TeamShape.TWO_THREE_FIVE, ids.of("a", LocalDateTime.of(1965, 6, 30, 0, 0)).shape());
        assertEquals(TeamShape.FOUR_TWO_FOUR, ids.of("a", LocalDateTime.of(1965, 7, 1, 0, 0)).shape());
        assertEquals(TeamShape.FOUR_TWO_FOUR, ids.of("a", DAY_1965).shape());
        assertEquals(TeamShape.TWO_THREE_FIVE, ids.of("a", null).shape(), "no day: the first");
        assertNull(ids.of("b", DAY_1888), "not yet in force: derived");
        assertEquals(TeamShape.W_M, ids.of("b", DAY_1965).shape());
        assertEquals(LocalDate.of(1965, 7, 1), ids.history("a").get(1).from());
        assertEquals(2, ids.all().size());
        assertTrue(ids.history("zz").isEmpty());
    }

    @Test
    void the1888IdentitiesAreUndatedAndReadAsBefore() {
        ClubIdentities ids = ClubIdentities.loadDefault();
        for (Map.Entry<String, ClubIdentities.Identity> e : ids.all().entrySet()) {
            ClubIdentities.Identity first = e.getValue();
            if (first.from() != null) { // a club first listed in 1965 (Liverpool): nothing in force in 1888
                assertFalse(first.from().isBefore(LocalDate.of(1958, 7, 1)), e.getKey());
                assertNull(ids.of(e.getKey(), DAY_1888), e.getKey());
                continue;
            }
            assertEquals(first, ids.of(e.getKey(), DAY_1888), e.getKey());
            if (first.sourced()) {
                assertFalse(first.shape().modern(), e.getKey());
            }
        }
        assertEquals("combination", ids.of("preston-north-end", DAY_1888).settings().get("passing"));
        assertEquals("longShort", ids.of("everton", DAY_1888).settings().get("passing"));
        assertEquals(TeamShape.TWO_THREE_FIVE, ids.of("everton", DAY_1888).shape());

        // an 1888 AI club still gets its 1888 identity
        Club everton = club(1, "everton", "england");
        Tactic identity = AiTactics.ensure(everton, DAY_1888, ids);
        assertEquals(ClubIdentities.SOURCED, everton.getIdentityBasis());
        assertEquals(TeamShape.TWO_THREE_FIVE, identity.getShape());
        assertEquals("hustle", identity.getStep("forwards"));
    }

    @Test
    void every1965TopDivisionAiClubHasAnEraShape() {
        ClubIdentities ids = ClubIdentities.loadDefault();
        JsonValue season = new JsonReader().parse(read("gamedata/season-1965-66/seasons/1965-66/season.json"));
        Map<String, String> divisions = Map.of("football-league-1965-66", "england", "scottish-league-1965-66",
                "scotland");
        int clubs = 0, sourced = 0, holdovers = 0;
        Set<TeamShape> seen = new HashSet<>();
        long id = 100;
        for (JsonValue e = season.get("editions").child; e != null; e = e.next) {
            String country = divisions.get(e.getString("id"));
            if (country == null) {
                continue;
            }
            List<TeamShape> era = TacticEra.committeeShapes(1965, country);
            for (JsonValue p = e.get("participants").child; p != null; p = p.next) {
                String dataId = p.isString() ? p.asString() : p.getString("club");
                Club club = club(id++, dataId, country);
                Tactic identity = AiTactics.ensure(club, DAY_1965, ids);
                TeamShape shape = identity.getShape();
                assertTrue(era.contains(shape) || shape == TeamShape.W_M, dataId + " " + shape.label());
                seen.add(shape);
                clubs++;
                if (ClubIdentities.SOURCED.equals(club.getIdentityBasis())) {
                    sourced++;
                }
                if (shape == TeamShape.W_M) {
                    holdovers++;
                }
                // match by match the committee plays an era shape too
                AiTactics.Choice choice = AiTactics.choose(null, club, null, DAY_1965, TeamSheets.available(club),
                        null, null);
                TeamShape played = choice.sheet().getShape();
                assertTrue(era.contains(played) || played == TeamShape.W_M, dataId + " plays " + played.label());
            }
        }
        assertEquals(40, clubs, "22 English and 18 Scottish clubs");
        assertTrue(sourced >= 15, "the known clubs keep their 1965 entry: " + sourced);
        assertTrue(holdovers >= 2 && holdovers <= 6, "a few W-M holdovers: " + holdovers);
        assertTrue(seen.contains(TeamShape.FOUR_TWO_FOUR) && seen.contains(TeamShape.FOUR_THREE_THREE), seen.toString());

        // a sourced 1965 entry is read; an 1888 2-3-5 with no 1965 entry is left to the committee
        Club celtic = club(900, "celtic", "scotland");
        assertEquals(TeamShape.FOUR_TWO_FOUR, AiTactics.ensure(celtic, DAY_1965, ids).getShape());
        Club preston = club(901, "preston-north-end", "england");
        Tactic p = AiTactics.ensure(preston, DAY_1965, ids);
        assertEquals(ClubIdentities.DERIVED, preston.getIdentityBasis());
        assertTrue(TacticEra.committeeShapes(1965, "england").contains(p.getShape()), p.getShape().label());
    }

    @Test
    void anUnknownClubsEraShapeIsSeededAndDeterministic() {
        List<TeamShape> era = TacticEra.committeeShapes(1965, "england");
        Set<TeamShape> drawn = new HashSet<>();
        for (int i = 0; i < 40; i++) {
            Club a = club(2000 + i, "unknown-" + i, "england");
            Club b = club(3000 + i, "unknown-" + i, "england");
            TeamShape sa = AiTactics.eraShape(a, 1965, "england");
            assertEquals(sa, AiTactics.eraShape(b, 1965, "england"), "same club and season, same shape");
            assertTrue(era.contains(sa));
            drawn.add(sa);
            Club fresh = club(4000 + i, "unknown-" + i, "england");
            assertEquals(sa, AiTactics.ensure(fresh, DAY_1965, null).getShape());
        }
        assertEquals(new HashSet<>(era), drawn, "every era shape is drawn by some club");
    }

    // ---------------------------------------------------------------------------------------------- helpers

    /** A club with a full 1925-style squad (half-backs, inside forwards) and a few reserves. */
    private static Club club(long id, String dataId, String country) {
        Club club = new Club("Club " + id);
        club.setId(id);
        club.setDataId(dataId);
        Country c = new Country();
        c.setDataId(country);
        club.setCountry(c);
        Position[] first = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.HALF_BACK,
                Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
                Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING, Position.GOALKEEPER,
                Position.FULL_BACK, Position.HALF_BACK, Position.CENTRE_FORWARD };
        for (int i = 0; i < first.length; i++) {
            club.getPlayers().add(TeamSheetTests.player(id * 100 + i, first[i], i < 11 ? 12f : 10f));
        }
        return club;
    }

    private static String read(String path) {
        try (InputStream in = Identities1965Tests.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
