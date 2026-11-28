package com.rndmodgames;

import java.util.Locale;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.rndmodgames.darkblade.screens.tables.SoundSettingsTable;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.shell.ShellOptions;
import com.rndmodgames.futtoboru.ui.shell.ShellTheme;

/**
 * Preferences Manager v1
 * 
 * Graphic Settings:
 * 		- FULLSCREEN 					[DONE]
 * 		- RESOLUTION 					[DONE]
 * 		- DAY NIGHT CYCLE			 	[DONE]
 * 		- SHADOWS 						[DONE-TODO MIGRATE]
 * 		- DAMAGE COUNTERS				[WIP]
 * 		- DEBUG PHYSICS 				[DONE-TODO MIGRATE]
 * 		- DEBUG PATH FINDING 			[DONE-TODO MIGRATE]
 * 		- DEBUG SIGHT RENDERING 		[DONE]
 * 		- DEBUG TABLE RENDERING 		[DONE-TODO MIGRATE]
 * 
 * @author Geomancer86
 */
public class PreferencesManager {

	public Preferences prefs;
	
	// This is the Preferences File Name on User Filesystem 
	public static final String PREFERENCES_NAME = "Futtuboru Preferences";
	
	// GRAPHIC SETTINGS
	public static final String SETTINGS_FULLSCREEN_PREF = "settings.fullscreen";
	public static final String SETTINGS_RESOLUTION_PREF = "settings.resolution";
	/** U-03a: "0" = Auto (UiScale.AUTO), "1.0" = 100%, "2.0" = 200%; global, not per save game */
	public static final String SETTINGS_UI_SCALE_PREF = "settings.ui_scale";
	public static final String SETTINGS_DAY_NIGHT_RENDERING_PREF = "settings.day_night_cycle_rendering";
	public static final String SETTINGS_DAMAGE_COUNTERS_RENDERING_PREF = "settings.damage_counters_rendering";
	public static final String SETTINGS_DEBUG_SIGHT_PREF = "settings.debug_sight_rendering";
	
	/** U-20a: the front-end theme id (ui/themes/<id>.json); the default is ShellTheme.DEFAULT_ID */
	public static final String UI_THEME_PREF = "ui.theme";
	/** U-20a: "enabled" turns the screen fade and the pops off */
	public static final String UI_REDUCE_MOTION_PREF = "ui.reduce_motion";

	/** U-13: "instant" (Classic, default) or "ecs" (New, beta) */
	public static final String SETTINGS_MATCH_ENGINE_PREF = "settings.match_engine";

	// SOUND SETTINGS
	public static final String SETTINGS_MASTER_SOUND_LEVEL_PREF = "settings.master_sound_level";
	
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
		
		prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
		
		// create default preferences file to avoid null pointers
		if (prefs == null) {
		    
		    Log.info(Log.SYSTEM_CONFIG, "PREFS IS NULL");
		}
		
		// PreferencesManager logging - use System.out directly to avoid circular dependency
		// (DebugLogManager may not be initialized yet, and DebugLogManager uses PreferencesManager)
		// This will be migrated to DebugLogManager later if needed, but must be done carefully
		Log.info(Log.SYSTEM_CONFIG, "[PreferencesManager] Preferences file is: " + PREFERENCES_NAME);
	}
	
	/**
	 * Toggles the Damage Counters Rendering Preference
	 */
	public void toggleDamageCountersRendering(boolean damageCounterRender) {
		
		updateUserPreference(SETTINGS_DAMAGE_COUNTERS_RENDERING_PREF, damageCounterRender ? ENABLED : DISABLED);
	}
	
	/**
	 * Returns the Damage Counters Rendering Preference
	 */
	public boolean getDamageCountersRendering() {
		
		boolean damageCountersRendering = false;
		
		if (prefs.getString(SETTINGS_DAMAGE_COUNTERS_RENDERING_PREF) != null) {
		
			if (prefs.getString(SETTINGS_DAMAGE_COUNTERS_RENDERING_PREF).equals(ENABLED)) {
				damageCountersRendering = true;
			} else if (prefs.getString(SETTINGS_DAMAGE_COUNTERS_RENDERING_PREF).equals(DISABLED)) {
				damageCountersRendering = false;
			}
		} else {
			// Sight Debug Rendering Disabled By Default
			damageCountersRendering = false;
			prefs.putString(SETTINGS_DAMAGE_COUNTERS_RENDERING_PREF, DISABLED);
		}
		
		return damageCountersRendering;
	}
	
	/**
	 * Toggles the DEBUG_SIGHT preference
	 */
	public void toggleDebugSight(boolean debugSight) {
		
		updateUserPreference(SETTINGS_DEBUG_SIGHT_PREF, debugSight ? ENABLED : DISABLED);
	}
	
	/**
	 * Returns the DEBUG_SIGHT preference
	 */
	public boolean getDebugSight() {
		
		boolean debugSight = false;
		
		if (prefs.getString(SETTINGS_DEBUG_SIGHT_PREF) != null) {
		
			if (prefs.getString(SETTINGS_DEBUG_SIGHT_PREF).equals(ENABLED)) {
				debugSight = true;
			} else if (prefs.getString(SETTINGS_DEBUG_SIGHT_PREF).equals(DISABLED)) {
				debugSight = false;
			}
		} else {
			// Sight Debug Rendering Disabled By Default
			debugSight = false;
			prefs.putString(SETTINGS_DEBUG_SIGHT_PREF, DISABLED);
		}
		
		return debugSight;
	}
	
	/**
	 * Returns the DAY_NIGHT_RENDERING preference
	 */
	public boolean getDayNightRendering() {
		
		boolean dayNightRendering = false;
		
		if (prefs.getString(SETTINGS_DAY_NIGHT_RENDERING_PREF) != null) {
		
			if (prefs.getString(SETTINGS_DAY_NIGHT_RENDERING_PREF).equals(ENABLED)) {
				dayNightRendering = true;
			} else if (prefs.getString(SETTINGS_DAY_NIGHT_RENDERING_PREF).equals(DISABLED)) {
				dayNightRendering = false;
			}
		} else {
			// Day-Night Rendering Disabled By Default
			dayNightRendering = false;
			prefs.putString(SETTINGS_DAY_NIGHT_RENDERING_PREF, DISABLED);
		}
		
		return dayNightRendering;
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

	/**
	 * Updates Saved Resolution
	 */
	public void updateScreenResolution(String resolution) {

		updateUserPreference(SETTINGS_RESOLUTION_PREF, resolution);
	}
	
	/**
	 * Get Saved Master Sound Level
	 */
	public float getMasterSoundLevel() {
		
		float masterSoundLevel = SoundSettingsTable.DEFAULT_MASTER_SOUND;
		
		if (prefs.getString(SETTINGS_MASTER_SOUND_LEVEL_PREF) != null && !"".equals(prefs.getString(SETTINGS_MASTER_SOUND_LEVEL_PREF))) {
			
			masterSoundLevel = Float.parseFloat(prefs.getString(SETTINGS_MASTER_SOUND_LEVEL_PREF));
			
		} else {
			
			prefs.putString(SETTINGS_MASTER_SOUND_LEVEL_PREF, masterSoundLevel+"");
		}
		
		return masterSoundLevel;
	}
	
	/**
	 * Update Saved Master Sound Level
	 */
	public void updateMasterSoundLevel(float level) {
		
		updateUserPreference(SETTINGS_MASTER_SOUND_LEVEL_PREF, level+"");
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