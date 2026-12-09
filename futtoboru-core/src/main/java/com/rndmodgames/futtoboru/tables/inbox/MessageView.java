package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.messages.Mentions;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.ui.UiTheme;

import java.util.List;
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

    /** POL-25: where a name link in a letter goes (the game's menu; a test passes its own to watch the targets) */
    interface Opener {
        void player(Player p);

        void club(Club c);

        void person(Person p);

        void authority(Authority a);
    }

    /** the opener that shows the page through the game's menu; null for a null menu (names stay plain text) */
    static Opener via(MainMenuManager menu) {
        if (menu == null) {
            return null;
        }
        return new Opener() {
            @Override
            public void player(Player p) {
                EntityLink.openPlayer(menu, p);
            }

            @Override
            public void club(Club c) {
                EntityLink.openClub(menu, c);
            }

            @Override
            public void person(Person p) {
                EntityLink.openPerson(menu, p);
            }

            @Override
            public void authority(Authority a) {
                EntityLink.openAuthority(menu, a);
            }
        };
    }

    /** POL-25: name of the row of links to the people and clubs a letter names */
    static final String NAMES_ROW = "letter-names";
    /** POL-25: name of a link in that row (and of a linked signature) */
    static final String NAME_LINK = "letter-name-link";

    static VisTable of(Message message, InboxData.Kind kind, String dateText) {
        return of(message, kind, dateText, null, null);
    }

    /**
     * POL-25: the letter with its names as links: the sender (a person's page or a governing body's), then the men and
     * clubs the letter's structured mentions name ({@link Mentions}); a null menu or game leaves it as plain text.
     */
    static VisTable of(Message message, InboxData.Kind kind, String dateText, Opener menu, SaveGame game) {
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
            VisLabel signature = senderLink(message, sender, menu, game);
            if (signature == null) {
                signature = new WrapLabel(sender);
            }
            signature.setFontScale(UiTheme.fontScale("subheading"));
            paper.add(signature).right().padTop(UiTheme.space("sm")).row();
            break;
        }
        VisTable names = namesRow(message, menu, game);
        if (names != null) {
            paper.add(names).left().growX().padTop(UiTheme.space("xs")).row();
        }
        return paper;
    }

    /** the sender as a link: a person's page, else his governing body's; null when he has none (or no menu) */
    static VisLabel senderLink(Message message, String shown, Opener menu, SaveGame game) {
        if (menu == null) {
            return null;
        }
        VisLabel link = null;
        if (message.getRemitent() != null && message.getRemitent().getName() != null) {
            Person person = message.getRemitent();
            link = new EntityLink(shown, () -> menu.person(person), "ticker.ink");
        } else {
            Authority body = Mentions.authorityOf(game, message.getSender());
            if (body != null) {
                link = new EntityLink(shown, () -> menu.authority(body), "ticker.ink");
            }
        }
        if (link != null) {
            link.setName(NAME_LINK);
        }
        return link;
    }

    /**
     * POL-25: "Named in this letter:" and one link per man or club the letter records ({@link Mentions}); null when
     * there are none (or no menu to open a page through).
     */
    static VisTable namesRow(Message message, Opener menu, SaveGame game) {
        if (menu == null || game == null) {
            return null;
        }
        List<Mentions.Target> targets = Mentions.resolve(game, message);
        if (targets.isEmpty()) {
            return null;
        }
        VisTable row = new VisTable(true);
        row.setName(NAMES_ROW);
        VisLabel caption = new WrapLabel(LanguageModLoader.getValue("inbox_names_in_letter"));
        caption.setColor(UiTheme.color("ticker.ink.soft"));
        row.add(caption).left();
        for (Mentions.Target t : targets) {
            VisLabel link;
            if (t.player() != null) {
                Player p = t.player();
                link = new EntityLink(TeamSheets.nameOf(p), () -> menu.player(p), "ticker.ink");
            } else {
                Club c = t.club();
                link = new EntityLink(c.getName() != null ? c.getName() : "?", () -> menu.club(c),
                        "ticker.ink");
            }
            link.setName(NAME_LINK);
            row.add(link).left();
        }
        return row;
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
