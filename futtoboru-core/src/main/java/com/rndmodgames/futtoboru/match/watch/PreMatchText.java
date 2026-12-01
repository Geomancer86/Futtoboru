package com.rndmodgames.futtoboru.match.watch;

import com.rndmodgames.futtoboru.match.ecs.CrowdSystem;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.view.PreMatchScene;
import com.rndmodgames.localization.LanguageModLoader;

/** F-21: the words of the pre-match scene (headless, so a test reads them). */
final class PreMatchText {

    private PreMatchText() {
    }

    /**
     * The toss as the engine decided it: the side that does not kick off won it (1888 laws: the winner chooses ends,
     * the loser kicks off) and defends the end the engine gave it.
     */
    static String toss(PreMatchScene scene, String homeName, String awayName) {
        boolean homeWon = scene.tossWinner() == Team.HOME;
        String end = LanguageModLoader.getValue(
                scene.winnerDefends() == PitchEnd.WEST ? "watch_prematch_end_west" : "watch_prematch_end_east");
        return LanguageModLoader.format("watch_prematch_toss", homeWon ? homeName : awayName, end,
                homeWon ? awayName : homeName);
    }

    /** The gate line; the engine's own default when the input gives none. */
    static String attendance(int attendance) {
        int n = attendance > 0 ? attendance : CrowdSystem.DEFAULT_ATTENDANCE;
        return LanguageModLoader.format("watch_prematch_attendance", String.format(java.util.Locale.ROOT, "%,d", n));
    }

    /** The state of the ground (a {@link Surface} ordinal; unknown reads as dry). */
    static String ground(int surface) {
        Surface[] all = Surface.values();
        Surface s = surface >= 0 && surface < all.length ? all[surface] : Surface.DRY;
        return LanguageModLoader.getValue(switch (s) {
            case DRY -> "watch_prematch_ground_dry";
            case WET -> "watch_prematch_ground_wet";
            case MUDDY -> "watch_prematch_ground_muddy";
            case FROZEN -> "watch_prematch_ground_frozen";
        });
    }
}
