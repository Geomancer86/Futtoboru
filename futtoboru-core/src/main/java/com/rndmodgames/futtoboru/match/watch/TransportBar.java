package com.rndmodgames.futtoboru.match.watch;

import com.badlogic.gdx.scenes.scene2d.ui.Value;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * MATCH-UX-3: the transport bar under the pitch on the ECS watch screen: Pause/Play, the speeds, Highlights/Full,
 * Next incident and Skip to result, in one row the width of the pitch. The buttons belong to {@link MatchWatchView}
 * (it enables, checks and words them); this only lays them out, so the keys (space, 1/2/4, H, N) and the tooltips
 * stay with the view.
 */
final class TransportBar extends VisTable {

    TransportBar(VisTextButton pause, Iterable<? extends VisTextButton> speeds, VisTextButton highlights,
            VisTextButton next, VisTextButton skip) {
        super(true);
        pad(UiTheme.space("xs"));
        cell(pause);
        for (VisTextButton b : speeds) {
            cell(b);
        }
        cell(highlights);
        cell(next);
        cell(skip);
    }

    /** a button's cell shares the bar's width however long its words: it may shrink to nothing and grow to fill */
    private void cell(VisTextButton b) {
        add(b).growX().uniformX().minWidth(Value.zero).prefWidth(Value.zero);
    }

    /** the bar's height in the UI units: the room the pitch leaves under it */
    static float height() {
        return UiTheme.size("transport.h");
    }

    /** @return the key of the highlights toggle's words: "Highlights" while only key moments show, "Full" otherwise */
    static String highlightsKey(boolean keyOnly) {
        return keyOnly ? "watch_transport_highlights" : "watch_transport_full";
    }

    /** @return the level the toggle switches to: key moments to everything, anything else back to key moments */
    static MatchEventLevel toggled(MatchEventLevel now) {
        return now == MatchEventLevel.KEY ? MatchEventLevel.FULL : MatchEventLevel.KEY;
    }
}
