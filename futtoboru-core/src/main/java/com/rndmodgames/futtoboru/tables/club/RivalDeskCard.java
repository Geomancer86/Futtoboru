package com.rndmodgames.futtoboru.tables.club;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.inbox.RivalDesk;
import com.rndmodgames.futtoboru.engine.inbox.WhyLine;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DEL-RIV (docs/design/INBOX_DELEGATION.md §10 item 9): the "Their desk" card of a club's page. For a rival: who
 * answers its recruitment letters and friendly invitations, with his office and his eye for each in words + stars as
 * the player's secretary sees him (wider the less he knows the club), and what the desk has done lately. For the
 * player's own club: a line and a button to the Desk overview, not a copy of it.
 */
public final class RivalDeskCard {

    public static final String NAME = "club-desk";
    public static final String ROW_NAME = "club-desk-row-";
    public static final String RECENT_NAME = "club-desk-recent";
    public static final String LINK_NAME = "club-desk-link";

    private RivalDeskCard() {
    }

    /** @return the card for {@code club}; the link to the Desk for the player's own club */
    public static VisTable build(SaveGame game, Club club, RandomSource root, MainMenuManager menu) {
        VisTable card = Cards.card();
        card.setName(NAME);
        Club mine = game != null ? game.getCurrentClub() : null;
        boolean own = mine != null && club != null && mine.getId() != null && mine.getId().equals(club.getId());
        Cards.section(card, LanguageModLoader.getValue(own ? "club_desk_own_heading" : "club_desk_heading"), 1);
        if (own) {
            card.add(Cards.prose(LanguageModLoader.getValue("club_desk_own_text"), "text.secondary")).left()
                    .growX().minWidth(none()).row();
            VisTextButton open = new VisTextButton(LanguageModLoader.getValue("club_desk_own_open"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(open, "tip_ux_club_desk_open");
            open.setName(LINK_NAME);
            open.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (menu != null) {
                        menu.openDesk();
                    }
                }
            });
            card.add(open).left().padTop(UiTheme.space("xs")).row();
            return card;
        }
        RivalDesk.View view = RivalDesk.of(game, club, root);
        card.add(Cards.prose(LanguageModLoader.getValue(view.knowledgeKey()), "text.muted")).left().growX()
                .minWidth(none()).row();
        for (RivalDesk.Row row : view.rows()) {
            card.add(row(row)).left().growX().minWidth(none()).padTop(UiTheme.space("xxs")).row();
        }
        VisTable recent = new VisTable();
        recent.setName(RECENT_NAME);
        recent.defaults().left();
        recent.add(Cards.header(LanguageModLoader.getValue("club_desk_recent_heading"))).left().row();
        for (String spec : view.recent()) {
            recent.add(Cards.prose(WhyLine.text(spec), "text.primary")).left().growX().minWidth(none()).row();
        }
        card.add(recent).left().growX().minWidth(none()).padTop(UiTheme.space("xs")).row();
        return card;
    }

    private static VisTable row(RivalDesk.Row row) {
        VisTable t = new VisTable(true);
        t.setName(ROW_NAME + row.ruleId());
        t.left();
        VisLabel kind = new WrapLabel(LanguageModLoader.getValue(row.categoryKey()));
        kind.setColor(UiTheme.color("text.secondary"));
        t.add(kind).left().top().minWidth(UiTheme.size("col.label"));
        VisTable who = new VisTable(true);
        who.left();
        String name = row.man() != null
                ? LanguageModLoader.format("club_desk_man", row.man().name(), roleWord(row.role()))
                : LanguageModLoader.getValue("club_desk_nobody");
        who.add(new WrapLabel(name)).left();
        if (row.eye() != null && row.eye().seen()) {
            VisLabel word = new WrapLabel(LanguageModLoader.format("club_desk_eye",
                    LanguageModLoader.getValue(row.wordKey())));
            word.setColor(UiTheme.color("text.secondary"));
            who.add(word).left().padLeft(UiTheme.space("xs"));
            StarRating stars = com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(row.eye());
            who.add(stars).left();
        }
        t.add(who).left().growX();
        return t;
    }

    /** @return the word of a rival man's office ("their trainer") */
    static String roleWord(String role) {
        if (Observers.TRAINER.equals(role)) {
            return LanguageModLoader.getValue("club_desk_role_trainer");
        }
        if (Observers.COMMITTEE.equals(role)) {
            return LanguageModLoader.getValue("club_desk_role_committee");
        }
        return LanguageModLoader.getValue("club_desk_role_secretary");
    }

    private static float none() {
        return UiTheme.space("none");
    }
}
