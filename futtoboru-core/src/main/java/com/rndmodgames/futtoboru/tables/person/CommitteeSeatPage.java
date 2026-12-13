package com.rndmodgames.futtoboru.tables.person;

import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.engine.committee.CommitteeFolk;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-19: the person page of a man on a club's committee, board or comision directiva (or its chairman): his name,
 * his seat in the era's words, since when, his trade, and his view of the secretary as a word with stars (D46) and one
 * sentence of why. The same for every club, the AI's included.
 */
final class CommitteeSeatPage {

    static final String VIEW = "seat-view";
    static final String WHY = "seat-why";
    static final String ROLE = "seat-role";

    private CommitteeSeatPage() {
    }

    static VisTable of(SaveGame save, Person p, Club club, MainMenuManager menu) {
        CommitteeMember m = p.getSeat();
        String kind = CommitteeBodies.kindOf(save, club);
        VisTable page = new VisTable(true);
        page.top().left();
        float gap = UiTheme.space("sm");

        VisTable who = Cards.card("uxp19_seat_card");
        String full = m.getFullName();
        Cards.pair(who, LanguageModLoader.getValue("name"), new WrapLabel(full));
        WrapLabel role = new WrapLabel(LanguageModLoader.getValue(CommitteeBodies.roleKey(kind, m.getRole())));
        role.setName(ROLE);
        Cards.pair(who, LanguageModLoader.getValue("uxp19_role"), role);
        if (club != null) {
            Cards.pair(who, LanguageModLoader.getValue("uxp19_sits_on"), EntityLink.toClub(menu, club, club.getName()));
        }
        int year = CommitteeFolk.yearOf(save, club);
        if (year > 0) {
            Cards.pair(who, LanguageModLoader.getValue("uxp19_since"),
                    new WrapLabel(String.valueOf(CommitteeFolk.sinceYear(m, year))));
        }
        Cards.pair(who, LanguageModLoader.getValue("uxp19_trade"),
                new WrapLabel(LanguageModLoader.getValue(Committee.occupationKey(m.getOccupation()))));
        if (m.getBirthYear() != null && year > 0) {
            Cards.pair(who, LanguageModLoader.getValue("age"), new WrapLabel(String.valueOf(year - m.getBirthYear())));
        }
        page.add(who).top().left().growX().padBottom(gap).row();

        VisTable view = Cards.card("uxp19_view_card");
        int score = CommitteeFolk.view(club, m);
        VisTable verdict = new VisTable();
        verdict.setName(VIEW);
        verdict.add(PerceptionCard.verdict(LanguageModLoader.getValue(CommitteeBodies.confidenceKey(kind, score)),
                ManagerDetailsData.confidenceStars(score), GameFormat.integer(score), false)).left();
        Cards.pair(view, LanguageModLoader.getValue("uxp19_view"), verdict);
        Cards.paragraph(view, LanguageModLoader.format(CommitteeFolk.whyKey(club, m), m.getLastname()),
                UiTheme.size("col.xwide")).colspan(2).getActor().setName(WHY);
        view.row();
        page.add(view).top().left().growX().row();
        return page;
    }
}
