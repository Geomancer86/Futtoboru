package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Ladder;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-03 (D73, MANAGER_CAREER §2.3, §6): a club's top post reads the dated label of its rung, for an English and an
 * Argentine club; before the club reaches a rung the post reads as the lower one.
 */
class RoleTitlesTests {

    private static final Ladder SHIPPED = Ladder.parse(Arrays.asList(new JsonReader()
            .parse(new GameData.ClasspathSource("gamedata").read("core/roles/ladder.json")).child));

    private static Club club(String id, String country, Double stature) {
        Club c = new Club(id);
        c.setId((long) id.hashCode());
        c.setDataId(id);
        Country k = new Country();
        k.setDataId(country);
        c.setCountry(k);
        c.setStature(stature);
        return c;
    }

    private static ClubRoles roles() {
        return new ClubRoles(SHIPPED, WorldMode.HISTORICAL, new HashMap<>(), RandomSource.seeded(1888L));
    }

    @Test
    void anEnglishClubReadsItsRungByDate() {
        ClubRoles r = roles();
        Club wolves = club("wolverhampton-wanderers", "england", 50.0);
        RoleTitles.Title before = RoleTitles.of(r, wolves, LocalDate.of(1885, 7, 31));
        assertEquals("secretary", before.rung());
        assertEquals("Secretary", before.shown(), "before its sourced date the post reads as the lower rung");
        RoleTitles.Title after = RoleTitles.of(r, wolves, LocalDate.of(1888, 9, 8));
        assertEquals("secretary-manager", after.rung());
        assertEquals("Secretary-manager", after.shown());
        assertNull(after.nativeLabel());
        LocalDate manager = r.rungFrom(wolves, "manager");
        assertEquals("Secretary-manager", RoleTitles.of(r, wolves, manager.minusDays(1)).shown());
        assertEquals("Manager", RoleTitles.of(r, wolves, manager).shown());
    }

    @Test
    void anArgentineClubReadsItsDatedLabelAndTheLocalTerm() {
        ClubRoles r = roles();
        Club alumni = club("alumni", "argentina", 50.0);
        RoleTitles.Title secretary = RoleTitles.of(r, alumni, LocalDate.of(1893, 4, 1));
        assertEquals("secretary", secretary.rung());
        assertEquals("Secretary", secretary.label());
        assertEquals("secretario", secretary.nativeLabel());
        assertEquals(LanguageModLoader.format("role_title_native", "Secretary", "secretario"), secretary.shown());
        // the manager's rung arrives after 1931 (the country's date plus the club's seeded delay): "Coach" until
        // 1950, then "Technical director"
        LocalDate from = r.rungFrom(alumni, "manager");
        assertEquals("secretary", RoleTitles.of(r, alumni, from.minusDays(1)).rung());
        LocalDate coachDay = from.isBefore(LocalDate.of(1950, 1, 1)) ? from : null;
        if (coachDay != null) {
            RoleTitles.Title coach = RoleTitles.of(r, alumni, coachDay);
            assertEquals("Coach", coach.label());
            assertEquals("entrenador", coach.nativeLabel());
        }
        RoleTitles.Title dt = RoleTitles.of(r, alumni, from.isAfter(LocalDate.of(1950, 1, 1)) ? from
                : LocalDate.of(1965, 8, 1));
        assertEquals("manager", dt.rung());
        assertEquals("Technical director", dt.label());
        assertEquals("director técnico", dt.nativeLabel());
    }

    @Test
    void aClubWithNoLadderRowOrNoLadderReadsSecretary() {
        Club montevideo = club("albion-montevideo", "uruguay", 50.0);
        assertEquals("Secretary", RoleTitles.of(roles(), montevideo, LocalDate.of(1965, 1, 1)).shown());
        ClubRoles empty = new ClubRoles(Ladder.parse(Collections.emptyList()), WorldMode.HISTORICAL, null,
                RandomSource.seeded(1L));
        assertEquals(LanguageModLoader.getValue("role_secretary_display"),
                RoleTitles.of(empty, montevideo, LocalDate.of(1965, 1, 1)).shown());
    }

    @Test
    void theTopPostIsTheSecretaryOrTheLegacyManager() {
        Profession secretary = new Profession();
        secretary.setDataId(Profession.SECRETARY);
        Profession manager = new Profession();
        manager.setDataId(Profession.MANAGER);
        Profession trainer = new Profession();
        trainer.setDataId(Profession.TRAINER);
        assertEquals(true, RoleTitles.isTopPost(secretary));
        assertEquals(true, RoleTitles.isTopPost(manager));
        assertEquals(false, RoleTitles.isTopPost(trainer));
        assertEquals(false, RoleTitles.isTopPost(null));
    }
}
