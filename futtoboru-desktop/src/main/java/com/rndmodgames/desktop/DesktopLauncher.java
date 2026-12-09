package com.rndmodgames.desktop;

import java.io.File;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowAdapter;
import com.rndmodgames.PreferencesManager;
import com.rndmodgames.futtoboru.audio.AudioSettings;
import com.rndmodgames.futtoboru.audio.WindowFocus;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.BuildInfo;
import com.rndmodgames.futtoboru.system.CrashReport;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.LogFile;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.shell.DisplayOptions;

/**
 * RndModGames Desktop Launcher v1
 * 
 * @author Geomancer86
 */
public class DesktopLauncher {
    
    public static void main(String[] args) {

        // L-01: the packaged game has no console: the log goes to <game folder>/logs/futtoboru.log
        LogFile.enableGame();
        Log.info(Log.SYSTEM_INIT, "DesktopLauncher", "log file " + LogFile.game().file().getAbsolutePath());

        // a thread that dies (an asynchronous load) leaves its crash file too
        Thread.setDefaultUncaughtExceptionHandler((thread, crash) -> {
            File file = CrashReport.record("thread " + thread.getName(), crash);
            if (file != null) {
                nativeDialog(file);
            }
        });

        try {
            createApplication();
            if (SmokeRun.enabled()) {
                // T-01: the window closed; end the JVM (engine threads included) with the smoke result
                System.exit(SmokeRun.passed() ? 0 : SmokeRun.EXIT_FAILED);
            }
        } catch (RuntimeException | Error e) {
            if (SmokeRun.enabled()) {
                e.printStackTrace();
                System.exit(SmokeRun.exitCodeFor(e));
            }
            // the application is gone, its log with it: the stack trace goes to the log file and a crash file
            File crash = CrashReport.record("game", e);
            if (crash == null) {
                crash = CrashReport.lastFile();
            }
            nativeDialog(crash);
            System.exit(1);
        }
    }

    /** The last word before closing, when the game's own window cannot say it (a plain Swing dialog). */
    private static void nativeDialog(File crash) {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            return;
        }
        File folder = crash != null && crash.getAbsoluteFile().getParentFile() != null
                ? crash.getAbsoluteFile().getParentFile() : LogFile.folder();
        String where = crash != null ? crash.getAbsolutePath() : folder.getAbsolutePath();
        try {
            Object[] options = { "Open the folder / Abrir la carpeta", "OK" };
            int choice = javax.swing.JOptionPane.showOptionDialog(null,
                    "Something went wrong and Futtoboru has to close.\nAlgo sali\u00f3 mal y Futtoboru tiene que cerrarse.\n\n" + where,
                    "Futtoboru", javax.swing.JOptionPane.DEFAULT_OPTION, javax.swing.JOptionPane.ERROR_MESSAGE, null,
                    options, options[1]);
            if (choice == 0 && java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(folder);
            }
        } catch (Exception | Error ignored) {
            // no dialog either: the crash file is still there
        }
    }

    private static Lwjgl3Application createApplication() {
        
        // getDefaultConfiguration() starts GLFW: no display fails here, before the game exists
        Lwjgl3ApplicationConfiguration configuration = getDefaultConfiguration();
        Futtoboru.showErrorScreen = !SmokeRun.enabled();
        return new Lwjgl3Application(SmokeRun.enabled() ? SmokeRun.game() : new Futtoboru(), configuration);
    }

    private static Lwjgl3ApplicationConfiguration getDefaultConfiguration() {
        
        // Initialize build info
        BuildInfo.initialize();
        
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        
        // Set window title with build information
        configuration.setTitle(BuildInfo.getBuildInfoString());
        Lwjgl3Preferences saved = new Lwjgl3Preferences(PreferencesManager.PREFERENCES_NAME, PreferencesManager.PREFERENCES_DIR);

        // SET-QOL: VSync (on by default) and the frame limit from Settings; unlimited with VSync on keeps the
        // monitor's refresh rate, as before. Settings changes them live through Gdx.graphics.
        boolean vsync = DisplayOptions.vsync(saved.getString(PreferencesManager.SETTINGS_VSYNC_PREF, null));
        configuration.useVsync(vsync);
        configuration.setForegroundFPS(DisplayOptions.foregroundFps(
                saved.getString(PreferencesManager.SETTINGS_FRAME_LIMIT_PREF, null), vsync,
                Lwjgl3ApplicationConfiguration.getDisplayMode().refreshRate));

        // Auto UI scale follows the monitor's OS scale (Windows 200% -> 2x); GLFW is initialized by getDisplayMode()
        UiScale.setSystemScale(readMonitorContentScale());
        Log.info(Log.SYSTEM_INIT, "DesktopLauncher", "monitor content scale " + UiScale.getSystemScale());

        // U-03a / D18: one source for the window size, the saved preference (default and minimum 1280x720), so
        // Futtoboru.create() does not resize the window a second time
        int[] size = UiScale.windowSize(saved.getString(PreferencesManager.SETTINGS_RESOLUTION_PREF, null));
        configuration.setWindowedMode(size[0], size[1]);
        configuration.setWindowSizeLimits(UiScale.MIN_WIDTH, UiScale.MIN_HEIGHT, -1, -1);
        // FULLSCREEN-2X: borderless fullscreen when saved, or on a first run on a display large enough for an exact
        // 2x interface (2560x1440: a maximized window there is 2560x1377 and gets 1x); a window mode the player
        // applied in Settings is never overridden
        com.badlogic.gdx.Graphics.DisplayMode display = Lwjgl3ApplicationConfiguration.getDisplayMode();
        String savedFullscreen = saved.getString(PreferencesManager.SETTINGS_FULLSCREEN_PREF, null);
        boolean borderless = DisplayOptions.startBorderless(savedFullscreen,
                saved.getString(PreferencesManager.SETTINGS_WINDOW_CHOSEN_PREF, null), display.width, display.height);
        if (borderless) {
            configuration.setDecorated(false);
            configuration.setWindowedMode(display.width, display.height);
            if (DisplayOptions.saveAutoPick(savedFullscreen, true)) {
                saved.putString(PreferencesManager.SETTINGS_FULLSCREEN_PREF, PreferencesManager.ENABLED);
                saved.flush();
            }
            Log.info(Log.SYSTEM_INIT, "DesktopLauncher", "borderless fullscreen " + display.width + "x" + display.height);
        }

        // SND-02 (MATCH_SOUND §3): 32 OpenAL sources = the mixer's voice budget; the focus flag drives mute when
        // unfocused. A machine without an audio device gets libGDX's mock audio and the mixer a silent backend.
        configuration.setAudioConfig(AudioSettings.SIMULTANEOUS_SOURCES, AudioSettings.BUFFER_SIZE,
                AudioSettings.BUFFER_COUNT);
        configuration.setWindowListener(new Lwjgl3WindowAdapter() {
            @Override
            public void focusLost() {
                WindowFocus.setFocused(false);
            }

            @Override
            public void focusGained() {
                WindowFocus.setFocused(true);
            }
        });

        // window and taskbar icon (original art, tools/art/make_icon.py); largest first, GLFW picks the best fit
        configuration.setWindowIcon(com.badlogic.gdx.Files.FileType.Internal, "icon/icon-256.png", "icon/icon-128.png",
                "icon/icon-64.png", "icon/icon-48.png", "icon/icon-32.png", "icon/icon-16.png");

        //
        return configuration;
    }

    /** the primary monitor's content scale (1 = 100%), 1 when it cannot be read */
    private static float readMonitorContentScale() {
        try {
            long monitor = org.lwjgl.glfw.GLFW.glfwGetPrimaryMonitor();
            if (monitor == 0L) {
                return 1f;
            }
            float[] x = new float[1];
            float[] y = new float[1];
            org.lwjgl.glfw.GLFW.glfwGetMonitorContentScale(monitor, x, y);
            float scale = Math.max(x[0], y[0]);
            return scale > 0f ? scale : 1f;
        } catch (Throwable unavailable) {
            return 1f;
        }
    }
}
