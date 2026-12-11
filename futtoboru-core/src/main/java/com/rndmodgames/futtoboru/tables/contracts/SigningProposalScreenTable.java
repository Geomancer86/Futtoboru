package com.rndmodgames.futtoboru.tables.contracts;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.SigningProposal;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * BUG-12: the men the committee would sign for the club on 1 May, from its letter. The secretary ticks the names to
 * strike and signs the rest ({@link ContractManager#answerProposal}); without an answer the committee signs them all.
 */
public class SigningProposalScreenTable extends VisTable {

    private final Futtoboru game;
    private MainMenuManager menuManager;
    private final VisLabel statusLabel = new WrapLabel();

    public SigningProposalScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    /** UXP-28: actor names (tests) */
    public static final String PRIMARY_NAME = "proposal-primary";
    public static final String NOTE_NAME = "proposal-note";

    private static com.rndmodgames.futtoboru.data.Player freeAgent(SaveGame save, Long id) {
        for (com.rndmodgames.futtoboru.data.Player p : save.getFreeAgents()) {
            if (p != null && id != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    public void updateDynamicComponents() {
        this.clear();
        this.align(Align.top);
        SaveGame save = game.getSession().getGame();
        SigningProposal proposal = save != null ? save.getProposedSignings() : null;
        ContractManager manager = game.getGameEngine() != null ? game.getGameEngine().getContractManager() : null;
        if (proposal == null || manager == null) {
            this.add(new com.rndmodgames.futtoboru.ui.EmptyState(LanguageModLoader.getValue("contracts_proposal_none"),
                    LanguageModLoader.getValue("uxp28_prop_none_why"),
                    menuManager == null ? null : LanguageModLoader.getValue("uxp28_prop_none_go"),
                    () -> menuManager.setActiveMainScreen(com.rndmodgames.futtoboru.menu.GameScreenId.TRANSFERS)))
                    .left().pad(UiTheme.space("sm")).row();
            this.add(statusLabel).left().row();
            return;
        }
        VisLabel title = new WrapLabel(LanguageModLoader.format("contracts_proposal_title",
                ContractCalendar.seasonName(proposal.getSeason())));
        title.setFontScale(UiTheme.fontScale("heading"));
        this.add(title).left().row();
        this.addSeparator();
        this.row();
        VisLabel hint = new WrapLabel(LanguageModLoader.format("contracts_proposal_hint", proposal.getReplyBy() != null
                ? ContractManager.formatDate(proposal.getReplyBy().toLocalDate()) : ""));
        hint.setWrap(true);
        hint.setColor(UiTheme.color("text.muted"));
        VisTable head = com.rndmodgames.futtoboru.tables.club.Cards.card(); // UXP-28: cards in a flow
        VisTable menCard = com.rndmodgames.futtoboru.tables.club.Cards.card();
        VisTable answer = com.rndmodgames.futtoboru.tables.club.Cards.card();
        head.add(hint).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().row();
        com.rndmodgames.futtoboru.data.Club club = save.getCurrentClub();
        if (club != null && save.getGameDate() != null && com.rndmodgames.futtoboru.engine.contracts.WageRelief
                .menShort(save, club, save.getGameDate().toLocalDate()) > 0) {
            VisLabel why = new WrapLabel(ContractManager.shortOfMenLine(save, club, proposal.getSeason())); // MEANS-01
            why.setWrap(true);
            why.setColor(UiTheme.color("text.muted"));
            head.add(why).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().row();
        }

        List<VisCheckBox> strikes = new ArrayList<>();
        VisTable rows = new VisTable(true);
        // UXP-28: the club's means decide which men the committee would strike itself (the delegate's rule)
        Set<Long> beyond = club != null && save.getGameDate() != null
                ? ContractManager.unaffordable(save, club, proposal, save.getGameDate().toLocalDate()) : new HashSet<>();
        for (int i = 0; i < proposal.getPlayers().size(); i++) {
            VisCheckBox strike = new VisCheckBox(LanguageModLoader.getValue("contracts_proposal_strike"));
            strikes.add(strike);
            rows.add(strike).left();
            String line = i < proposal.getLines().size() ? proposal.getLines().get(i) : "";
            int comma = line.indexOf(',');
            String name = comma > 0 ? line.substring(0, comma) : line;
            com.rndmodgames.futtoboru.data.Player man = freeAgent(save, proposal.getPlayers().get(i));
            rows.add(man != null && menuManager != null
                    ? com.rndmodgames.futtoboru.tables.widgets.EntityLink.toPlayer(menuManager, man, name)
                    : new WrapLabel(name)).left();
            rows.add(new WrapLabel(comma > 0 ? line.substring(comma + 1).trim() : "")).left();
            boolean over = beyond.contains(proposal.getPlayers().get(i));
            rows.add(new WrapLabel(com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.withText(
                    LanguageModLoader.getValue(over ? "uxp28_prop_view_tight" : "uxp28_prop_view_ok"),
                    com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(over ? 2 : 4)))).left().row();
        }
        menCard.add(rows).left().row();

        VisLabel note = new WrapLabel("");
        note.setName(NOTE_NAME);
        note.setWrap(true);
        VisTextButton sign = new VisTextButton(LanguageModLoader.getValue("contracts_proposal_sign"),
                UiTheme.style("button.primary"));
        sign.setName(PRIMARY_NAME);
        Runnable refresh = () -> {
            int struck = 0;
            int over = 0;
            for (int i = 0; i < strikes.size(); i++) {
                if (strikes.get(i).isChecked()) {
                    struck++;
                } else if (beyond.contains(proposal.getPlayers().get(i))) {
                    over++;
                }
            }
            int signed = strikes.size() - struck;
            sign.setText(LanguageModLoader.format("uxp28_prop_sign", signed));
            String text = LanguageModLoader.format("uxp28_prop_note", signed, strikes.size(), struck);
            if (over > 0) {
                text += " " + LanguageModLoader.format("uxp28_prop_note_beyond", over);
            }
            note.setText(text);
        };
        for (VisCheckBox box : strikes) {
            box.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    refresh.run();
                }
            });
        }
        refresh.run();
        answer.add(note).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().row();
        sign.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Set<Long> struck = new HashSet<>();
                for (int i = 0; i < strikes.size(); i++) {
                    if (strikes.get(i).isChecked()) {
                        struck.add(proposal.getPlayers().get(i));
                    }
                }
                int signed = manager.answerProposal(struck, false);
                statusLabel.setColor(UiTheme.color("state.positive"));
                statusLabel.setText(LanguageModLoader.format("contracts_proposal_done", signed, struck.size()));
                updateDynamicComponents();
                if (menuManager != null) {
                    menuManager.updateDynamicComponents();
                }
            }
        });
        VisTable bottom = new VisTable(true);
        bottom.add(sign).left();
        bottom.add(statusLabel).left();
        answer.add(bottom).left().row();
        this.add(new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("sm")).columnCap(640f).with(menCard).with(answer).with(head))
                .left().growX().row();
    }
}
