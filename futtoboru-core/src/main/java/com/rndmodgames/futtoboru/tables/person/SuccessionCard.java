package com.rndmodgames.futtoboru.tables.person;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.Predecessor;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.jobs.Succession;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Backgrounds;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-12: the "Retirement and succession" card on the player's own Personal details page. Beside the button to retire
 * (from 60), a pending offer lists the committee's men (background, age, name, words and stars of his fame and the
 * committee's view of him, D46) with a button to take each; a man who may still stay on has a "Stay on" button. Below,
 * the men who held the desk before him.
 */
public final class SuccessionCard {

    public static final String CARD_NAME = "succession-card";
    public static final String RETIRE_NAME = "succession-retire";
    public static final String STAY_NAME = "succession-stay";
    /** SUCC-07: "Hand over the club", at any age */
    public static final String HANDOVER_NAME = "succession-handover";
    public static final String CHOOSE_NAME = "succession-choose-";

    private SuccessionCard() {
    }

    /** @return the card, or null when there is nothing to show (too young, no offer, no predecessors) */
    public static VisTable of(SaveGame save, Person owner, RandomSource root, Runnable refresh) {
        return of(save, owner, root, refresh, null);
    }

    /**
     * @param openChoice SUCC-07: opens the full-screen succession choice once a hand-over is opened (null: the card
     *        only refreshes)
     */
    public static VisTable of(SaveGame save, Person owner, RandomSource root, Runnable refresh, Runnable openChoice) {
        if (save == null || owner == null) {
            return null;
        }
        SuccessionOffer offer = save.getSuccession();
        boolean mayRetire = Succession.mayRetire(save);
        boolean mayHandOver = offer == null && owner == save.getOwner() && !owner.isRetired()
                && owner.getCurrentClubId() != null;
        if (offer == null && !mayRetire && !mayHandOver && save.getPredecessors().isEmpty()) {
            return null;
        }
        VisTable card = Cards.card("succession_card_title");
        card.setName(CARD_NAME);
        if (offer != null) {
            offerRows(card, save, owner, offer, root, refresh);
        } else if (mayRetire) {
            card.add(WrapLabel.wrapped(LanguageModLoader.getValue("succession_card_may"))).left().growX().row();
            VisTextButton retire = new VisTextButton(LanguageModLoader.getValue("succession_retire_button"));
            retire.setName(RETIRE_NAME);
            retire.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    Succession.offer(save, com.rndmodgames.futtoboru.data.jobs.SuccessionOffer.RETIRED, false);
                    refresh.run();
                }
            });
            card.add(retire).left().padTop(UiTheme.space("xs")).row();
        }
        if (mayHandOver) {
            card.add(WrapLabel.wrapped(LanguageModLoader.getValue("succession_handover_card"))).left().growX()
                    .padTop(UiTheme.space("xs")).row();
            VisTextButton hand = new VisTextButton(LanguageModLoader.getValue("succession_handover_button"));
            hand.setName(HANDOVER_NAME);
            hand.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    Succession.handOver(save);
                    refresh.run();
                    if (openChoice != null) {
                        openChoice.run();
                    }
                }
            });
            card.add(hand).left().padTop(UiTheme.space("xs")).row();
        }
        if (!save.getPredecessors().isEmpty()) {
            card.add(Cards.titleLabel(LanguageModLoader.getValue("succession_predecessors_title"))).left().growX()
                    .padTop(UiTheme.space("sm")).row();
            for (Predecessor p : save.getPredecessors()) {
                card.add(WrapLabel.wrapped(LanguageModLoader.format("succession_predecessor_line", p.getName(),
                        p.getSeasons(), p.getCups(), p.getMenSigned(), p.getYear(),
                        LanguageModLoader.getValue(Succession.reasonKey("reason", p.getReason()))))).left().growX().row();
            }
        }
        return card;
    }

    private static void offerRows(VisTable card, SaveGame save, Person owner, SuccessionOffer offer, RandomSource root,
            Runnable refresh) {
        String name = owner.getLastname() != null ? owner.getLastname() : owner.getName();
        card.add(WrapLabel.wrapped(LanguageModLoader.format(Succession.reasonKey("why", offer.getReason()), name))).left()
                .growX().row();
        card.add(Cards.titleLabel(LanguageModLoader.getValue("succession_card_choose"))).left().growX()
                .padTop(UiTheme.space("xs")).row();
        List<Person> men = Succession.candidates(save, root);
        for (int i = 0; i < men.size(); i++) {
            Person man = men.get(i);
            Backgrounds.Background bg = Backgrounds.of(man);
            VisTable row = new VisTable(true);
            row.left();
            VisTable text = new VisTable(true);
            text.left();
            text.add(WrapLabel.wrapped(man.getName() + " " + man.getLastname() + ": " + Backgrounds.name(bg) + ". "
                    + LanguageModLoader.format("succession_candidate_age", Succession.age(man, save.getGameDate())))).left().growX().row();
            text.add(Cards.dim(Backgrounds.description(bg))).left().growX().row();
            List<String> lines = Backgrounds.effectLines(bg);
            for (int k = 0; k < Math.min(3, lines.size()); k++) {
                text.add(Cards.dim(lines.get(k))).left().growX().row();
            }
            row.add(text).left().growX();
            VisTextButton take = new VisTextButton(LanguageModLoader.getValue("succession_choose_button"));
            take.setName(CHOOSE_NAME + i);
            final int index = i;
            take.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    Succession.choose(save, root, index);
                    refresh.run();
                }
            });
            row.add(take).right().top();
            card.add(row).left().growX().padTop(UiTheme.space("xs")).row();
        }
        card.add(Cards.dim(LanguageModLoader.getValue("succession_candidate_skills"))).left().growX().row();
        int legacy = Succession.legacyFame(owner);
        if (legacy > 0 && !SuccessionOffer.JOBLESS.equals(offer.getReason())) {
            card.add(Cards.dim(LanguageModLoader.getValue("succession_legacy_note"))).left().growX().row();
        }
        if (offer.isForced()) {
            card.add(Cards.dim(LanguageModLoader.getValue("succession_forced_note"))).left().growX().row();
        } else {
            VisTextButton stay = new VisTextButton(LanguageModLoader.getValue("succession_stay_button"));
            stay.setName(STAY_NAME);
            stay.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    Succession.decline(save);
                    refresh.run();
                }
            });
            card.add(stay).left().padTop(UiTheme.space("xs")).row();
        }
    }
}
