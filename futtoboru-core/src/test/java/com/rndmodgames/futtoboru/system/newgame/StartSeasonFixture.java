package com.rndmodgames.futtoboru.system.newgame;

import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * START-1892 test data: since PACK-92 the shipped {@code season-1892-93} start pack (built from staging by
 * {@code tools/data/build_start_pack.py}) declares 1892-93 as a start season, so the tests read the shipped data; the
 * test-only fixture pack {@code fixture.start-1892} it replaced is gone.
 */
public final class StartSeasonFixture {

    /** the start season the shipped pack adds */
    public static final String SEASON = "1892-93";

    private StartSeasonFixture() {
    }

    /** the shipped data (core plus the start-season packs) */
    public static GameData data() {
        return GameData.loadDefault();
    }
}
