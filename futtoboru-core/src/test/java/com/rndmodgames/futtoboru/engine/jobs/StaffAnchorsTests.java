package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.jobs.StaffAnchors.Anchor;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * STAFF-ANCHOR: an AI club's post changes on the anchor's day in Historical (news line), the player's own top post is
 * never touched, Living ignores it, and a post already empty or held by a man the game made is filled all the same.
 */
class StaffAnchorsTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1888, 11, 3);
    private static final LocalDateTime NOW = DAY.atTime(4, 0);

    static SaveGame game;
    static Club ai;
    static Profession post;
    static Person out;
    static Person in;
    static Function<String, Person> people;

    @BeforeAll
    static void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGameInSession(application);
        post = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        for (Club c : new LinkedHashSet<>(game.getAllClubs())) {
            if (c != game.getCurrentClub() && c.getDataId() != null) {
                ai = c;
                break;
            }
        }
        out = man("anchor-out-1900");
        in = man("anchor-in-1900");
        people = Map.of("anchor-in-1900", in)::get;
    }

    private static Person man(String dataId) {
        Person p = new Person();
        p.setName("A");
        p.setLastname(dataId);
        p.setDataId(dataId);
        game.assignId(p);
        return p;
    }

    private static void seat(Club c, Person p) {
        if (!game.getAllPersons().contains(p)) {
            game.getAllPersons().add(p);
        }
        c.setStaffId(post.getId(), p == null ? null : p.getId());
        p.setCurrentClubId(c.getId());
        in.setCurrentClubId(null);
    }

    private static Anchor anchor(Club c, Person outgoing) {
        return new Anchor("a", DAY, c.getDataId(), Profession.SECRETARY, outgoing == null ? null : outgoing.getDataId(),
                "anchor-in-1900", "In");
    }

    private static void mode(String m) {
        game.getWorld().put(WorldOptions.WORLD_MODE, m);
    }

    private static boolean news() {
        for (Message m : game.getAllMessages()) {
            if (StaffAnchors.MSG_TYPE.equals(m.getMessageType())) {
                return true;
            }
        }
        return false;
    }

    @Test
    void historicalReplacesTheManOnItsDayWithNews() {
        mode("historical");
        seat(ai, out);
        StaffAnchors.daily(game, NOW.minusDays(1), List.of(anchor(ai, out)), people);
        assertEquals(out.getId(), ai.getStaffId(post.getId()), "not before its day");
        StaffAnchors.daily(game, NOW, List.of(anchor(ai, out)), people);
        assertEquals(in.getId(), ai.getStaffId(post.getId()));
        assertNull(out.getCurrentClubId());
        assertEquals(ai.getId(), in.getCurrentClubId());
        assertTrue(news(), "the player reads of it");
    }

    @Test
    void livingIgnoresIt() {
        mode("living");
        seat(ai, out);
        StaffAnchors.daily(game, NOW, List.of(anchor(ai, out)), people);
        assertEquals(out.getId(), ai.getStaffId(post.getId()));
    }

    @Test
    void thePlayersOwnTopPostIsUntouched() {
        mode("historical");
        Club mine = game.getCurrentClub();
        Long before = mine.getStaffId(post.getId());
        StaffAnchors.daily(game, NOW, List.of(anchor(mine, out)), people);
        assertEquals(before, mine.getStaffId(post.getId()));
    }

    @Test
    void anOutgoingManAlreadyGoneStillLeavesTheVacantPostFilled() {
        mode("historical");
        seat(ai, out);
        ai.setStaffId(post.getId(), null); // he went already
        out.setCurrentClubId(null);
        StaffAnchors.daily(game, NOW, List.of(anchor(ai, out)), people);
        assertEquals(in.getId(), ai.getStaffId(post.getId()));
    }

    @Test
    void aPostHeldByAnotherSourcedManIsSkipped() {
        mode("historical");
        Person other = man("anchor-other-1900");
        seat(ai, other);
        StaffAnchors.daily(game, NOW, List.of(anchor(ai, out)), people);
        assertEquals(other.getId(), ai.getStaffId(post.getId()));
    }

    @Test
    void aChairmanAnchorChangesTheCommitteePresidentOnItsDay() {
        mode("historical");
        Club c = ai;
        if (c.getCommittee() == null) {
            c.setCommittee(new com.rndmodgames.futtoboru.data.ClubCommittee());
        }
        com.rndmodgames.futtoboru.data.CommitteeMember pres = c.getCommittee()
                .member(com.rndmodgames.futtoboru.data.CommitteeMember.PRESIDENT);
        if (pres == null) {
            pres = new com.rndmodgames.futtoboru.data.CommitteeMember();
            pres.setRole(com.rndmodgames.futtoboru.data.CommitteeMember.PRESIDENT);
            c.getCommittee().getMembers().add(pres);
        }
        pres.setName("Old");
        pres.setLastname("Placeholder");
        Anchor a = new Anchor("c", DAY, c.getDataId(), "chairman", null, null, "Sam Longson");
        StaffAnchors.daily(game, NOW.minusDays(1), List.of(a), people);
        assertEquals("Placeholder", pres.getLastname(), "not before its day");
        StaffAnchors.daily(game, NOW, List.of(a), people);
        assertEquals("Sam", pres.getName());
        assertEquals("Longson", pres.getLastname());
    }

    /** every staff anchor of every shipped pack names a post StaffAnchors handles: a skipped anchor cannot hide */
    @Test
    void everyShippedStaffAnchorNamesAHandledPost() throws Exception {
        java.nio.file.Path root = java.nio.file.Paths.get("src/main/resources/gamedata");
        List<String> bad = new java.util.ArrayList<>();
        int seen = 0;
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(root)) {
            for (java.nio.file.Path f : (Iterable<java.nio.file.Path>) files
                    .filter(f -> f.endsWith("staff/anchors.json"))::iterator) {
                com.badlogic.gdx.utils.JsonValue arr = new com.badlogic.gdx.utils.JsonReader()
                        .parse(new String(java.nio.file.Files.readAllBytes(f), java.nio.charset.StandardCharsets.UTF_8));
                for (com.badlogic.gdx.utils.JsonValue r = arr.child; r != null; r = r.next) {
                    seen++;
                    String role = r.getString("role", null);
                    if (!StaffAnchors.handles(role)) {
                        bad.add(r.getString("id", "?") + " -> " + role);
                    }
                }
            }
        }
        assertTrue(seen > 0, "found the anchor files");
        assertTrue(bad.isEmpty(), "anchors naming a post StaffAnchors skips: " + bad);
    }
}
