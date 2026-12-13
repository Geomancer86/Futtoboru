package com.rndmodgames;

import java.io.File;
import java.util.Locale;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.shell.AccessOptions;
import com.rndmodgames.futtoboru.ui.shell.ShellOptions;
import com.rndmodgames.futtoboru.ui.shell.ShellTheme;

/**
 * Preferences Manager v1
 * 
 * Graphic Settings: fullscreen, resolution, UI scale, front-end theme and reduce motion. (U-20d: the DarkBlade
 * RPG switches - day/night tint, damage counters, debug sight - are gone with their keys.)
 * 
 * @author Geomancer86
 */
public class PreferencesManager {

	public Preferences prefs;
	
	// This is the Preferences File Name on User Filesystem 
	public static final String PREFERENCES_NAME = "Futtuboru Preferences";
	/** The folder of the preferences file, under the user's home (libGDX external files) */
	public static final String PREFERENCES_DIR = ".prefs/";

	/**
	 * FIX-PREFS: "true" keeps every preference of this JVM in memory ({@link MemoryPreferences}), starting from the
	 * game's defaults; set by the test run (surefire and a JUnit extension), so tests never read or write the
	 * machine's saved settings.
	 */
	public static final String MEMORY_PROPERTY = "futtoboru.prefs.memory";

	/** FIX-PREFS: the in-memory preferences of the latest {@link #PreferencesManager()} in memory mode */
	private static MemoryPreferences memory;
	
	// GRAPHIC SETTINGS
	public static final String SETTINGS_FULLSCREEN_PREF = "settings.fullscreen";
	public static final String SETTINGS_RESOLUTION_PREF = "settings.resolution";
	/** FULLSCREEN-2X: "enabled" once the player applied a window mode in Settings; that choice is never overridden */
	public static final String SETTINGS_WINDOW_CHOSEN_PREF = "settings.window_chosen";
	/** U-03a: "0" = Auto (UiScale.AUTO), "1.0" = 100%, "2.0" = 200%; global, not per save game */
	public static final String SETTINGS_UI_SCALE_PREF = "settings.ui_scale";
	/** SET-QOL: "enabled" (default) or "disabled"; the desktop launcher reads it before the window opens */
	public static final String SETTINGS_VSYNC_PREF = "settings.vsync";
	/** SET-QOL: the frame limit in frames per second, "30", "60", "120" or "0" (unlimited, default) */
	public static final String SETTINGS_FRAME_LIMIT_PREF = "settings.frame_limit";

	/** U-20a: the front-end theme id (ui/themes/<id>.json); the default is ShellTheme.DEFAULT_ID */
	public static final String UI_THEME_PREF = "ui.theme";
	/** U-20a: "enabled" turns the screen fade and the pops off */
	public static final String UI_REDUCE_MOTION_PREF = "ui.reduce_motion";
	public static final String UI_TEXT_SIZE_PREF = "ui.text_size";
	public static final String UI_HIGH_CONTRAST_PREF = "ui.high_contrast";
	public static final String UI_COLOUR_BLIND_PREF = "ui.colour_blind_safe";
	public static final String UI_LARGE_BALL_PREF = "ui.large_ball";

	/** U-13: "instant" (Classic, default) or "ecs" (New, beta) */
	public static final String SETTINGS_MATCH_ENGINE_PREF = "settings.match_engine";

	/** DESK-01d: "enabled" shows figures beside the words (R-FUT-D19); off by default */
	public static final String GAME_SHOW_FIGURES_PREF = "game.show_figures";
	/** CRAM-FIGURES: WORDS / WORDS_STARS / FIGURES; supersedes the on/off above */
	public static final String GAME_FIGURES_MODE_PREF = "game.figures_mode";
	/** CRAM-MONEY: how money is written (SD or DECIMAL); a preference, not a save field */
	public static final String GAME_MONEY_FORMAT_PREF = "game.money_format";
	/** FIN-WORDS: the £sd style, LEDGER (default) or SHORT */
	public static final String GAME_LSD_STYLE_PREF = "game.lsd_style";
	/** FIN-WORDS: "enabled" shows today's value of a sum on hover (an anachronism); off by default */
	public static final String GAME_TODAY_VALUE_PREF = "game.today_value";
	public static final String GAME_RESULTS_DIGEST_PREF = "game.results_digest";
	public static final String GAME_CONTINUE_FEED_PREF = "game.continue_feed";
	/** ARG-PLAY-4: "disabled" hides the "(about £X)" line of a non-£ career; on by default */
	public static final String GAME_POUND_LINE_PREF = "game.pound_line";
	/** QM-01 (D82 Q-7): "disabled" hides the quiet record marks (estimated, N of M from the record ...); on by default */
	public static final String GAME_RECORD_MARKS_PREF = "game.record_marks";
	/** DESK-01d: prefix of the stop rules, "game.stop.fixtures" ...; "disabled" lets that kind of letter pass a run */
	public static final String GAME_STOP_PREF = "game.stop.";
	/** MD-02c: the match feed level, "KEY", "EXTENDED" (default) or "FULL" (MatchEventLevel names) */
	public static final String GAME_FEED_LEVEL_PREF = "game.feed_level";
	public static final String GAME_LABEL_MODE_PREF = "game.label_mode";
	public static final String GAME_FOLLOW_MODE_PREF = "game.follow_mode";
	/** SUB-INSTANT-STOP: "Ask me at 60' and 75'" (default off) */
	public static final String GAME_ASK_AT_STOPS_PREF = "game.ask_at_stops";
	/** MD-01i: the minute ticker's mode (key events / all voices) and speed */
	public static final String GAME_TICKER_MODE_PREF = "game.ticker_mode";
	public static final String GAME_TICKER_SPEED_PREF = "game.ticker_speed";
	/** STAT-WIDGETS: the watch screen's stat panels, which show and where (StatPanelLayout.encode) */
	public static final String GAME_STAT_PANELS_PREF = "game.stat_panels";
	/** SET-QOL: OFF, MONTHLY (default) or WEEKLY (GameOptions.AutosaveMode names) */
	public static final String GAME_AUTOSAVE_PREF = "game.autosave";
	/** VH-2a: SHOWN (default) or SOFTENED (GameOptions.ViceMode names) */
	public static final String GAME_VICE_MODE_PREF = "game.vice_mode";
	/** SET-QOL: the last speed picked on the watch screen, "1", "2" or "4" */
	public static final String GAME_WATCH_SPEED_PREF = "game.watch_speed";

	// SOUND SETTINGS (SND-10: every sound key lives in SoundLevels; the master key is the old one)
	public static final String SETTINGS_MASTER_SOUND_LEVEL_PREF = com.rndmodgames.futtoboru.audio.SoundLevels.MASTER_PREF;
	
	// MODS SETTINGS
	public static final String SETTINGS_LANGUAGE_BUNDLE_PREF = "settings.language_bundle";
	
	// TOGGLE SETTINGS
	public static final String ENABLED = "enabled";
	public static final String DISABLED = "disabled";
	
	// DEFAULT VALUES
	public static String DEFAULT_RESOLUTION = UiScale.DEFAULT_RESOLUTION; // D18: 1280x720 minimum and default
	public static String DEFAULT_LOCALE = "en_US";
	
	/** For tests: backed by the given preferences instead of the libGDX file */
	public PreferencesManager(Preferences prefs) {

		this.prefs = prefs;
	}

	public PreferencesManager() {
		
		if (inMemory()) {
			// FIX-PREFS: a new game application starts from the defaults, whatever an earlier test saved
			synchronized (PreferencesManager.class) {
				memory = new MemoryPreferences();
			}
		}
		prefs = open();
		
		// create default preferences file to avoid null pointers
		if (prefs == null) {
		    
		    Log.info(Log.SYSTEM_CONFIG, "PREFS IS NULL");
		}
		
		// PreferencesManager logging - use System.out directly to avoid circular dependency
		// (DebugLogManager may not be initialized yet, and DebugLogManager uses PreferencesManager)
		// This will be migrated to DebugLogManager later if needed, but must be done carefully
		Log.info(Log.SYSTEM_CONFIG, "[PreferencesManager] Preferences file is: " + PREFERENCES_NAME);
	}
	
	/** FIX-PREFS: true when preferences live in memory only (the test run) */
	public static boolean inMemory() {

		return Boolean.getBoolean(MEMORY_PROPERTY);
	}

	/**
	 * FIX-PREFS: the game's preferences, the one way to open them: the user's file, or in memory in the test run
	 */
	public static synchronized Preferences open() {

		if (inMemory()) {
			if (memory == null) {
				memory = new MemoryPreferences();
			}
			return memory;
		}
		return Gdx.app.getPreferences(PREFERENCES_NAME);
	}

	/** FIX-PREFS: the user's preferences file (where the desktop and headless backends keep it) */
	public static File preferencesFile() {

		return new File(System.getProperty("user.home"), PREFERENCES_DIR + PREFERENCES_NAME);
	}

	/**
	 * Returns the RESOLUTION preference, at least 1280x720 (D18): a missing, malformed or smaller saved value (an old
	 * "640x480") is replaced by the default and saved.
	 */
	public String getResolution() {

		String saved = prefs.getString(SETTINGS_RESOLUTION_PREF, null);
		String resolution = UiScale.sanitizeResolution(saved);
		
		if (!resolution.equals(saved)) {
			updateUserPreference(SETTINGS_RESOLUTION_PREF, resolution);
		}
		
		return resolution;
	}
	
	/**
	 * Returns the UI scale setting (U-03a): {@link UiScale#AUTO} (the default) or 1 / 2
	 */
	public float getUiScale() {
		
		String raw = prefs.getString(SETTINGS_UI_SCALE_PREF, null);
		if (raw != null && !raw.isEmpty()) {
			try {
				return UiScale.normalize(Float.parseFloat(raw));
			} catch (NumberFormatException malformed) {
				Log.warn(Log.SYSTEM_CONFIG, "[PreferencesManager] bad UI scale '" + raw + "', using Auto");
			}
		}
		return UiScale.AUTO;
	}
	
	/**
	 * Saves the UI scale setting: {@link UiScale#AUTO} or a step (snapped to 1 or 2)
	 */
	public void updateUiScale(float scale) {
		
		updateUserPreference(SETTINGS_UI_SCALE_PREF, Float.toString(UiScale.normalize(scale)));
	}
	
	/**
	 * Toggles the FULLSCREEN user preference
	 */
	public void updateFullScreen(boolean fullscreen) {
		
		updateUserPreference(SETTINGS_FULLSCREEN_PREF, fullscreen ? ENABLED : DISABLED);
	}
	
	/**
	 * FULLSCREEN-2X: the player applied a window mode in Settings; the launcher no longer picks one by display size
	 */
	public void markWindowChosen() {
		
		updateUserPreference(SETTINGS_WINDOW_CHOSEN_PREF, ENABLED);
	}
	
	/**
	 * Returns the FULLSCREEN preference
	 */
	public boolean getFullscreen() {
		
		boolean fullscreen = false;

		if (prefs.getString(SETTINGS_FULLSCREEN_PREF) != null) {
		    
			if (prefs.getString(SETTINGS_FULLSCREEN_PREF).equals(ENABLED)) {
			    
				fullscreen = true;
				
			} else if (prefs.getString(SETTINGS_FULLSCREEN_PREF).equals(DISABLED)) {
			    
				fullscreen = false;
				
			}
			
		} else {
		    
			// Default to windowed mode
			fullscreen = false;
			
			prefs.putString(SETTINGS_FULLSCREEN_PREF, DISABLED);
		}
		
		return fullscreen;
	}
	
	/**
	 * Returns the match engine setting (U-13): "ecs" or "instant" (the default)
	 */
	public String getMatchEngine() {

		return "ecs".equals(prefs.getString(SETTINGS_MATCH_ENGINE_PREF, null)) ? "ecs" : "instant";
	}

	/**
	 * Saves the match engine setting (U-13) and applies it to the matches played from now on
	 */
	public void updateMatchEngine(String id) {

		String engine = "ecs".equals(id) ? "ecs" : "instant";
		updateUserPreference(SETTINGS_MATCH_ENGINE_PREF, engine);
		MatchEngines.applyPreference(engine);
	}

	/**
	 * Returns the front-end theme id (U-20a); {@link ShellTheme#DEFAULT_ID} when none or unknown
	 */
	public String getUiTheme() {

		return ShellOptions.normalize(prefs.getString(UI_THEME_PREF, null));
	}

	/**
	 * Saves the front-end theme id (U-20a) and makes it the current one
	 */
	public void updateUiTheme(String id) {

		String theme = ShellOptions.normalize(id);
		ShellOptions.setThemeId(theme);
		updateUserPreference(UI_THEME_PREF, theme);
	}

	/**
	 * Returns the reduce motion setting (U-20a): no screen fade, no pops; off by default
	 */
	public boolean getReducedMotion() {

		return ENABLED.equals(prefs.getString(UI_REDUCE_MOTION_PREF, null));
	}

	/**
	 * Saves the reduce motion setting (U-20a) and applies it at once
	 */
	public void updateReducedMotion(boolean reduced) {

		ShellOptions.setReducedMotion(reduced);
		updateUserPreference(UI_REDUCE_MOTION_PREF, reduced ? ENABLED : DISABLED);
	}

	/** CRAM-MATCH-UI: a saved Match setting ({@link com.rndmodgames.futtoboru.ui.gfx.MatchGraphics}), null when none */
	public String getMatchSetting(String id) {

		return prefs.getString(com.rndmodgames.futtoboru.ui.gfx.MatchGraphics.prefKey(id), null);
	}

	/** CRAM-MATCH-UI: saves a Match setting; the watched match reads it when it opens */
	public void updateMatchSetting(String id, String value) {

		updateUserPreference(com.rndmodgames.futtoboru.ui.gfx.MatchGraphics.prefKey(id), value);
	}

	/** CRAM-ACC: the text size id (small, normal, large); normal by default */
	public String getTextSize() {

		return AccessOptions.normalize(prefs.getString(UI_TEXT_SIZE_PREF, null));
	}

	public void updateTextSize(String id) {

		String size = AccessOptions.normalize(id);
		AccessOptions.setTextSize(size);
		updateUserPreference(UI_TEXT_SIZE_PREF, size);
	}

	/** CRAM-ACC: high contrast; off by default */
	public boolean getHighContrast() {

		return ENABLED.equals(prefs.getString(UI_HIGH_CONTRAST_PREF, null));
	}

	public void updateHighContrast(boolean on) {

		AccessOptions.setHighContrast(on);
		updateUserPreference(UI_HIGH_CONTRAST_PREF, on ? ENABLED : DISABLED);
	}

	/** CRAM-ACC: colour-blind-safe ratings (blue to orange); off by default */
	public boolean getColourBlindSafe() {

		return ENABLED.equals(prefs.getString(UI_COLOUR_BLIND_PREF, null));
	}

	public void updateColourBlindSafe(boolean on) {

		AccessOptions.setColourBlindSafe(on);
		updateUserPreference(UI_COLOUR_BLIND_PREF, on ? ENABLED : DISABLED);
	}

	/** FUT-03 D-06: the match ball drawn larger; off by default */
	public boolean getLargeBall() {

		return ENABLED.equals(prefs.getString(UI_LARGE_BALL_PREF, null));
	}

	public void updateLargeBall(boolean on) {

		AccessOptions.setLargeBall(on);
		updateUserPreference(UI_LARGE_BALL_PREF, on ? ENABLED : DISABLED);
	}

	/**
	 * CRAM-FIGURES: the figures dial; words and stars by default. An old save of the DESK-01d on/off maps on (on:
	 * figures, off or unset: words and stars).
	 */
	public com.rndmodgames.futtoboru.system.GameOptions.FiguresMode getFiguresMode() {

		String saved = prefs.getString(GAME_FIGURES_MODE_PREF, null);
		if (saved != null) {
			return com.rndmodgames.futtoboru.system.GameOptions.FiguresMode.parse(saved);
		}
		return ENABLED.equals(prefs.getString(GAME_SHOW_FIGURES_PREF, null))
				? com.rndmodgames.futtoboru.system.GameOptions.FiguresMode.FIGURES
				: com.rndmodgames.futtoboru.system.GameOptions.DEFAULT_FIGURES_MODE;
	}

	/** CRAM-FIGURES: saves the figures dial and applies it at once */
	public void updateFiguresMode(com.rndmodgames.futtoboru.system.GameOptions.FiguresMode mode) {

		com.rndmodgames.futtoboru.system.GameOptions.setFiguresMode(mode);
		updateUserPreference(GAME_FIGURES_MODE_PREF, com.rndmodgames.futtoboru.system.GameOptions.figuresMode().name());
	}

	/** CRAM-MONEY: the money format; pounds, shillings and pence by default */
	public com.rndmodgames.futtoboru.system.GameOptions.MoneyFormat getMoneyFormat() {

		return com.rndmodgames.futtoboru.system.GameOptions.MoneyFormat.parse(prefs.getString(GAME_MONEY_FORMAT_PREF, null));
	}

	/** CRAM-MONEY: saves the money format and applies it at once */
	public void updateMoneyFormat(com.rndmodgames.futtoboru.system.GameOptions.MoneyFormat format) {

		com.rndmodgames.futtoboru.system.GameOptions.setMoneyFormat(format);
		updateUserPreference(GAME_MONEY_FORMAT_PREF, com.rndmodgames.futtoboru.system.GameOptions.moneyFormat().name());
	}

	/** FIN-WORDS: the £sd style; the ledger by default */
	public com.rndmodgames.futtoboru.system.GameOptions.LsdStyle getLsdStyle() {

		return com.rndmodgames.futtoboru.system.GameOptions.LsdStyle.parse(prefs.getString(GAME_LSD_STYLE_PREF, null));
	}

	/** FIN-WORDS: saves the £sd style and applies it at once */
	public void updateLsdStyle(com.rndmodgames.futtoboru.system.GameOptions.LsdStyle style) {

		com.rndmodgames.futtoboru.system.GameOptions.setLsdStyle(style);
		updateUserPreference(GAME_LSD_STYLE_PREF, com.rndmodgames.futtoboru.system.GameOptions.lsdStyle().name());
	}

	/** FIN-WORDS: today's value on hover; off by default */
	public boolean getTodayValue() {

		return ENABLED.equals(prefs.getString(GAME_TODAY_VALUE_PREF, null));
	}

	/** FIN-WORDS: saves the today's-value hover and applies it at once */
	public void updateTodayValue(boolean on) {

		com.rndmodgames.futtoboru.system.GameOptions.setTodayValue(on);
		updateUserPreference(GAME_TODAY_VALUE_PREF, on ? ENABLED : DISABLED);
	}

	/** ARG-PLAY-4: the "(about £X)" line under sums in a non-£ career; on by default */
	public boolean getPoundLine() {

		return !DISABLED.equals(prefs.getString(GAME_POUND_LINE_PREF, null));
	}

	/** ARG-PLAY-4: saves the £ comparison line and applies it at once */
	public void updatePoundLine(boolean on) {

		com.rndmodgames.futtoboru.system.GameOptions.setPoundLine(on);
		updateUserPreference(GAME_POUND_LINE_PREF, on ? ENABLED : DISABLED);
	}

	/** QM-01: the quiet record marks; on by default */
	public boolean getRecordMarks() {

		return !DISABLED.equals(prefs.getString(GAME_RECORD_MARKS_PREF, null));
	}

	/** QM-01: saves the record marks switch and applies it at once */
	public void updateRecordMarks(boolean on) {

		com.rndmodgames.futtoboru.system.GameOptions.setRecordMarks(on);
		updateUserPreference(GAME_RECORD_MARKS_PREF, on ? ENABLED : DISABLED);
	}

	/** QOL-INBOX: other clubs' results in one weekly digest; on by default */
	public boolean getResultsDigest() {

		return !DISABLED.equals(prefs.getString(GAME_RESULTS_DIGEST_PREF, null));
	}

	/** QOL-INBOX: saves the results-digest choice and applies it at once */
	public void updateResultsDigest(boolean on) {

		com.rndmodgames.futtoboru.system.GameOptions.setResultsDigest(on);
		updateUserPreference(GAME_RESULTS_DIGEST_PREF, on ? ENABLED : DISABLED);
	}

	/** CT-02: the live feed of the Continue ticker; on by default */
	public boolean getContinueFeed() {

		return !DISABLED.equals(prefs.getString(GAME_CONTINUE_FEED_PREF, null));
	}

	/** CT-02: saves the feed choice and applies it at once */
	public void updateContinueFeed(boolean on) {

		com.rndmodgames.futtoboru.system.GameOptions.setContinueFeed(on);
		updateUserPreference(GAME_CONTINUE_FEED_PREF, on ? ENABLED : DISABLED);
	}

	/** DESK-01d (kept): true in the figures mode */
	public boolean getShowFigures() {

		return getFiguresMode() == com.rndmodgames.futtoboru.system.GameOptions.FiguresMode.FIGURES;
	}

	/** DESK-01d (kept): on is the figures mode, off words and stars */
	public void updateShowFigures(boolean show) {

		updateFiguresMode(show ? com.rndmodgames.futtoboru.system.GameOptions.FiguresMode.FIGURES : com.rndmodgames.futtoboru.system.GameOptions.DEFAULT_FIGURES_MODE);
	}

	/** DESK-01d: true unless the stop rule {@code id} was switched off */
	public boolean getStopRule(String id) {

		return !DISABLED.equals(prefs.getString(GAME_STOP_PREF + id, null));
	}

	/** DESK-01d: saves a stop rule and applies it at once */
	public void updateStopRule(com.rndmodgames.futtoboru.system.GameOptions.StopRule rule, boolean stop) {

		com.rndmodgames.futtoboru.system.GameOptions.setStop(rule, stop);
		updateUserPreference(GAME_STOP_PREF + rule.id(), stop ? ENABLED : DISABLED);
	}

	/** MD-02c: the saved match feed level; EXTENDED when none or unknown */
	public com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel getFeedLevel() {

		return com.rndmodgames.futtoboru.system.GameOptions.parseFeedLevel(prefs.getString(GAME_FEED_LEVEL_PREF, null));
	}

	/** MD-02c: saves the match feed level and applies it at once */
	public void updateFeedLevel(com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel level) {

		com.rndmodgames.futtoboru.system.GameOptions.setFeedLevel(level);
		updateUserPreference(GAME_FEED_LEVEL_PREF, com.rndmodgames.futtoboru.system.GameOptions.feedLevel().name());
	}

	/** MD-01e: the saved way to follow a match; minute by minute when none or unknown */
	public com.rndmodgames.futtoboru.system.GameOptions.FollowMode getFollowMode() {

		return com.rndmodgames.futtoboru.system.GameOptions.FollowMode.parse(prefs.getString(GAME_FOLLOW_MODE_PREF, null));
	}

	/** SUB-INSTANT-STOP: the saved "Ask me at 60' and 75'" option; off when none */
	public boolean getAskAtStops() {

		return Boolean.parseBoolean(prefs.getString(GAME_ASK_AT_STOPS_PREF, "false"));
	}

	/** SUB-INSTANT-STOP: saves the option and applies it at once */
	public void updateAskAtStops(boolean ask) {

		com.rndmodgames.futtoboru.system.GameOptions.setAskAtStops(ask);
		updateUserPreference(GAME_ASK_AT_STOPS_PREF, Boolean.toString(ask));
	}

	/** MD-01e: saves the way to follow a match and applies it at once */
	public void updateFollowMode(com.rndmodgames.futtoboru.system.GameOptions.FollowMode mode) {

		com.rndmodgames.futtoboru.system.GameOptions.setFollowMode(mode);
		updateUserPreference(GAME_FOLLOW_MODE_PREF, com.rndmodgames.futtoboru.system.GameOptions.followMode().name());
	}

	/** MD-01i: the saved minute-ticker mode; all voices when none or unknown */
	public com.rndmodgames.futtoboru.system.GameOptions.TickerMode getTickerMode() {

		return com.rndmodgames.futtoboru.system.GameOptions.TickerMode.parse(prefs.getString(GAME_TICKER_MODE_PREF, null));
	}

	/** MD-01i: saves the minute-ticker mode and applies it at once */
	public void updateTickerMode(com.rndmodgames.futtoboru.system.GameOptions.TickerMode mode) {

		com.rndmodgames.futtoboru.system.GameOptions.setTickerMode(mode);
		updateUserPreference(GAME_TICKER_MODE_PREF, com.rndmodgames.futtoboru.system.GameOptions.tickerMode().name());
	}

	/** STAT-WIDGETS: the saved stat-panel layout (the defaults when none or damaged) */
	public com.rndmodgames.futtoboru.match.watch.StatPanelLayout getStatPanels() {

		return com.rndmodgames.futtoboru.match.watch.StatPanelLayout.decode(prefs.getString(GAME_STAT_PANELS_PREF, null));
	}

	/** STAT-WIDGETS: saves the stat-panel layout */
	public void updateStatPanels(com.rndmodgames.futtoboru.match.watch.StatPanelLayout layout) {

		updateUserPreference(GAME_STAT_PANELS_PREF, layout.encode());
	}

	/** MD-01i: the saved minute-ticker speed; normal when none or unknown */
	public com.rndmodgames.futtoboru.system.GameOptions.TickerSpeed getTickerSpeed() {

		return com.rndmodgames.futtoboru.system.GameOptions.TickerSpeed.parse(prefs.getString(GAME_TICKER_SPEED_PREF, null));
	}

	/** MD-01i: saves the minute-ticker speed and applies it at once */
	public void updateTickerSpeed(com.rndmodgames.futtoboru.system.GameOptions.TickerSpeed speed) {

		com.rndmodgames.futtoboru.system.GameOptions.setTickerSpeed(speed);
		updateUserPreference(GAME_TICKER_SPEED_PREF, com.rndmodgames.futtoboru.system.GameOptions.tickerSpeed().name());
	}

	/** MD-02b: the saved name-label mode of the watched match; BALL when none or unknown */
	public com.rndmodgames.futtoboru.match.ecs.view.LabelPass.Mode getLabelMode() {

		return com.rndmodgames.futtoboru.match.ecs.view.LabelPass.Mode.parse(prefs.getString(GAME_LABEL_MODE_PREF, null));
	}

	/** MD-02b: saves the name-label mode and applies it at once */
	public void updateLabelMode(com.rndmodgames.futtoboru.match.ecs.view.LabelPass.Mode mode) {

		com.rndmodgames.futtoboru.system.GameOptions.setLabelMode(mode);
		updateUserPreference(GAME_LABEL_MODE_PREF, com.rndmodgames.futtoboru.system.GameOptions.labelMode().name());
	}

	/** SET-QOL: the saved autosave mode; monthly when none or unknown */
	public com.rndmodgames.futtoboru.system.GameOptions.AutosaveMode getAutosaveMode() {

		return com.rndmodgames.futtoboru.system.GameOptions.AutosaveMode.parse(prefs.getString(GAME_AUTOSAVE_PREF, null));
	}

	/** SET-QOL: saves the autosave mode and applies it at once (the next day the engine advances) */
	public void updateAutosaveMode(com.rndmodgames.futtoboru.system.GameOptions.AutosaveMode mode) {

		com.rndmodgames.futtoboru.system.GameOptions.setAutosaveMode(mode);
		updateUserPreference(GAME_AUTOSAVE_PREF, com.rndmodgames.futtoboru.system.GameOptions.autosaveMode().name());
	}

	/** VH-2a: the saved vices setting; shown when none or unknown */
	public com.rndmodgames.futtoboru.system.GameOptions.ViceMode getViceMode() {

		return com.rndmodgames.futtoboru.system.GameOptions.ViceMode.parse(prefs.getString(GAME_VICE_MODE_PREF, null));
	}

	/** VH-2a: saves the vices setting and applies it at once (the next letter the engine writes) */
	public void updateViceMode(com.rndmodgames.futtoboru.system.GameOptions.ViceMode mode) {

		com.rndmodgames.futtoboru.system.GameOptions.setViceMode(mode);
		updateUserPreference(GAME_VICE_MODE_PREF, com.rndmodgames.futtoboru.system.GameOptions.viceMode().name());
	}

	/** SET-QOL: the last watch speed picked; 1x when none or unknown */
	public double getWatchSpeed() {

		return com.rndmodgames.futtoboru.system.GameOptions.parseWatchSpeed(prefs.getString(GAME_WATCH_SPEED_PREF, null));
	}

	/** SET-QOL: saves the watch speed for the next match */
	public void updateWatchSpeed(double speed) {

		updateUserPreference(GAME_WATCH_SPEED_PREF, com.rndmodgames.futtoboru.system.GameOptions.watchSpeedValue(speed));
	}

	/** SET-QOL: VSync; on when none */
	public boolean getVSync() {

		return com.rndmodgames.futtoboru.ui.shell.DisplayOptions.vsync(prefs.getString(SETTINGS_VSYNC_PREF, null));
	}

	/** SET-QOL: the frame limit ("30", "60", "120", "0" = unlimited); unlimited when none or unknown */
	public String getFrameLimit() {

		return com.rndmodgames.futtoboru.ui.shell.DisplayOptions.frameLimit(prefs.getString(SETTINGS_FRAME_LIMIT_PREF, null));
	}

	/** SET-QOL: saves VSync and the frame limit and puts them in use at once */
	public void updateFrameRate(boolean vsync, String frameLimit) {

		String limit = com.rndmodgames.futtoboru.ui.shell.DisplayOptions.frameLimit(frameLimit);
		prefs.putString(SETTINGS_VSYNC_PREF, vsync ? ENABLED : DISABLED);
		updateUserPreference(SETTINGS_FRAME_LIMIT_PREF, limit);
		com.rndmodgames.futtoboru.ui.shell.DisplayOptions.apply(com.badlogic.gdx.Gdx.graphics, vsync, limit);
	}

	/**
	 * Updates Saved Resolution
	 */
	public void updateScreenResolution(String resolution) {

		updateUserPreference(SETTINGS_RESOLUTION_PREF, resolution);
	}
	
	/** SND-10: the saved sound settings (mute, master, the bus sliders, mute when unfocused); defaults when unset */
	public com.rndmodgames.futtoboru.audio.SoundLevels getSoundLevels() {

		com.rndmodgames.futtoboru.audio.SoundLevels levels = com.rndmodgames.futtoboru.audio.SoundLevels
				.read(key -> prefs.getString(key, null));
		if (prefs.getString(com.rndmodgames.futtoboru.audio.SoundLevels.MIGRATED_PREF, null) == null) {
			// SND-OFF: one-time migration, an install saved before sound went default-off goes silent
			levels = levels.withMuted(true);
			updateSoundLevels(levels);
		}
		return levels;
	}

	/** SND-10: saves every sound setting at once */
	public void updateSoundLevels(com.rndmodgames.futtoboru.audio.SoundLevels levels) {

		levels.write(prefs::putString);
		saveUserPreferences();
	}

	/** The saved master slider 0..100 (SND-10: one master, read through {@link #getSoundLevels()}) */
	public float getMasterSoundLevel() {

		return getSoundLevels().master();
	}

	/** Saves the master slider 0..100 (the same key the Settings Master row writes) */
	public void updateMasterSoundLevel(float level) {

		updateUserPreference(SETTINGS_MASTER_SOUND_LEVEL_PREF,
				Integer.toString(com.rndmodgames.futtoboru.audio.SoundLevels.level(Float.toString(level), 0)));
	}

	/**
	 * Restores the Saved Locale to load on Bundle
	 * 
	 * SETTINGS_LANGUAGE_BUNDLE_PREF
	 * 
	 */
	public Locale getSavedLocale() {
	
		Log.info(Log.SYSTEM_CONFIG, "GETTING SAVED LOCALE FROM PREFERENCES");
		
		Locale locale = null;

		// NOT NULL - NOT EMPTY
		if (prefs.getString(SETTINGS_LANGUAGE_BUNDLE_PREF) != null && !"".equals(prefs.getString(SETTINGS_LANGUAGE_BUNDLE_PREF))) {
			
			locale = new Locale(prefs.getString(SETTINGS_LANGUAGE_BUNDLE_PREF));
			
			Log.info(Log.SYSTEM_CONFIG, "LOCALE RESTORED: " + locale.getLanguage());
			
		} else {
			
			locale = new Locale(DEFAULT_LOCALE);
			prefs.putString(SETTINGS_LANGUAGE_BUNDLE_PREF, DEFAULT_LOCALE);
			
			Log.info(Log.SYSTEM_CONFIG, "LOCALE NOT FOUND - DEFAULT IS : " + locale.getLanguage());
			
			// Save after each change
			saveUserPreferences();
		}

		return locale;
	}
	
	public void saveLocale(Locale locale) {
		
		Log.info(Log.SYSTEM_CONFIG, "SAVING SELECTED LOCALE: " + locale.getLanguage());
		
		prefs.putString(SETTINGS_LANGUAGE_BUNDLE_PREF, locale.getLanguage());
		
		// Save after each change
		saveUserPreferences();
	}
	
	/**
	 * Returns a Saved Preference
	 */
	public String getPreference(String key) {
		
		return prefs.getString(key);
	}
	
	/**
	 * Utility method used to update User Preferences
	 */
	public void updateUserPreference(String key, String value) {
		
		
		prefs.putString(key, value);
		
		// Save after each change
		saveUserPreferences();
	}
	
	/**
	 * Utility method used to bulk save User Preferences on Settings Screen Exit
	 */
	public void saveUserPreferences() {
		// bulk update your preferences
		// NOTE: only will get persisted if you explicitly call the flush() method
		prefs.flush();
	}
}
