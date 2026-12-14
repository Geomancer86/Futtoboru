package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.BoardBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.AiLeanings;
import com.rndmodgames.futtoboru.engine.tactics.ClubIdentities;

/**
 * TAC66-16 (D84 Q-6): the AI picks modern instructions by sourced identity first, then manager trait; roles only where
 * skills fit; a named marker on the danger man; 1888-era sheets untouched.
 */
class AiModernTests {

    private static final LocalDateTime D1968 = LocalDateTime.of(1968, 3, 10, 15, 0);
    private static final LocalDateTime D1966 = LocalDateTime.of(1966, 3, 10, 15, 0);
    private static final LocalDateTime D1967 = LocalDateTime.of(1967, 10, 10, 15, 0);
    private static final LocalDateTime D1971 = LocalDateTime.of(1971, 3, 10, 15, 0);
    private static final LocalDateTime D1890 = LocalDateTime.of(1890, 10, 4, 15, 0);

    private static Tactic played(Club club, Club opponent, LocalDateTime day) {
        AiTactics.ensure(club, day, ClubIdentities.loadDefault());
        AiTactics.Choice c = AiTactics.choose(null, club, opponent, day, TeamSheets.available(club), null, null);
        assertNotNull(c);
        return c.sheet().getTactic() != null ? c.sheet().getTactic() : Tactic.fromLegacy("x", c.sheet().getShape(),
                c.sheet().getStyle(), day);
    }

    @Test
    void aSourcedIdentityPicksItsInstructionsInItsYearsAndNotOutside() {
        Club estudiantes = club(1, "estudiantes-la-plata", "argentina", null);
        Tactic in = played(estudiantes, null, D1968);
        assertEquals("offsideTrap", in.getStep("backs"));
        assertEquals("freeKickSpecialist", in.getStep("setPieces"));
        assertEquals("combined", in.getStep("defence"));

        for (LocalDateTime out : List.of(D1966, D1971)) {
            Tactic t = played(club(2, "estudiantes-la-plata", "argentina", null), null, out);
            assertNull(t.getStep("backs"), out.toString());
            assertNull(t.getStep("setPieces"), out.toString());
        }
        Tactic racing = played(club(3, "racing-club-avellaneda", "argentina", null), null, D1966);
        assertEquals("pressHigh", racing.getStep("closing"));
        assertEquals("overlap", racing.getStep("fullBacks"));
        assertNull(played(club(4, "racing-club-avellaneda", "argentina", null), null, D1971).getStep("closing"));
    }

    @Test
    void aSourcedShapeIsTheBaseShapeOnlyWhereTheEraPlaysIt() {
        AiLeanings.Identity inter = AiLeanings.loadDefault().identity("internazionale-milano",
                java.time.LocalDate.of(1965, 10, 3));
        assertEquals(TeamShape.CATENACCIO, inter.shape());
        assertEquals("counter", inter.settings().get("transition"));
        assertNull(AiLeanings.loadDefault().identity("internazionale-milano", java.time.LocalDate.of(1969, 1, 1)));
    }

    @Test
    void aManagerTraitLeaningMovesThePick() {
        int attackingPress = 0, cautiousPress = 0, cautiousDeep = 0, dealerAny = 0;
        for (int i = 0; i < 60; i++) {
            Tactic a = played(club(100 + i, "unknown-" + i, "england", "attacking"), null, D1966);
            Tactic c = played(club(200 + i, "unknown-" + i, "england", "cautious"), null, D1966);
            Tactic w = played(club(300 + i, "unknown-" + i, "england", "wheeler-dealer"), null, D1966);
            attackingPress += "pressHigh".equals(a.getStep("closing")) ? 1 : 0;
            cautiousPress += "pressHigh".equals(c.getStep("closing")) ? 1 : 0;
            cautiousDeep += "stayHome".equals(c.getStep("backs")) ? 1 : 0;
            dealerAny += w.getStep("closing") != null || w.getStep("tempo") != null ? 1 : 0;
        }
        assertTrue(attackingPress > 15 && attackingPress < 55, "attacking presses often: " + attackingPress);
        assertEquals(0, cautiousPress, "cautious never takes the press lean");
        assertTrue(cautiousDeep > 15, "cautious sits deep: " + cautiousDeep);
        assertEquals(0, dealerAny, "wheeler-dealer leans nowhere");
        // the same club, season and trait always pick the same (preview and kick-off agree)
        Club one = club(500, "same", "england", "attacking");
        assertEquals(played(one, null, D1966), played(club(501, "same", "england", "attacking"), null, D1966));
    }

    @Test
    void theIdentityBeatsTheTrait() {
        // Racing's sourced press and overlap stand whatever the manager's trait; cautious does not undo them
        Tactic t = played(club(600, "racing-club-avellaneda", "argentina", "cautious"), null, D1966);
        assertEquals("pressHigh", t.getStep("closing"));
        assertEquals("overlap", t.getStep("fullBacks"));
    }

    @Test
    void aRoleIsGivenOnlyWhereTheSkillsFit() {
        Club fit = club(700, "roles-fit", "england", null);
        Player passer = man(fit, Position.WING_HALF, 20f);
        passer.setFootballIq(20f);
        man(fit, Position.STRIKER, 20f);
        Tactic t = played(fit, null, D1966);
        assertTrue(t.getRoles().containsValue("playmaker"), t.getRoles().toString());
        assertTrue(t.getRoles().containsValue("target-man"), t.getRoles().toString());

        Club plain = club(701, "roles-plain", "england", null); // nobody reaches a minimum
        Tactic none = played(plain, null, D1966);
        assertTrue(none.getRoles().isEmpty(), none.getRoles().toString());
    }

    @Test
    void aNamedMarkerGoesOnACleanlyBetterDangerManOnlyWhereTheIdentityOrTraitSaysSo() {
        Club opponent = club(800, "opp", "argentina", null);
        Player star = man(opponent, Position.STRIKER);
        for (Position p : new Position[] { Position.STRIKER }) {
            star.setPassing(22f); star.setDribbling(22f); star.setSpeed(22f); star.setHeading(22f);
            star.setStrength(22f); star.setKicking(22f); star.setAcceleration(22f); star.setTackling(22f);
            star.setStamina(22f); star.setPositioning(22f); star.setTeamwork(22f); star.setDetermination(22f);
        }
        Club estudiantes = club(801, "estudiantes-la-plata", "argentina", null);
        AiTactics.Choice c = choose(estudiantes, opponent, D1968);
        assertNotNull(c.sheet().getSetPieceTakers());
        assertEquals(star.getId(), c.sheet().getSetPieceTakers().getMarkTargetId());
        assertNotNull(c.sheet().getSetPieceTakers().getMarkerId());

        // outside the years, and with no clear star, nobody is named
        assertNull(markTarget(choose(club(802, "estudiantes-la-plata", "argentina", null), opponent, D1971)));
        Club flat = club(803, "flat", "argentina", null);
        assertNull(markTarget(choose(club(804, "estudiantes-la-plata", "argentina", null), flat, D1968)));
    }

    @Test
    void anOldSheetIsUnchangedByTraitsAndIdentities() {
        Club plain = club(900, "unknown", "england", null);
        Club leaning = club(900, "unknown", "england", "attacking");
        Tactic a = played(plain, club(901, "o", "england", null), D1890);
        Tactic b = played(leaning, club(901, "o", "england", null), D1890);
        assertEquals(a, b);
        assertTrue(b.getRoles().isEmpty());
        assertNull(b.getStep("closing"));
        assertNull(b.getStep("tempo"));
        Club leeds = club(902, "leeds-united", "england", "cautious");
        assertNull(played(leeds, null, D1890).getStep("leadPlay"), "no leadPlay before the modern sheet");
        assertNull(choose(club(903, "x", "england", "cautious"), club(904, "y", "england", null), D1890).sheet()
                .getSetPieceTakers(), "no named takers before the modern sheet");
    }

    @Test
    void tac66_21_aSourcedSideKeepsItsShapeRolesAndTraitInItsSpanOnly() {
        AiLeanings.Identity celtic = AiLeanings.loadDefault().identity("celtic", java.time.LocalDate.of(1967, 5, 1));
        assertNotNull(celtic);
        assertEquals(TeamShape.FOUR_TWO_FOUR, celtic.shape());
        assertEquals("overlap", celtic.settings().get("fullBacks"));
        assertEquals("attacking", celtic.trait());
        assertTrue(celtic.roles().contains("overlap"));
        assertTrue(celtic.tags().contains("attack first"));
        assertNull(AiLeanings.loadDefault().identity("celtic", java.time.LocalDate.of(1969, 5, 1)), "outside its span");

        // the identity's trait leads, whatever the club's own manager: Celtic plays the attacking lean
                Tactic cautious = played(club(1000, "celtic", "scotland", "cautious"), null, D1967);
        assertEquals("overlap", cautious.getStep("fullBacks"));
        assertEquals(played(club(1001, "celtic", "scotland", "attacking"), null, D1967), cautious,
                "the identity's trait replaces the club's own manager's");
        Tactic outside = played(club(1100, "celtic", "scotland", "cautious"), null, LocalDateTime.of(1971, 3, 10, 15, 0));
        assertNull(outside.getStep("fullBacks"), "outside the span it falls back to today's logic");

        // the identity's role goes to the best-fitting man even below the skill minimum; same seed, same choice
        Club c = club(1200, "celtic", "scotland", null);
        Tactic a = played(c, null, D1967);
        assertTrue(a.getRoles().containsValue("overlap"), a.getRoles().toString());
        assertEquals(a, played(club(1201, "celtic", "scotland", null), null, D1967));
    }

    @Test
    void tac66_21_everyIdentityRowHasASourceAndKnownRolesAndTraits() {
        AiLeanings data = AiLeanings.loadDefault();
        com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue roles =
                com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue.loadDefault();
        int rows = 0;
        for (String club : List.of("racing-club-avellaneda", "estudiantes-la-plata", "internazionale-milano", "leeds-united",
                "liverpool", "celtic", "san-lorenzo-de-almagro", "club-atletico-independiente",
                "river-plate-buenos-aires", "boca-juniors", "tottenham-hotspur", "everton", "derby-county", "benfica")) {
            assertTrue(!data.rows(club).isEmpty(), club);
            for (AiLeanings.Row r : data.rows(club)) {
                rows++;
                assertTrue(!r.sourceRef().isBlank() && List.of("H", "M", "L").contains(r.sourceTag()), club);
                for (String role : r.roles()) {
                    assertNotNull(roles.role(role), club + " role " + role);
                }
                if (r.trait() != null) {
                    assertNotNull(data.trait(r.trait()), club + " trait " + r.trait());
                }
            }
        }
        assertTrue(rows >= 20, "rows: " + rows);
    }

    /** TAC66AI-05: the routine varies by club: on level squads every routine turns up, none above ~45%. */
    @Test
    void theCornerRoutineVariesAcrossLevelClubsAndFollowsTheTrait() {
        java.util.Map<String, Integer> all = new java.util.TreeMap<>();
        int attackingShortEdge = 0, cautiousShortEdge = 0, planned = 0;
        for (int i = 0; i < 200; i++) {
            String r = played(club(4000 + i, "level-" + i, "england", null), null, D1966).getStep("corners");
            if (r != null) {
                all.merge(r, 1, Integer::sum);
                planned++;
            }
            String a = played(club(5000 + i, "lean-" + i, "england", "attacking"), null, D1966).getStep("corners");
            String c = played(club(6000 + i, "lean-" + i, "england", "cautious"), null, D1966).getStep("corners");
            attackingShortEdge += "short".equals(a) || "edge".equals(a) ? 1 : 0;
            cautiousShortEdge += "short".equals(c) || "edge".equals(c) ? 1 : 0;
        }
        assertEquals(4, all.size(), "every routine is picked by somebody: " + all);
        for (var e : all.entrySet()) {
            assertTrue(e.getValue() < planned * 0.45, e + " of " + planned);
        }
        assertTrue(attackingShortEdge > cautiousShortEdge + 20, attackingShortEdge + " v " + cautiousShortEdge);
    }

    /** TAC66AI-04: corner, free-kick and (for a few) long-throw men are named from their skills, seeded. */
    @Test
    void anAiClubNamesItsDeadBallMenFromTheirSkills() {
        int corner = 0, free = 0, longThrow = 0, right = 0;
        for (int i = 0; i < 120; i++) {
            Club c = club(7000 + i, "takers-" + i, "england", null);
            Player kicker = man(c, Position.RIGHT_WING, 20f);
            kicker.setCornerKicks(22f);
            kicker.setFreeKicks(22f);
            AiTactics.Choice choice = choose(c, null, D1966);
            var t = choice.sheet().getSetPieceTakers();
            if (t == null) {
                continue;
            }
            corner += t.getCornerTakerId() != null ? 1 : 0;
            free += t.getFreeKickTakerId() != null ? 1 : 0;
            longThrow += t.getLongThrowTakerId() != null ? 1 : 0;
            boolean onSheet = choice.sheet().getPlayerIds().contains(kicker.getId());
            if (onSheet && kicker.getId().equals(t.getCornerTakerId())) {
                right++;
            }
        }
        assertTrue(corner > 60 && corner < 115, "most name a corner man: " + corner);
        assertTrue(free > 60 && free < 115, "most name a free-kick man: " + free);
        assertTrue(longThrow > 3 && longThrow < 45, "a few name a long-throw man: " + longThrow);
        assertTrue(right > 20, "the corner man is the best at corners: " + right);
        Club same = club(7500, "takers-same", "england", null);
        assertEquals(choose(same, null, D1966).sheet().getSetPieceTakers(),
                choose(club(7500, "takers-same", "england", null), null, D1966).sheet().getSetPieceTakers());
    }

    // ---------------------------------------------------------------------------------------------- helpers

    private static Long markTarget(AiTactics.Choice c) {
        return c.sheet().getSetPieceTakers() != null ? c.sheet().getSetPieceTakers().getMarkTargetId() : null;
    }

    private static AiTactics.Choice choose(Club club, Club opponent, LocalDateTime day) {
        AiTactics.ensure(club, day, ClubIdentities.loadDefault());
        return AiTactics.choose(null, club, opponent, day, TeamSheets.available(club), null, null);
    }

    /**
     * TAC66-27 (AI parity): AI clubs plan their corners on the modern sheet: most pick a routine and a set-up, a side
     * with a great header goes to the near post, the same club and season always pick the same, and an 1890 sheet
     * never gets either.
     */
    @Test
    void anAiClubPlansItsCornersFromItsMenOnlyOnTheModernSheet() {
        int routines = 0, setUps = 0;
        for (int i = 0; i < 40; i++) {
            Tactic t = played(club(900 + i, "corners-" + i, "england", null), null, D1966);
            routines += t.getStep("corners") != null ? 1 : 0;
            setUps += t.getStep("cornerDefence") != null ? 1 : 0;
        }
        assertTrue(routines > 20 && routines < 40, "most plan a corner routine, some leave it to the taker: " + routines);
        assertTrue(setUps > 20 && setUps < 40, "most pick a corner set-up: " + setUps);

        // TAC66AI-05: a gifted header lifts the header routines; no routine is everybody's
        int headers = 0, plainHeaders = 0, planned = 0;
        for (int i = 0; i < 80; i++) {
            Club c = club(1991 + i, "corners-header-" + i, "england", null);
            man(c, Position.STRIKER, 20f).setHeading(23f);
            String routine = played(c, null, D1966).getStep("corners");
            planned += routine != null ? 1 : 0;
            headers += "nearPost".equals(routine) || "farPost".equals(routine) ? 1 : 0;
            Club base = club(2991 + i, "corners-header-" + i, "england", null);
            man(base, Position.STRIKER, 20f).setHeading(12f);
            String plain = played(base, null, D1966).getStep("corners");
            plainHeaders += "nearPost".equals(plain) || "farPost".equals(plain) ? 1 : 0;
        }
        assertTrue(headers > plainHeaders + 5, "a great header lifts the header routines: " + headers + " v " + plainHeaders);
        assertTrue(headers < planned, "but not every routine: " + headers + " of " + planned);
        assertEquals(played(club(950, "same-corners", "england", null), null, D1966).getStep("corners"),
                played(club(951, "same-corners", "england", null), null, D1966).getStep("corners"));

        // TAC66-27b: the set-up follows the squad: a side of headers defends zonal, a side of markers man for man
        assertEquals("zonal", setUpOf("corners-headers", 970, 20f, 12f));
        assertEquals("man", setUpOf("corners-markers", 980, 12f, 20f));

        Tactic old = played(club(960, "corners-1890", "england", null), null, D1890);
        assertNull(old.getStep("corners"));
        assertNull(old.getStep("cornerDefence"));
    }

    /**
     * TAC66-27b: the corner set-up of the first of ten 1966 clubs whose every man has this heading and marking that
     * the plain draw does not leave as usual (null if all ten are left so).
     */
    private static String setUpOf(String dataId, long id, float heading, float marking) {
        for (int i = 0; i < 10; i++) {
            Club c = club(id + i, dataId + "-" + i, "england", null);
            for (Player p : c.getPlayers()) {
                p.setHeading(heading);
                p.setMarking(marking);
            }
            String s = played(c, null, D1966).getStep("cornerDefence");
            if (s != null) {
                return s;
            }
        }
        return null;
    }

    private static Player man(Club club, Position position) {
        return man(club, position, 12f);
    }

    private static Player man(Club club, Position position, float rating) {
        Player p = TeamSheetTests.player(club.getId() * 100 + club.getPlayers().size(), position, rating);
        club.getPlayers().add(p);
        return p;
    }

    /** A club with a full modern squad (rating 12 each, so nobody reaches a role minimum or stands out). */
    /** CAL-DRIFT: an identity carrying the 1880s dribbling game plays the default passing game on the modern sheet. */
    @Test
    void theDribblingGameIsNoAiClubsGameOnTheModernSheet() {
        Club modern = club(950, "unknown-dribblers", "england", null);
        AiTactics.ensure(modern, D1966, ClubIdentities.loadDefault());
        AiTactics.identity(modern).setStep(Tactic.PASSING, Tactic.DRIBBLING_STEP);
        assertNull(played(modern, null, D1966).getStep(Tactic.PASSING), "1966: the default passing game");

        Club old = club(951, "unknown-dribblers-1890", "england", null);
        AiTactics.ensure(old, D1890, ClubIdentities.loadDefault());
        AiTactics.identity(old).setStep(Tactic.PASSING, Tactic.DRIBBLING_STEP);
        assertEquals(Tactic.DRIBBLING_STEP, played(old, null, D1890).getStep(Tactic.PASSING), "1890 keeps it");
    }

    private static Club club(long id, String dataId, String country, String trait) {
        Club club = new Club("Club " + id);
        club.setId(id);
        club.setDataId(dataId);
        Country c = new Country();
        c.setDataId(country);
        club.setCountry(c);
        if (trait != null) {
            BoardBook board = new BoardBook();
            board.setManagerTrait(trait);
            club.setBoard(board);
        }
        Position[] squad = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.CENTRE_HALF,
                Position.CENTRE_HALF, Position.WING_HALF, Position.WING_HALF, Position.WING_HALF,
                Position.RIGHT_WING, Position.LEFT_WING, Position.STRIKER, Position.STRIKER, Position.GOALKEEPER,
                Position.FULL_BACK, Position.CENTRE_HALF, Position.WING_HALF };
        for (Position p : squad) {
            man(club, p);
        }
        return club;
    }
}
