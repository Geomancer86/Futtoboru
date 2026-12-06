package com.rndmodgames.futtoboru.tables.match.preview;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeChange;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.committee.CommitteeSelection;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-06 (D73, MANAGER_CAREER §3.1): the eve-of-match choice on the Match Preview. Where the committee holds
 * selection and means to change the player's eleven, each change is named with its why line; the player may
 * <b>stand firm</b> on one man (the committee gives way; its confidence falls by the cost shown) or accept the
 * committee's eleven. Once he has stood firm, the panel says on whom.
 */
public final class CommitteeSelectionPanel {

    public static final String NAME = "committee-selection";
    public static final String STAND_FIRM_NAME = "committee-stand-firm";
    public static final String ACCEPT_NAME = "committee-accept";

    private CommitteeSelectionPanel() {
    }

    /** One change the committee means to make: its why line and the man the secretary named. */
    public record Line(CommitteeChange change, String why, Long outPlayerId, String outName) {
    }

    /** @return the committee's changes to the club's eleven for the match, in words (none: empty) */
    public static List<Line> lines(SaveGame save, Match match, Club club, RandomSource root) {
        List<Line> out = new ArrayList<>();
        if (save == null || match == null || club == null) {
            return out;
        }
        boolean home = club.getId().equals(match.getHomeClubId());
        TeamSheet sheet = TeamSheets.standing(club);
        Map<Long, Player> squad = TeamSheets.squadById(club);
        for (CommitteeChange c : TeamSheets.committeeChangesFor(match, club, home, save, root)) {
            if (c != null) {
                Player man = squad.get(c.getOutPlayerId());
                out.add(new Line(c, TeamSheets.committeeNightLine(c, club, sheet), c.getOutPlayerId(),
                        man != null ? TeamSheets.nameOf(man) : ""));
            }
        }
        return out;
    }

    /**
     * @return the panel for the player's club before {@code match}, or null when the committee changes nothing and
     *         he has not stood firm. {@code accepted}: he accepted (the buttons go); {@code onAccept},
     *         {@code onChange}: called after Accept and after Stand firm (the screen rebuilds).
     */
    public static VisTable card(SaveGame save, Match match, Club club, RandomSource root, boolean accepted,
            Runnable onAccept, Runnable onChange) {
        if (save == null || match == null || club == null) {
            return null;
        }
        boolean home = club.getId().equals(match.getHomeClubId());
        boolean played = (home ? match.getHomeSheet() : match.getAwaySheet()) != null;
        Long firm = CommitteeSelection.stoodFirm(match, home);
        List<Line> lines = lines(save, match, club, root);
        if (lines.isEmpty() && firm == null) {
            return null;
        }
        float wide = UiTheme.size("text.wrap");
        VisTable card = Cards.card();
        card.setName(NAME);
        card.add(Cards.heading(LanguageModLoader.getValue("committee_selection_heading"), "subheading")).left()
                .row();
        if (firm != null) {
            Player man = TeamSheets.squadById(club).get(firm);
            card.add(Cards.prose(LanguageModLoader.format("committee_selection_stood_firm",
                    man != null ? TeamSheets.nameOf(man) : ""), "text.secondary")).left().width(wide)
                    .minWidth(WrapLabel.narrowest()).row();
        }
        for (Line line : lines) {
            card.add(Cards.prose(line.why(), "state.warning")).left().width(wide).minWidth(WrapLabel.narrowest())
                    .row();
        }
        if (played || accepted || firm != null || lines.isEmpty()) {
            if (accepted && firm == null) {
                card.add(Cards.prose(LanguageModLoader.getValue("committee_selection_accepted"), "text.secondary"))
                        .left().width(wide).minWidth(WrapLabel.narrowest()).row();
            }
            return card;
        }
        int cost = CommitteeSelection.standFirmCost(CommitteeSelection.rules(), club.getId(),
                TeamSheets.matchKeyOf(match), root);
        card.add(Cards.prose(LanguageModLoader.format("committee_selection_cost", cost), "text.secondary")).left()
                .width(wide).minWidth(WrapLabel.narrowest()).row();
        VisTable buttons = new VisTable(true);
        for (Line line : lines) {
            VisTextButton firmButton = new VisTextButton(
                    LanguageModLoader.format("committee_selection_stand_firm", line.outName()));
            firmButton.setName(STAND_FIRM_NAME);
            firmButton.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    LocalDateTime day = save.getGameDate();
                    CommitteeSelection.standFirm(CommitteeSelection.rules(), match, club, line.outPlayerId(), day,
                            root);
                    if (onChange != null) {
                        onChange.run();
                    }
                }
            });
            buttons.add(firmButton).left();
            buttons.row();
        }
        VisTextButton accept = new VisTextButton(LanguageModLoader.getValue("committee_selection_accept"),
                UiTheme.style("button.primary"));
        accept.setName(ACCEPT_NAME);
        accept.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (onAccept != null) {
                    onAccept.run();
                }
            }
        });
        buttons.add(accept).left();
        card.add(buttons).left().row();
        return card;
    }
}
