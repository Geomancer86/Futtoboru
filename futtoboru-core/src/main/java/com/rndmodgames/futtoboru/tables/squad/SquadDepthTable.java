package com.rndmodgames.futtoboru.tables.squad;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.tables.widgets.PlayerLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CMP-UI-02 (D54, UX-D7): the squad read down the lines of the 1888 2-3-5 — Goalkeepers, Backs, Half-backs, Forwards —
 * the "squad depth" idea, period-correct, so the secretary sees at a glance where the squad is thin. One section per
 * line: its men best to worst (their skill for that line, words + 1-5 stars behind the Show-figures dial), each name a
 * player link, with a plain "why it matters" cue when a line is empty, short of the places the shape needs, or bare of
 * cover. A view on the Squad screen beside the Players list and the Team Sheet; it adds no new number (TeamRatings is a
 * placeholder, D30) and no gamedata (15 Dec freeze).
 */
public class SquadDepthTable extends VisTable {

    /** the name on each man's link; the headless test finds them by it */
    public static final String DEPTH_MAN_LINK = "depthManLink";
    /** the name on a line's "why it matters" cue (empty / short / bare), for the test */
    public static final String DEPTH_LINE_CUE = "depthLineCue";

    /** the lines of the 2-3-5, top of the pitch to the front */
    private static final Position.Line[] LINES = { Position.Line.GOAL, Position.Line.BACK, Position.Line.HALF,
            Position.Line.FORWARD };

    private final Futtoboru game;

    public SquadDepthTable(Futtoboru game) {
        super(true);
        this.game = game;
        top().left();
    }

    /** @return the places the 2-3-5 gives a line: one keeper, two backs, three half-backs, five forwards */
    static int placesInShape(Position.Line line) {
        switch (line) {
        case GOAL:
            return 1;
        case BACK:
            return 2;
        case HALF:
            return 3;
        default:
            return 5;
        }
    }

    /** @return the bundle key of a line's name ({@code squad_depth_line_forward}) */
    static String lineNameKey(Position.Line line) {
        return "squad_depth_line_" + line.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Lays the view out for {@code club} (the men known fully: it is the player's own squad). */
    public void show(Club club) {
        clearChildren();
        top().left();
        if (club == null || club.getPlayers() == null || club.getPlayers().isEmpty()) {
            add(new WrapLabel(LanguageModLoader.getValue("no_registered_players_at_club"))).left();
            return;
        }

        add(Cards.titleLabel(LanguageModLoader.getValue("squad_depth_title"))).left().row();
        VisLabel intro = new WrapLabel(LanguageModLoader.getValue("squad_depth_intro"));
        intro.setColor(UiTheme.color("text.secondary"));
        intro.setWrap(true);
        add(intro).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padBottom(UiTheme.space("sm")).row();

        MainMenuManager menu = game != null && game.getGameEngine() != null
                ? game.getGameEngine().getMainMenuManager() : null;

        // each man in the line of his own position (a fact of his squad entry, E-01); the rest noted apart
        Map<Position.Line, List<Player>> byLine = new EnumMap<>(Position.Line.class);
        for (Position.Line line : LINES) {
            byLine.put(line, new ArrayList<>());
        }
        List<Player> unplaced = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p == null) {
                continue;
            }
            Position pos = p.getPosition();
            if (pos == null || !byLine.containsKey(pos.getLine())) {
                unplaced.add(p);
            } else {
                byLine.get(pos.getLine()).add(p);
            }
        }

        for (Position.Line line : LINES) {
            add(lineSection(line, byLine.get(line), menu)).left().growX().padBottom(UiTheme.space("md")).row();
        }
        if (!unplaced.isEmpty()) {
            add(unplacedSection(unplaced, menu)).left().growX().row();
        }
    }

    /** One line's card: its name, how many men against the places the shape wants, a cue when thin, then the men. */
    private VisTable lineSection(Position.Line line, List<Player> men, MainMenuManager menu) {
        VisTable card = Cards.card();
        card.add(Cards.titleLabel(LanguageModLoader.getValue(lineNameKey(line)))).left().row();
        card.addSeparator().padBottom(UiTheme.space("xxs")).row();

        int need = placesInShape(line);
        VisLabel count = new WrapLabel(GameFormat.plural("squad_depth_count", men.size(), men.size(), need));
        count.setColor(UiTheme.color("text.secondary"));
        card.add(count).left().row();

        String cueKey = null;
        String colour = null;
        if (men.isEmpty()) {
            cueKey = "squad_depth_empty";
            colour = "state.critical";
        } else if (men.size() < need) {
            cueKey = "squad_depth_short";
            colour = "state.critical";
        } else if (men.size() == need) {
            cueKey = "squad_depth_bare";
            colour = "state.warning";
        }
        if (cueKey != null) {
            VisLabel cue = new WrapLabel(LanguageModLoader.format(cueKey, need));
            cue.setColor(UiTheme.color(colour));
            cue.setWrap(true);
            cue.setName(DEPTH_LINE_CUE);
            card.add(cue).left().width(UiTheme.size("panel.list")).padTop(UiTheme.space("xxs")).row();
        }

        if (!men.isEmpty()) {
            List<Player> sorted = new ArrayList<>(men);
            // best to worst for this line (his skill in it; a placeholder ranking, D30)
            sorted.sort(Comparator.comparingDouble((Player p) -> -TeamRatings.line(p, line)));
            VisTable rows = new VisTable(true);
            for (Player p : sorted) {
                rows.add(manLink(p, menu)).left().width(UiTheme.size("col.wide"));
                rows.add(verdict(TeamRatings.line(p, line))).left();
                rows.row();
            }
            card.add(rows).left().padTop(UiTheme.space("xs")).row();
        }
        return card;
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

    /** A man's rating for a line as the game judges everything (D46): a word, 1-5 stars, the figure behind the dial. */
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
