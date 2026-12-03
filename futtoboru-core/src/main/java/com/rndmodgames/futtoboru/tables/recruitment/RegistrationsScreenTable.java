package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.RegistrationsData.Row;
import com.rndmodgames.futtoboru.tables.recruitment.RegistrationsData.Section;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UI-REG: "Registrations and approaches", read-only. Four blocks (registrations pending, rivals' approaches, our
 * offers, watch trips out); each row has one link to where the player acts (the man's card, the approach's letter or
 * the Shortlist). Nothing is changed here ({@link RegistrationsData}).
 */
public class RegistrationsScreenTable extends VisTable {

    private final Futtoboru game;
    private MainMenuManager menuManager;
    private Club currentClub;

    public RegistrationsScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    public void setCurrentClub(Club club) {
        this.currentClub = club;
    }

    public void updateDynamicComponents() {
        this.clear();
        SaveGame save = game.getSession().getGame();
        if (currentClub == null || save == null) {
            this.add(new VisLabel(text("finances_no_club"))).pad(UiTheme.space("lg"));
            return;
        }
        LocalDateTime today = save.getGameDate() != null ? save.getGameDate() : LocalDateTime.now();
        VisLabel title = new VisLabel(LanguageModLoader.format("regs_title", currentClub.getName()));
        title.setFontScale(UiTheme.fontScale("heading"));
        this.add(title).left().row();
        VisLabel hint = new VisLabel(text("regs_hint"));
        hint.setWrap(true);
        hint.setColor(UiTheme.color("text.muted"));
        this.add(hint).left().width(UiTheme.size("text.wrap")).row();

        VisTable content = new VisTable(true);
        block(content, save, today, Section.REGISTRATIONS, "regs_heading_registrations", "regs_none_registrations");
        block(content, save, today, Section.APPROACHES, "regs_heading_approaches", "regs_none_approaches");
        block(content, save, today, Section.OFFERS, "regs_heading_offers", "regs_none_offers");
        block(content, save, today, Section.TRIPS, "regs_heading_trips", "regs_none_trips");
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        this.add(scroll).grow().row();
        this.align(Align.top);
    }

    private void block(VisTable content, SaveGame save, LocalDateTime today, Section section, String headingKey,
            String noneKey) {
        VisLabel h = new VisLabel(text(headingKey));
        h.setColor(UiTheme.color("text.heading"));
        content.add(h).left().padTop(UiTheme.space("lg")).row();
        List<Row> rows = RegistrationsData.rows(save, currentClub, section, today);
        if (rows.isEmpty()) {
            VisLabel none = new VisLabel(text(noneKey));
            none.setColor(UiTheme.color("text.secondary"));
            content.add(none).left().row();
            return;
        }
        VisTable t = new VisTable(true);
        for (Row r : rows) {
            t.add(new VisLabel(r.man())).left().minWidth(UiTheme.size("col.label"));
            VisLabel other = new VisLabel(r.other());
            other.setColor(UiTheme.color("text.secondary"));
            t.add(other).left().minWidth(UiTheme.size("col.label"));
            VisLabel state = new VisLabel(LanguageModLoader.format(r.stateKey(),
                    r.pence() > 0 ? Money.format(Shortlists.pounds(r.pence())) : "-",
                    r.date() != null ? GameFormat.mediumDate(r.date()) : "-",
                    r.whyKey() != null ? LanguageModLoader.getValue(r.whyKey()) : "-"));
            state.setColor(UiTheme.color("text.secondary"));
            t.add(state).left().minWidth(UiTheme.size("col.wide"));
            VisTextButton link = new VisTextButton(text(linkKey(r)));
            link.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    open(r);
                }
            });
            t.add(link).left().row();
        }
        content.add(t).left().row();
    }

    private static String linkKey(Row r) {
        switch (r.target()) {
            case LETTER:
                return "regs_link_letter";
            case SHORTLIST:
                return "regs_link_shortlist";
            default:
                return "regs_link_player";
        }
    }

    private void open(Row r) {
        if (menuManager == null) {
            return;
        }
        switch (r.target()) {
            case LETTER:
                menuManager.setActiveMainScreen(GameScreenId.INBOX);
                menuManager.getInboxScreenTable().openLetter(r.letter());
                break;
            case SHORTLIST:
                menuManager.setActiveMainScreen(GameScreenId.SHORTLIST);
                break;
            default:
                if (r.player() != null) {
                    menuManager.setSelectedPlayer(r.player());
                    menuManager.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
                }
                break;
        }
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
