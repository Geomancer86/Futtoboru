package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.PreferencesManager;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.MoneyFormat;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/** CRAM-MONEY: the money display format: sd rendering, the toggle, the preference, the Gameplay row. */
@Tag("slow")
class MoneyFormatTest extends BaseTest {

    private static final float[][] SIZES = { { UiScale.AUTO, 1f, 1280, 720 }, { 1f, 1f, 2560, 1440 } };

    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void headless() {
        GdxNativesLoader.load();
        previousGl = Gdx.gl;
        previousGraphics = Gdx.graphics;
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void restore() {
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    @AfterEach
    void resetOptions() {
        GameOptions.reset();
    }

    @Test
    void sdFormatsPoundsShillingsAndPence() {
        assertEquals("£3 7s 6d", Money.formatSd(new BigDecimal("3.375")));
        assertEquals("£0", Money.formatSd(BigDecimal.ZERO));
        assertEquals("£0", Money.formatSd(null));
        assertEquals("£5", Money.formatSd(new BigDecimal("5")));
        assertEquals("£1,200", Money.formatSd(new BigDecimal("1200.00")));
        assertEquals("6d", Money.formatSd(new BigDecimal("0.025")));
        assertEquals("1s", Money.formatSd(new BigDecimal("0.05")));
        assertEquals("£2 5s", Money.formatSd(new BigDecimal("2.25")));
        assertEquals("£3 0s 6d", Money.formatSd(new BigDecimal("3.025")));
        assertEquals("£3 7s", Money.formatSd(new BigDecimal("3.35")));
        assertEquals("-£1 5s 6d", Money.formatSd(new BigDecimal("-1.275")));
    }

    @Test
    void theToggleFlipsEveryLabelAndDefaultsToSd() {
        assertEquals(MoneyFormat.SD, GameOptions.DEFAULT_MONEY_FORMAT);
        assertEquals(MoneyFormat.SD, MoneyFormat.parse("nonsense"));
        assertEquals("money_format_decimal", MoneyFormat.DECIMAL.labelKey());
        BigDecimal amount = new BigDecimal("3.375");
        assertEquals("£3 7s 6d", Money.format(amount));
        assertEquals("£3 7s 6d", GameFormat.money(amount));
        GameOptions.setMoneyFormat(MoneyFormat.DECIMAL);
        assertEquals("£3.38", Money.format(amount));
        assertEquals("£3.38", GameFormat.money(amount));
        assertEquals(new BigDecimal("3.375"), amount, "the stored amount is never touched");
    }

    @Test
    void theMoneyFormatIsAPreference() {
        PreferencesManager prefs = application.preferences;
        prefs.prefs.remove(PreferencesManager.GAME_MONEY_FORMAT_PREF);
        assertEquals(MoneyFormat.SD, prefs.getMoneyFormat());
        prefs.updateMoneyFormat(MoneyFormat.DECIMAL);
        assertEquals(MoneyFormat.DECIMAL, GameOptions.moneyFormat());
        GameOptions.reset();
        GameOptions.load(prefs);
        assertEquals(MoneyFormat.DECIMAL, GameOptions.moneyFormat(), "loaded");
        prefs.prefs.remove(PreferencesManager.GAME_MONEY_FORMAT_PREF);
    }

    @Test
    void theGameplayTabHasTheMoneyFormatRow() {
        for (float[] size : SIZES) {
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            int w = (int) size[2];
            int h = (int) size[3];
            graphics.set(w, h);
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                settings.resize(w, h);
                int tab = settings.tabIndex(SettingsScreen.TAB_GAMEPLAY);
                assertTrue(tab >= 0, "a Gameplay tab");
                settings.showTabNow(tab);
                settings.resize(w, h);
                settings.render(1 / 60f);
                String where = w + "x" + h;
                Set<String> texts = new HashSet<>();
                check(settings.stage().getRoot(), where, texts);
                for (String key : new String[] { "settings_money_format", "money_format_sd", "money_format_decimal",
                        "settings_money_lsd_style", "settings_money_lsd_style_ledger",
                        "settings_money_lsd_style_short", "settings_today_value" }) {
                    assertTrue(texts.contains(LanguageModLoader.getValue(key)), where + ": " + key);
                }
            } finally {
                settings.dispose();
            }
        }
    }

    private static void check(Actor actor, String where, Set<String> texts) {
        if (!actor.isVisible()) {
            return;
        }
        if (actor instanceof Label label) {
            texts.add(label.getText().toString());
            assertFalse(label.getText().toString().matches("[a-z][a-z0-9]*(_[a-z0-9]+)+"),
                    where + ": raw key " + label.getText());
        }
        if (actor instanceof ScrollPane pane && pane.getActor() != null) {
            assertEquals(0f, pane.getMaxX(), 1f, where + ": scrolls sideways");
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                check(child, where, texts);
            }
        }
    }
}
