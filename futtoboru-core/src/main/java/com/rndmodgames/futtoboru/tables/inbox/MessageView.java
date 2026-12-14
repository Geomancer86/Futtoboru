package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.layout.HorizontalFlowGroup;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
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
        String bySource = sourceKey(message.getMessageType());
        return LanguageModLoader.getValue(bySource != null ? bySource : "inbox_sender_secretary");
    }

    /** NATARG-03: the sender key of a national letter by its source: the press, the authority, or the committee. */
    static String sourceKey(String type) {
        if (type == null) {
            return null;
        }
        switch (type) {
        case com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.MSG_PREVIEW:
        case com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.MSG_REPORT:
            return "inbox_sender_press";
        case com.rndmodgames.futtoboru.engine.internationals.NationalJob.MSG_APPOINTED:
        case com.rndmodgames.futtoboru.engine.internationals.NationalJob.MSG_SQUAD:
        case com.rndmodgames.futtoboru.engine.internationals.CallUps.MSG_CALL_UP:
        case com.rndmodgames.futtoboru.engine.internationals.TournamentCallUps.MSG:
        case com.rndmodgames.futtoboru.engine.internationals.NationalInvites.MSG_INVITE:
        case com.rndmodgames.futtoboru.engine.internationals.NationalInvites.MSG_ARRANGED:
        case com.rndmodgames.futtoboru.engine.internationals.NationalOffers.MSG_INVITED:
        case com.rndmodgames.futtoboru.engine.internationals.NationalOffers.MSG_NOT_CHOSEN:
            return "inbox_sender_authority";
        case com.rndmodgames.futtoboru.engine.internationals.NationalAims.MSG_AIM:
        case com.rndmodgames.futtoboru.engine.internationals.NationalAims.MSG_VERDICT:
        case com.rndmodgames.futtoboru.engine.internationals.NationalAims.MSG_DISMISSED:
            return "inbox_sender_committee";
        default:
            return null;
        }
    }

    /** POL-25: where a name link in a letter goes (the game's menu; a test passes its own to watch the targets) */
    interface Opener {
        void player(Player p);

        void club(Club c);

        void person(Person p);

        void authority(Authority a);

        /** LINK-ALL-01: a league named in a letter's text (default: nothing opens) */
        default void league(League l) {
        }

        /** LINK-ALL-01: a cup named in a letter's text (default: nothing opens) */
        default void cup(Competition c) {
        }

        /** LINK-ALL-02: a country named in a letter's text (default: nothing opens) */
        default void country(com.rndmodgames.futtoboru.data.Country c) {
        }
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

            @Override
            public void league(League l) {
                EntityLink.openLeague(menu, l);
            }

            @Override
            public void cup(Competition c) {
                EntityLink.openCup(menu, c);
            }

            @Override
            public void country(com.rndmodgames.futtoboru.data.Country c) {
                EntityLink.openCountry(menu, c);
            }
        };
    }

    /** POL-25: name of the row of links to the people and clubs a letter names */
    static final String NAMES_ROW = "letter-names";
    /** POL-25: name of a link in that row (and of a linked signature) */
    static final String NAME_LINK = "letter-name-link";
    /** LINK-ALL-01: name of the body paragraph that carries links the letter builder marked in its text */
    static final String BODY_LINKS = "letter-body-links";
    /** LINK-ALL-01: name of a link the builder marked inside the body text */
    static final String TEXT_LINK = "letter-text-link";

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
            bodyLine(paper, message, body, "ticker.ink", true, menu, game);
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
            bodyLine(paper, message, body, "ticker.ink", false, menu, game);
            paper.add(rule()).growX().height(UiTheme.size("ticker.rule")).padTop(UiTheme.space("xs")).row();
            line(paper, LanguageModLoader.format("inbox_from", sender), "ticker.ink.soft", false);
            break;
        default:
            head(paper, sender, "heading");
            VisLabel date = new WrapLabel(dateText);
            date.setColor(UiTheme.color("ticker.ink.soft"));
            paper.add(date).right().padBottom(UiTheme.space("sm")).row();
            line(paper, LanguageModLoader.getValue("inbox_letter_salutation"), "ticker.ink", false);
            bodyLine(paper, message, body, "ticker.ink", false, menu, game);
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

    /**
     * LINK-ALL-01: the body text; when the builder marked names in it ({@link LetterTokens}) and there is a menu to open
     * pages through, the text is a flow of words with each marked name an EntityLink, else one plain wrapped label.
     */
    private static void bodyLine(VisTable paper, Message message, String body, String ink, boolean upper, Opener menu,
            SaveGame game) {
        List<LetterTokens.Span> spans = menu == null ? List.of() : LetterTokens.resolve(game, message);
        if (spans.isEmpty() || message.getPlainTextMessage() == null) {
            line(paper, upper ? body.toUpperCase(Locale.ROOT) : body, ink, true);
            return;
        }
        VisTable column = new VisTable();
        column.setName(BODY_LINKS);
        column.defaults().left().growX();
        HorizontalFlowGroup flow = null;
        int pos = 0;
        for (LetterTokens.Span sp : spans) {
            if (sp.start() < pos) {
                continue;
            }
            flow = words(column, flow, body.substring(pos, sp.start()), ink, upper);
            if (flow == null) {
                flow = newFlow(column);
            }
            String shown = body.substring(sp.start(), sp.end());
            if (shown.indexOf('\n') < 0) {
                EntityLink link = new EntityLink(upper ? shown.toUpperCase(Locale.ROOT) : shown, opener(menu, sp.target()),
                        ink);
                link.setName(TEXT_LINK);
                flow.addActor(link);
            } else {
                flow = words(column, flow, shown, ink, upper);
            }
            pos = sp.end();
        }
        words(column, flow, body.substring(pos), ink, upper);
        paper.add(column).growX().left().padBottom(UiTheme.space("xxs")).row();
    }

    private static HorizontalFlowGroup newFlow(VisTable column) {
        HorizontalFlowGroup flow = new HorizontalFlowGroup(UiTheme.space("xxs"));
        column.add(flow).row();
        return flow;
    }

    /** adds the plain words of {@code text} to the flow, starting a new flow at each newline; returns the last flow */
    private static HorizontalFlowGroup words(VisTable column, HorizontalFlowGroup flow, String text, String ink, boolean upper) {
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (i > 0 || flow == null) {
                flow = newFlow(column);
            }
            for (String w : lines[i].split("\\s+")) {
                if (!w.isEmpty()) {
                    VisLabel word = new WrapLabel(upper ? w.toUpperCase(Locale.ROOT) : w);
                    word.setColor(UiTheme.color(ink));
                    flow.addActor(word);
                }
            }
        }
        return flow;
    }

    private static Runnable opener(Opener menu, LetterTokens.Target t) {
        if (t.player() != null) {
            return () -> menu.player(t.player());
        } else if (t.club() != null) {
            return () -> menu.club(t.club());
        } else if (t.person() != null) {
            return () -> menu.person(t.person());
        } else if (t.league() != null) {
            return () -> menu.league(t.league());
        } else if (t.cup() != null) {
            return () -> menu.cup(t.cup());
        } else if (t.country() != null) {
            return () -> menu.country(t.country());
        }
        return () -> menu.authority(t.body());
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
