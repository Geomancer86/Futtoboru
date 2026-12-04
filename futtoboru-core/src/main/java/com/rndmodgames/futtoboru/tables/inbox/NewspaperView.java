package com.rndmodgames.futtoboru.tables.inbox;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;
import java.util.Locale;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.BackNumbers;
import com.rndmodgames.futtoboru.engine.messages.PaperReliability;
import com.rndmodgames.futtoboru.engine.messages.Press;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * F-09 / NP-04: a paper in the inbox, set in newsprint. Each paper is drawn from its own design tokens (its palette's
 * colours, the rule style under the masthead, the masthead's size and alignment, one or two columns, capital or plain
 * headings), all from the UiTheme tokens: the masthead over its rules and its tagline and date, then each section's
 * heading over a thin rule and its lines in ink. A paper the data does not know is drawn in the fallback look.
 * PRESS-FIN (D46): under the masthead, the reader's judgement of the paper: its reliability word, stars as wide as
 * the numbers the club has read of it, and a one-line why ({@link PaperReliability}).
 */
final class NewspaperView {

    private NewspaperView() {
    }

    static boolean isPaper(Message message) {
        return message != null && WeeklyPaper.MSG_TYPE.equals(message.getMessageType());
    }

    /** the papers of the loaded data (the fallback look only, before a game is loaded) */
    private static Press press() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return db == null ? Press.none() : db.getPress();
    }

    static VisTable of(Message message) {
        return of(message, press(), null);
    }

    /** the paper as the club reads it: the reliability's spread follows the numbers it keeps of the paper */
    static VisTable of(Message message, SaveGame game) {
        return of(message, press(), game);
    }

    static VisTable of(Message message, Press press) {
        return of(message, press, null);
    }

    static VisTable of(Message message, Press press, SaveGame game) {
        Press.Paper paper = press.byId(BackNumbers.paperIdOf(message, press));
        if (paper == null) {
            paper = press.forRegion(null);
        }
        String palette = "press." + paper.palette();
        VisTable page = new VisTable();
        page.setName("paper-" + paper.id());
        page.setBackground(tinted(palette + ".paper"));
        page.pad(UiTheme.space("sm"));

        masthead(page, message, paper, palette);
        page.add(reliability(paper, PaperReliability.numbersRead(game, press, paper.id()), palette)).growX()
                .minWidth(none()).prefWidth(none()).padBottom(UiTheme.space("xs")).row();

        // the sections: a heading line opens one; its lines follow
        List<VisTable> sections = new ArrayList<>();
        VisTable current = null;
        String body = message.getPlainTextMessage() != null ? message.getPlainTextMessage() : "";
        for (String line : body.split("\n")) {
            if (line.isBlank()) {
                continue;
            }
            if (line.startsWith(WeeklyPaper.HEADING)) {
                current = new VisTable();
                current.top().left();
                String heading = line.substring(WeeklyPaper.HEADING.length());
                VisLabel label = new WrapLabel(paper.capitalHeadings() ? heading.toUpperCase(Locale.ROOT) : heading);
                label.setFontScale(UiTheme.fontScale("subheading"));
                label.setColor(UiTheme.color(palette + ".accent"));
                label.setWrap(true);
                current.add(label).growX().minWidth(none()).prefWidth(none()).row();
                current.add(rule(palette)).growX().height(UiTheme.size("ticker.rule"))
                        .padBottom(UiTheme.space("xs")).row();
                sections.add(current);
            } else {
                if (current == null) {
                    current = new VisTable();
                    current.top().left();
                    sections.add(current);
                }
                VisLabel text = new WrapLabel(line);
                text.setColor(UiTheme.color(palette + ".ink"));
                text.setWrap(true);
                current.add(text).growX().minWidth(none()).prefWidth(none()).padBottom(UiTheme.space("xxs")).row();
            }
        }
        place(page, sections, paper.columns());
        return page;
    }

    /** the masthead: the paper's name at its scale and side, its tagline, the date line, then its rules */
    private static void masthead(VisTable page, Message message, Press.Paper paper, String palette) {
        String title = message.getTitle() != null ? message.getTitle() : "";
        String name = title;
        String date = "";
        if (!paper.name().isEmpty() && title.startsWith(paper.name())) {
            name = paper.name();
            date = title.substring(name.length()).replaceFirst("^[\\s—–-]+", "");
        }
        int align = "left".equals(paper.mastheadAlign()) ? Align.left : Align.center;
        VisLabel masthead = new WrapLabel(name);
        masthead.setName("paper-masthead");
        masthead.setFontScale(UiTheme.fontScale(paper.mastheadScale()));
        masthead.setColor(UiTheme.color(palette + ".ink"));
        masthead.setAlignment(align);
        masthead.setWrap(true);
        page.add(masthead).growX().minWidth(none()).prefWidth(none()).padBottom(UiTheme.space("xxs")).row();
        String sub = paper.tagline().isEmpty() ? date : date.isEmpty() ? paper.tagline() : paper.tagline() + "  ·  " + date;
        if (!sub.isEmpty()) {
            VisLabel line = new WrapLabel(sub);
            line.setFontScale(UiTheme.fontScale("small"));
            line.setColor(UiTheme.color(palette + ".soft"));
            line.setAlignment(align);
            line.setWrap(true);
            page.add(line).growX().minWidth(none()).prefWidth(none()).padBottom(UiTheme.space("xs")).row();
        }
        switch (paper.rule()) {
        case "double":
            page.add(rule(palette)).growX().height(UiTheme.size("ticker.rule")).row();
            page.add(rule(palette)).growX().height(UiTheme.size("ticker.rule")).padTop(UiTheme.space("xxs"))
                    .padBottom(UiTheme.space("xs")).row();
            break;
        case "thin":
            page.add(rule(palette)).growX().height(UiTheme.size("ticker.rule")).padBottom(UiTheme.space("xs")).row();
            break;
        default: // heavy over thin
            page.add(rule(palette)).growX().height(UiTheme.size("ticker.rule.heavy")).row();
            page.add(rule(palette)).growX().height(UiTheme.size("ticker.rule")).padTop(UiTheme.space("xxs"))
                    .padBottom(UiTheme.space("xs")).row();
            break;
        }
    }

    /**
     * PRESS-FIN: "Reliability: Given to gossip (stars) writes for its own towns, prints the gossip it hears", the
     * stars the reader's own (wide when he has read few numbers); {@code palette} null draws it in the screen's colours.
     */
    static VisTable reliability(Press.Paper paper, int numbersRead, String palette) {
        PaperReliability.Reading r = PaperReliability.of(paper);
        PerceptionStars.Rating judged = PaperReliability.judged(paper, numbersRead);
        VisTable row = new VisTable();
        row.setName("paper-reliability-" + paper.id());
        row.left();
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("paper_reliability_title"));
        title.setFontScale(UiTheme.fontScale("small"));
        title.setColor(UiTheme.color(palette == null ? "text.secondary" : palette + ".soft"));
        row.add(title).left().padRight(UiTheme.space("xs"));
        VisLabel word = new WrapLabel(LanguageModLoader.getValue(r.wordKey()));
        word.setName("paper-reliability-word");
        word.setColor(UiTheme.color(palette == null ? "text.primary" : palette + ".ink"));
        row.add(word).left().padRight(UiTheme.space("xs"));
        StarRating stars = com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(judged);
        stars.setName("paper-reliability-stars");
        row.add(stars).left().padRight(UiTheme.space("xs"));
        VisLabel why = new WrapLabel(LanguageModLoader.format("paper_reliability_why",
                PaperReliability.why(r, LanguageModLoader::getValue)));
        why.setName("paper-reliability-why");
        why.setFontScale(UiTheme.fontScale("small"));
        why.setColor(UiTheme.color(palette == null ? "text.secondary" : palette + ".soft"));
        why.setWrap(true);
        row.add(why).left().growX().minWidth(none()).prefWidth(none());
        return row;
    }

    /** one column, or two: the first section (the results) across, the rest in two even columns */
    private static void place(VisTable page, List<VisTable> sections, int columns) {
        if (columns < 2 || sections.size() < 3) {
            for (VisTable s : sections) {
                page.add(s).growX().minWidth(none()).prefWidth(none()).padTop(UiTheme.space("sm")).row();
            }
            return;
        }
        page.add(sections.get(0)).growX().minWidth(none()).prefWidth(none()).row();
        VisTable left = new VisTable();
        VisTable right = new VisTable();
        left.top().left();
        right.top().left();
        for (int i = 1; i < sections.size(); i++) {
            VisTable side = i % 2 == 1 ? left : right;
            side.add(sections.get(i)).growX().minWidth(none()).prefWidth(none()).padTop(UiTheme.space("sm")).row();
        }
        VisTable cols = new VisTable();
        cols.top();
        cols.add(left).top().growX().uniformX().minWidth(none()).prefWidth(none()).padRight(UiTheme.space("sm"));
        cols.add(right).top().growX().uniformX().minWidth(none()).prefWidth(none());
        page.add(cols).growX().minWidth(none()).prefWidth(none()).row();
    }

    private static Drawable tinted(String colorToken) {
        return VisUI.getSkin().newDrawable("white", UiTheme.color(colorToken));
    }

    private static Image rule(String palette) {
        return new Image(tinted(palette + ".ink"));
    }

    /** a zero from the theme (the lint wants tokens): cells that may shrink below their text */
    private static float none() {
        return UiTheme.space("none");
    }
}
