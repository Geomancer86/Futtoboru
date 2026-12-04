package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.ui.UiTheme;

import java.util.Locale;

/**
 * F-19: the message view set by kind (InboxData.Kind), on the same ink-and-rules language as the newspaper: a letter on
 * parchment (letterhead, date, salutation, closing, signature), a telegram on buff paper (caps), an authority circular
 * on grey stock. Colours and spacing come from the UiTheme tokens only. The newspaper has its own NewspaperView.
 */
final class MessageView {

    private MessageView() {
    }

    /** The sender's name: the person, else the authority id in caps, else the secretary. */
    static String senderName(Message message) {
        if (message.getRemitent() != null && message.getRemitent().getName() != null) {
            return message.getRemitent().getName();
        }
        if (message.getSender() != null) {
            return message.getSender().toUpperCase(Locale.ROOT);
        }
        return LanguageModLoader.getValue("inbox_sender_secretary");
    }

    static VisTable of(Message message, InboxData.Kind kind, String dateText) {
        String body = message.getPlainTextMessage() != null ? message.getPlainTextMessage()
                : LanguageModLoader.getValue("inbox_no_content");
        String title = message.getTitle() != null ? message.getTitle() : LanguageModLoader.getValue("inbox_no_title");
        String sender = senderName(message);

        VisTable paper = new VisTable();
        paper.setBackground(tinted(kind == InboxData.Kind.TELEGRAM ? "telegram.paper"
                : kind == InboxData.Kind.CIRCULAR ? "circular.paper" : "letter.paper"));
        paper.pad(UiTheme.space("sm"));

        switch (kind) {
        case TELEGRAM:
            head(paper, LanguageModLoader.getValue("inbox_telegram_header"), "subheading");
            line(paper, title.toUpperCase(Locale.ROOT), "ticker.ink", true);
            line(paper, body.toUpperCase(Locale.ROOT), "ticker.ink", true);
            paper.add(rule()).growX().height(UiTheme.size("ticker.rule")).padTop(UiTheme.space("xs")).row();
            line(paper, sender.toUpperCase(Locale.ROOT), "ticker.ink.soft", false);
            break;
        case CIRCULAR:
            head(paper, LanguageModLoader.getValue("inbox_circular_header"), "subheading");
            VisLabel t = new WrapLabel(title);
            t.setFontScale(UiTheme.fontScale("subheading"));
            t.setColor(UiTheme.color("ticker.ink"));
            t.setWrap(true);
            paper.add(t).growX().padBottom(UiTheme.space("xs")).row();
            line(paper, dateText, "ticker.ink.soft", false);
            line(paper, body, "ticker.ink", true);
            paper.add(rule()).growX().height(UiTheme.size("ticker.rule")).padTop(UiTheme.space("xs")).row();
            line(paper, LanguageModLoader.format("inbox_from", sender), "ticker.ink.soft", false);
            break;
        default:
            head(paper, sender, "heading");
            VisLabel date = new WrapLabel(dateText);
            date.setColor(UiTheme.color("ticker.ink.soft"));
            paper.add(date).right().padBottom(UiTheme.space("sm")).row();
            line(paper, LanguageModLoader.getValue("inbox_letter_salutation"), "ticker.ink", false);
            line(paper, body, "ticker.ink", true);
            line(paper, LanguageModLoader.getValue("inbox_letter_closing"), "ticker.ink", true);
            VisLabel signature = new WrapLabel(sender);
            signature.setFontScale(UiTheme.fontScale("subheading"));
            signature.setColor(UiTheme.color("ticker.ink"));
            paper.add(signature).right().padTop(UiTheme.space("sm")).row();
            break;
        }
        return paper;
    }

    /** A centred heading over a heavy and a thin rule. */
    private static void head(VisTable paper, String text, String fontRole) {
        VisLabel label = new WrapLabel(text);
        label.setFontScale(UiTheme.fontScale(fontRole));
        label.setColor(UiTheme.color("ticker.ink"));
        label.setAlignment(Align.center);
        label.setWrap(true);
        paper.add(label).growX().padBottom(UiTheme.space("xs")).row();
        paper.add(rule()).growX().height(UiTheme.size("ticker.rule.heavy")).row();
        paper.add(rule()).growX().height(UiTheme.size("ticker.rule")).padTop(UiTheme.space("xxs"))
                .padBottom(UiTheme.space("xs")).row();
    }

    private static void line(VisTable paper, String text, String ink, boolean wrap) {
        VisLabel label = new WrapLabel(text);
        label.setColor(UiTheme.color(ink));
        label.setWrap(wrap);
        paper.add(label).growX().left().padBottom(UiTheme.space("xxs")).row();
    }

    private static Drawable tinted(String colorToken) {
        return VisUI.getSkin().newDrawable("white", UiTheme.color(colorToken));
    }

    private static Image rule() {
        return new Image(tinted("ticker.ink"));
    }
}
