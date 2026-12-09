package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * MOD-DOC (FUT-05 PR-10, L8): the copyable template pack in {@code docs/modding/template-pack/} loads through the real
 * loader with no error, so what MODDING.md tells a fan to copy always works.
 */
class ModTemplatePackTests {

    private static final String PACK = "fan.template";

    @Test
    void theTemplatePackLoadsAfterCore() {
        File mods = new File("../docs/modding/template-pack");
        assertTrue(new File(mods, PACK + "/pack.json").isFile(), "template pack at " + mods.getAbsolutePath());
        GameData data = GameData.load(SeasonPackFixture.coreOnly(), mods);
        assertEquals(List.of(), data.getReport().getErrors(), "the template pack is valid data");
        assertEquals(List.of("core", PACK), data.getPacks());
        assertNotNull(data.get(GameData.COUNTRY, "testland"));
        assertNotNull(data.get(GameData.CLUB, "testland-ashby"));
        assertNotNull(data.get(GameData.SEASON, "1900"));
        assertEquals(110_007L, data.numberOf(GameData.CLUB, "testland-ashby"));
    }
}
