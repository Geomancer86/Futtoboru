package com.rndmodgames.futtoboru.tables.match.preview;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.matchday.ScoutOrder;
import com.rndmodgames.futtoboru.engine.matchday.OppositionWatch;
import com.rndmodgames.futtoboru.engine.matchday.ScoutOrders;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-03a: the chief scout's section of the match preview. With a chief scout in the post: the order ("watch them",
 * once, before the match), or his latest dated report on the other side: their shape and style, their form in words and
 * the men he fears, each with the club's stars of him (narrower after every report). Without a chief scout the card is
 * not shown.
 */
public final class ScoutCard {

    public static final String NAME = "preview-scout";
    public static final String ORDER_NAME = "scout-order";
    public static final String LINE_NAME = "scout-line";

    private ScoutCard() {
    }

    /**
     * @param refresh run after an order is given (the screen rebuilds)
     * @return the card for the game's club and this match, or null when the club has no chief scout and no report
     */
    public static VisTable card(SaveGame save, Match match, RandomSource root, Runnable refresh) {
        Club mine = save != null ? save.getCurrentClub() : null;
        Club other = OppositionWatch.opponentOf(save, mine, match);
        if (other == null) {
            return null;
        }
        ScoutOrder order = ScoutOrders.forMatch(save, mine.getId(), match.getId());
        Observers.Observer scout = ScoutOrders.scoutOf(save, mine, root);
        if (scout == null && order == null) {
            return null;
        }
        VisTable card = new VisTable(true);
        card.setName(NAME);
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("sm"));
        VisLabel heading = new WrapLabel(LanguageModLoader.getValue("scout_card_heading"));
        heading.setColor(UiTheme.color("text.heading"));
        card.add(heading).left().growX().row();
        ScoutOrder.Report report = order != null ? order.latest() : null;
        if (report == null) {
            card.add(line(order == null ? offer(save, mine, match, other, scout, root)
                    : LanguageModLoader.format("scout_card_waiting", order.getScoutName(), other.getName(),
                            order.getNextReport() != null ? GameFormat.longDate(order.getNextReport()) : "?")))
                    .left().growX().row();
        } else {
            addReport(card, save, mine, other, order, report, root);
        }
        if (order == null && scout != null && ScoutOrders.canOrder(save, mine, root)
                && match.getMatchDateTime() != null
                && match.getMatchDateTime().toLocalDate().isAfter(save.getGameDate().toLocalDate())) {
            VisTextButton b = new VisTextButton(LanguageModLoader.format("scout_card_order", scout.name(),
                    other.getName()));
            b.setName(ORDER_NAME);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (ScoutOrders.orderOpponent(save, mine, match, save.getGameDate(), root) != null
                            && refresh != null) {
                        refresh.run();
                    }
                }
            });
            card.add(b).left().row();
        }
        return card;
    }

    private static String offer(SaveGame save, Club mine, Match match, Club other, Observers.Observer scout,
            RandomSource root) {
        if (ScoutOrders.openOrder(save, mine.getId()) != null) {
            return LanguageModLoader.getValue("scout_card_busy");
        }
        return LanguageModLoader.format("scout_card_offer", scout != null ? scout.name() : "?", other.getName());
    }

    private static void addReport(VisTable card, SaveGame save, Club mine, Club other, ScoutOrder order,
            ScoutOrder.Report report, RandomSource root) {
        card.add(line(LanguageModLoader.format("scout_card_filed", order.getScoutName(),
                GameFormat.longDate(report.getDay()), String.valueOf(order.getReports())))).left().growX().row();
        TeamShape shape = report.getShape() != null ? TeamShape.valueOf(report.getShape()) : null;
        ClubStyle style = report.getStyle() != null ? ClubStyle.valueOf(report.getStyle()) : null;
        if (shape != null) {
            card.add(line(LanguageModLoader.format("scout_card_shape", MatchHub.shapeWord(shape),
                    LanguageModLoader.getValue((style != null ? style : ClubStyle.COMBINATION).labelKey()))))
                    .left().growX().row();
        }
        List<Character> form = new ArrayList<>();
        for (char c : report.getForm() != null ? report.getForm().toCharArray() : new char[0]) {
            form.add(c);
        }
        card.add(line(OppositionData.render(OppositionData.form(form)))).left().growX().row();
        ClubJudges judges = ClubJudges.of(save, mine, root);
        Map<Long, Player> squad = TeamSheets.squadById(other);
        for (Long id : report.getDangerIds()) {
            Player p = squad.get(id);
            if (p == null) {
                continue;
            }
            Perception.Range view = judges.quality(p);
            String word = view.seen() ? LanguageModLoader.getValue(Perception.bandKey(view))
                    : LanguageModLoader.getValue("perceive_no_opinion");
            VisLabel l = line(LanguageModLoader.format("scout_card_danger", TeamSheets.nameOf(p),
                    PerceptionStars.withText(word, PerceptionStars.of(view))));
            card.add(l).left().growX().row();
        }
        if (report.getConfidenceKey() != null) {
            card.add(line(LanguageModLoader.format("scout_card_sure",
                    LanguageModLoader.getValue(report.getConfidenceKey())))).left().growX().row();
        }
    }

    private static VisLabel line(String text) {
        VisLabel l = new WrapLabel(text);
        l.setName(LINE_NAME);
        l.setColor(UiTheme.color("text.primary"));
        return l;
    }
}
