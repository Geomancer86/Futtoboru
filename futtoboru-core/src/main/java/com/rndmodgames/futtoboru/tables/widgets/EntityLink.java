package com.rndmodgames.futtoboru.tables.widgets;

import java.util.function.Consumer;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * UI-LINKS-A (LINK-01): a clickable name that opens the detail page of any entity in the game: a player, a person
 * (committee men, trainers, candidates, officials, free agents), a club, a competition or a country. Generalises
 * {@link PlayerLink}: a click (or Enter / Space while it has keyboard focus) selects the target in
 * {@link MainMenuManager} and shows its screen; Back returns through the navigation history. Drawn in the body font;
 * the colour change on hover or focus is instant (no animation, so reduced motion needs nothing).
 */
public class EntityLink extends WrapLabel {

    /** a name longer than this gets its whole text as a tooltip (POL-23) */
    private static final int LONG_NAME = 18;

    private final Runnable open;
    private boolean hover;
    private boolean focused;
    private final String token;
    /** CMP-UI-01: the "Compare with..." action of a player mention (right-click, or C while focused); null = none */
    private Runnable compare;

    /** @param open what a click does; the {@code to*} factories build the usual ones */
    public EntityLink(String text, Runnable open) {
        this(text, open, "text.primary");
    }

    public EntityLink(String text, Runnable open, String colourToken) {
        super(text == null ? "" : text);
        this.open = open;
        this.token = colourToken;
        setColor(UiTheme.color(colourToken));
        setTouchable(Touchable.enabled);
        // POL-23: in a fixed-width cell a long name ("Alcides Vicente Silveira Montero") ends in an ellipsis and says
        // the whole name on hover, instead of running into the next column
        setEllipsis(true);
        if (text != null && text.length() > LONG_NAME) {
            new com.kotcrab.vis.ui.widget.Tooltip.Builder(text).target(this).build();
        }
        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (getStage() != null) {
                    getStage().setKeyboardFocus(EntityLink.this);
                }
                if (compare != null && getButton() == Input.Buttons.RIGHT) {
                    compare.run();
                    return;
                }
                activate();
            }

            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                super.enter(event, x, y, pointer, fromActor);
                if (pointer == -1) {
                    hover = true;
                    paint();
                    if (Gdx.graphics != null) {
                        Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Hand);
                    }
                }
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                super.exit(event, x, y, pointer, toActor);
                if (pointer == -1) {
                    hover = false;
                    paint();
                    if (Gdx.graphics != null) {
                        Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
                    }
                }
            }
        });
        addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (focused && (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE)) {
                    activate();
                    return true;
                }
                if (focused && compare != null && keycode == Input.Keys.C) {
                    compare.run();
                    return true;
                }
                return false;
            }
        });
        addListener(new com.badlogic.gdx.scenes.scene2d.utils.FocusListener() {
            @Override
            public void keyboardFocusChanged(FocusEvent event, Actor actor, boolean focus) {
                if (actor == EntityLink.this) {
                    focused = focus;
                    paint();
                }
            }
        });
    }

    /** CMP-UI-01: makes this a player mention with a compare action */
    public EntityLink withCompare(Runnable compare) {
        this.compare = compare;
        return this;
    }

    /** CMP-UI-01: runs the compare action (what right-click and C do); false when this mention has none */
    public boolean compare() {
        if (compare == null) {
            return false;
        }
        compare.run();
        return true;
    }

    /** runs the click action; also what Enter and Space do */
    public void activate() {
        if (open != null) {
            open.run();
        }
    }

    private void paint() {
        setColor(UiTheme.color(hover || focused ? "accent" : token));
    }

    /** a plain label (no link): a null menu or target falls back to this */
    static VisLabel plain(String text) {
        return new WrapLabel(text == null ? "" : text);
    }

    // ------------------------------------------------------------------------------------------- the factories

    /** a link that opens {@code player}'s detail page; a null menu or player makes plain text */
    public static VisLabel toPlayer(MainMenuManager menu, Player player, String text) {
        if (menu == null || player == null) {
            return plain(text);
        }
        return mention(menu, menu.futtoboru(), player, text);
    }

    /**
     * CMP-UI-01: a player mention: a click opens his page; right-click, or C while it has focus, is "Compare with...".
     * {@code menu} may be null (then a click does nothing and no man was viewed before); {@code game} null = no compare.
     */
    public static EntityLink mention(MainMenuManager menu, com.rndmodgames.futtoboru.game.Futtoboru game,
            Player player, String text) {
        EntityLink link = new EntityLink(text, () -> openPlayer(menu, player));
        return link.withCompare(() -> {
            if (game != null && link.getStage() != null) {
                com.rndmodgames.futtoboru.tables.recruitment.CompareDialog.open(link.getStage(), game, player,
                        menu != null ? menu.lastViewedBesides(player) : null);
            }
        });
    }

    /** a link that opens {@code person}'s page (the generic person page, LINK-02); null menu or person makes plain text */
    public static VisLabel toPerson(MainMenuManager menu, Person person, String text) {
        if (menu == null || person == null) {
            return plain(text);
        }
        return new EntityLink(text, () -> openPerson(menu, person));
    }

    /** a link that opens {@code club}'s detail page; a null menu or club makes plain text */
    public static VisLabel toClub(MainMenuManager menu, Club club, String text) {
        if (menu == null || club == null) {
            return plain(text);
        }
        return new EntityLink(text, () -> openClub(menu, club));
    }

    /** a link that opens a league's detail page; a null menu or league makes plain text */
    public static VisLabel toLeague(MainMenuManager menu, League league, String text) {
        if (menu == null || league == null) {
            return plain(text);
        }
        return new EntityLink(text, () -> openLeague(menu, league));
    }

    /** a link that opens a cup's detail page; a null menu or cup makes plain text */
    public static VisLabel toCup(MainMenuManager menu, Competition cup, String text) {
        if (menu == null || cup == null) {
            return plain(text);
        }
        return new EntityLink(text, () -> openCup(menu, cup));
    }

    /** a link that opens {@code country}'s page (LINK-03); a null menu or country makes plain text */
    public static VisLabel toCountry(MainMenuManager menu, Country country, String text) {
        if (menu == null || country == null) {
            return plain(text);
        }
        return new EntityLink(text, () -> openCountry(menu, country));
    }

    /** MC-05: a link that opens a governing body's page; a null menu or authority makes plain text */
    public static VisLabel toAuthority(MainMenuManager menu, com.rndmodgames.futtoboru.data.Authority authority,
            String text) {
        if (menu == null || authority == null) {
            return plain(text);
        }
        return new EntityLink(text, () -> openAuthority(menu, authority));
    }

    // -------------------------------------------------------------------------------------------- the navigations

    /** MC-05: shows a governing body's page ({@code null}: the tree of all of them) */
    public static void openAuthority(MainMenuManager menu, com.rndmodgames.futtoboru.data.Authority authority) {
        if (menu == null) {
            return;
        }
        openAuthority(menu::setSelectedAuthority, menu::setActiveMainScreen, authority);
    }

    public static void openAuthority(Consumer<com.rndmodgames.futtoboru.data.Authority> select,
            Consumer<GameScreenId> show, com.rndmodgames.futtoboru.data.Authority authority) {
        select.accept(authority);
        show.accept(GameScreenId.AUTHORITIES);
    }

    public static void openPlayer(MainMenuManager menu, Player player) {
        if (menu == null || player == null) {
            return;
        }
        openPlayer(menu::setSelectedPlayer, menu::setActiveMainScreen, player);
    }

    /** the same navigation with the two menu calls passed in (what the headless test watches) */
    public static void openPlayer(Consumer<Player> select, Consumer<GameScreenId> show, Player player) {
        select.accept(player);
        show.accept(GameScreenId.PLAYER_DETAIL);
    }

    public static void openPerson(MainMenuManager menu, Person person) {
        if (menu == null || person == null) {
            return;
        }
        openPerson(menu::setSelectedPerson, menu::setActiveMainScreen, person);
    }

    public static void openPerson(Consumer<Person> select, Consumer<GameScreenId> show, Person person) {
        select.accept(person);
        show.accept(GameScreenId.PERSON_DETAILS);
    }

    public static void openClub(MainMenuManager menu, Club club) {
        if (menu == null || club == null) {
            return;
        }
        openClub(menu::setSelectedClubForDetail, menu::setActiveMainScreen, club);
    }

    public static void openClub(Consumer<Club> select, Consumer<GameScreenId> show, Club club) {
        select.accept(club);
        show.accept(GameScreenId.CLUB_DETAIL);
    }

    public static void openLeague(MainMenuManager menu, League league) {
        if (menu == null || league == null) {
            return;
        }
        openLeague(menu::setSelectedLeague, menu::setActiveMainScreen, league);
    }

    public static void openLeague(Consumer<League> select, Consumer<GameScreenId> show, League league) {
        select.accept(league);
        show.accept(GameScreenId.LEAGUE_DETAIL);
    }

    public static void openCup(MainMenuManager menu, Competition cup) {
        if (menu == null || cup == null) {
            return;
        }
        openCup(menu::setSelectedCup, menu::setActiveMainScreen, cup);
    }

    public static void openCup(Consumer<Competition> select, Consumer<GameScreenId> show, Competition cup) {
        select.accept(cup);
        show.accept(GameScreenId.CUP_DETAIL);
    }

    public static void openCountry(MainMenuManager menu, Country country) {
        if (menu == null || country == null) {
            return;
        }
        openCountry(menu::setSelectedCountry, menu::setActiveMainScreen, country);
    }

    public static void openCountry(Consumer<Country> select, Consumer<GameScreenId> show, Country country) {
        select.accept(country);
        show.accept(GameScreenId.COUNTRY);
    }
}
