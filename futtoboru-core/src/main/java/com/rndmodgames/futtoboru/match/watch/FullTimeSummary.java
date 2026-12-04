package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;
import java.util.function.IntFunction;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UX-D9a: the head of the watch screen's full-time panel: the score with both clubs, the scorers with their minutes
 * (own goals marked), the gate and the referee. Names are links when the screen gives {@link Links} that make them
 * (once the match is over); with none they are plain words. Never a bare dash: a line with nothing to say is left out.
 */
public final class FullTimeSummary extends VisTable {

    /** names (tests) */
    public static final String NAME = "watch-full-time";
    public static final String SCORE_NAME = "watch-full-time-score";
    public static final String SCORER_NAME = "watch-full-time-scorer";
    public static final String GATE_NAME = "watch-full-time-gate";
    public static final String REFEREE_NAME = "watch-full-time-referee";

    /** one goal of the match: who scored it for which side, and when */
    public record Scorer(int minute, boolean forHome, String name, boolean own, int ref) {
    }

    /** how the screen turns a name into a clickable one; every method may return null for plain words */
    public interface Links {
        /** the club's name (home or away) */
        VisLabel club(boolean home, String text);

        /** a scorer's name (the player page) */
        VisLabel scorer(Scorer scorer, String text);
    }

    public FullTimeSummary(String homeName, String awayName, int homeGoals, int awayGoals, List<Scorer> scorers,
            String gate, String referee, Links links, String ink, String soft) {
        super(true);
        setName(NAME);
        VisTable score = new VisTable(true);
        score.setName(SCORE_NAME);
        score.add(clubLabel(true, homeName, links, ink)).right();
        VisLabel goals = new WrapLabel(homeGoals + " - " + awayGoals);
        goals.setColor(UiTheme.color(ink));
        goals.setFontScale(UiTheme.fontScale("heading"));
        score.add(goals).center();
        score.add(clubLabel(false, awayName, links, ink)).left();
        add(score).center().row();
        if (!scorers.isEmpty()) {
            VisTable cols = new VisTable(true);
            cols.top();
            cols.add(scorerColumn(scorers, true, links, ink)).top().right().growX().uniformX();
            cols.add(scorerColumn(scorers, false, links, ink)).top().left().growX().uniformX();
            add(cols).growX().padTop(UiTheme.space("xxs")).row();
        }
        if (gate != null && !gate.isBlank()) {
            add(note(gate, soft, GATE_NAME)).center().padTop(UiTheme.space("xxs")).row();
        }
        if (referee != null && !referee.isBlank()) {
            add(note(LanguageModLoader.format("uxd9a_referee", referee), soft, REFEREE_NAME)).center().row();
        }
    }

    private static VisLabel clubLabel(boolean home, String name, Links links, String ink) {
        VisLabel l = links == null ? null : links.club(home, name);
        if (l == null) {
            l = new WrapLabel(name);
            l.setColor(UiTheme.color(ink));
        }
        l.setFontScale(UiTheme.fontScale("subheading"));
        return l;
    }

    private static VisLabel note(String text, String colour, String name) {
        VisLabel l = new WrapLabel(text);
        l.setName(name);
        l.setColor(UiTheme.color(colour));
        l.setWrap(false);
        return l;
    }

    private static VisTable scorerColumn(List<Scorer> scorers, boolean home, Links links, String ink) {
        VisTable col = new VisTable();
        for (Scorer s : scorers) {
            if (s.forHome() != home) {
                continue;
            }
            VisTable line = new VisTable(true);
            VisLabel who = links == null ? null : links.scorer(s, s.name());
            if (who == null) {
                who = new WrapLabel(s.name());
                who.setColor(UiTheme.color(ink));
            }
            who.setName(SCORER_NAME);
            VisLabel minute = new WrapLabel(s.minute() + "'" + (s.own() ? " " + LanguageModLoader.getValue("uxd9a_own") : ""));
            minute.setColor(UiTheme.color(ink));
            if (home) {
                line.add(who);
                line.add(minute);
            } else {
                line.add(minute);
                line.add(who);
            }
            col.add(line).align(home ? com.badlogic.gdx.utils.Align.right : com.badlogic.gdx.utils.Align.left).row();
        }
        return col;
    }

    /**
     * The goals of a log in order. A man the game cannot name is left out of the list only when the log has none; a
     * name that is unknown reads "?" (the count of goals still matches the score).
     */
    public static List<Scorer> scorersOf(MatchEventLog log, IntFunction<String> surnameOf) {
        List<Scorer> out = new ArrayList<>();
        for (int i = 0; i < log.size(); i++) {
            MatchEvent e = log.get(i);
            if (e.type() != MatchEventType.GOAL) {
                continue;
            }
            String name = surnameOf == null ? null : surnameOf.apply(e.actor());
            out.add(new Scorer(e.minute(), e.side() == com.rndmodgames.futtoboru.match.ecs.pitch.Team.HOME,
                    name != null ? name : LanguageModLoader.getValue("uxd9a_unknown"), e.ownGoal(), e.actor()));
        }
        return out;
    }
}
