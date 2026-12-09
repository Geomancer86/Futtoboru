package com.rndmodgames.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.rndmodgames.futtoboru.match.ecs.view.perf.ViewerBenchmarkApp;

/**
 * Dev launcher for the viewer benchmark on a real GL (E-21k): runs the scripted frames, prints the per-pass report
 * and exits. The window is hidden unless {@code -Dfuttoboru.bench.show=true}. Run from the desktop fat jar:
 *
 * <pre>
 * java -cp futtoboru-desktop/target/futtoboru-desktop-*-jar-with-dependencies.jar com.rndmodgames.desktop.ViewerBenchmarkLauncher
 * </pre>
 *
 * Optional: {@code -Dfuttoboru.bench.warmup=120 -Dfuttoboru.bench.frames=1200 -Dfuttoboru.viewer.width/height}.
 */
public final class ViewerBenchmarkLauncher {

    private ViewerBenchmarkLauncher() {
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Futtoboru viewer benchmark");
        config.setWindowedMode(Integer.getInteger("futtoboru.viewer.width", 1280),
                Integer.getInteger("futtoboru.viewer.height", 720));
        config.setInitialVisible(Boolean.getBoolean("futtoboru.bench.show"));
        config.useVsync(false);
        config.setForegroundFPS(0);
        config.setIdleFPS(0);
        new Lwjgl3Application(new ViewerBenchmarkApp(), config);
    }
}
