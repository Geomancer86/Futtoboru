package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.Comparator;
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
import com.rndmodgames.futtoboru.tables.widgets.SortableList;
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
    /** UX-02: sort by man, club or date and filter by words, one setting for all four blocks */
    private final SortableList<Row> sorter = new SortableList<>(List.of(
            SortableList.Column.<Row>of("man", "regs_sort_man", Comparator.comparing(Row::man, String.CASE_INSENSITIVE_ORDER)),
            SortableList.Column.<Row>of("other", "regs_sort_other", Comparator.comparing(Row::other, String.CASE_INSENSITIVE_ORDER)),
            SortableList.Column.<Row>of("date", "regs_sort_date",
                    Comparator.comparing(Row::date, Comparator.nullsLast(Comparator.naturalOrder())))),
            r -> r.man() + " " + r.other());
    private VisTable blocks;
    private SaveGame shownSave;
    private LocalDateTime shownToday;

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
            this.add(new WrapLabel(text("finances_no_club"))).pad(UiTheme.space("lg"));
            return;
        }
        LocalDateTime today = save.getGameDate() != null ? save.getGameDate() : LocalDateTime.now();
        VisLabel title = new WrapLabel(LanguageModLoader.format("regs_title", currentClub.getName()));
        title.setFontScale(UiTheme.fontScale("heading"));
        this.add(title).left().row();
        VisLabel hint = new WrapLabel(text("regs_hint"));
        hint.setWrap(true);
        hint.setColor(UiTheme.color("text.muted"));
        this.add(hint).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();

        VisTable content = new VisTable(true);
        blocks = new VisTable(true);
        shownSave = save;
        shownToday = today;
        content.add(blocks).left().growX().row();
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        // UX-02: the filter field and headings are outside the rebuilt blocks, so the field keeps focus
        this.add(sorter.filterBar(this::renderBlocks)).left().row();
        VisTable heads = new VisTable(true);
        this.add(heads).left().row();
        headings = heads;
        this.add(scroll).grow().row();
        this.align(Align.top);
        renderBlocks();
    }

    private VisTable headings;
    private static final String[] HEADINGS = { "regs_heading_registrations", "regs_heading_approaches",
        "regs_heading_offers", "regs_heading_trips" };
    private static final String[] WHATS = { "regs_what_registrations", "regs_what_approaches", "regs_what_offers",
        "regs_what_trips" };
    private static final String[] NONES = { "regs_none_registrations", "regs_none_approaches", "regs_none_offers",
        "regs_none_trips" };

    private void renderBlocks() {
        headings.clear();
        blocks.clear();
        SaveGame save = shownSave;
        LocalDateTime today = shownToday;
        boolean nothing = true;
        for (Section s : Section.values()) {
            nothing &= RegistrationsData.rows(save, currentClub, s, today).isEmpty();
        }
        if (nothing) {
            // QOL2-U6: four empty sections under column headers say nothing: one empty state, no headers
            blocks.add(new com.rndmodgames.futtoboru.ui.EmptyState(text("regs_none_title"), text("regs_none_why"),
                    null, null)).top().left().pad(UiTheme.space("sm")).row();
            if (com.rndmodgames.futtoboru.ui.UiScale.isWide()) { // RES-03b: where the room is, the four blocks say what will appear
                com.rndmodgames.futtoboru.ui.CardFlow idle = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md"));
                blocks.add(idle).growX().row();
                for (Section s : Section.values()) {
                    VisTable card = com.rndmodgames.futtoboru.tables.club.Cards.card();
                    VisLabel h = new WrapLabel(text(HEADINGS[s.ordinal()]));
                    h.setColor(UiTheme.color("text.heading"));
                    card.add(h).left().row();
                    card.add(com.rndmodgames.futtoboru.tables.club.Cards.prose(text(WHATS[s.ordinal()]), "text.secondary"))
                            .left().width(com.rndmodgames.futtoboru.ui.UiScale.logicalWidth() >= 2000 // RES-04b: 1440p cards are 850 wide
                            ? UiTheme.size("text.wrap") : UiTheme.size("text.wrap.narrow") - 120f).minWidth(WrapLabel.narrowest()).row();
                    VisLabel none = new WrapLabel(text(NONES[s.ordinal()]));
                    none.setColor(UiTheme.color("text.muted"));
                    card.add(none).left().padTop(UiTheme.space("xs")).row();
                    idle.with(card);
                }
            }
            return;
        }
        headings.add(sorter.heading("man", this::renderBlocks)).left().minWidth(UiTheme.size("col.label"));
        headings.add(sorter.heading("other", this::renderBlocks)).left().minWidth(UiTheme.size("col.label"));
        headings.add(sorter.heading("date", this::renderBlocks)).left().minWidth(UiTheme.size("col.wide"));
        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md"));
        blocks.add(flow).growX().row(); // RES-03b: the four blocks as cards, two across where the window is wide
        block(flow, save, today, Section.REGISTRATIONS, "regs_heading_registrations", "regs_none_registrations");
        block(flow, save, today, Section.APPROACHES, "regs_heading_approaches", "regs_none_approaches");
        block(flow, save, today, Section.OFFERS, "regs_heading_offers", "regs_none_offers");
        block(flow, save, today, Section.TRIPS, "regs_heading_trips", "regs_none_trips");
    }

    private void block(com.rndmodgames.futtoboru.ui.CardFlow flow, SaveGame save, LocalDateTime today, Section section, String headingKey,
            String noneKey) {
        VisTable content = com.rndmodgames.futtoboru.tables.club.Cards.card();
        flow.with(content);
        VisLabel h = new WrapLabel(text(headingKey));
        h.setColor(UiTheme.color("text.heading"));
        content.add(h).left().row();
        List<Row> all = RegistrationsData.rows(save, currentClub, section, today);
        List<Row> rows = sorter.view(all);
        if (rows.isEmpty()) {
            VisLabel none = new WrapLabel(all.isEmpty() ? text(noneKey) : text("list_filter_none"));
            none.setColor(UiTheme.color("text.secondary"));
            content.add(none).left().row();
            return;
        }
        VisTable t = new VisTable(true);
        for (Row r : rows) {
            t.add(new WrapLabel(r.man())).left().minWidth(UiTheme.size("col.label"));
            VisLabel other = new WrapLabel(r.other());
            other.setColor(UiTheme.color("text.secondary"));
            t.add(other).left().minWidth(UiTheme.size("col.label"));
            VisLabel state = new WrapLabel(LanguageModLoader.format(r.stateKey(),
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
