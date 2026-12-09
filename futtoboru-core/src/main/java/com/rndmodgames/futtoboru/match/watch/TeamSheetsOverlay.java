package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.IntFunction;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.report.MatchRatings;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MATCH-UX-4: the live team sheets of the ECS watch screen (key T, and a button in the dock): both XIs over the pitch,
 * a row a man: his name, his place, a condition bar and his match rating so far as a word and 1-5 stars (D46: the
 * mark everyone at the ground sees, the spread follows the observer, PerceptionStars), the substitute marked on the man he replaced. The rows come from a
 * {@link Source} (the live match in the game, a plain list in tests); the view refreshes the overlay as the match runs.
 * Read only: nothing is drawn from the match's random source.
 */
public final class TeamSheetsOverlay extends VisTable {

    /** names (tests) */
    public static final String NAME = "watch-team-sheets";
    public static final String ROW_NAME = "watch-team-sheets-row";
    public static final String BAR_NAME = "watch-team-sheets-condition";

    /** the colours of the newsprint the stats panel also wears */
    private static final String INK = "ticker.ink";
    private static final String SOFT = "ticker.ink.soft";

    /** below these a man's condition bar turns amber, then red (placeholder, D30) */
    static final double TIRED_BELOW = 0.5;
    static final double SPENT_BELOW = 0.25;

    /** What the overlay reads, a man at a time (slot = the sheet's place, 0..10; home or away side). */
    public interface Source {
        /** whether a man is named at this place */
        boolean present(boolean home, int slot);

        /** the surname of the man who started there */
        String name(boolean home, int slot);

        /** the place's short label ("GK", "IR") */
        String place(boolean home, int slot);

        /** the match reserve now, 1 fresh .. 0 spent; -1 unknown */
        double condition(boolean home, int slot);

        /** his match rating so far, 1.0 to 10.0; 0 when unrated */
        double mark(boolean home, int slot);

        /** the surname of the substitute now playing in his place; null when none */
        String substitute(boolean home, int slot);

        /**
         * D46: the observer's doubt about this man's marks, in attribute points either side (0 = he knows him fully, his
         * own men; the club's view of a stranger otherwise, {@code PlayerDetailData.markSpread})
         */
        default double spread(boolean home, int slot) {
            return 0;
        }
    }

    /** One row of a side: what the overlay shows of one man. */
    public record Row(String name, String place, double condition, double mark, String substitute, double spread) {
        public Row(String name, String place, double condition, double mark, String substitute) {
            this(name, place, condition, mark, substitute, 0);
        }

        /** a substitute has come on for this man */
        public boolean subbed() {
            return substitute != null;
        }
    }

    private final VisTable content = new VisTable();
    /** REV65-12: the pieces of the last refresh, so the two sides can be set side by side or one above the other */
    private VisLabel titleLabel;
    private VisTable homeSide;
    private VisTable awaySide;
    private VisLabel legendLabel;
    private boolean stacked;
    private final com.badlogic.gdx.scenes.scene2d.ui.Cell<VisScrollPane> paneCell;
    private final VisScrollPane pane;

    public TeamSheetsOverlay() {
        super(true);
        setName(NAME);
        content.top().left();
        pane = new VisScrollPane(content);
        pane.setFadeScrollBars(false);
        pad(UiTheme.space("xs"));
        paneCell = add(pane);
        setVisible(false);
    }

    /** the rows of one side, in sheet order, only the places a man is named at */
    public static List<Row> rows(Source source, boolean home) {
        List<Row> out = new ArrayList<>();
        for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
            if (source.present(home, slot)) {
                out.add(new Row(source.name(home, slot), source.place(home, slot), source.condition(home, slot),
                        source.mark(home, slot), source.substitute(home, slot), source.spread(home, slot)));
            }
        }
        return out;
    }

    /** the word of a condition: fresh, tired or spent (colour token for the bar) */
    static String conditionColor(double condition) {
        return condition < SPENT_BELOW ? "state.negative" : condition < TIRED_BELOW ? "state.warning"
                : "state.positive";
    }

    /** Fills the overlay with both sides' rows as they stand now. */
    public void refresh(Source source, String homeName, String awayName) {
        setBackground(VisUI.getSkin().newDrawable("white", UiTheme.color("ticker.paper")));
        titleLabel = new WrapLabel(LanguageModLoader.getValue("watch_sheets_title"));
        titleLabel.setFontScale(UiTheme.fontScale("heading"));
        titleLabel.setColor(UiTheme.color(INK));
        homeSide = side(source, true, homeName);
        awaySide = side(source, false, awayName);
        legendLabel = new WrapLabel(LanguageModLoader.getValue("watch_sheets_legend"));
        legendLabel.setWrap(true);
        legendLabel.setColor(UiTheme.color(SOFT));
        arrange();
    }

    /** the sides side by side, or (REV65-12) one above the other when the window is too narrow for both */
    private void arrange() {
        content.clear();
        content.pad(UiTheme.space("xs"));
        content.add(titleLabel).colspan(stacked ? 1 : 2).center().padBottom(UiTheme.space("xs")).row();
        if (stacked) {
            content.add(homeSide).top().left().padBottom(UiTheme.space("xs")).row();
            content.add(awaySide).top().left().row();
        } else {
            content.add(homeSide).top().left().padRight(UiTheme.space("md"));
            content.add(awaySide).top().left().row();
        }
        content.add(legendLabel).colspan(stacked ? 1 : 2).growX().left().padTop(UiTheme.space("xs"));
        content.invalidateHierarchy();
    }

    private static VisTable side(Source source, boolean home, String clubName) {
        VisTable t = new VisTable();
        VisLabel club = new WrapLabel(clubName);
        club.setColor(UiTheme.color(INK));
        club.setEllipsis(true);
        t.add(club).colspan(4).left().growX().padBottom(UiTheme.space("xxs")).row();
        for (Row r : rows(source, home)) {
            VisLabel place = new WrapLabel(LanguageModLoader.getValue(r.place()));
            place.setColor(UiTheme.color(SOFT));
            t.add(place).width(UiTheme.size("col.short")).left();
            String shown = r.subbed()
                    ? LanguageModLoader.format("watch_sheets_sub", r.substitute(), r.name()) : r.name();
            VisLabel name = new WrapLabel(shown);
            name.setName(ROW_NAME);
            name.setEllipsis(true);
            name.setColor(UiTheme.color(INK));
            t.add(name).width(UiTheme.size("col.long")).left();
            t.add(new ConditionBar(r.condition())).width(UiTheme.size("condition.bar.w"))
                    .height(UiTheme.size("condition.bar.h")).padLeft(UiTheme.space("xs")).padRight(UiTheme.space("xs"));
            if (r.mark() > 0) {
                t.add(PerceptionCard.verdict(LanguageModLoader.getValue(PlayerDetailData.markWord(r.mark()).key()),
                        PlayerDetailData.careerStars(r.mark(), r.spread()), null, false)).left();
            } else {
                t.add(new WrapLabel("")).left();
            }
            t.row();
        }
        return t;
    }

    /** a thin bar, filled to the man's condition, amber when tired and red when spent */
    static final class ConditionBar extends Widget {
        private final double condition;

        ConditionBar(double condition) {
            this.condition = condition;
            setName(BAR_NAME);
        }

        /** @return 0..1, how full the bar is (an unknown condition shows empty) */
        double fill() {
            return Math.max(0, Math.min(1, condition));
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            float packed = batch.getPackedColor();
            var white = VisUI.getSkin().getDrawable("white");
            Color back = UiTheme.color(SOFT);
            batch.setColor(back.r, back.g, back.b, back.a * parentAlpha * 0.4f);
            white.draw(batch, getX(), getY(), getWidth(), getHeight());
            Color c = UiTheme.color(conditionColor(condition));
            batch.setColor(c.r, c.g, c.b, c.a * parentAlpha);
            white.draw(batch, getX(), getY(), getWidth() * (float) fill(), getHeight());
            batch.setPackedColor(packed);
        }
    }

    /** whether the two sides side by side are wider than {@code capW}: they stack */
    private boolean stackedNeeded(float capW) {
        float sideBySide = homeSide.getPrefWidth() + awaySide.getPrefWidth() + UiTheme.space("md")
                + 2 * UiTheme.space("xs");
        return sideBySide > capW;
    }

    /**
     * Sizes the overlay to its rows, at most the room {@code maxW} x {@code maxH} (the rest scrolls inside), and
     * centres it in that room whose lower left corner is {@code (left, bottom)}.
     */
    public void layout(float left, float bottom, float maxW, float maxH) {
        float frame = 2 * UiTheme.space("xs");
        float bar = UiTheme.size("attr.bar.h") * 2f; // room for a scroll bar
        float capW = Math.max(1f, maxW - frame);
        float capH = Math.max(1f, maxH - frame);
        if (titleLabel != null) {
            boolean narrow = stackedNeeded(capW);
            if (narrow != stacked) {
                stacked = narrow;
                arrange();
            }
        }
        float w = content.getPrefWidth();
        float h = content.getPrefHeight();
        paneCell.width(w > capW ? capW : Math.min(capW, w + (h > capH ? bar : 0f)))
                .height(h > capH ? capH : Math.min(capH, h + (w > capW ? bar : 0f)));
        invalidate();
        pack();
        setPosition(left + (maxW - getWidth()) / 2f, bottom + (maxH - getHeight()) / 2f);
    }

    // ------------------------------------------------------------------------------------------ the live match

    /**
     * The live match as a {@link Source}: names from the sheets' frozen men, conditions from the athletes' match
     * reserve, marks from {@link MatchRatings} over the event log so far, the substitutes from the bench.
     *
     * @param surnameOf the surname of a man of the starting XI by player ref
     * @param benchName the surname of a bench man: side (true = home) and bench place
     */
    public static Source of(EcsMatchEngine.Live live, Match match, IntFunction<String> surnameOf,
            BiFunction<Boolean, Integer, String> benchName) {
        return of(live, match, surnameOf, benchName, (home, slot) -> 0.0);
    }

    /** As above; {@code spreadOf} is the observer's doubt about the man at a side's place ({@link Source#spread}) */
    public static Source of(EcsMatchEngine.Live live, Match match, IntFunction<String> surnameOf,
            BiFunction<Boolean, Integer, String> benchName, BiFunction<Boolean, Integer, Double> spreadOf) {
        TeamSheet homeSheet = match.getHomeSheet();
        TeamSheet awaySheet = match.getAwaySheet();
        MatchRatings ratings = MatchRatings.fromEvents(live.events(), positions(homeSheet), positions(awaySheet),
                live.homeGoals(), live.awayGoals());
        SubstitutionSystem subs = live.substitutes();
        return new Source() {
            private TeamSheet sheet(boolean home) {
                return home ? homeSheet : awaySheet;
            }

            @Override
            public boolean present(boolean home, int slot) {
                return sheet(home) != null && sheet(home).getPlayerId(slot) != null;
            }

            @Override
            public String name(boolean home, int slot) {
                String s = surnameOf.apply(com.rndmodgames.futtoboru.match.ecs.events.MatchEvent.ref(home ? 0 : 1,
                        slot));
                return s != null ? s : LanguageModLoader.getValue("uxd9a_unknown");
            }

            @Override
            public String place(boolean home, int slot) {
                return "position_abbr_" + sheet(home).position(slot).name().toLowerCase(java.util.Locale.ROOT);
            }

            @Override
            public double condition(boolean home, int slot) {
                return subs == null ? -1 : subs.reserveOf(home ? Team.HOME : Team.AWAY, slot);
            }

            @Override
            public double mark(boolean home, int slot) {
                return ratings.rating(home, slot);
            }

            @Override
            public double spread(boolean home, int slot) {
                Double d = spreadOf.apply(home, slot);
                return d == null ? 0 : d;
            }

            @Override
            public String substitute(boolean home, int slot) {
                int place = subs == null ? -1 : subs.benchOn(home ? Team.HOME : Team.AWAY, slot);
                if (place < 0) {
                    return null;
                }
                String n = benchName.apply(home, place);
                return n != null ? n : LanguageModLoader.getValue("uxd9a_unknown");
            }
        };
    }

    private static Position[] positions(TeamSheet sheet) {
        Position[] p = new Position[TeamShape.SLOTS];
        for (int i = 0; i < p.length; i++) {
            p[i] = sheet != null && sheet.getPlayerId(i) != null ? sheet.position(i) : null;
        }
        return p;
    }
}
