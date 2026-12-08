package com.rndmodgames.futtoboru.tables.laws;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.LawsPage;
import com.rndmodgames.futtoboru.engine.era.LawsPage.Change;
import com.rndmodgames.futtoboru.engine.era.LawsPage.Laws;
import com.rndmodgames.futtoboru.engine.era.LawsPage.Line;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-06: "Laws of this season", the rules in force in the competitions the player's club plays (its league and the
 * cups of its country) and in its friendlies, in words, read from the era rules ({@link LawsPage}). A line dated
 * "From 1 Sep 1891" marks a change before the season ends. Competitions with the same laws share one card. The page
 * is a menu entry ({@code GameScreenId.LAWS}) in every era: START65-13's letter opens that screen.
 */
public class LawsScreenTable extends VisTable {

    /** the names of the pieces, for the headless tests */
    public static final String CARD_NAME = "laws-card-";
    public static final String CHANGE_NAME = "laws-change-";

    private final Game game;
    private final VisTable content = new VisTable(false);

    public LawsScreenTable(Game parent) {
        super(true);
        this.game = parent;
        top().left();
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        add(scroll).grow().fill();
    }

    /** one card's scope: the names it is titled with and the laws read for them */
    record Group(List<String> names, Laws laws) {
    }

    /** rebuilds the page from the game's date and the club it plays for */
    public void updateDynamicComponents() {
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        content.clear();
        content.top().left();
        content.defaults().left();
        float pad = UiTheme.space("sm");
        content.add(CompetitionUi.title(LanguageModLoader.getValue("season_laws_title"))).padLeft(pad).padTop(pad)
                .row();
        if (save == null || save.getGameDate() == null) {
            content.add(CompetitionUi.dim(LanguageModLoader.getValue("season_laws_none"))).padLeft(pad).row();
            return;
        }
        LocalDate today = save.getGameDate().toLocalDate();
        VisLabel intro = CompetitionUi.dim(LanguageModLoader.format("season_laws_intro",
                GameFormat.longDate(today)));
        intro.setWrap(true);
        content.add(intro).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(pad).padBottom(pad).row();
        int index = 0;
        for (Group group : groups(save, today)) {
            VisTable card = card(group, index);
            card.setName(CARD_NAME + index);
            content.add(card).left().padLeft(pad).padBottom(pad).row();
            index++;
        }
        content.add().height(UiTheme.space("lg")).row();
    }

    /** the scopes of the page: the club's league, the cups of its country, its friendlies; equal laws share a card */
    static List<Group> groups(SaveGame save, LocalDate today) {
        Club club = save.getCurrentClub();
        String country = EraRules.countryOf(club);
        List<String[]> scopes = new ArrayList<>(); // {data id, name, kind}
        League league = club != null ? Leagues.of(save, club) : null;
        if (league == null) {
            league = Leagues.topOf(save, Leagues.legacyPyramid());
        }
        String leagueId = league == null ? null : Leagues.dataIdOf(save, league);
        if (leagueId != null) {
            scopes.add(new String[] { leagueId, league.getName(), "league" });
            if (country == null) {
                country = EraRules.competitionScope(leagueId)[0];
            }
        }
        if (save.getAllCups() != null && country != null) {
            for (Competition cup : save.getAllCups()) {
                if (cup != null && cup.getDataId() != null
                        && country.equals(EraRules.competitionScope(cup.getDataId())[0])) {
                    scopes.add(new String[] { cup.getDataId(), cup.getName(), "cup" });
                }
            }
        }
        scopes.add(new String[] { null, LanguageModLoader.getValue("season_laws_friendlies"), "friendly" });
        List<Group> groups = new ArrayList<>();
        for (String[] s : scopes) {
            Laws laws = LawsPage.build(today, s[0], country, "league".equals(s[2]));
            Group same = null;
            for (Group g : groups) {
                if (g.laws().sameAs(laws)) {
                    same = g;
                }
            }
            if (same != null) {
                same.names().add(s[1]);
            } else {
                groups.add(new Group(new ArrayList<>(List.of(s[1])), laws));
            }
        }
        return groups;
    }

    private VisTable card(Group group, int index) {
        VisTable card = Cards.card();
        card.add(Cards.titleLabel(String.join(", ", group.names()))).left().growX().colspan(2);
        card.row();
        card.addSeparator().padBottom(UiTheme.space("xs")).colspan(2);
        card.row();
        Laws laws = group.laws();
        for (String topic : LawsPage.TOPICS) {
            List<Line> lines = laws.topic(topic);
            if (lines.isEmpty()) {
                continue;
            }
            card.add(Cards.dim(LanguageModLoader.getValue(LawsPage.topicKey(topic)))).left().top()
                    .minWidth(UiTheme.size("col.label"));
            VisTable words = new VisTable();
            words.defaults().left();
            for (Line line : lines) {
                words.add(wrapped(text(line, laws.seasonEnd()))).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
            }
            card.add(words).left().top().padLeft(UiTheme.space("sm")).row();
        }
        card.addSeparator().padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs")).colspan(2);
        card.row();
        card.add(Cards.titleLabel(LanguageModLoader.format("season_laws_changes",
                GameFormat.mediumDate(laws.seasonEnd())))).left().colspan(2).row();
        if (laws.changes().isEmpty()) {
            card.add(wrapped(LanguageModLoader.getValue("season_laws_no_changes"))).colspan(2)
                    .width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        int n = 0;
        for (Change change : laws.changes()) {
            VisLabel label = wrapped(LanguageModLoader.format("season_laws_change",
                    GameFormat.mediumDate(change.from()),
                    LanguageModLoader.getValue(LawsPage.topicKey(change.line().topic())),
                    text(change.line(), laws.seasonEnd())));
            label.setName(CHANGE_NAME + index + "-" + n++);
            card.add(label).colspan(2).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        return card;
    }

    private static VisLabel wrapped(String text) {
        VisLabel label = new WrapLabel(text);
        label.setWrap(true);
        return label;
    }

    /** one rule in the bundle's words; a deadline's month and day is dated in the season that holds it */
    static String text(Line line, LocalDate seasonEnd) {
        Object[] args = line.args().toArray();
        for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof MonthDay md) {
                int year = md.getMonthValue() <= 6 ? seasonEnd.getYear() : seasonEnd.getYear() - 1; // SEASON-WINDOW-OK within the laws' year
                args[i] = GameFormat.mediumDate(md.atYear(year));
            }
        }
        return LanguageModLoader.format(line.key(), args);
    }
}
