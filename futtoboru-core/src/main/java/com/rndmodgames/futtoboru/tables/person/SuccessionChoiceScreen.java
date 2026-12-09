package com.rndmodgames.futtoboru.tables.person;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.CareerRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.Predecessor;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.jobs.Succession;
import com.rndmodgames.futtoboru.engine.jobs.SuccessionChoices;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-SUCCESSION-CHOICE ("the game should follow me"): the full-screen choice when the player's man is going (the
 * committee ends it at 73, or he has died; a retirement of his own choice too): the why line, the committee's men each
 * with his own why line and a button to carry on as him, and a button to end the career instead. An ended career shows
 * the career summary (his record, his name, the men before him) and a button back to the main menu. It covers the whole
 * stage and swallows every touch beneath it: the day does not move on until the player has chosen
 * ({@code Succession.awaitsPlayer}).
 */
public final class SuccessionChoiceScreen extends VisTable {

    public static final String NAME = "succession-choice";
    public static final String CHOOSE_NAME = "succession-choice-take-";
    public static final String END_NAME = "succession-choice-end";
    /** SUCC-07: the old man's fate buttons, {@code FATE_NAME + "committee"|"elsewhere"|"retired"} */
    public static final String FATE_NAME = "succession-choice-fate-";
    /** SUCC-07: the early hand-over's why line */
    public static final String COST_NAME = "succession-choice-handover-cost";
    public static final String STAY_NAME = "succession-choice-stay";
    public static final String MENU_NAME = "succession-choice-menu";
    public static final String SUMMARY_NAME = "succession-summary";

    private final SaveGame save;
    private final RandomSource root;
    private final MessageManager messages;
    private final Runnable onChosen;
    private final Runnable onMainMenu;
    /** SUCC-09: the page of the line of men shows in place of the summary (a finished save opens on it) */
    private boolean lineOpen;

    /**
     * @param onChosen run once the player has taken a man or stayed on (the overlay has removed itself)
     * @param onMainMenu run by the summary's Main menu button
     */
    public SuccessionChoiceScreen(SaveGame save, RandomSource root, MessageManager messages, Runnable onChosen,
            Runnable onMainMenu) {
        this.save = save;
        this.root = root;
        this.messages = messages;
        this.onChosen = onChosen;
        this.onMainMenu = onMainMenu;
        setName(NAME);
        setFillParent(true);
        setTouchable(Touchable.enabled);
        setBackground(VisUI.getSkin().newDrawable("white", UiTheme.color("bg.screen")));
        lineOpen = save != null && save.getSuccession() != null && save.getSuccession().isEnded();
        rebuild();
    }

    /** Lays the page out again from the save: the choice, or the summary once the career has ended. */
    public void rebuild() {
        clearChildren();
        SuccessionOffer offer = save == null ? null : save.getSuccession();
        VisTable content = new VisTable(true);
        content.top().left();
        if (offer != null && offer.isEnded()) {
            if (lineOpen) {
                content.add(DynastyPage.of(save, "dynasty_back_summary", () -> {
                    lineOpen = false;
                    rebuild();
                })).left().top().growX().row();
                content.add(menuButton()).left().padTop(UiTheme.space("md")).row();
            } else {
                content.setName(SUMMARY_NAME);
                summary(content, offer);
            }
        } else if (offer != null) {
            choice(content, offer);
        }
        VisScrollPane pane = new VisScrollPane(content);
        pane.setFadeScrollBars(false);
        pane.setScrollingDisabled(true, false);
        add(pane).grow().pad(UiTheme.space("lg"));
    }

    // ------------------------------------------------------------------------------------------------ the choice

    private void choice(VisTable content, SuccessionOffer offer) {
        Person owner = save.getOwner();
        boolean died = SuccessionOffer.DIED.equals(offer.getReason());
        boolean handover = SuccessionOffer.HANDOVER.equals(offer.getReason());
        content.add(heading(LanguageModLoader.getValue(died ? "succession_offer_title_died"
                : handover ? "succession_offer_title_handover" : "succession_offer_title_retired"))).left().growX().row();
        content.add(WrapLabel.wrapped(Succession.whyLine(owner, offer.getReason(), save.getGameDate()))).left().growX().row();
        if (handover) {
            // SUCC-07: before 60 the legacy pays a share, said before the player confirms
            String cost = Succession.handoverCostLine(save);
            if (cost != null) {
                VisLabel costLabel = WrapLabel.wrapped(cost);
                costLabel.setName(COST_NAME);
                content.add(costLabel).left().growX().padTop(UiTheme.space("xs")).row();
            }
            fateRow(content, offer);
        }
        content.add(WrapLabel.wrapped(LanguageModLoader.getValue("succession_choice_prompt"))).left().growX()
                .padBottom(UiTheme.space("sm")).row();

        // the cards come from SuccessionChoices.PROVIDERS: a new succession kind plugs in there, not here
        List<SuccessionChoices.Choice> choices = SuccessionChoices.all(save, root);
        for (int i = 0; i < choices.size(); i++) {
            content.add(choiceCard(choices.get(i), i)).left().growX().padTop(UiTheme.space("xs")).row();
        }
        content.add(Cards.dim(LanguageModLoader.getValue("succession_candidate_skills"))).left().growX().row();
        if (Succession.legacyFame(owner) > 0) {
            content.add(Cards.dim(LanguageModLoader.getValue("succession_legacy_note"))).left().growX().row();
        }

        VisTable buttons = new VisTable(true);
        buttons.left();
        if (!offer.isForced()) {
            VisTextButton stay = new VisTextButton(LanguageModLoader.getValue("succession_stay_button"));
            stay.setName(STAY_NAME);
            stay.addListener(changed(() -> {
                Succession.decline(save);
                close();
            }));
            buttons.add(stay).left();
        }
        VisTextButton end = new VisTextButton(LanguageModLoader.getValue("succession_end_button"));
        end.setName(END_NAME);
        end.addListener(changed(this::askEndCareer));
        buttons.add(end).left();
        content.add(Cards.dim(LanguageModLoader.getValue("succession_end_note"))).left().growX()
                .padTop(UiTheme.space("sm")).row();
        content.add(buttons).left().row();
    }

    /** SUCC-07: what becomes of the old man: a seat on the committee, a post elsewhere, or retirement */
    private void fateRow(VisTable content, SuccessionOffer offer) {
        content.add(Cards.titleLabel(LanguageModLoader.getValue("succession_fate_title"))).left().growX()
                .padTop(UiTheme.space("xs")).row();
        VisTable row = new VisTable(true);
        row.left();
        ButtonGroup<VisTextButton> group = new ButtonGroup<>();
        String[][] fates = { { SuccessionOffer.FATE_COMMITTEE, "succession_fate_committee" },
                { SuccessionOffer.FATE_ELSEWHERE, "succession_fate_elsewhere" },
                { SuccessionOffer.FATE_RETIRED, "succession_fate_retired" } };
        for (String[] pair : fates) {
            final String fate = pair[0];
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(pair[1]), UiTheme.style("button.toggle"));
            b.setName(FATE_NAME + fate);
            b.setChecked(fate.equals(offer.getFate()));
            b.addListener(changed(() -> {
                if (b.isChecked()) {
                    Succession.setFate(save, fate);
                }
            }));
            group.add(b);
            row.add(b).left();
        }
        content.add(row).left().row();
        content.add(Cards.dim(LanguageModLoader.getValue("succession_fate_note"))).left().growX().row();
    }

    private VisTable choiceCard(SuccessionChoices.Choice choice, int index) {
        if (SuccessionCandidateCard.isKinded(choice)) {
            // SUCC-04: a man of a kind shows what passes and what is lost
            return SuccessionCandidateCard.of(save, choice, CHOOSE_NAME + index, () -> take(index));
        }
        Person man = choice.man();
        VisTable row = Cards.card();
        VisTable text = new VisTable(true);
        text.left();
        VisLabel name = WrapLabel.wrapped(choice.title(save));
        name.setColor(UiTheme.color("text.primary"));
        text.add(name).left().growX().row();
        text.add(WrapLabel.wrapped(choice.why(save))).left().growX().row();
        int fame = man.getReputation() == null ? 50 : man.getReputation();
        text.add(PerceptionCard.verdict(LanguageModLoader.getValue(ManagerDetailsData.reputationKey(fame)),
                ManagerDetailsData.reputationStars(fame, ManagerDetailsData.OTHER_SPREAD), GameFormat.integer(fame),
                false)).left().row();
        for (String line : choice.details(save)) {
            text.add(Cards.dim(line)).left().growX().row();
        }
        row.add(text).left().growX();
        VisTextButton take = new VisTextButton(LanguageModLoader.getValue("succession_choose_button"));
        take.setName(CHOOSE_NAME + index);
        take.addListener(changed(() -> take(index)));
        row.add(take).right().top();
        return row;
    }

    /** The player carries on as the man of card {@code index}; @return the new man, or null */
    public Person take(int index) {
        List<SuccessionChoices.Choice> choices = SuccessionChoices.all(save, root);
        Person man = index >= 0 && index < choices.size() ? choices.get(index).take(save, root, messages) : null;
        if (man != null) {
            close();
        }
        return man;
    }

    private void askEndCareer() {
        if (getStage() == null) {
            endCareer();
            return;
        }
        UiDialogs.confirm(getStage(), LanguageModLoader.getValue("succession_end_confirm_title"),
                LanguageModLoader.getValue("succession_end_confirm_text"),
                new String[] { LanguageModLoader.getValue("succession_end_button"), LanguageModLoader.getValue("cancel") },
                new Integer[] { 1, 0 }, 0, result -> {
                    if (result == 1) {
                        endCareer();
                    }
                });
    }

    /** The player ends the career: the page turns to the career summary. @return true when it ended */
    public boolean endCareer() {
        boolean ended = Succession.endCareer(save);
        if (ended) {
            lineOpen = false;
            rebuild();
        }
        return ended;
    }

    private void close() {
        remove();
        if (onChosen != null) {
            onChosen.run();
        }
    }

    // ------------------------------------------------------------------------------------------------ the summary

    private void summary(VisTable content, SuccessionOffer offer) {
        Person man = save.getOwner();
        CareerRecord rec = save.careerRecord();
        content.add(heading(LanguageModLoader.getValue("succession_summary_title"))).left().growX().row();
        content.add(WrapLabel.wrapped(Succession.whyLine(man, offer.getReason(), offer.getDate()))).left().growX().row();
        Club club = offer.getClub() != null ? save.getClubById(offer.getClub()) : null;
        if (club != null) {
            content.add(WrapLabel.wrapped(LanguageModLoader.format("succession_summary_club", club.getName()))).left()
                    .growX().row();
        }
        content.add(WrapLabel.wrapped(LanguageModLoader.format("succession_summary_record", rec.getSeasons(),
                rec.getCups(), rec.getMenSigned(), rec.getDismissedBy().size()))).left().growX().row();
        int fame = man.getReputation() == null ? 50 : man.getReputation();
        VisTable name = new VisTable(true);
        name.add(WrapLabel.wrapped(LanguageModLoader.getValue("succession_summary_fame"))).left();
        name.add(PerceptionCard.verdict(LanguageModLoader.getValue(ManagerDetailsData.reputationKey(fame)),
                ManagerDetailsData.reputationStars(fame, ManagerDetailsData.SELF_SPREAD), GameFormat.integer(fame),
                true)).left();
        content.add(name).left().row();
        if (!save.getPredecessors().isEmpty()) {
            content.add(Cards.titleLabel(LanguageModLoader.getValue("succession_predecessors_title"))).left().growX()
                    .padTop(UiTheme.space("sm")).row();
            for (Predecessor p : save.getPredecessors()) {
                content.add(WrapLabel.wrapped(LanguageModLoader.format("succession_predecessor_line", p.getName(),
                        p.getSeasons(), p.getCups(), p.getMenSigned(), p.getYear(),
                        LanguageModLoader.getValue(Succession.reasonKey("reason", p.getReason()))))).left().growX().row();
            }
        }
        VisTextButton line = new VisTextButton(LanguageModLoader.getValue("dynasty_open"));
        line.setName(DynastyPage.OPEN_NAME);
        line.addListener(changed(() -> {
            lineOpen = true;
            rebuild();
        }));
        content.add(line).left().padTop(UiTheme.space("md")).row();
        content.add(menuButton()).left().padTop(UiTheme.space("xs")).row();
    }

    private VisTextButton menuButton() {
        VisTextButton menu = new VisTextButton(LanguageModLoader.getValue("succession_summary_menu"));
        menu.setName(MENU_NAME);
        menu.addListener(changed(() -> {
            if (onMainMenu != null) {
                onMainMenu.run();
            }
        }));
        return menu;
    }

    private static VisLabel heading(String text) {
        VisLabel title = WrapLabel.wrapped(text);
        title.setFontScale(UiTheme.fontScale("heading"));
        return title;
    }

    private static ChangeListener changed(Runnable run) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                run.run();
            }
        };
    }
}
