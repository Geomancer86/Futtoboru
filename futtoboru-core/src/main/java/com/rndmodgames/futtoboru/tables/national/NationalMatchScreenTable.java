package com.rndmodgames.futtoboru.tables.national;

import java.time.LocalDate;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay;
import com.rndmodgames.futtoboru.engine.internationals.NationalPool;
import com.rndmodgames.futtoboru.engine.internationals.NationalRecord;
import com.rndmodgames.futtoboru.engine.internationals.NationalSideState;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.ui.CardFlow;
import com.rndmodgames.futtoboru.ui.EmptyState;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-19 (D88): the player's international on its match day, one page like the club match's hub: who plays whom and
 * where, the paper's word before, his squad and XI (the squad pool is the team sheet), his side's own tactic (the
 * tactic sheet and board on a stand-in made from the squad), Watch on the ECS world or Play at once on the game's
 * engine; after the whistle the score, the scorers, the paper's report and the way back to the national desk.
 */
public class NationalMatchScreenTable extends VisTable {

    public static final String TITLE_NAME = "nat-match-title";
    public static final String PRESS_NAME = "nat-match-press";
    public static final String SHEET_NAME = "nat-match-sheet";
    public static final String SHEET_BUTTON_NAME = "nat-match-sheet-button";
    public static final String TACTICS_BUTTON_NAME = "nat-match-tactics-button";
    public static final String WATCH_NAME = "nat-match-watch";
    public static final String PLAY_NAME = "nat-match-play";
    public static final String RESULT_NAME = "nat-match-result";
    public static final String REPORT_NAME = "nat-match-report";
    public static final String DESK_NAME = "nat-match-desk";
    public static final String NONE_NAME = "nat-match-none";
    /** UXP-30: the two sides as links, and the why line under the primary */
    public static final String SIDES_NAME = "nat-match-sides";
    public static final String WHY_NAME = "nat-match-why";

    private final Game game;
    private final VisTable content = new VisTable(false);
    private MainMenuManager menuManager;
    private CardFlow flow;

    public NationalMatchScreenTable(Game parent) {
        super(true);
        this.game = parent;
        top().left();
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        add(scroll).grow().fill();
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    /** rebuilds the page from the game's day */
    public void updateDynamicComponents() {
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        if (menuManager != null) {
            menuManager.settleNationalTactic(); // NAT-19: what was edited on the tactic sheet is the side's tactic now
        }
        content.clear();
        content.top().left();
        content.defaults().left();
        float pad = UiTheme.space("sm");
        LocalDate day = save == null || save.getGameDate() == null ? null : save.getGameDate().toLocalDate();
        String country = save == null ? null : NationalJob.country(save);
        if (country == null || day == null) {
            note(pad, "nat19_none");
            return;
        }
        CallUps.Fixture f = NationalMatchDay.today(save, day);
        NationalRecord.Entry played = f == null ? playedToday(save, country, day) : null;
        if (f == null && played == null) {
            note(pad, "nat19_none");
            return;
        }
        String home = f != null ? f.home() : played.home();
        String away = f != null ? f.away() : played.away();
        VisLabel title = CompetitionUi.title(LanguageModLoader.format("nat19_title", CallUps.countryName(home),
                CallUps.countryName(away)));
        title.setName(TITLE_NAME);
        content.add(title).padLeft(pad).padTop(pad).row();
        String venue = f != null ? f.venue() : played.venue();
        VisTable sides = new VisTable();
        NationalUx.row(sides, NationalUx.side(menuManager, home), NationalUx.piece(LanguageModLoader.getValue("uxp30_match_v"),
                "text.secondary"), NationalUx.side(menuManager, away));
        sides.setName(SIDES_NAME);
        content.add(sides).padLeft(pad).left().row();
        content.add(prose(LanguageModLoader.format("nat19_when", GameFormat.mediumDate(day),
                venue == null ? "" : venue), "text.secondary")).padLeft(pad).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                    .row();

        flow = new CardFlow(UiTheme.space("sm")).columnCap(700f);
        VisTable press = card(PRESS_NAME, LanguageModLoader.getValue("nat19_press"));
        Message letter = lastLetter(save, NationalMatchDay.MSG_PREVIEW);
        line(press, letter == null ? LanguageModLoader.getValue("nat19_press_none") : letter.getTitle(),
                "text.primary");
        if (letter != null && letter.getPlainTextMessage() != null) {
            line(press, letter.getPlainTextMessage(), "text.secondary");
        }
        if (f != null) {
            sheetCard(save, country, f, pad);
            flow.with(press);
        } else {
            resultCard(save, country, played, pad);
            flow.with(press);
        }
        content.add(flow).padLeft(pad).padTop(UiTheme.space("md")).left().growX().row();
        content.add().height(UiTheme.space("lg")).row();
    }

    /** the squad and XI line with the two ways to change them */
    private void sheetCard(SaveGame save, String country, CallUps.Fixture f, float pad) {
        NationalSideState state = NationalSideState.peek(save, country);
        int named = state == null ? 0 : state.squad().size();
        int inXi = state == null ? 0 : state.xi().size();
        VisTable sheet = card(SHEET_NAME, LanguageModLoader.getValue("nat19_sheet"));
        line(sheet, named == 0 ? LanguageModLoader.getValue("nat19_sheet_auto")
                : LanguageModLoader.format("nat19_sheet_named", named, inXi, NationalPool.XI), "text.primary");
        line(sheet, LanguageModLoader.getValue(state != null && state.tactic() != null ? "nat19_tactic_own"
                : "nat19_tactic_era"), "text.secondary");
        // UXP-30: the team sheet is the primary until a squad is named, then the match itself is
        boolean named0 = named == 0;
        VisLabel why = prose(LanguageModLoader.getValue(named0 ? "uxp30_match_why_sheet" : "uxp30_match_why_play"),
                "text.secondary");
        why.setName(WHY_NAME);
        sheet.add(why).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().row();
        VisTable row = new VisTable(true);
        row.add(button(SHEET_BUTTON_NAME, "nat19_sheet_button",
                () -> menuManager.setActiveMainScreen(GameScreenId.NATIONAL_POOL), named0)).left();
        row.add(button(TACTICS_BUTTON_NAME, "nat19_tactics_button", () -> openTactics(save, country, f), false)).left();
        sheet.add(row).left().row();
        VisTable go = new VisTable(true);
        if (menuManager != null && menuManager.canWatchNational()) {
            go.add(button(WATCH_NAME, "nat19_watch", menuManager::watchNational, false)).left();
        }
        go.add(button(PLAY_NAME, "nat19_play", this::playNow, !named0)).left();
        sheet.add(go).left().row();
        flow.with(sheet);
    }

    private void resultCard(SaveGame save, String country, NationalRecord.Entry e, float pad) {
        VisTable result = card(RESULT_NAME, LanguageModLoader.getValue("nat19_result"));
        NationalUx.row(result, NationalUx.side(menuManager, e.home()), NationalUx.piece(e.homeGoals() + "-" + e.awayGoals(),
                "text.primary"), NationalUx.side(menuManager, e.away()));
        line(result, scorers(e), "text.secondary");
        flow.with(result);

        VisTable report = card(REPORT_NAME, LanguageModLoader.getValue("nat19_report"));
        Message letter = lastLetter(save, NationalMatchDay.MSG_REPORT);
        if (letter != null) {
            line(report, letter.getTitle(), "text.primary");
            if (letter.getPlainTextMessage() != null) {
                line(report, letter.getPlainTextMessage(), "text.secondary");
            }
        }
        report.add(button(DESK_NAME, "nat19_desk", this::backToDesk, true)).left().row();
        flow.with(report);
    }

    private static String scorers(NationalRecord.Entry e) {
        StringBuilder sb = new StringBuilder();
        append(sb, e.homeScorers(), e.homeMinutes());
        append(sb, e.awayScorers(), e.awayMinutes());
        return sb.length() == 0 ? LanguageModLoader.getValue("nat19_no_goals") : sb.toString();
    }

    private static void append(StringBuilder sb, List<String> names, List<Integer> minutes) {
        for (int i = 0; names != null && i < names.size(); i++) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(names.get(i));
            if (minutes != null && i < minutes.size()) {
                sb.append(" ").append(minutes.get(i)).append("'");
            }
        }
    }

    /** The tactic sheet and board for the side, on a stand-in made from its squad (the tactic is kept on its state). */
    private void openTactics(SaveGame save, String country, CallUps.Fixture f) {
        NationalMatchDay.Sides sides = NationalMatchDay.sides(save, f);
        if (sides == null) {
            return;
        }
        boolean home = country.equals(f.home());
        NationalSideState state = NationalSideState.of(save, country);
        com.rndmodgames.futtoboru.data.Tactic start = startTactic(state, country, f.date());
        com.rndmodgames.futtoboru.data.Club standIn = com.rndmodgames.futtoboru.engine.internationals.NationalStandIn.of(
                country, null, CallUps.countryName(country), home ? sides.home() : sides.away(),
                start, null, f.date().atTime(15, 0));
        com.rndmodgames.futtoboru.engine.tactics.TacticLibrary.ensure(standIn, save.getGameDate());
        menuManager.openNationalTactics(standIn);
    }

    /**
     * NATREV-08: the tactic the sheet opens on: the side's own, else its dated identity (NAT-IDENT rows), else null
     * (the era's default shape, as before).
     */
    public static com.rndmodgames.futtoboru.data.Tactic startTactic(NationalSideState state, String country, LocalDate day) {
        if (state != null && state.tactic() != null) {
            return state.tactic().copy();
        }
        com.rndmodgames.futtoboru.data.Tactic known = com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay
                .identityTactic(country, day);
        if (known != null) {
            known.setName(LanguageModLoader.format("natrev_identity_name", CallUps.countryName(country)));
        }
        return known;
    }

    private void playNow() {
        if (game instanceof Futtoboru) {
            ((Futtoboru) game).getGameEngine().playNational();
        }
        updateDynamicComponents();
        if (menuManager != null) {
            menuManager.refreshTopBar();
        }
    }

    private void backToDesk() {
        if (menuManager != null) {
            menuManager.leaveNationalMatch();
        }
    }

    /** the player's side's result of {@code day}, when it was played today */
    static NationalRecord.Entry playedToday(SaveGame save, String country, LocalDate day) {
        List<NationalRecord.Entry> all = NationalRecord.all(save);
        for (int i = all.size() - 1; i >= 0; i--) {
            NationalRecord.Entry e = all.get(i);
            if (e.day().equals(day) && (country.equals(e.home()) || country.equals(e.away()))) {
                return e;
            }
        }
        return null;
    }

    private static Message lastLetter(SaveGame save, String type) {
        Message found = null;
        for (Message m : save.getAllMessages()) {
            if (m != null && type.equals(m.getMessageType()) && !Boolean.TRUE.equals(m.getIsDeleted())) {
                found = m;
            }
        }
        return found;
    }

    private void note(float pad, String key) {
        EmptyState none = new EmptyState(LanguageModLoader.getValue(key), LanguageModLoader.getValue("uxp30_match_none_why"),
                menuManager == null ? null : LanguageModLoader.getValue("uxp30_match_none_go"),
                () -> menuManager.setActiveMainScreen(GameScreenId.NATIONAL_DESK));
        none.setName(NONE_NAME);
        content.add(none).padLeft(pad).padTop(pad).left().row();
    }

    private static VisTextButton button(String name, String key, Runnable run, boolean primary) {
        VisTextButton b = primary ? new VisTextButton(LanguageModLoader.getValue(key), UiTheme.style("button.primary"))
                : new VisTextButton(LanguageModLoader.getValue(key));
        b.setName(name);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                run.run();
            }
        });
        return b;
    }

    private static VisTable card(String name, String heading) {
        return NationalUx.card(name, heading);
    }

    private static void line(VisTable card, String text, String color) {
        NationalUx.line(card, text, color);
    }

    private static VisLabel prose(String text, String color) {
        VisLabel label = new WrapLabel(text);
        label.setWrap(true);
        label.setColor(UiTheme.color(color));
        return label;
    }
}
