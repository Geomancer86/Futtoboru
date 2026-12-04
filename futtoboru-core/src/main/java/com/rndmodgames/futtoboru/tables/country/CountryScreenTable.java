package com.rndmodgames.futtoboru.tables.country;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.person.PersonDisplay;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UI-LINKS-A (LINK-03): a small read-only country / nation page, reached from any nationality link. It names the
 * country (common and formal name, continent) and lists the clubs of that country the player's world holds, each a
 * link to its own page. No data is changed here (it respects the 15 Dec freeze); everything is read from the save and
 * is null-safe (an old save or a country made during play may lack any optional field).
 *
 * @author Geomancer86
 */
public class CountryScreenTable extends VisTable {

    private final Game game;
    private MainMenuManager menuManager;

    public CountryScreenTable(Game parent) {
        super(true);
        this.game = parent;
        top().left();
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    /** rebuilds the page from the save: it is shown each time a nationality link opens a country */
    public void updateDynamicComponents(Country country) {
        clearChildren();
        top().left();
        if (country == null) {
            add(Cards.wrap(Cards.dim(PersonDisplay.unknown()))).left().top().minWidth(UiTheme.size("col.xwide"));
            return;
        }
        float gap = UiTheme.space("sm");
        add(identityCard(country)).top().left().growX().uniformX().padRight(gap).padBottom(gap);
        add(clubsCard(country)).top().left().growX().uniformX().padBottom(gap);
        row();
        add().grow();
    }

    private VisTable identityCard(Country country) {
        VisTable card = Cards.card("country");
        pair(card, "name", PersonDisplay.orUnknown(country.getCommonName()));
        pair(card, "country_formal_name", PersonDisplay.orUnknown(country.getFormalName()));
        pair(card, "country_continent",
                PersonDisplay.orUnknown(country.getContinent() == null ? null : country.getContinent().getName()));
        return card;
    }

    private VisTable clubsCard(Country country) {
        VisTable card = Cards.card("country_clubs");
        List<Club> clubs = clubsOf(country);
        if (clubs.isEmpty()) {
            Cards.paragraph(card, LanguageModLoader.getValue("country_clubs_none"), UiTheme.size("col.xwide"))
                    .colspan(2);
            card.row();
            return card;
        }
        for (Club club : clubs) {
            card.add(EntityLink.toClub(menuManager, club, PersonDisplay.orUnknown(club.getName()))).left().growX();
            card.row();
        }
        return card;
    }

    /** the clubs of this country the player's world holds (same stable data id, else the same common name) */
    private List<Club> clubsOf(Country country) {
        List<Club> out = new ArrayList<>();
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        if (save == null || save.getAllClubs() == null) {
            return out;
        }
        for (Club club : save.getAllClubs()) {
            if (club != null && sameCountry(club.getCountry(), country)) {
                out.add(club);
            }
        }
        return out;
    }

    private static boolean sameCountry(Country a, Country b) {
        if (a == null || b == null) {
            return false;
        }
        if (a == b) {
            return true;
        }
        if (a.getDataId() != null && b.getDataId() != null) {
            return a.getDataId().equals(b.getDataId());
        }
        return a.getCommonName() != null && a.getCommonName().equals(b.getCommonName());
    }

    /** a dim label (bundle key) and its value text */
    private static void pair(VisTable card, String labelKey, String value) {
        Cards.pair(card, LanguageModLoader.getValue(labelKey), new WrapLabel(value));
    }
}
