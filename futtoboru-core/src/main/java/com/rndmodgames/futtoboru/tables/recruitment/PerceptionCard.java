package com.rndmodgames.futtoboru.tables.recruitment;

import java.util.List;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.Map;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Group;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.game.GameSession;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.SideBySide;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-04 (design §4.2, D28 Q5/Q6): what the club knows of a man who is not ours, in period words by default ("a rare
 * turn of speed", "wants pace") or as numeric ranges ("11-15") behind a toggle. The club view first (weighted
 * consensus, per attribute), then each observer who has seen him on his own line. Used by the Candidates screen and
 * by the Player detail of another club's man.
 */
public final class PerceptionCard {

    private PerceptionCard() {
    }

    /** @return the one-line summary of a view: words (phrases, how sure) or the group ranges */
    public static String summary(Map<Attr, Range> ranges, Player p, boolean numbers) {
        boolean keeper = p.getPosition() == Position.GOALKEEPER;
        if (numbers) {
            if (!seen(ranges)) {
                return text("perceive_not_seen");
            }
            String line = LanguageModLoader.format("perceive_groups_numbers", groupRange(ranges, Group.PHYSICAL),
                    groupRange(ranges, Group.TECHNICAL), groupRange(ranges, Group.MENTAL));
            return keeper ? LanguageModLoader.format("perceive_groups_numbers_keeper", line,
                    groupRange(ranges, Group.KEEPER)) : line;
        }
        StringBuilder words = new StringBuilder();
        for (String key : Perception.phraseKeys(ranges, keeper)) {
            words.append(words.length() == 0 ? "" : text("perceive_join")).append(text(key));
        }
        String sure = Perception.confidenceKey(ranges, keeper);
        return sure == null ? words.toString()
                : LanguageModLoader.format("perceive_summary_line", words.toString(), text(sure));
    }

    /** @return "11-15", the whole points that hold the range, or "?" unseen */
    public static String rangeText(Range r) {
        if (r == null || !r.seen()) {
            return text("perceive_band_unknown");
        }
        return LanguageModLoader.format("perceive_range", r.shownLo(), r.shownHi());
    }

    /** @return the word or the range of one attribute */
    public static String attributeText(Range r, boolean numbers) {
        return numbers ? rangeText(r) : text(Perception.bandKey(r));
    }

    /** The toggle words / numbers; flips the session setting and calls {@code refresh}. */
    public static VisTextButton toggle(GameSession session, Runnable refresh) {
        VisTextButton button = new VisTextButton(
                text(session.isPerceptionNumbers() ? "perceive_toggle_words" : "perceive_toggle_numbers"));
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                session.setPerceptionNumbers(!session.isPerceptionNumbers());
                refresh.run();
            }
        });
        return button;
    }

    /**
     * The card: title, toggle, the club view per group, then who has seen him.
     *
     * @param title the man's name
     */
    public static VisTable card(GameSession session, String title, Player p, Perception.Report report,
            Runnable refresh) {
        boolean numbers = session.isPerceptionNumbers();
        // U-20: a card (the dress rims it), the title in the section font, a hairline under the title row
        VisTable card = com.rndmodgames.futtoboru.tables.player.Cards.card();
        VisTable top = new VisTable(true);
        VisLabel heading = com.rndmodgames.futtoboru.tables.player.Cards.titleLabel(
                LanguageModLoader.format("perceive_card_title", title));
        top.add(heading).left();
        top.add(toggle(session, refresh)).left().padLeft(UiTheme.space("lg"));
        card.add(top).left().colspan(2).row();
        card.addSeparator().colspan(2);
        card.row();

        VisLabel club = new WrapLabel(LanguageModLoader.format("perceive_club_view", summary(report.consensus(), p,
                numbers)));
        club.setWrap(true);
        card.add(club).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).colspan(2).row();

        // FIX-PLAYERPAGE-960: the groups wrap (pairs side by side, a pair under a pair) instead of asking for 840-1120 px
        boolean keeper = p.getPosition() == Position.GOALKEEPER;
        com.badlogic.gdx.scenes.scene2d.Actor groups = new SideBySide(
                new SideBySide(group(report.consensus(), Group.PHYSICAL, "player_physical_attributes", numbers),
                        group(report.consensus(), Group.MENTAL, "player_mental_attributes", numbers),
                        UiTheme.space("xs"), 0f, false),
                keeper ? new SideBySide(group(report.consensus(), Group.TECHNICAL, "player_technical_attributes", numbers),
                        group(report.consensus(), Group.KEEPER, "player_goalkeeper_attributes", numbers),
                        UiTheme.space("xs"), 0f, false)
                        : group(report.consensus(), Group.TECHNICAL, "player_technical_attributes", numbers),
                UiTheme.space("xs"), 0f, false);
        card.add(groups).left().colspan(2).growX().row();

        VisLabel who = com.rndmodgames.futtoboru.tables.player.Cards.titleLabel(text("perceive_observers"));
        card.add(who).left().colspan(2).padTop(UiTheme.space("xs")).row();
        List<Perception.ObserverView> views = report.observers();
        if (views.isEmpty()) {
            card.add(new WrapLabel(text("perceive_no_observers"))).left().colspan(2).row();
        }
        for (Perception.ObserverView v : views) {
            VisLabel name = new WrapLabel(LanguageModLoader.format("perceive_observer_name",
                    text(roleKey(v.observer().role())), v.observer().name()));
            name.setColor(UiTheme.color("text.secondary"));
            name.setWrap(true); // FIX-PLAYERPAGE-960: the observer's name wraps in a narrower column
            card.add(name).left().top().width(UiTheme.size("col.wide")).minWidth(WrapLabel.narrowest());
            String seen = v.minutes() <= 0 ? text("perceive_not_seen")
                    : LanguageModLoader.format("perceive_observer_line", Math.round(v.minutes()),
                            summary(v.ranges(), p, numbers));
            VisLabel line = new WrapLabel(seen);
            line.setWrap(true);
            if (v.minutes() <= 0) {
                line.setColor(UiTheme.color("text.muted"));
            }
            VisTable said = new VisTable();
            said.add(line).left().width(UiTheme.size("col.wide") * 2).minWidth(WrapLabel.narrowest()).row();
            if (v.minutes() > 0) {
                // PT1-04: his word and stars per area, as precise as he is
                said.add(areas(v.ranges(), keeper, true)).left().padTop(UiTheme.space("xxs")).row();
            }
            card.add(said).left().row();
        }
        return card;
    }

    /**
     * PT1-04: the view per area (physical, technical, mental, in goal for a keeper): the area, its quality word in
     * strong type and the stars beside it, as precise as the ranges; "no opinion" for an area nobody has seen.
     *
     * @param inline true = the areas side by side (an observer's line), false = one area per row (a list column)
     */
    public static VisTable areas(Map<Attr, Range> ranges, boolean keeper, boolean inline) {
        VisTable t = new VisTable();
        for (Group g : Group.values()) {
            if (g == Group.KEEPER && !keeper) {
                continue;
            }
            Range r = Perception.groupView(ranges, g);
            t.add(Cards.dim(text(AREA_KEY + g.name().toLowerCase(java.util.Locale.ROOT)))).left()
                    .padRight(UiTheme.space("xs"));
            t.add(areaWord(r)).left().padRight(UiTheme.space("xs"));
            t.add(stars(r)).left().padRight(UiTheme.space(inline ? "md" : "none"));
            if (!inline) {
                t.row();
            }
        }
        return t;
    }

    /** PT1-04: an area's quality word ("good") in strong type, or "no opinion" muted */
    static VisLabel areaWord(Range r) {
        if (r == null || !r.seen()) {
            VisLabel none = new WrapLabel(text("perceive_no_opinion"));
            none.setColor(UiTheme.color("text.muted"));
            return none;
        }
        return strong(text(Perception.bandKey(r)));
    }

    /** PT1-04: the stars of a range, with their words on hover ("2 to 4 stars: not sure yet") */
    public static StarRating stars(Range r) {
        return stars(PerceptionStars.of(r));
    }

    /** STARS-01 (D46): the stars of any rating, with their words on hover */
    public static StarRating stars(PerceptionStars.Rating rating) {
        return UiTooltips.tipText(new StarRating(rating), starsTip(rating));
    }

    /** @return the words of a rating's stars ("3 stars: he is sure of it", "2 to 4 stars: not sure yet") */
    public static String starsTip(PerceptionStars.Rating rating) {
        if (rating.exact()) {
            return LanguageModLoader.format("perceive_stars_exact", PerceptionStars.starsText(rating.lo()));
        }
        if (rating.seen()) {
            return LanguageModLoader.format("perceive_stars_range", PerceptionStars.starsText(rating.lo()),
                    PerceptionStars.starsText(rating.hi()));
        }
        return text("perceive_stars_none");
    }

    /**
     * STARS-01 (D46): the stars of a judgement in a dense row (a list column, a sheet), its word on hover ("Good: 4
     * stars"): where a word per cell would not fit, the word is one hover away and never a figure.
     */
    public static StarRating starsWithWord(String word, PerceptionStars.Rating rating) {
        return UiTooltips.tipText(new StarRating(rating),
                LanguageModLoader.format("stars_word_tip", word, starsTip(rating)));
    }

    /**
     * STARS-01 (D46): a judgement in full: its word ("good") then its stars; the figure after the word only with
     * "Show figures" on ({@code figure} null: none).
     *
     * @param strong true: the word in strong type (a card's verdict); false: the body font (a row of a list)
     */
    public static VisTable verdict(String word, PerceptionStars.Rating rating, String figure, boolean strong) {
        VisTable t = new VisTable();
        String shown = figure != null && com.rndmodgames.futtoboru.system.GameOptions.showFigures()
                ? LanguageModLoader.format("stars_word_figure", word, figure) : word;
        t.add(strong ? strong(shown) : new WrapLabel(shown)).left().padRight(UiTheme.space("xs"));
        t.add(stars(rating)).left();
        return t;
    }

    /** PT1-04: a key word in strong type: the primary text colour, a size up (there is no bold face) */
    public static VisLabel strong(String text) {
        VisLabel label = new WrapLabel(text);
        label.setColor(UiTheme.color("text.primary"));
        label.setFontScale(UiTheme.fontScale("subheading"));
        return label;
    }

    private static VisTable group(Map<Attr, Range> ranges, Group g, String headingKey, boolean numbers) {
        VisTable t = new VisTable(true);
        VisLabel h = new WrapLabel(text(headingKey));
        h.setColor(UiTheme.color("text.heading"));
        t.add(h).left().colspan(2).row();
        // PT1-04: the area's word in strong type and its stars, as precise as the club's view
        Range area = Perception.groupView(ranges, g);
        VisTable verdict = new VisTable();
        verdict.add(areaWord(area)).left().padRight(UiTheme.space("xs"));
        verdict.add(stars(area)).left();
        t.add(verdict).left().colspan(2).padBottom(UiTheme.space("xxs")).row();
        for (Map.Entry<Attr, Range> e : ranges.entrySet()) {
            if (e.getKey().group() != g) {
                continue;
            }
            t.add(com.rndmodgames.futtoboru.tables.player.Cards.dim(attributeLabel(e.getKey()))).left()
                    .width(UiTheme.size("col.label"));
            VisLabel v = new WrapLabel(attributeText(e.getValue(), numbers));
            if (!e.getValue().seen()) {
                v.setColor(UiTheme.color("text.muted"));
            }
            t.add(v).left().width(UiTheme.size("col.long")).row();
        }
        return t;
    }

    /** @return the attribute's label ({@code attr_long_shots}) with a colon */
    public static String attributeLabel(Attr a) {
        String key = ATTR_KEY + a.id();
        return LanguageModLoader.format("label_with_colon", text(key));
    }

    static final String ATTR_KEY = "attr_";
    static final String ROLE_KEY = "perceive_role_";
    /** PT1-04: the area names ({@code perceive_area_physical} ... {@code perceive_area_keeper}) */
    static final String AREA_KEY = "perceive_area_";

    /** @return the bundle key of an observer's role */
    static String roleKey(String role) {
        return ROLE_KEY + role;
    }

    private static boolean seen(Map<Attr, Range> ranges) {
        for (Range r : ranges.values()) {
            if (r.seen()) {
                return true;
            }
        }
        return false;
    }

    /** @return the mean range of a group's seen attributes ("9-14"), or "?" */
    static String groupRange(Map<Attr, Range> ranges, Group g) {
        double lo = 0;
        double hi = 0;
        int n = 0;
        for (Map.Entry<Attr, Range> e : ranges.entrySet()) {
            if (e.getKey().group() == g && e.getValue().seen()) {
                lo += e.getValue().lo();
                hi += e.getValue().hi();
                n++;
            }
        }
        if (n == 0) {
            return text("perceive_band_unknown");
        }
        return LanguageModLoader.format("perceive_range", (int) Math.floor(lo / n), (int) Math.ceil(hi / n));
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
