package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.club.ClubPowers;
import com.rndmodgames.futtoboru.engine.club.ClubPowers.Decision;
import com.rndmodgames.futtoboru.engine.club.PostAdvert;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.club.TopPost;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * CLUB-NOMGR (D31): a club whose start squad says `managerPost: "secretary"` (Queen's Park in 1965) has no manager after
 * New Game: its top post is a Secretary, the committee picks the side, a job offer never names a manager post there;
 * a normal club is unchanged.
 */
@Tag("slow")
class SecretaryRunClubTests {

    private static Career1965 career;

    @BeforeAll
    static void start() {
        career = Career1965.start("1965-66", "scotland", "celtic", List.of("scotland"), false);
    }

    @AfterAll
    static void stop() {
        Career1965.finish();
    }

    @Test
    void aSecretaryRunClubHasNoManagerAndTheCommitteePicksTheSide() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club qp = db.getClubByDataId("queens-park");
        assertNotNull(qp);
        assertTrue(db.isSecretaryRun("queens-park"));
        assertTrue(db.getSquadPosts("queens-park").manager() == null, "the pack names no manager man");
        assertEquals("secretary", TopPost.rungToday(career.game, qp));
        assertEquals("Secretary", RoleTitles.shown(career.game, qp));
        Person top = StaffRoles.topPostOf(career.game, qp);
        assertNotNull(top, "a secretary holds the top post");
        Decision select = ClubPowers.decide(career.game, qp, "select");
        assertEquals(ClubPowers.COMMITTEE, select.holder(), "the committee picks the side (AI clubs alike)");
        // job offers read the same rung: the post advertised is the secretary's, never a manager's
        assertEquals("secretary", PostAdvert.powers(career.game, qp).rung());
    }

    /** CLUB-NOMGR-b: East Stirlingshire is secretary-run until the pack's day, then its board appoints a manager */
    @Test
    void aSecretaryRunEndsOnItsDatedDayAndQueensParkNeverEnds() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club esfc = db.getClubByDataId("east-stirlingshire");
        assertNotNull(esfc);
        java.time.LocalDate before = java.time.LocalDate.of(1965, 8, 21);
        java.time.LocalDate after = java.time.LocalDate.of(1966, 1, 1);
        assertTrue(db.isSecretaryRun("east-stirlingshire", before));
        assertFalse(db.isSecretaryRun("east-stirlingshire", after));
        com.rndmodgames.futtoboru.engine.club.ClubRoles roles = com.rndmodgames.futtoboru.engine.club.ClubRoles.of(career.game, com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(1965L));
        assertEquals("secretary", roles.rungOf(esfc, before));
        assertEquals("manager", roles.rungOf(esfc, after));
        assertTrue(db.isSecretaryRun("queens-park", java.time.LocalDate.of(1990, 1, 1)), "Queen's Park has no end");
    }

    @Test
    void aNormalClubKeepsItsManager() {
        Club celtic = DatabaseLoader.getInstance().getClubByDataId("celtic");
        assertFalse(DatabaseLoader.getInstance().isSecretaryRun("celtic"));
        assertEquals("manager", TopPost.rungToday(career.game, celtic));
        assertEquals("Manager", RoleTitles.shown(career.game, celtic));
    }
}
