package com.rndmodgames.futtoboru.ui;

import java.util.EnumSet;
import java.util.Set;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisDialog;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * HELP-CTX-01: the one "?" help widget of every main screen. The button sits at the right end of the breadcrumb bar
 * ({@link BreadcrumbBar}); it opens a panel with three parts, all text from language fragments:
 * what the screen is for ({@code help_<screen>_what}), what you can do here ({@code help_<screen>_can}) and why it
 * matters ({@code help_<screen>_why}). {@code <screen>} is the lower-case {@link GameScreenId} name. The text is
 * era-neutral: it never names who picks the side or the year.
 */
public final class HelpPanel {

    /** the screens that have their help text so far (the guard lists every other screen in its allowlist) */
    public static final Set<GameScreenId> COVERED = EnumSet.of(GameScreenId.INBOX, GameScreenId.MAIN_SQUAD,
            GameScreenId.PLAYER_DETAIL, GameScreenId.TRANSFERS, GameScreenId.CLUB_INFO, GameScreenId.LEAGUE_DETAIL,
            GameScreenId.SCHEDULE, GameScreenId.FINANCES, GameScreenId.TACTICS,
            // HELP-CTX-02
            GameScreenId.HOME, GameScreenId.CANDIDATES, GameScreenId.SHORTLIST, GameScreenId.REGISTRATIONS,
            GameScreenId.COMMITTEE, GameScreenId.TRAINING, GameScreenId.COMPETITIONS, GameScreenId.CUP_DETAIL,
            GameScreenId.MATCH_PREVIEW, GameScreenId.MATCH_RESULT,
            // HELP-CTX-03
            GameScreenId.PERSON_DETAILS, GameScreenId.AUTHORITY, GameScreenId.LEAGUE, GameScreenId.CUP_PLAYOFFS, GameScreenId.WORLD, GameScreenId.CALENDAR, GameScreenId.MATCH_HISTORY, GameScreenId.HISTORY, GameScreenId.CLUB_BROWSER, GameScreenId.CLUB_DETAIL, GameScreenId.JOB_BOARD, GameScreenId.MY_APPLICATIONS, GameScreenId.JOB_OFFER, GameScreenId.NEGOTIATION, GameScreenId.LEAGUE_DRAW, GameScreenId.CUP_DRAW, GameScreenId.RETAINED_LIST, GameScreenId.ANNUAL_MEETING, GameScreenId.SEASON_PAGE, GameScreenId.SIGNING_PROPOSAL, GameScreenId.COUNTRY, GameScreenId.AUTHORITIES, GameScreenId.LAWS, GameScreenId.STAFF, GameScreenId.WORLD_CUP, GameScreenId.NATIONAL_DESK, GameScreenId.NATIONAL_POOL, GameScreenId.NATIONAL_HISTORY, GameScreenId.NATIONAL_MATCH);

    /** names of the actors, for the tests */
    public static final String BUTTON_NAME = "help-button";
    public static final String PANEL_NAME = "help-panel";
    public static final String[] PARTS = { "what", "can", "why" };
    private static final String[] HEADINGS = { "help_part_what", "help_part_can", "help_part_why" };

    private HelpPanel() {
    }

    /** the language key of one part of a screen's help */
    public static String key(GameScreenId screen, String part) {
        return "help_" + screen.name().toLowerCase(java.util.Locale.ROOT) + "_" + part;
    }

    public static boolean has(GameScreenId screen) {
        return screen != null && COVERED.contains(screen);
    }

    /** the "?" button for {@code screen}: opens the panel on its stage; null when the screen has no help yet */
    public static VisTextButton button(GameScreenId screen) {
        if (!has(screen)) {
            return null;
        }
        VisTextButton button = new VisTextButton("?");
        button.setName(BUTTON_NAME);
        UiTooltips.tip(button, "help_button_tip");
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (button.getStage() != null) {
                    open(button.getStage(), screen);
                }
            }
        });
        return button;
    }

    /** the three parts of {@code screen}'s help in one table, each a heading over its wrapped text */
    public static VisTable content(GameScreenId screen) {
        VisTable table = new VisTable(true);
        table.setName(PANEL_NAME);
        table.top().left();
        for (int i = 0; i < PARTS.length; i++) {
            String part = PARTS[i];
            VisLabel heading = new WrapLabel(LanguageModLoader.getValue(HEADINGS[i]));
            heading.setColor(UiTheme.color("text.heading"));
            table.add(heading).growX().left().row();
            VisLabel body = new WrapLabel(LanguageModLoader.getValue(key(screen, part)));
            body.setAlignment(Align.left);
            table.add(body).growX().left().padBottom(UiTheme.space("sm")).row();
        }
        return table;
    }

    /** opens the help panel of {@code screen} as the one modal on {@code stage} (Esc or Close ends it) */
    public static VisDialog open(Stage stage, GameScreenId screen) {
        UiDialogs.closeOpen();
        VisDialog dialog = new VisDialog(LanguageModLoader.getValue("help_title"));
        dialog.setModal(true);
        float width = Math.min(UiTheme.size("help.panel.w"), stage.getWidth() - 2 * UiTheme.space("xl"));
        float height = Math.min(UiTheme.size("help.panel.h"), stage.getHeight() - 3 * UiTheme.space("xl"));
        dialog.getContentTable().add(UiScroll.vertical(content(screen))).width(width).maxHeight(height);
        dialog.button(LanguageModLoader.getValue("help_close"));
        return UiDialogs.show(stage, dialog);
    }
}
