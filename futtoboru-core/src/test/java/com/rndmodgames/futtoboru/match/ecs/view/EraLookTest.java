package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/** VIEW-65: the look of a match by date, read from the era rules of the shipped data. */
class EraLookTest {

    private static final EraProfile ERA = EraProfile.loadDefault();

    private static EraLook league(int y, int m, int d) {
        return EraLook.of(LocalDate.of(y, m, d), ERA, false);
    }

    @Test
    void y1888IsTheVictorianLook() {
        EraLook look = league(1888, 12, 22);
        assertEquals(EraLook.VICTORIAN, look);
        assertFalse(look.whiteBall());
        assertFalse(look.shirtNumbers());
        assertEquals(EraLook.Kit.LACED, look.kit());
        assertEquals(EraLook.Stands.TIMBER, look.stands());
    }

    @Test
    void y1935HasButtonCollarsAndConcreteButNoNumbersOrWhiteBall() {
        EraLook look = league(1935, 10, 5);
        assertFalse(look.whiteBall());
        assertFalse(look.shirtNumbers(), "the League's numbered shirts start in 1939");
        assertEquals(EraLook.Kit.BUTTON_COLLAR, look.kit());
        assertEquals(EraLook.Stands.CONCRETE, look.stands());
    }

    @Test
    void y1955HasWhiteBallAndNumbers() {
        EraLook look = league(1955, 10, 8);
        assertTrue(look.whiteBall(), "the white ball is allowed from 1951");
        assertTrue(look.shirtNumbers());
        assertEquals(EraLook.Kit.VNECK, look.kit());
        assertEquals(EraLook.Stands.MODERN, look.stands());
    }

    @Test
    void y1965KeepsTheLook() {
        EraLook look = league(1965, 11, 6);
        assertTrue(look.whiteBall());
        assertTrue(look.shirtNumbers());
        assertEquals(EraLook.Kit.VNECK, look.kit());
        assertEquals(EraLook.Stands.MODERN, look.stands());
    }

    @Test
    void nothingAppearsBeforeItsDate() {
        assertFalse(league(1951, 8, 31).whiteBall());
        assertTrue(league(1951, 9, 1).whiteBall());
        assertFalse(league(1939, 8, 31).shirtNumbers());
        assertTrue(league(1939, 9, 1).shirtNumbers());
        assertEquals(EraLook.Kit.LACED, league(1899, 12, 31).kit());
        assertEquals(EraLook.Kit.BUTTON_COLLAR, league(1900, 1, 1).kit());
    }

    @Test
    void aFriendlyDoesNotWearTheLeaguesNumbers() {
        EraLook look = EraLook.of(LocalDate.of(1955, 10, 8), ERA, true);
        assertFalse(look.shirtNumbers());
        assertTrue(look.whiteBall());
    }

    @Test
    void anUndatedMatchOrNoRulesIsVictorian() {
        assertSame(EraLook.VICTORIAN, EraLook.of(null, ERA, false));
        assertSame(EraLook.VICTORIAN, EraLook.of(LocalDate.of(1960, 1, 1), (EraProfile) null, false));
        assertSame(EraLook.VICTORIAN, EraLook.at(null, true, true));
    }

    @Test
    void theFrameStartsVictorianAndTakesALook() {
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        assertSame(EraLook.VICTORIAN, frame.eraLook());
        EraLook look = league(1965, 11, 6);
        frame.setEraLook(look);
        assertSame(look, frame.eraLook());
        frame.setEraLook(null);
        assertSame(EraLook.VICTORIAN, frame.eraLook());
    }
}
