package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ViewArtAtlasPageTest {

    @Test
    void widePageWhenSupportedOrUnknown() {
        assertEquals(4096, ViewArt.atlasPage(16384));
        assertEquals(4096, ViewArt.atlasPage(4096));
        assertEquals(4096, ViewArt.atlasPage(0));
    }

    @Test
    void narrowPageWhenTheGpuIsSmall() {
        assertEquals(2048, ViewArt.atlasPage(2048));
        assertEquals(2048, ViewArt.atlasPage(3000));
    }
}
