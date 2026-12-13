package com.rndmodgames.futtoboru.tables.club;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.jobs.StaffHire;
import com.rndmodgames.futtoboru.engine.jobs.StaffOverview;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.jobs.StaffOverview.Row;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-10 (D46): "Staff", the club's posts on the game's date ({@link StaffOverview}): each post, who holds it, what it
 * does in words, the man's skill in words and stars, and for a vacancy a line on how to fill it with a button to the
 * Training page, where the advert and the applicants are (MGR-09). Read only otherwise.
 */
public class StaffScreenTable extends VisTable {

    /** the names of the pieces, for the headless tests */
    public static final String CARD_NAME = "staff-card-";
    public static final String VACANCY_NAME = "staff-vacancy-";
    public static final String HIRE_NAME = "staff-hire-";
    /** STAFF-HIRE: the short-list button of a vacant post's card, the list's lines and each man's Hire button */
    public static final String SHORTLIST_NAME = "staff-shortlist-";
    public static final String CANDIDATE_NAME = "staff-candidate-";
    public static final String ENGAGE_NAME = "staff-engage-";

    private final Game game;
    private final VisTable content = new VisTable(false);
    /** STAFF-HIRE: the posts whose short list is open, and the committee's last answer for a post */
    private final Set<String> open = new HashSet<>();
    private final Map<String, String> answers = new HashMap<>();

    public StaffScreenTable(Game parent) {
        super(true);
        this.game = parent;
        top().left();
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        add(scroll).grow().fill();
    }

    /** rebuilds the page from the game's date and the club the player works for */
    public void updateDynamicComponents() {
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        Club club = save != null ? save.getCurrentClub() : null;
        content.clear();
        content.top().left();
        content.defaults().left();
        float pad = UiTheme.space("sm");
        content.add(Cards.heading(LanguageModLoader.getValue("staff_overview_title"), "title")).padLeft(pad).padTop(pad)
                .row();
        if (club == null) {
            content.add(Cards.prose(LanguageModLoader.getValue("staff_overview_none"), "text.secondary")).padLeft(pad)
                    .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            return;
        }
        content.add(Cards.prose(LanguageModLoader.format("staff_overview_intro", club.getName()), "text.secondary"))
                .padLeft(pad).padBottom(pad).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        MainMenuManager menu = game instanceof Futtoboru && ((Futtoboru) game).getGameEngine() != null
                ? ((Futtoboru) game).getGameEngine().getMainMenuManager() : null;
        if (menu != null) { // UXP-12: one primary action with its why line
            content.add(StaffActions.card(save, club, menu, post -> {
                open.add(post);
                answers.remove(post);
                updateDynamicComponents();
            })).left().padLeft(pad).padBottom(pad).row();
        }
        List<Row> rows = StaffOverview.rows(save, club);
        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(pad).columnCap(900f); // RES-01: side by side when wide
        for (int i = 0; i < rows.size(); i++) {
            VisTable card = card(rows.get(i), i);
            card.setName(CARD_NAME + i);
            flow.with(card);
        }
        flow.with(WhoDecidesPanel.card(save, club)); // RES-04b: who holds each power, beside the posts
        content.add(flow).growX().left().padLeft(pad).padRight(pad).padBottom(pad).row();
        content.add().height(UiTheme.space("lg")).row();
    }

    private SaveGame saveOf() {
        return game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
    }

    private Club clubOf() {
        SaveGame save = saveOf();
        return save != null ? save.getCurrentClub() : null;
    }

    /** STAFF-HIRE: "Hire a man now" opens the post's short list in the card; each man has his why line and a Hire button */
    private void shortlist(VisTable card, Row row, int index, float wide) {
        SaveGame save = saveOf();
        Club club = clubOf();
        String post = row.post();
        VisTextButton toggle = new VisTextButton(LanguageModLoader.getValue(
                open.contains(post) ? "staff_hire_hide" : "staff_hire_show"));
        toggle.setName(SHORTLIST_NAME + index);
        toggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!open.remove(post)) {
                    open.add(post);
                }
                answers.remove(post);
                updateDynamicComponents();
            }
        });
        card.add(toggle).left().colspan(2).row();
        String answer = answers.get(post);
        if (answer != null) {
            card.add(Cards.prose(answer, "state.warning")).left().colspan(2).width(wide)
                    .minWidth(WrapLabel.narrowest()).row();
        }
        if (!open.contains(post)) {
            return;
        }
        LocalDateTime today = save.getGameDate();
        List<StaffHire.Candidate> men = StaffHire.candidates(save, club, post, today,
                Futtoboru.randomOf((Futtoboru) game));
        if (men.isEmpty()) {
            card.add(Cards.prose(LanguageModLoader.getValue("staff_hire_nobody"), "text.secondary")).left().colspan(2)
                    .width(wide).minWidth(WrapLabel.narrowest()).row();
        }
        for (int i = 0; i < men.size(); i++) {
            StaffHire.Candidate man = men.get(i);
            VisTable line = new VisTable(true);
            line.setName(CANDIDATE_NAME + index + "-" + i);
            line.add(Cards.heading(man.name(), "subheading")).left();
            line.add(PerceptionCard.stars(man.stars())).left().row();
            line.add(Cards.prose(man.why(), "text.primary")).left().colspan(2).width(wide)
                    .minWidth(WrapLabel.narrowest()).row();
            VisTextButton engage = new VisTextButton(LanguageModLoader.getValue("staff_hire_engage"));
            engage.setName(ENGAGE_NAME + index + "-" + i);
            engage.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    TrainerHiring.Outcome out = StaffHire.hire(save, club, post, man.id(), today);
                    if (out.result() == TrainerHiring.Result.ENGAGED) {
                        open.remove(post);
                        answers.remove(post);
                    } else {
                        answers.put(post, out.result() == TrainerHiring.Result.VOTED_DOWN
                                ? TrainerHiring.refusalText(save, club, post, man.id(), out)
                                : LanguageModLoader.getValue("staff_hire_gone"));
                    }
                    updateDynamicComponents();
                }
            });
            line.add(engage).left().colspan(2).row();
            card.add(line).left().colspan(2).padBottom(UiTheme.space("xs")).row();
        }
    }

    private Actor holderLink(Row row) {
        SaveGame save = saveOf();
        MainMenuManager menu = game instanceof Futtoboru && ((Futtoboru) game).getGameEngine() != null
                ? ((Futtoboru) game).getGameEngine().getMainMenuManager() : null;
        if (save != null && row.holderId() != null) {
            for (com.rndmodgames.futtoboru.data.Person p : save.getAllPersons()) {
                if (p != null && row.holderId().equals(p.getId())) {
                    return com.rndmodgames.futtoboru.tables.widgets.EntityLink.toPerson(menu, p, row.holder());
                }
            }
        }
        return Cards.prose(row.holder(), "text.primary");
    }

    private VisTable card(Row row, int index) {
        VisTable card = Cards.card();
        float wide = UiTheme.size("text.wrap.narrow") - 60; // RES-03b: cards 470 px wide, three across at 1920
        // RES-03b: at 1080p and up the post and its man sit beside what he does for the club (one row, not three)
        boolean beside = com.rndmodgames.futtoboru.ui.UiScale.isWide();
        VisTable who = new VisTable(true);
        // UXP-12: the man is a person link
        who.add(row.holder() != null ? holderLink(row)
                : Cards.prose(LanguageModLoader.getValue("staff_overview_vacant"), "state.warning")).left();
        if (beside) {
            who.row(); // FIX-FONT-LEAK: name and verdict side by side need 271 of the 240 px column at the real fonts
        }
        if (row.skillWords() != null) {
            who.add(PerceptionCard.verdict(row.skillWords(), row.stars(), null, false)).left();
        }
        VisLabel effect = Cards.prose(row.effect(), "text.secondary");
        if (beside) {
            VisTable left = new VisTable(true);
            left.top().left();
            left.add(Cards.heading(row.label(), "subheading")).left().row();
            left.add(who).left().row();
            card.add(left).left().top().width(UiTheme.size("col.xwide") - 60f);
            card.add(effect).left().top().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        } else {
            card.add(Cards.heading(row.label(), "subheading")).left().colspan(2).row();
            card.add(who).left().colspan(2).row();
            card.add(effect).left().colspan(2).width(wide).minWidth(WrapLabel.narrowest()).row();
        }
        if (row.vacancy() != null) {
            com.kotcrab.vis.ui.widget.VisLabel line = Cards.prose(row.vacancy(), "text.primary");
            line.setName(VACANCY_NAME + index);
            card.add(line).left().colspan(2).width(wide).minWidth(WrapLabel.narrowest()).row();
            if (StaffHire.emptyPosts(saveOf(), clubOf()).contains(row.post())) {
                shortlist(card, row, index, wide);
            }
            if (row.hireScreen() != null) {
                VisTextButton hire = new VisTextButton(LanguageModLoader.getValue("staff_overview_hire"));
                hire.setName(HIRE_NAME + index);
                hire.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        MainMenuManager menu = game instanceof Futtoboru && ((Futtoboru) game).getGameEngine() != null
                                ? ((Futtoboru) game).getGameEngine().getMainMenuManager() : null;
                        if (menu != null) {
                            menu.openMenuEntry(row.hireScreen());
                        }
                    }
                });
                card.add(hire).left().colspan(2);
                card.row();
            }
        }
        return card;
    }
}
