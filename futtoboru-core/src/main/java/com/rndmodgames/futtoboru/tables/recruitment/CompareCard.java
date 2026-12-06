package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.CompareData;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * PT-C04b: a candidate beside the man of the first eleven he would replace, side by side in words (the same
 * perception words as the candidate card; our own man is fully known). Read-only.
 */
final class CompareCard {

    private CompareCard() {
    }

    /** The "Compare" button of a list row; {@code toggle} opens or closes the card. */
    static VisTextButton button(Runnable toggle) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue("compare_button"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(b, "tip_ux_compare_button");
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                toggle.run();
            }
        });
        return b;
    }

    /** @return the card of {@code man} against our man of his place, or null when he has no name to show */
    static VisTable card(Futtoboru game, SaveGame save, Club club, Player man, Runnable close) {
        Person his = man.getPerson();
        if (his == null) {
            return null;
        }
        Player ours = CompareData.replaces(club, man.getPosition());
        VisTable card = com.rndmodgames.futtoboru.tables.player.Cards.card();
        VisTable top = new VisTable(true);
        String title = ours != null && ours.getPerson() != null
                ? LanguageModLoader.format("compare_title", CandidateSourcesText.name(his),
                        CandidateSourcesText.name(ours.getPerson()))
                : CandidateSourcesText.name(his);
        top.add(com.rndmodgames.futtoboru.tables.player.Cards.titleLabel(title)).left();
        VisTextButton x = new VisTextButton(LanguageModLoader.getValue("compare_close"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(x, "tip_ux_compare_close");
        x.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                close.run();
            }
        });
        top.add(x).left().padLeft(UiTheme.space("lg"));
        card.add(top).left().colspan(3).row();
        card.addSeparator().colspan(3);
        card.row();
        if (ours == null || ours.getPerson() == null) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("compare_none"));
            none.setWrap(true);
            card.add(none).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).colspan(3).row();
            return card;
        }
        LocalDateTime today = save.getGameDate() != null ? save.getGameDate() : LocalDateTime.now();
        card.add(new WrapLabel("")).left();
        card.add(head("compare_ours")).left().width(UiTheme.size("col.wide"));
        card.add(head("compare_his")).left().width(UiTheme.size("col.wide")).row();
        row(card, "candidates_col_name", CandidateSourcesText.name(ours.getPerson()), CandidateSourcesText.name(his));
        row(card, "candidates_col_age", age(ours, today), age(man, today));
        row(card, "candidates_col_position", position(ours), position(man));
        VisLabel label = new WrapLabel(LanguageModLoader.getValue("candidates_col_trainer"));
        label.setColor(UiTheme.color("text.secondary"));
        card.add(label).left().top();
        card.add(view(game, save, ours)).left().top().width(UiTheme.size("col.wide"));
        card.add(view(game, save, man)).left().top().width(UiTheme.size("col.wide"));
        card.row();
        return card;
    }

    private static String age(Player p, LocalDateTime today) {
        Person who = p.getPerson();
        return who.getBirthDate() != null ? String.valueOf(CandidatePools.age(who, today)) : "-";
    }

    private static String position(Player p) {
        Position pos = p.getPosition();
        return LanguageModLoader.getValue(pos != null ? pos.labelKey() : "position_unknown");
    }

    /** the trainer's word on a man: level, how sure, period words (our own man is exactly known) */
    private static VisTable view(Futtoboru game, SaveGame save, Player p) {
        Perception.Report report = Perception.report(save, p, game.random());
        boolean keeper = p.getPosition() == Position.GOALKEEPER;
        VisLabel words = new WrapLabel(CandidateSourcesText.trainerLine(CandidateOpinions.trainer(report, keeper),
                report.consensus(), p));
        words.setWrap(true);
        VisTable cell = new VisTable();
        cell.add(words).left().width(UiTheme.size("col.wide")).row();
        // D46: his stars under the words, as sure as his view (our own man is known exactly)
        cell.add(PerceptionCard.stars(CandidateSourcesText.levelStars(CandidateOpinions.trainerRanges(report), keeper)))
                .left();
        return cell;
    }

    private static VisLabel head(String key) {
        VisLabel l = new WrapLabel(LanguageModLoader.getValue(key));
        l.setColor(UiTheme.color("text.heading"));
        return l;
    }

    private static void row(VisTable card, String labelKey, String ours, String his) {
        VisLabel label = new WrapLabel(LanguageModLoader.getValue(labelKey));
        label.setColor(UiTheme.color("text.secondary"));
        card.add(label).left().top();
        for (String s : new String[] { ours, his }) {
            VisLabel v = new WrapLabel(s);
            v.setWrap(true);
            card.add(v).left().top().width(UiTheme.size("col.wide"));
        }
        card.row();
    }
}
