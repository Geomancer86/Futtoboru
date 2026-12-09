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

    public void updateDynamicComponents() {
        this.clear();
        this.align(Align.top);
        SaveGame save = game.getSession().getGame();
        SigningProposal proposal = save != null ? save.getProposedSignings() : null;
        ContractManager manager = game.getGameEngine() != null ? game.getGameEngine().getContractManager() : null;
        if (proposal == null || manager == null) {
            this.add(new WrapLabel(LanguageModLoader.getValue("contracts_proposal_none"))).left().pad(UiTheme.space("lg"))
                    .row();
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
        this.add(hint).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        com.rndmodgames.futtoboru.data.Club club = save.getCurrentClub();
        if (club != null && save.getGameDate() != null && com.rndmodgames.futtoboru.engine.contracts.WageRelief
                .menShort(save, club, save.getGameDate().toLocalDate()) > 0) {
            VisLabel why = new WrapLabel(ContractManager.shortOfMenLine(save, club, proposal.getSeason())); // MEANS-01
            why.setWrap(true);
            why.setColor(UiTheme.color("text.muted"));
            this.add(why).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }

        List<VisCheckBox> strikes = new ArrayList<>();
        VisTable rows = new VisTable(true);
        for (int i = 0; i < proposal.getPlayers().size(); i++) {
            VisCheckBox strike = new VisCheckBox(LanguageModLoader.getValue("contracts_proposal_strike"));
            strikes.add(strike);
            rows.add(strike).left();
            rows.add(new WrapLabel(i < proposal.getLines().size() ? proposal.getLines().get(i) : "")).left().row();
        }
        this.add(rows).left().row();

        VisTextButton sign = new VisTextButton(LanguageModLoader.getValue("contracts_proposal_sign"),
                UiTheme.style("button.primary"));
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
        this.add(bottom).left().row();
    }
}
