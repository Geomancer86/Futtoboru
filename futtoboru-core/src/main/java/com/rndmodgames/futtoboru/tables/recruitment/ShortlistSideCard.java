package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;
import java.util.List;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.positions.PlaceWords;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RES-04b: the club's shortlist as a side card on the Candidates page where the window is wide (2560x1440): each man
 * as a link with his age and the place he would play for us today, so the list and the short list sit side by side.
 */
final class ShortlistSideCard {

    /** the name of the card, for the headless tests */
    static final String NAME = "cand-shortlist-card";
    /** most men the card lists */
    private static final int MAX = 16;

    private ShortlistSideCard() {
    }

    /** from this logical width the Candidates page adds the card (RES-04b) */
    static boolean fits() {
        return com.rndmodgames.futtoboru.ui.UiScale.logicalWidth() >= 2000;
    }

    static VisTable card(MainMenuManager menu, SaveGame save, Club club, LocalDate day) {
        VisTable card = Cards.card();
        card.setName(NAME);
        List<ShortlistEntry> listed = Shortlists.listed(save, club);
        card.add(Cards.heading(LanguageModLoader.format("candidates_side_shortlist", listed.size()), "subheading"))
                .left().colspan(3).row();
        if (listed.isEmpty()) {
            card.add(Cards.prose(LanguageModLoader.getValue("candidates_side_empty"), "text.secondary")).left()
                    .colspan(3).width(UiTheme.size("text.wrap.narrow") - 120f).minWidth(WrapLabel.narrowest()).row();
            return card;
        }
        String country = com.rndmodgames.futtoboru.engine.country.CountryContext.of(club);
        int shown = 0;
        for (ShortlistEntry e : listed) {
            Player p = Shortlists.man(save, e.getPlayer());
            if (p == null || p.getPerson() == null || shown++ >= MAX) {
                continue;
            }
            String name = ((p.getPerson().getName() == null ? "" : p.getPerson().getName()) + " "
                    + (p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname())).trim();
            card.add(EntityLink.toPlayer(menu, p, name)).left().width(UiTheme.size("col.club"))
                    .padRight(UiTheme.space("md"));
            VisLabel age = new WrapLabel(p.getPerson().getBirthDate() != null
                    ? String.valueOf(CandidatePools.age(p.getPerson(), day.atStartOfDay())) : "-");
            age.setColor(UiTheme.color("text.secondary"));
            card.add(age).left().padRight(UiTheme.space("md"));
            VisLabel place = new WrapLabel(p.getPosition() != null ? PlaceWords.abbreviation(p, country, day) : "-");
            place.setColor(UiTheme.color("text.secondary"));
            card.add(place).left().row();
        }
        return card;
    }
}
