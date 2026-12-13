package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;

/** NAT-IDENT: national sides' rows ({@code side} key) are offered on the national desk, never on a club's. */
class NationalIdentityTest {

    private static PlayLike.ClubInfo info(String id) {
        return "side-england".equals(id) ? new PlayLike.ClubInfo("England", "england") : null;
    }

    @Test
    void england1966IsOfferedOnTheNationalDeskAndAppliesItsShape() {
        AiLeanings data = AiLeanings.loadDefault();
        assertTrue(data.isSide("side-england"));
        LocalDate day = LocalDate.of(1966, 3, 1);
        List<PlayLike.Entry> national = PlayLike.entries(data, day, "england", NationalIdentityTest::info, true);
        PlayLike.Entry e = national.stream().filter(x -> x.clubId().equals("side-england")).findFirst().orElseThrow();
        assertEquals(PlayLike.State.AVAILABLE, e.state());
        assertTrue(national.stream().noneMatch(x -> !data.isSide(x.clubId())), "no club rows on the national desk");
        assertTrue(PlayLike.entries(data, day, "england", NationalIdentityTest::info).stream()
                .noneMatch(x -> x.clubId().startsWith("side-")), "no national rows on a club desk");
        PlayLike.Entry later = PlayLike.entries(data, LocalDate.of(1972, 1, 1), "england", NationalIdentityTest::info, true)
                .stream().filter(x -> x.clubId().equals("side-england")).findFirst().orElseThrow();
        assertEquals(PlayLike.State.ENDED, later.state());
        Tactic t = new Tactic(null, "x", null, day.atStartOfDay());
        int season = TacticContext.seasonOf(day.atStartOfDay());
        PlayLike.apply(t, e.identity(), null, null, season, "england", TacticCatalogue.loadDefault());
        assertEquals(TeamShape.FOUR_THREE_THREE, t.getShape());
        assertEquals("centre", t.getStep("wings"));
    }

    @Test
    void everySideRowNamesASideOfTheGameData() {
        AiLeanings data = AiLeanings.loadDefault();
        for (String id : data.clubIds()) {
            if (data.isSide(id)) {
                assertTrue(CallUps.national().sides().stream().anyMatch(s -> s.id().equals(id)), id);
            }
        }
        assertFalse(data.rows("side-west-germany").isEmpty());
        assertNotNull(data.identity("side-west-germany", LocalDate.of(1974, 6, 1)));
    }
}
