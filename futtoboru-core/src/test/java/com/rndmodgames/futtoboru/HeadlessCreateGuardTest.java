package com.rndmodgames.futtoboru;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * FIX-HEADLESS: Jenkins #331-#333 timed out in StatPanelsLayoutTest's BaseTest.preload because view tests that ran
 * before it (DiveViewTest, Anim06Test) left {@link NoGl}'s mock GL in the static {@code Gdx.gl}; create() then built
 * the splash screen, its SpriteBatch shader failed on the mock and the app thread died before the latch.
 */
class HeadlessCreateGuardTest {

    @Test
    void aMockGlLeftByAnEarlierTestDoesNotBreakTheNextHeadlessCreate() {
        NoGl.install(); // what a leaking test left behind, in the failing Jenkins order
        try {
            BaseTest.preload();
            assertNotNull(BaseTest.application.getScriptsManager(), "create() finished");
        } finally {
            NoGl.uninstall();
        }
    }

    @Test
    void aCreateThatThrowsFailsAtOnceWithItsOwnException() {
        Application previous = Gdx.app;
        long start = System.nanoTime();
        try {
            new BaseTest.Headless(new ApplicationAdapter() {
                @Override
                public void create() {
                    throw new IllegalArgumentException("create blew up");
                }
            }, new HeadlessApplicationConfiguration());
            IllegalStateException e = assertThrows(IllegalStateException.class, BaseTest::awaitHeadlessCreate);
            assertTrue(e.getCause() instanceof IllegalArgumentException, String.valueOf(e));
            assertEquals("create blew up", e.getCause().getMessage());
            assertTrue(System.nanoTime() - start < 10_000_000_000L, "no 60 s timeout");
        } finally {
            Gdx.app = previous;
        }
    }

    @Test
    void anInstallInsideAnotherDoesNotLeaveTheMockBehind() {
        BaseTest.clearLeftoverGl();
        NoGl.install();
        NoGl.install();
        NoGl.uninstall();
        assertEquals(null, Gdx.gl, "uninstall restores the GL from before the first install");
    }
}
