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
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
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
        addPrimary(save, today);
        addRules(today);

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
                    text("uxp22_regs_none_action"), () -> {
                        if (menuManager != null) {
                            menuManager.setActiveMainScreen(GameScreenId.SHORTLIST);
                        }
                    })).top().left().pad(UiTheme.space("sm")).row();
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
                eligibility(idle, save, today);
            } else {
                com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md"));
                blocks.add(flow).growX().row();
                eligibility(flow, save, today);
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
        eligibility(flow, save, today);
    }

    /** FIX-1211a: actor names of the two cards on signing today and who may play (tests) */
    public static final String SIGNING_NAME = "regs-signing-today";
    public static final String ELIGIBLE_NAME = "regs-eligible";

    /**
     * FIX-1211a: what signing a man today means by the club's own country's rules, and who of the squad may play
     * ({@link RegistrationEligibility}): two cards beside the blocks, so the screen with nothing waiting still says
     * what the rules allow and who is cleared to play.
     */
    private void eligibility(com.rndmodgames.futtoboru.ui.CardFlow flow, SaveGame save, LocalDateTime today) {
        RegistrationEligibility.Day d = RegistrationEligibility.of(save, currentClub, today.toLocalDate());
        if (d == null) {
            return;
        }
        VisTable signing = com.rndmodgames.futtoboru.tables.club.Cards.card();
        signing.setName(SIGNING_NAME);
        VisLabel sh = new WrapLabel(text("fix1211a_regs_signing_heading"));
        sh.setColor(UiTheme.color("text.heading"));
        signing.add(sh).left().row();
        line(signing, text(d.professionals() ? "fix1211a_regs_pro_yes" : "fix1211a_regs_pro_no"));
        if (d.professionals()) {
            line(signing, d.waitDays() > 0
                    ? LanguageModLoader.format("fix1211a_regs_wait", d.waitDays(), GameFormat.mediumDate(d.playsFrom()))
                    : text("fix1211a_regs_wait_none"));
        }
        if (d.windowClosed()) {
            line(signing, d.reopens() != null
                    ? LanguageModLoader.format("fix1211a_regs_window_closed_until", GameFormat.mediumDate(d.reopens()))
                    : text("fix1211a_regs_window_closed"));
        } else {
            line(signing, text("fix1211a_regs_window_open"));
        }
        if (d.deadline() == null) {
            line(signing, text("fix1211a_regs_deadline_none"));
        } else {
            line(signing, LanguageModLoader.format(d.deadlinePassed() ? "fix1211a_regs_deadline_passed"
                    : "fix1211a_regs_deadline", GameFormat.mediumDate(d.deadline())));
        }
        String imp = d.foreignImport();
        if ("QUOTA".equals(imp) && d.foreignQuota() != null) {
            line(signing, LanguageModLoader.format("fix1211a_regs_foreign_quota", d.foreignCount(), d.foreignQuota()));
        } else if ("CLOSED".equals(imp)) {
            line(signing, LanguageModLoader.format("fix1211a_regs_foreign_closed", d.foreignCount()));
        } else if ("RESIDENCY".equals(imp)) {
            line(signing, LanguageModLoader.format("fix1211a_regs_foreign_residency", d.foreignCount()));
        } else {
            line(signing, LanguageModLoader.format("fix1211a_regs_foreign_open", d.foreignCount()));
        }
        if (d.foreignOnField() > 0) {
            line(signing, LanguageModLoader.format("fix1211a_regs_foreign_field", d.foreignOnField()));
        }
        flow.with(signing);

        VisTable who = com.rndmodgames.futtoboru.tables.club.Cards.card();
        who.setName(ELIGIBLE_NAME);
        VisLabel wh = new WrapLabel(LanguageModLoader.format("fix1211a_regs_eligible_heading", d.eligibleCount(),
                d.men().size()));
        wh.setColor(UiTheme.color("text.heading"));
        who.add(wh).left().row();
        VisTable grid = new VisTable(true);
        for (RegistrationEligibility.Man m : d.men()) {
            String state;
            if (m.due() != null) {
                state = LanguageModLoader.format("fix1211a_regs_man_pending", GameFormat.mediumDate(m.due()));
            } else if (m.residencyBarred()) {
                state = text("fix1211a_regs_man_residency");
            } else {
                state = text(m.foreigner() ? "fix1211a_regs_man_foreign" : "fix1211a_regs_man_ok");
            }
            grid.add(EntityLink.toPlayer(menuManager, m.player(), m.name())).left().minWidth(UiTheme.size("col.label"));
            VisLabel s = new WrapLabel(state);
            s.setColor(UiTheme.color(m.eligible() ? "text.secondary" : "state.negative"));
            grid.add(s).left().growX().minWidth(WrapLabel.narrowest()).row();
        }
        who.add(grid).left().growX().row();
        flow.with(who);
    }

    private static void line(VisTable card, String text) {
        VisLabel l = new WrapLabel(text);
        l.setColor(UiTheme.color("text.secondary"));
        card.add(l).left().growX().minWidth(WrapLabel.narrowest()).row();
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
            t.add(manLink(r)).left().minWidth(UiTheme.size("col.label")); // UXP-22: the man is a link
            VisLabel other = clubLink(r.other());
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

    /** UXP-22: actor names of the primary action, its why line and the era's rules (tests) */
    public static final String PRIMARY_NAME = "regs-primary";
    public static final String PRIMARY_WHY_NAME = "regs-primary-why";
    public static final String RULES_NAME = "regs-rules";

    /** UXP-22: the row the primary action is about: the registration due first, else the first open row of another block */
    static Row urgent(SaveGame save, Club club, LocalDateTime today) {
        Row best = null;
        for (Row r : RegistrationsData.rows(save, club, Section.REGISTRATIONS, today)) {
            if (best == null || (r.date() != null && (best.date() == null || r.date().isBefore(best.date())))) {
                best = r;
            }
        }
        if (best != null) {
            return best;
        }
        for (Section s : new Section[] { Section.APPROACHES, Section.OFFERS, Section.TRIPS }) {
            for (Row r : RegistrationsData.rows(save, club, s, today)) {
                return r;
            }
        }
        return null;
    }

    /** UXP-22: "X cannot play until Sat 31 Aug" on a button that opens him, with the reason under it */
    private void addPrimary(SaveGame save, LocalDateTime today) {
        Row r = urgent(save, currentClub, today);
        if (r == null) {
            return;
        }
        String date = r.date() != null ? GameFormat.mediumDate(r.date()) : "-";
        String key;
        switch (r.section()) {
            case REGISTRATIONS:
                key = "uxp22_regs_primary_registration";
                break;
            case APPROACHES:
                key = "uxp22_regs_primary_approach";
                break;
            case OFFERS:
                key = "uxp22_regs_primary_offer";
                break;
            default:
                key = "uxp22_regs_primary_trip";
                break;
        }
        VisTextButton primary = new VisTextButton(LanguageModLoader.format(key, r.man(), date, r.other()),
                com.rndmodgames.futtoboru.tables.competitions.CompetitionUi.PRIMARY);
        primary.setName(PRIMARY_NAME);
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(primary, "tip_uxp22_regs_primary");
        primary.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                open(r);
            }
        });
        this.add(primary).left().padTop(UiTheme.space("xs")).row();
        String why = LanguageModLoader.getValue(whyKey(r));
        VisLabel line = new WrapLabel(why);
        line.setName(PRIMARY_WHY_NAME);
        line.setColor(UiTheme.color("text.secondary"));
        this.add(line).left().growX().minWidth(WrapLabel.narrowest())
                .padBottom(UiTheme.space("xs")).row();
    }

    /** UXP-22: the why line of a row: what its state means for the club */
    static String whyKey(Row r) {
        switch (r.section()) {
            case REGISTRATIONS:
                switch (r.stateKey()) {
                    case "regs_state_residence":
                        return "uxp22_regs_why_residence";
                    case "regs_state_council":
                        return "uxp22_regs_why_council";
                    case "regs_state_fa_hearing":
                        return "uxp22_regs_why_fa_hearing";
                    case "regs_state_fa_ban":
                        return "uxp22_regs_why_fa_ban";
                    default:
                        return "uxp22_regs_why_fa";
                }
            case APPROACHES:
                return "uxp22_regs_why_approaches";
            case OFFERS:
                return "uxp22_regs_why_offers";
            default:
                return "uxp22_regs_why_trips";
        }
    }

    /** UXP-22: the registration rules of the day in words, from the dated authority data */
    private void addRules(LocalDateTime today) {
        VisTable box = new VisTable(true);
        box.setName(RULES_NAME);
        box.defaults().left();
        VisLabel head = new WrapLabel(text("uxp22_regs_rules_heading"));
        head.setColor(UiTheme.color("text.heading"));
        box.add(head).left().row();
        java.util.List<com.rndmodgames.futtoboru.data.recruitment.RegistrationRule> rules =
                com.rndmodgames.futtoboru.tables.authority.AuthorityOverview.rules(
                        game.getSession().database().getRecruitmentData(), today.toLocalDate(),
                        com.rndmodgames.futtoboru.engine.recruitment.Registrations.countryOf(currentClub)); // FIX-1211a
        int shown = 0;
        for (com.rndmodgames.futtoboru.data.recruitment.RegistrationRule rule : rules) {
            if (rule.getKind() == null
                    || rule.getKind() == com.rndmodgames.futtoboru.data.recruitment.RegistrationRule.Kind.MAX_WAGE) {
                continue;
            }
            String figure = com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable.ruleFigure(rule);
            String body = com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable.bodyWord(rule.getBody(),
                    today.toLocalDate());
            String label = com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable.ruleWord(rule);
            String since = GameFormat.mediumDate(rule.getFrom());
            VisLabel line = new WrapLabel(figure.isEmpty()
                    ? LanguageModLoader.format("uxp22_regs_rule", body, label, since)
                    : LanguageModLoader.format("uxp22_regs_rule_figure", body, label, figure, since));
            line.setColor(UiTheme.color("text.secondary"));
            box.add(line).left().growX().minWidth(WrapLabel.narrowest()).row();
            shown++;
        }
        if (shown == 0) {
            VisLabel none = new WrapLabel(text("uxp22_regs_rules_none"));
            none.setColor(UiTheme.color("text.secondary"));
            box.add(none).left().growX().minWidth(WrapLabel.narrowest()).row();
        }
        this.add(box).left().growX().padBottom(UiTheme.space("xs")).row();
    }

    /** UXP-22: the man of a row as a link to his page (he may be a candidate, not yet in the squad) */
    private VisLabel manLink(Row r) {
        Player p = r.player() != null ? r.player() : Shortlists.man(game.getSession().getGame(), r.playerId());
        return EntityLink.toPlayer(menuManager, p, r.man());
    }

    /** UXP-22: a club's name as a link to its page when the name is a club of the game, else dim text */
    private VisLabel clubLink(String name) {
        Club club = null;
        SaveGame save = game.getSession().getGame();
        if (name != null && !name.isEmpty() && save != null) {
            for (Club c : save.getAllClubs()) {
                if (c != null && name.equals(c.getName())) {
                    club = c;
                    break;
                }
            }
        }
        if (club != null) {
            return EntityLink.toClub(menuManager, club, name);
        }
        VisLabel plain = new WrapLabel(name == null ? "" : name);
        plain.setColor(UiTheme.color("text.secondary"));
        return plain;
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
