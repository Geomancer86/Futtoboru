package com.rndmodgames.futtoboru.ui.gfx;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands;
import com.rndmodgames.futtoboru.match.ecs.view.IndexActorSprites;
import com.rndmodgames.futtoboru.match.ecs.view.ManLook;
import com.rndmodgames.futtoboru.match.ecs.view.SpriteIndex;

/** DESK-ART: crests, one look source for portraits, ground vignettes (pure pixels, no GL). */
class DeskArtTest {

    private static final int INK = 0x2B2620;
    private static final LocalDate DAY = LocalDate.of(1888, 10, 6);
    private static final GroundVignette.Palette PALETTE = new GroundVignette.Palette(INK, 0xA7B6C2, 0x8C949A, 0x4F7A3C,
            0x3D6230, 0x6B4A2E, 0x3E4148, 0xE8E4D6, 0x2E2824, 0xFFFFFF);

    /** every club the sprite index dresses */
    private static List<String> kitClubs() {
        Set<String> clubs = new LinkedHashSet<>();
        for (SpriteIndex.Sheet s : ClubKits.index().sheets()) {
            if ("kit".equals(s.kind()) && s.club() != null) {
                clubs.add(s.club());
            }
        }
        return new ArrayList<>(clubs);
    }

    private static String initials(String id) {
        StringBuilder b = new StringBuilder();
        for (String w : id.split("-")) {
            b.append(Character.toUpperCase(w.charAt(0)));
        }
        return b.toString();
    }

    @Test
    void crestIsTheSameEveryTimeForAClub() {
        int[] kit = ClubCrest.kitFor("preston-north-end", DAY);
        assertArrayEquals(ClubCrest.pixels("preston-north-end", kit, "PNE", INK),
                ClubCrest.pixels("preston-north-end", ClubCrest.kitFor("preston-north-end", DAY), "PNE", INK));
        assertEquals(ClubCrest.W * ClubCrest.H, ClubCrest.pixels("x", null, null, INK).length);
    }

    @Test
    void crestsAreDistinctForMostClubs() {
        List<String> clubs = kitClubs();
        assertTrue(clubs.size() >= 20, "kit clubs: " + clubs.size());
        Set<String> distinct = new HashSet<>();
        for (String c : clubs) {
            distinct.add(Arrays.toString(ClubCrest.pixels(c, ClubCrest.kitFor(c, DAY), initials(c), INK)));
        }
        assertTrue(distinct.size() >= clubs.size() * 9 / 10, distinct.size() + " distinct crests of " + clubs.size());
        // a club with no kit sheet still gets a crest of its own, not the plain default
        int[] a = ClubCrest.pixels("no-such-club-a", ClubCrest.kitFor("no-such-club-a", DAY), "NA", INK);
        int[] b = ClubCrest.pixels("no-such-club-b", ClubCrest.kitFor("no-such-club-b", DAY), "NB", INK);
        assertFalse(Arrays.equals(a, b));
    }

    @Test
    void crestWearsTheClubsPitchKit() {
        int[] kit = ClubKits.kit("aston-villa", DAY);
        assertNotNull(kit);
        assertEquals(PortraitArt.HALVES, kit[0]);
        int[] px = ClubCrest.pixels("aston-villa", kit, "AV", INK);
        Set<Integer> colours = new HashSet<>();
        for (int p : px) {
            colours.add(p & 0xFFFFFF);
        }
        assertTrue(colours.contains(kit[1]) && colours.contains(kit[2]), "both halves' colours on the crest");
        assertTrue(colours.contains(INK), "the rim");
        assertEquals(0, px[0] >>> 24, "outside the shape is clear");
    }

    @Test
    void initialsChargeKeepsTwoLetters() {
        assertEquals("AV", ClubCrest.letters("a.v."));
        assertEquals("WB", ClubCrest.letters("WBA"));
        assertEquals("", ClubCrest.letters(null));
    }

    private static Player player(long id, int born, Position pos) {
        Player p = new Player();
        p.setId(id);
        Person person = new Person();
        person.setId(id + 9000);
        person.setBirthDate(LocalDateTime.of(born, 3, 1, 0, 0));
        p.setPerson(person);
        p.setPosition(pos);
        return p;
    }

    @Test
    void portraitLookIsTheSpriteLook() {
        for (long id = 1; id <= 300; id++) {
            Player p = player(id, id % 3 == 0 ? 1850 : 1865, id % 11 == 0 ? Position.GOALKEEPER : Position.HALF_BACK);
            boolean keeper = p.getPosition() == Position.GOALKEEPER;
            // the watch screen's roster: player id and age in the match year, ManLook.of(id, age, keeper)
            int sprite = ManLook.of(p.getId(), DAY.getYear() - p.getPerson().getBirthDate().getYear(), keeper);
            int desk = ManLooks.of(p, DAY);
            assertEquals(sprite, desk, "look of man " + id);
            assertEquals(ManLooks.id(p), p.getId().longValue());
            assertEquals(DAY.getYear() - p.getPerson().getBirthDate().getYear(), ManLooks.age(p, DAY.getYear()));

            int[] kit = {PortraitArt.PLAIN, 0xA82C28};
            int cap = PortraitArt.capColour(desk, keeper, -1, kit);
            int[] px = PortraitArt.pixels(p.getPerson().getId(), desk, kit, cap);
            int hair = 0xFF000000 | ManLook.hairRgb(desk);
            boolean hasHair = false;
            for (int v : px) {
                hasHair |= v == hair;
            }
            assertTrue(hasHair || cap >= 0, "hair colour of man " + id);
            boolean tache = px[21 * PortraitArt.W + 15] == hair;
            assertEquals(ManLook.facial(desk) != ManLook.CLEAN, tache, "moustache of man " + id);
            boolean capped = ManLook.cap(desk);
            assertEquals(capped, cap >= 0, "cap of man " + id);
            if (capped) {
                assertEquals(keeper ? IndexActorSprites.KEEPER_CAP_RGB : kit[1], cap);
                assertEquals(0xFF000000 | cap, px[6 * PortraitArt.W + 16], "cap crown of man " + id);
            }
        }
    }

    @Test
    void sideCapDressesTheOutfieldNotTheKeeper() {
        int look = ManLook.of(5, 25, false) & ~(1 << 5); // no cap of his own
        int[] kit = {PortraitArt.PLAIN, 0x4A62A0};
        assertEquals(0x101010, PortraitArt.capColour(look, false, 0x101010, kit));
        assertEquals(-1, PortraitArt.capColour(look, true, 0x101010, kit));
    }

    @Test
    void groundVignetteFollowsTheStands() {
        GroundStands stands = GroundStands.shared();
        GroundStands.Layout withPavilion = null;
        GroundStands.Layout without = null;
        for (String id : stands.groundIds()) {
            GroundStands.Layout l = stands.layout(id);
            boolean farPavilion = l.structures(GroundStands.Side.FAR).stream()
                    .anyMatch(x -> x.kind == GroundStands.Kind.PAVILION);
            if (farPavilion && withPavilion == null) {
                withPavilion = l;
            } else if (!l.hasPavilion() && without == null) {
                without = l;
            }
        }
        assertNotNull(withPavilion);
        assertNotNull(without);
        int[] a = GroundVignette.pixels(withPavilion, 10000, PALETTE);
        assertArrayEquals(a, GroundVignette.pixels(withPavilion, 10000, PALETTE), "same ground, same picture");
        assertEquals(GroundVignette.W * GroundVignette.H, a.length);
        assertFalse(Arrays.equals(a, GroundVignette.pixels(without, 10000, PALETTE)));
        assertFalse(Arrays.equals(a, GroundVignette.pixels(withPavilion, 30000, PALETTE)), "crowd follows capacity");
        assertTrue(Arrays.stream(a).anyMatch(v -> v == (0xFF000000 | PALETTE.paint())), "a painted pavilion");
        // no layout: an open field with ropes, still a picture
        int[] open = GroundVignette.pixels(null, 0, PALETTE);
        assertTrue(Arrays.stream(open).allMatch(v -> v >>> 24 == 0xFF));
    }
}
