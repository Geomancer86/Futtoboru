package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * F-09: the Monday newspaper in the inbox, set in the ticker's newsprint style (H2): the masthead over a heavy and a
 * thin rule, then each section's heading over a thin rule and its lines in ink, all from the UiTheme tokens.
 */
final class NewspaperView {

    private NewspaperView() {
    }

    static boolean isPaper(Message message) {
        return message != null && WeeklyPaper.MSG_TYPE.equals(message.getMessageType());
    }

    static VisTable of(Message message) {
        VisTable paper = new VisTable();
        paper.setBackground(tinted("ticker.paper"));
        paper.pad(UiTheme.space("sm"));

        VisLabel masthead = new VisLabel(message.getTitle() != null ? message.getTitle() : "");
        masthead.setFontScale(UiTheme.fontScale("heading"));
        masthead.setColor(UiTheme.color("ticker.ink"));
        masthead.setAlignment(Align.center);
        masthead.setWrap(true);
        paper.add(masthead).growX().padBottom(UiTheme.space("xs")).row();
        paper.add(rule()).growX().height(UiTheme.size("ticker.rule.heavy")).row();
        paper.add(rule()).growX().height(UiTheme.size("ticker.rule")).padTop(UiTheme.space("xxs"))
                .padBottom(UiTheme.space("xs")).row();

        String body = message.getPlainTextMessage() != null ? message.getPlainTextMessage() : "";
        for (String line : body.split("\n")) {
            if (line.isBlank()) {
                continue;
            }
            if (line.startsWith(WeeklyPaper.HEADING)) {
                VisLabel heading = new VisLabel(line.substring(WeeklyPaper.HEADING.length()));
                heading.setFontScale(UiTheme.fontScale("subheading"));
                heading.setColor(UiTheme.color("ticker.ink"));
                paper.add(heading).left().padTop(UiTheme.space("sm")).row();
                paper.add(rule()).growX().height(UiTheme.size("ticker.rule")).padBottom(UiTheme.space("xs")).row();
            } else {
                VisLabel text = new VisLabel(line);
                text.setColor(UiTheme.color("ticker.ink"));
                text.setWrap(true);
                paper.add(text).growX().padBottom(UiTheme.space("xxs")).row();
            }
        }
        return paper;
    }

    private static Drawable tinted(String colorToken) {
        return VisUI.getSkin().newDrawable("white", UiTheme.color(colorToken));
    }

    private static Image rule() {
        return new Image(tinted("ticker.ink"));
    }
}
