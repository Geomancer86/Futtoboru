package com.rndmodgames.futtoboru.tables.squad;

import java.time.LocalDate;
import java.util.List;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.team.AttributePlaceFit;
import com.rndmodgames.futtoboru.engine.team.ClubShape;
import com.rndmodgames.futtoboru.engine.team.PlaceFit;
import com.rndmodgames.futtoboru.engine.team.SquadDepth;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.tables.widgets.PlayerLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CMP-UI-02 (D54, UX-D7), POS-b (D31): the squad read down the lines of the club's own shape ({@link ClubShape}: its
 * team sheet's, else the era's usual shape for its country), so the secretary sees at a glance where the squad is
 * thin. One section per line of the shape (a 2-3-5: Goalkeepers, Backs, Half-backs, Forwards; a 4-2-4: one keeper,
 * four in defence, two in midfield, four in attack); inside a line, each place the shape fields with its men best to
 * worst ({@link SquadDepth}, by a {@link PlaceFit}: words + 1-5 stars behind the Show-figures dial), each name a player
 * link, and a plain "why it matters" cue where a place is empty, short of what the shape needs, or bare of cover. It
 * adds no new number (the ratings are the team sheet's, placeholder D30).
 */
public class SquadDepthTable extends VisTable {

    /** the name on each man's link; the headless test finds them by it */
    public static final String DEPTH_MAN_LINK = "depthManLink";
    /** the name on a line's or place's "why it matters" cue (empty / short / bare), for the test */
    public static final String DEPTH_LINE_CUE = "depthLineCue";
    /** the name on a line's section card, for the test */
    public static final String DEPTH_LINE_CARD = "depthLineCard";

    private final Futtoboru game;
    private final PlaceFit fit;
    private SquadDepth depth;

    public SquadDepthTable(Futtoboru game) {
        this(game, com.rndmodgames.futtoboru.engine.positions.PlacesFit.INSTANCE); // POS-c: the day's place names
    }

    /** POS-b: with another {@link PlaceFit} (a dated per-country position resolver). */
    public SquadDepthTable(Futtoboru game, PlaceFit fit) {
        super(true);
        this.game = game;
        this.fit = fit != null ? fit : AttributePlaceFit.INSTANCE;
        top().left();
    }

    /** @return the bundle key of a line's name ({@code squad_depth_line_forward}) */
    static String lineNameKey(Position.Line line) {
        return "squad_depth_line_" + line.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** @return a line's name in {@code shape}: a modern shape's backs are its defence, its forwards its attack */
    static String lineNameKey(Position.Line line, TeamShape shape) {
        if (shape != null && shape.modern() && line != Position.Line.GOAL) {
            return lineNameKey(line) + "_modern";
        }
        return lineNameKey(line);
    }

    /** @return the depth last shown (null before {@link #show}) */
    public SquadDepth depth() {
        return depth;
    }

    /** Lays the view out for {@code club} (the men known fully: it is the player's own squad), in its own shape. */
    public void show(Club club) {
        show(club, ClubShape.of(club));
    }

    /** Lays the view out for {@code club} read against {@code shape}. */
    public void show(Club club, TeamShape shape) {
        clearChildren();
        top().left();
        depth = null;
        if (club == null || club.getPlayers() == null || club.getPlayers().isEmpty()) {
            add(new WrapLabel(LanguageModLoader.getValue("no_registered_players_at_club"))).left();
            return;
        }
        depth = SquadDepth.of(shape, club.getPlayers(), fit);
        TeamShape s = depth.shape();

        add(Cards.titleLabel(LanguageModLoader.getValue("squad_depth_title"))).left().row();
        VisLabel intro = new WrapLabel(LanguageModLoader.format("squad_depth_intro_shape", s.label()));
        intro.setColor(UiTheme.color("text.secondary"));
        intro.setWrap(true);
        add(intro).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padBottom(UiTheme.space("sm")).row();

        MainMenuManager menu = game != null && game.getGameEngine() != null
                ? game.getGameEngine().getMainMenuManager() : null;
        SaveGame current = EraRules.currentGame();
        LocalDate day = current != null && current.getGameDate() != null ? current.getGameDate().toLocalDate() : null;

        for (SquadDepth.Line line : depth.lines()) {
            add(lineSection(line, s, menu, day, com.rndmodgames.futtoboru.engine.country.CountryContext.of(club))).left().growX().padBottom(UiTheme.space("md")).row();
        }
        if (!depth.unplaced().isEmpty()) {
            add(unplacedSection(depth.unplaced(), menu)).left().growX().row();
        }
    }

    /**
     * One line's card: its name, its men against the places the shape fields, then each place: a line of one place
     * (a 2-3-5's backs) lists its men under the line's cue; a line of several (a 4-2-4's full backs and centre-halves)
     * names each place with its own count and cue.
     */
    private VisTable lineSection(SquadDepth.Line line, TeamShape shape, MainMenuManager menu, LocalDate day,
            String country) {
        VisTable card = Cards.card();
        card.setName(DEPTH_LINE_CARD);
        card.add(Cards.titleLabel(LanguageModLoader.getValue(lineNameKey(line.line(), shape)))).left().row();
        card.addSeparator().padBottom(UiTheme.space("xxs")).row();
        card.add(count(line.men(), line.need())).left().row();

        boolean single = line.places().size() == 1;
        if (single) {
            VisLabel cue = lineCue(line.cue(), line.need(), shape);
            if (cue != null) {
                card.add(cue).left().width(UiTheme.size("panel.list")).padTop(UiTheme.space("xxs")).row();
            }
        }
        for (SquadDepth.Place place : line.places()) {
            if (!single) {
                String name = placeName(place.position(), shape, country, day);
                VisLabel title = new WrapLabel(name);
                title.setColor(UiTheme.color("text.primary"));
                card.add(title).left().padTop(UiTheme.space("xs")).row();
                card.add(count(place.men().size(), place.need())).left().row();
                VisLabel cue = placeCue(place.cue(), place.need(), name);
                if (cue != null) {
                    card.add(cue).left().width(UiTheme.size("panel.list")).row();
                }
            }
            if (!place.men().isEmpty()) {
                VisTable rows = new VisTable(true);
                for (Player p : place.men()) {
                    rows.add(manLink(p, menu)).left().width(UiTheme.size("col.wide"));
                    rows.add(verdict(fit.fit(p, place.position()))).left();
                    rows.row();
                }
                card.add(rows).left().padTop(UiTheme.space("xxs")).row();
            }
        }
        return card;
    }

    /** POS-c: a place's name by the fit (a modern 4-2-4's full backs: "Right Back / Left Back"). */
    String placeName(Position place, TeamShape shape, String country, LocalDate day) {
        StringBuilder out = new StringBuilder();
        for (String key : fit.labelKeys(place, shape, country, day)) {
            if (out.length() > 0) {
                out.append(" / ");
            }
            out.append(LanguageModLoader.getValue(key));
        }
        return out.toString();
    }

    private static VisLabel count(int men, int need) {
        VisLabel count = new WrapLabel(GameFormat.plural("squad_depth_count", men, men, need));
        count.setColor(UiTheme.color("text.secondary"));
        return count;
    }

    /** A one-place line's cue (empty / short / bare), or null with cover to spare. */
    private static VisLabel lineCue(SquadDepth.Cue cue, int need, TeamShape shape) {
        switch (cue) {
        case EMPTY:
            return cueLabel(LanguageModLoader.format("squad_depth_empty_shape", need, shape.label()), "state.critical");
        case SHORT:
            return cueLabel(LanguageModLoader.format("squad_depth_short_shape", need, shape.label()), "state.critical");
        case BARE:
            return cueLabel(LanguageModLoader.format("squad_depth_bare", need), "state.warning");
        default:
            return null;
        }
    }

    /** A place's cue (empty / short / bare), or null with cover to spare. */
    private static VisLabel placeCue(SquadDepth.Cue cue, int need, String place) {
        switch (cue) {
        case EMPTY:
            return cueLabel(LanguageModLoader.format("squad_depth_place_empty", place, need), "state.critical");
        case SHORT:
            return cueLabel(LanguageModLoader.format("squad_depth_place_short", place, need), "state.critical");
        case BARE:
            return cueLabel(LanguageModLoader.format("squad_depth_place_bare", place, need), "state.warning");
        default:
            return null;
        }
    }

    private static VisLabel cueLabel(String text, String colour) {
        VisLabel cue = new WrapLabel(text);
        cue.setColor(UiTheme.color(colour));
        cue.setWrap(true);
        cue.setName(DEPTH_LINE_CUE);
        return cue;
    }

    /** Men whose position the data does not fix: listed so none is lost, with no line to rate them in. */
    private VisTable unplacedSection(List<Player> men, MainMenuManager menu) {
        VisTable card = Cards.card();
        card.add(Cards.titleLabel(LanguageModLoader.getValue("squad_depth_unplaced_title"))).left().row();
        card.addSeparator().padBottom(UiTheme.space("xxs")).row();
        VisLabel note = new WrapLabel(LanguageModLoader.getValue("squad_depth_unplaced_note"));
        note.setColor(UiTheme.color("text.secondary"));
        note.setWrap(true);
        card.add(note).left().width(UiTheme.size("panel.list")).row();
        VisTable rows = new VisTable(true);
        for (Player p : men) {
            rows.add(manLink(p, menu)).left().width(UiTheme.size("col.wide"));
            rows.row();
        }
        card.add(rows).left().padTop(UiTheme.space("xs")).row();
        return card;
    }

    /** A man's name as a link to his page; a null menu makes a safe no-op link (still clickable, for the test). */
    private VisLabel manLink(Player p, MainMenuManager menu) {
        PlayerLink link = new PlayerLink(name(p), () -> EntityLink.openPlayer(menu, p));
        link.setName(DEPTH_MAN_LINK);
        return link;
    }

    /** A man's rating in a place as the game judges everything (D46): a word, 1-5 stars, the figure behind the dial. */
    private static VisTable verdict(double value) {
        PerceptionStars.Rating rating = PerceptionStars.exact((float) value);
        String word = LanguageModLoader.getValue(Perception.bandKey(Perception.exact((float) value)));
        return PerceptionCard.verdict(word, rating, GameFormat.decimal(value, 1), false);
    }

    private static String name(Player p) {
        if (p.getPerson() == null) {
            return String.valueOf(p.getId());
        }
        String first = p.getPerson().getName() == null ? "" : p.getPerson().getName();
        String last = p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname();
        return (first + " " + last).trim();
    }
}
