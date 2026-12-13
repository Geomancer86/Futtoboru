package com.rndmodgames.futtoboru.tables.country;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.ui.CardFlow;
import com.rndmodgames.futtoboru.ui.EmptyState;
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
        // UXP-29: the primary first (the league he plays in, or the one he could join), then the cards in a flow
        VisTable primary = leagueCard(country);
        add(primary).top().left().padLeft(gap).padTop(gap).padBottom(gap).row();
        CardFlow flow = new CardFlow(UiTheme.space("md")).columnCap(780f);
        flow.setName(FLOW_NAME);
        flow.with(identityCard(country));
        flow.with(leaguesCard(country));
        flow.with(clubsCard(country));
        add(flow).top().left().growX().padLeft(gap).padRight(gap).padBottom(gap).row();
        add().grow();
    }

    /** UXP-29: actor names (tests) */
    public static final String FLOW_NAME = "country-flow";
    public static final String PRIMARY_NAME = "country-primary";
    public static final String WHY_NAME = "country-why";
    public static final String LEAGUE_CARD_NAME = "country-league";

    /** the leagues of this country the save holds, top division first */
    private List<League> leaguesOf(Country country) {
        List<League> out = new ArrayList<>();
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        if (save == null || save.getMainAuthority() == null) {
            return out;
        }
        for (League league : Leagues.all(save)) {
            if (league != null && sameCountry(league.getCountry(), country)) {
                out.add(league);
            }
        }
        out.sort(Comparator.comparing((League l) -> l.getLevel() == null ? Integer.MAX_VALUE : l.getLevel())
                .thenComparing(l -> l.getName() == null ? "" : l.getName()));
        return out;
    }

    /** UXP-29: the primary: open the league his club plays in here, else the top league he could join */
    private VisTable leagueCard(Country country) {
        VisTable card = Cards.card();
        card.setName(LEAGUE_CARD_NAME);
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        Club own = save == null ? null : save.getCurrentClub();
        List<League> leagues = leaguesOf(country);
        League mine = own != null && sameCountry(own.getCountry(), country)
                ? CommitteeManager.leagueOf(save, own) : null;
        League shown = mine != null ? mine : leagues.isEmpty() ? null : leagues.get(0);
        if (shown == null) {
            card.add(new EmptyState(LanguageModLoader.getValue("uxp29_country_none"),
                    LanguageModLoader.getValue("uxp29_country_none_why"),
                    menuManager == null ? null : LanguageModLoader.getValue("job_board"),
                    () -> menuManager.openMenuEntry(GameScreenId.JOB_BOARD))).left().top();
            return card;
        }
        League league = shown;
        card.add(com.rndmodgames.futtoboru.tables.club.Cards.heading(LanguageModLoader.getValue(mine != null ? "uxp29_country_yours" : "uxp29_country_join"),
                "heading")).left().row();
        card.add(EntityLink.toLeague(menuManager, league, league.getName())).left().row();
        VisLabel why = com.rndmodgames.futtoboru.tables.club.Cards.prose(mine != null
                ? LanguageModLoader.format("uxp29_country_why_yours", own.getName())
                : LanguageModLoader.getValue("uxp29_country_why_join"), "text.secondary");
        why.setName(WHY_NAME);
        card.add(why).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest())
                .padTop(UiTheme.space("xs")).row();
        if (menuManager != null) {
            VisTextButton open = new VisTextButton(LanguageModLoader.format("uxp29_country_open", league.getName()),
                    UiTheme.style("button.primary"));
            open.setName(PRIMARY_NAME);
            open.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    EntityLink.openLeague(menuManager, league);
                }
            });
            card.add(open).left().padTop(UiTheme.space("sm")).row();
        }
        return card;
    }

    /** UXP-29: every league of the country as a link, by division */
    private VisTable leaguesCard(Country country) {
        VisTable card = Cards.card("uxp29_country_leagues");
        List<League> leagues = leaguesOf(country);
        if (leagues.isEmpty()) {
            Cards.paragraph(card, LanguageModLoader.getValue("uxp29_country_leagues_none"), UiTheme.size("col.xwide"))
                    .colspan(2);
            card.row();
            return card;
        }
        for (League league : leagues) {
            card.add(EntityLink.toLeague(menuManager, league, PersonDisplay.orUnknown(league.getName()))).left().growX();
            card.row();
        }
        return card;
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
            // UXP-29: an empty state that sends him to the job board
            card.add(new EmptyState(LanguageModLoader.getValue("country_clubs_none"),
                    LanguageModLoader.getValue("uxp29_country_clubs_none_why"),
                    menuManager == null ? null : LanguageModLoader.getValue("job_board"),
                    () -> menuManager.openMenuEntry(GameScreenId.JOB_BOARD))).left().top();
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
