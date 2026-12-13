package com.rndmodgames.futtoboru.tables.widgets;

import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.layout.HorizontalFlowGroup;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;

/**
 * SIGN-FOLLOW (LINK-ALL, producer decision 8): a line of screen text whose names were marked by the code that wrote it
 * ({@link LetterTokens}: {@code format("...", LetterTokens.club(c))}), drawn as a flow of words with each marked name an
 * {@link EntityLink}, the same way a letter's body is. With no opener, or no mark that resolves, it is one plain wrapped
 * label. Never matches names afterwards.
 */
public final class MarkedText {

    /** the name of a link inside a marked line */
    public static final String LINK = "marked-text-link";

    private MarkedText() {
    }

    /** opens the page of a marked name through the game's menu; null for a null menu (the line stays plain) */
    public static Consumer<LetterTokens.Target> via(MainMenuManager menu) {
        if (menu == null) {
            return null;
        }
        return t -> {
            if (t.player() != null) {
                EntityLink.openPlayer(menu, t.player());
            } else if (t.club() != null) {
                EntityLink.openClub(menu, t.club());
            } else if (t.person() != null) {
                EntityLink.openPerson(menu, t.person());
            } else if (t.league() != null) {
                EntityLink.openLeague(menu, t.league());
            } else if (t.cup() != null) {
                EntityLink.openCup(menu, t.cup());
            } else if (t.country() != null) {
                EntityLink.openCountry(menu, t.country());
            } else if (t.body() != null) {
                EntityLink.openAuthority(menu, t.body());
            }
        };
    }

    /**
     * @param marked the text with its marks
     * @param ink    the colour token of the words and links
     * @param name   the actor name of the line (a label, or the table of the flow)
     * @param open   what a click on a name does, or null for plain text
     * @return the line
     */
    public static Actor line(SaveGame game, String marked, String ink, String name, Consumer<LetterTokens.Target> open) {
        Message m = LetterTokens.set(new Message(), marked);
        String text = m.getPlainTextMessage();
        List<LetterTokens.Span> spans = open == null ? List.of() : LetterTokens.resolve(game, m);
        if (spans.isEmpty()) {
            VisLabel plain = WrapLabel.wrapped(text);
            plain.setName(name);
            plain.setColor(UiTheme.color(ink));
            return plain;
        }
        VisTable column = new VisTable();
        column.setName(name);
        column.defaults().left().growX();
        HorizontalFlowGroup flow = new HorizontalFlowGroup(UiTheme.space("xxs"));
        column.add(flow).row();
        int pos = 0;
        for (LetterTokens.Span sp : spans) {
            if (sp.start() < pos) {
                continue;
            }
            words(flow, text.substring(pos, sp.start()), ink);
            LetterTokens.Target target = sp.target();
            EntityLink link = new EntityLink(text.substring(sp.start(), sp.end()), () -> open.accept(target), ink);
            link.setName(LINK);
            flow.addActor(link);
            pos = sp.end();
        }
        words(flow, text.substring(pos), ink);
        return column;
    }

    /** @return the plain text of a line {@link #line} drew (a label's text, or the flow's words joined) */
    public static String text(Actor line) {
        if (line instanceof com.badlogic.gdx.scenes.scene2d.ui.Label) {
            return ((com.badlogic.gdx.scenes.scene2d.ui.Label) line).getText().toString();
        }
        StringBuilder out = new StringBuilder();
        if (line instanceof com.badlogic.gdx.scenes.scene2d.Group) {
            for (Actor a : ((com.badlogic.gdx.scenes.scene2d.Group) line).getChildren()) {
                String s = text(a);
                if (!s.isEmpty()) {
                    out.append(out.length() > 0 ? " " : "").append(s);
                }
            }
        }
        return out.toString();
    }

    private static void words(HorizontalFlowGroup flow, String text, String ink) {
        for (String w : text.split("\\s+")) {
            if (!w.isEmpty()) {
                VisLabel word = new WrapLabel(w);
                word.setColor(UiTheme.color(ink));
                flow.addActor(word);
            }
        }
    }
}
