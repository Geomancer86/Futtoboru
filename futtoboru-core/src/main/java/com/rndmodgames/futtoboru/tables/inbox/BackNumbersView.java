package com.rndmodgames.futtoboru.tables.inbox;

import java.time.format.DateTimeFormatter;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.BackNumbers;
import com.rndmodgames.futtoboru.engine.messages.Press;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NP-02: the back-numbers page of the Newspaper tab. It lists the papers the player can open (his own place's first,
 * then the others: NP-04), then the numbers printed by the chosen paper, newest first, and opens one under its own
 * masthead ({@link NewspaperView}). It only reads stored messages; opening a number marks nothing read.
 */
final class BackNumbersView extends VisTable {

    /** numbers per row of buttons */
    static final int PER_ROW = 4;

    private final SaveGame game;
    private final Press press;
    private final DateTimeFormatter dates = GameFormat.formatter(GameFormat.MEDIUM);
    private String paperId;
    private Message opened;

    BackNumbersView(SaveGame game, Press press) {
        this.game = game;
        this.press = press;
        List<Press.Paper> papers = BackNumbers.papers(game, press);
        this.paperId = papers.get(0).id();
        top().left();
        rebuild();
    }

    String paperId() {
        return paperId;
    }

    Message opened() {
        return opened;
    }

    /** the paper whose numbers are listed (and no number open) */
    void selectPaper(String id) {
        paperId = id;
        opened = null;
        rebuild();
    }

    /** the number shown under its masthead; null closes it */
    void openNumber(Message number) {
        opened = number;
        rebuild();
    }

    private void rebuild() {
        clear();
        defaults().left();
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("paper_back_title"));
        title.setFontScale(UiTheme.fontScale("heading"));
        title.setName("back-title");
        add(title).growX().minWidth(none()).prefWidth(none()).padBottom(UiTheme.space("xs")).row();
        VisLabel intro = new WrapLabel(LanguageModLoader.getValue("paper_back_intro"));
        intro.setColor(UiTheme.color("text.secondary"));
        intro.setWrap(true);
        add(intro).growX().minWidth(none()).prefWidth(none()).padBottom(UiTheme.space("sm")).row();

        // the papers: his own place's first, then the others
        VisLabel papersHead = new WrapLabel(LanguageModLoader.getValue("paper_back_papers"), UiTheme.style("label.small"));
        papersHead.setColor(UiTheme.color("text.secondary"));
        add(papersHead).left().padBottom(UiTheme.space("xxs")).row();
        List<Press.Paper> papers = BackNumbers.papers(game, press);
        for (int i = 0; i < papers.size(); i++) {
            Press.Paper p = papers.get(i);
            add(paperButton(p, i == 0)).growX().minWidth(none()).prefWidth(none()).padBottom(UiTheme.space("xxs")).row();
        }

        // the numbers of the chosen paper
        Press.Paper chosen = press.byId(paperId);
        if (chosen == null) {
            chosen = papers.get(0);
        }
        VisLabel head = new WrapLabel(LanguageModLoader.format("paper_back_numbers", chosen.name()));
        head.setName("back-numbers-head");
        head.setFontScale(UiTheme.fontScale("subheading"));
        head.setWrap(true);
        add(head).growX().minWidth(none()).prefWidth(none()).padTop(UiTheme.space("sm")).padBottom(UiTheme.space("xxs")).row();
        // PRESS-FIN (D46): the reader's judgement of the chosen paper, its stars as wide as the numbers kept of it
        add(NewspaperView.reliability(chosen, com.rndmodgames.futtoboru.engine.messages.PaperReliability
                .numbersRead(game, press, chosen.id()), null)).growX().minWidth(none()).prefWidth(none())
                .padBottom(UiTheme.space("xs")).row();
        List<BackNumbers.Issue> issues = BackNumbers.issues(game, press, chosen.id());
        if (issues.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("paper_back_none"));
            none.setName("back-none");
            none.setColor(UiTheme.color("text.muted"));
            none.setWrap(true);
            add(none).growX().minWidth(none()).prefWidth(none()).row();
            return;
        }
        VisTable grid = new VisTable(true);
        grid.defaults().left();
        int n = 0;
        for (BackNumbers.Issue issue : issues) {
            grid.add(numberButton(issue)).growX().uniformX().minWidth(none()).prefWidth(none());
            if (++n % PER_ROW == 0) {
                grid.row();
            }
        }
        add(grid).growX().minWidth(none()).prefWidth(none()).row();

        if (opened != null) {
            VisTextButton close = new VisTextButton(LanguageModLoader.getValue("paper_back_close"));
            close.setName("back-close");
            close.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    openNumber(null);
                }
            });
            add(close).left().padTop(UiTheme.space("sm")).padBottom(UiTheme.space("xs")).row();
            add(NewspaperView.of(opened, press, game)).growX().minWidth(none()).prefWidth(none()).row();
        }
    }

    private VisTextButton paperButton(Press.Paper p, boolean own) {
        String text = own ? LanguageModLoader.format("paper_back_name_yours", p.name()) : p.name();
        String reliability = LanguageModLoader.getValue(
                com.rndmodgames.futtoboru.engine.messages.PaperReliability.of(p).wordKey());
        VisTextButton b = button(text + "  ·  " + LanguageModLoader.getValue(toneKey(p.tone())) + "  ·  " + reliability,
                p.id().equals(paperId));
        b.setName("back-paper-" + p.id());
        b.getLabel().setAlignment(Align.left);
        b.getLabelCell().growX().left().minWidth(none()).prefWidth(none());
        b.getLabel().setWrap(true);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                selectPaper(p.id());
            }
        });
        return b;
    }

    /** a button; the chosen one in the primary style */
    private static VisTextButton button(String text, boolean chosen) {
        return chosen ? new VisTextButton(text, UiTheme.style("button.primary")) : new VisTextButton(text);
    }

    /** the bundle key of a tone's word (literal keys, so the bundle guard sees them) */
    private static String toneKey(String tone) {
        switch (tone) {
        case "partisan":
            return "paper_back_tone_partisan";
        case "sensational":
            return "paper_back_tone_sensational";
        default:
            return "paper_back_tone_sober";
        }
    }

    private VisTextButton numberButton(BackNumbers.Issue issue) {
        boolean on = issue.message() == opened;
        VisTextButton b = button(issue.date().format(dates), on);
        b.setName("back-number-" + issue.date());
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                openNumber(issue.message());
            }
        });
        return b;
    }

    /** a zero from the theme (the lint wants tokens): cells that may shrink below their text */
    private static float none() {
        return UiTheme.space("none");
    }
}
