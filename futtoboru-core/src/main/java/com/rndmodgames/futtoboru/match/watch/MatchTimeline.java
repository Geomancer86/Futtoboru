package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * FUT-03 D-13: a thin rule under the scoreboard with one tick per goal (ink, home above the rule, away below), per
 * sending-off (red) and per injury (soft ink, short, on the rule), and a mark at the interval. Reads the event log only
 * (static, view only). The marks and their places are pure functions, tested headless; the widget just paints them.
 */
public final class MatchTimeline extends Widget {

    /** What a tick means. */
    public enum Kind {
        GOAL, CARD, INJURY, HALF_TIME
    }

    /**
     * One tick: {@code minute} (1-based, as the log gives it), the kind, and the side it belongs to (null at the interval).
     */
    public record Mark(int minute, Kind kind, Team side, long tick) {
        public Mark(int minute, Kind kind, Team side) {
            this(minute, kind, side, -1L);
        }
    }

    private final MatchEventLog log;
    private List<Mark> marks = List.of();
    private int minutes = 90;
    private int shownEvents = -1;
    private Consumer<Mark> onPick;
    private long selectedTick = -1L;
    private final VisLabel halfLabel = new WrapLabel(LanguageModLoader.getValue("timeline_half_time"));

    public MatchTimeline(MatchEventLog log) {
        this.log = log;
        setTouchable(Touchable.enabled); // MATCH-UX-10: a click on a mark replays it
        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                Mark hit = markAt(marks, minutes, getWidth(), x, UiTheme.size("timeline.h"));
                if (hit != null && onPick != null) {
                    onPick.accept(hit);
                }
            }
        });
        halfLabel.setColor(UiTheme.color("ticker.ink.soft"));
        halfLabel.setFontScale(UiTheme.fontScale("small"));
    }

    /** The marks of the events {@code [0, count)} of a log (the ones the screen has shown), in order. */
    public static List<Mark> marksOf(MatchEventLog log, int count) {
        List<Mark> out = new ArrayList<>();
        int n = Math.min(count, log.size());
        for (int i = 0; i < n; i++) {
            MatchEvent e = log.get(i);
            switch (e.type()) {
                case GOAL -> out.add(new Mark(e.minute(), Kind.GOAL, e.side(), e.tick()));
                case SENDING_OFF -> out.add(new Mark(e.minute(), Kind.CARD, e.side(), e.tick()));
                case INJURY -> out.add(new Mark(e.minute(), Kind.INJURY, e.side(), e.tick()));
                case HALF_TIME -> out.add(new Mark(e.minute(), Kind.HALF_TIME, null));
                default -> {
                }
            }
        }
        return out;
    }

    /** The minutes the rule spans: two halves of the log, never fewer than 90, or the latest event if later. */
    public static int spanMinutes(MatchEventLog log, List<Mark> marks) {
        int span = Math.max(90, 2 * log.halfMinutes());
        for (Mark m : marks) {
            span = Math.max(span, m.minute());
        }
        return span;
    }

    /** The x of a tick (pixels from the rule's left end) for {@code minute} of {@code span} on a rule {@code width} wide. */
    public static float xOf(int minute, int span, float width) {
        float f = Math.max(0, Math.min(span, minute)) / (float) Math.max(1, span);
        return Math.round(f * width);
    }

    /** The theme token of a mark's colour. */
    public static String colourToken(Kind kind) {
        return switch (kind) {
            case GOAL -> "ticker.ink";
            case CARD -> "ticker.goal";
            case INJURY, HALF_TIME -> "ticker.ink.soft";
        };
    }

    /** Re-reads the first {@code count} events of the log (the ones the screen has shown) when they have changed. */
    public void sync(int count) {
        if (count == shownEvents) {
            return;
        }
        shownEvents = count;
        marks = marksOf(log, count);
        minutes = spanMinutes(log, marks);
    }

    /**
     * MATCH-UX-10: the replayable mark (not the interval) nearest {@code x} within {@code reach} pixels, else null; ties
     * go to the later one. Pure.
     */
    public static Mark markAt(List<Mark> marks, int span, float width, float x, float reach) {
        Mark best = null;
        float bestD = reach;
        for (Mark m : marks) {
            if (m.kind() == Kind.HALF_TIME || m.tick() < 0) {
                continue;
            }
            float d = Math.abs(xOf(m.minute(), span, width) - x);
            if (d <= bestD) {
                best = m;
                bestD = d;
            }
        }
        return best;
    }

    /** What a click on a mark does. */
    public void onPick(Consumer<Mark> handler) {
        this.onPick = handler;
    }

    /** The mark of the incident being replayed (drawn larger), -1 for none. */
    public void select(long tick) {
        this.selectedTick = tick;
    }

    public long selected() {
        return selectedTick;
    }

    public List<Mark> marks() {
        return marks;
    }

    @Override
    public float getPrefHeight() {
        return UiTheme.size("timeline.h") * 3;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float packed = batch.getPackedColor();
        Drawable white = VisUI.getSkin().getDrawable("white");
        float w = getWidth();
        float h = getHeight();
        float rule = UiTheme.size("ticker.rule");
        float tickW = UiTheme.size("timeline.tick.w");
        float arm = UiTheme.size("timeline.h") / 2f;
        float midY = getY() + h / 2f;
        Color c = UiTheme.color("ticker.ink.soft");
        batch.setColor(c.r, c.g, c.b, c.a * parentAlpha);
        white.draw(batch, getX(), midY - rule / 2f, w, rule);
        for (Mark m : marks) {
            boolean picked = m.tick() >= 0 && m.tick() == selectedTick;
            float x = getX() + xOf(m.minute(), minutes, w) - (picked ? tickW : tickW / 2f);
            Color k = UiTheme.color(colourToken(m.kind()));
            batch.setColor(k.r, k.g, k.b, k.a * parentAlpha);
            if (picked) { // MATCH-UX-10: the clicked mark: a wider tick over the whole arm
                white.draw(batch, x, midY - arm, 2 * tickW, 2 * arm);
                continue;
            }
            switch (m.kind()) {
                case GOAL -> white.draw(batch, x, m.side() == Team.AWAY ? midY - arm : midY, tickW, arm);
                case CARD -> white.draw(batch, x, midY - arm / 2f, tickW, arm);
                case INJURY -> white.draw(batch, x, midY - arm / 4f, tickW, arm / 2f);
                case HALF_TIME -> white.draw(batch, x, midY - arm, tickW, 2 * arm);
            }
        }
        batch.setPackedColor(packed);
        halfLabel.pack();
        halfLabel.setPosition(getX() + xOf(minutes / 2, minutes, w) - halfLabel.getWidth() / 2f,
                getY() + h / 2f - arm - halfLabel.getHeight());
        halfLabel.draw(batch, parentAlpha);
    }

    /** Whether the event types this timeline marks include {@code type} (tests). */
    public static boolean marks(MatchEventType type) {
        return type == MatchEventType.GOAL || type == MatchEventType.SENDING_OFF || type == MatchEventType.INJURY
                || type == MatchEventType.HALF_TIME;
    }
}
