package com.rndmodgames.futtoboru.menu.topmenu;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisProgressBar;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.ContinueProgress;
import com.rndmodgames.futtoboru.engine.ContinueProgress.Entry;
import com.rndmodgames.futtoboru.engine.ContinueProgress.Snapshot;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;

/**
 * CT-02: the Continue ticker, a panel over the main area while a Continue runs: the target line, an estimated bar, the
 * line of what is being simulated and a live feed (newest at the top) of the days, results, injuries, signings and
 * letters. Render thread only: it reads {@link ContinueProgress#snapshot()} and releases the feed at a readable pace
 * ({@link ContinueFeedDrain}), so it never slows the simulation. It takes no touch (the Stop of a run stays reachable).
 */
public final class ContinueTickerPanel extends VisTable {

    public static final String NAME = "continue-ticker";
    public static final String BAR = "continue-ticker-bar";
    public static final String TARGET = "continue-ticker-target";
    public static final String STATUS = "continue-ticker-status";
    public static final String FEED = "continue-ticker-feed";

    /** Feed rows on the panel at most. */
    static final int ROWS = 12;

    private final ShellSkin skin;
    private final ContinueProgress progress;
    private final ContinueFeedDrain drain;
    private final WrapLabel targetLabel;
    private final VisProgressBar bar;
    private final WrapLabel statusLabel;
    private final VisTable feedTable = new VisTable();
    private final Vector2 point = new Vector2();
    private boolean feedOn = true;

    /** @param afterSeq the sink's sequence number when the run began: its posts are this run's feed */
    public ContinueTickerPanel(ShellSkin skin, ContinueProgress progress, String target, long afterSeq) {
        this.skin = skin;
        this.progress = progress;
        this.drain = new ContinueFeedDrain(afterSeq);
        setName(NAME);
        setTouchable(Touchable.disabled);
        setBackground(skin.dialogPanel);
        float pad = UiTheme.space("lg");
        pad(pad);
        float width = UiTheme.size("text.wrap");
        VisTable column = new VisTable();
        targetLabel = new WrapLabel(target, skin.headingStyle);
        targetLabel.setName(TARGET);
        targetLabel.setWrap(true);
        column.add(targetLabel).growX().row();
        bar = new VisProgressBar(0f, 1f, 0.001f, false);
        bar.setName(BAR);
        column.add(bar).growX().padTop(UiTheme.space("md")).row();
        statusLabel = new WrapLabel("", skin.dimStyle);
        statusLabel.setName(STATUS);
        column.add(statusLabel).growX().padTop(UiTheme.space("sm")).row();
        feedTable.setName(FEED);
        feedTable.top().left();
        column.add(feedTable).grow().padTop(UiTheme.space("md"));
        add(column).growX().maxWidth(width).top().growY();
    }

    /** The feed is shown or hidden (the "show the running feed" preference); the target and the bar always show. */
    public void setFeedOn(boolean on) {
        feedOn = on;
        feedTable.setVisible(on);
    }

    /** Takes the pace forward by {@code delta} seconds: reads the sink, releases what is due, redraws what changed. */
    public void update(float delta) {
        Snapshot s = progress.snapshot();
        double estimate = s.estimate();
        bar.setVisible(estimate >= 0);
        bar.setValue((float) Math.max(0, estimate));
        statusLabel.setText(ContinueLine.of(s));
        if (feedOn && !drain.drain(s, delta).isEmpty()) {
            rebuildFeed();
        }
    }

    /** The feed's lines as shown, newest first (tests). */
    public java.util.List<String> feedLines() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (Entry e : drain.shown()) {
            out.add(ContinueFeedLines.of(e));
        }
        return out;
    }

    public float barValue() {
        return bar.getValue();
    }

    private void rebuildFeed() {
        feedTable.clearChildren();
        int n = 0;
        for (Entry e : drain.shown()) {
            if (n++ >= ROWS) {
                break;
            }
            String text = ContinueFeedLines.of(e);
            if (text.isEmpty()) {
                continue;
            }
            WrapLabel row = new WrapLabel(text, styleOf(e));
            feedTable.add(row).growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xs")).row();
        }
    }

    private com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle styleOf(Entry e) {
        switch (e.kind()) {
        case RESULT:
            return skin.textStyle;
        case TRANSFER:
        case MESSAGES:
            return skin.accentStyle;
        case INJURY:
            return skin.dangerTextStyle;
        default:
            return skin.dimStyle;
        }
    }

    /** Sits over {@code host} (the main area), inset a little; call every frame, the host may move or resize. */
    public void coverOf(Actor host) {
        if (host == null || host.getStage() == null) {
            return;
        }
        float inset = UiTheme.size("game.gap");
        point.set(0, 0);
        host.localToStageCoordinates(point);
        setBounds(point.x + inset, point.y + inset, Math.max(0, host.getWidth() - 2 * inset),
                Math.max(0, host.getHeight() - 2 * inset));
        invalidate();
    }

    /** The label texts on the panel, for the layout test. */
    public static void texts(Actor actor, java.util.Collection<String> out) {
        if (actor instanceof Label label) {
            out.add(label.getText().toString());
        }
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.Group group) {
            for (Actor child : group.getChildren()) {
                texts(child, out);
            }
        }
    }
}
