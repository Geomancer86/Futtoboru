package com.rndmodgames.futtoboru.tables.authority;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GBH-05 (GOVERNING_BODIES 6): the governing bodies as a tree on the game date. Each body sits under its parent of
 * that day and shows its kind and country, the powers it holds today in words, the majority it needs, its offices and
 * its next yearly meeting; its members (seats, and clubs as links) open under a button. Bodies not yet founded or
 * already dissolved are hidden unless the toggle is pressed. Read-only: it changes nothing in the game.
 */
public class BodiesTreeTable extends VisTable {

    public static final String BODY_NAME = "gbh-body-";
    public static final String MEMBERS_BUTTON = "gbh-members-";
    public static final String HIDDEN_TOGGLE = "gbh-hidden";
    private static final int CLUB_COLUMNS = 3;

    private final LivingHistoryData data;
    private final LocalDate date;
    /** ASM-02: name prefix of an office-holder line, + body id + "/" + office id */
    public static final String HOLDER_LINE = "gbh-holder-";
    /** POL67-02: name prefix of the line under a holder history names (no vote while he sits), + body id + "/" + office id */
    public static final String SOURCED_LINE = "gbh-sourced-";
    private final Function<Body, List<Club>> clubs;
    private final BiFunction<Club, String, VisLabel> clubLink;
    private final Set<String> expanded = new HashSet<>();
    private boolean showHidden;
    /** ASM-02: the holder of an office of a body that day (null = none shown) */
    private final BiFunction<Body, LivingHistoryData.Office, com.rndmodgames.futtoboru.engine.era.OfficeHolders.Holder> holders;
    /** ASM-03: name prefix of a bloc line, + body id + "/" + bloc id */
    public static final String BLOC_LINE = "gbh-bloc-";
    /** ASM-03: the bloc lines of a body, "bloc id|text" each (null = none shown) */
    private final Function<Body, List<String>> blocLines;
    /** ASM-06: name prefix of a lobby button, + body id + "/" + bloc id + "/" + action id */
    public static final String LOBBY_BUTTON = "gbh-lobby-";
    /** ASM-06: name prefix of the line that says why a lobby action moved a bloc, + body id */
    public static final String LOBBY_RESULT = "gbh-lobby-result-";

    /** ASM-06: the lobby actions the player may take toward a bloc of a body (null = none offered) */
    public interface Lobbying {
        /** the action ids offered, in order */
        List<String> actions();

        boolean can(Body body, String bloc, String action);

        /** takes the action; returns the line that says why the stance moved */
        String take(Body body, String bloc, String action);
    }

    /** ASM-17: the player-president's format form (null = none offered) */
    public interface Formatting {
        boolean offered(Body body);

        /** the clubs the league has (or is voted to have) for the coming season */
        int current(Body body);

        /** the season the format would start in */
        int fromYear();

        /** the forecast per group, words + stars */
        List<String> forecast(Body body, int size, int sections, int up, int down);

        /** ASM-18: what the draft would do to money, gates, travel, competitiveness, meaning and derbies, words + stars with a why each */
        default List<String> effects(Body body, int size, int sections, int up, int down) {
            return List.of();
        }

        /** tables the draft; returns the result text (the vote's why lines) */
        String table(Body body, int size, int sections, int up, int down);
    }

    public static final String FORMAT_OPEN = "gbh-format-open-";
    public static final String FORMAT_FORECAST = "gbh-format-forecast-";
    public static final String FORMAT_EFFECT = "gbh-format-effect-";
    public static final String FORMAT_VOTE = "gbh-format-vote-";
    public static final String FORMAT_RESULT = "gbh-format-result-";
    public static final String FORMAT_STEP = "gbh-format-step-";
    private Formatting formatting;
    /** per body: the open form's draft {size, sections, up, down} */
    private final java.util.Map<String, int[]> drafts = new java.util.HashMap<>();
    private final java.util.Map<String, String> formatResult = new java.util.HashMap<>();

    private Lobbying lobbying;
    private final java.util.Map<String, String> lobbyResult = new java.util.HashMap<>();

    /**
     * @param clubs    the clubs that sit in a body on the date (empty when it lists seats)
     * @param clubLink builds the link to a club (an {@code EntityLink} in the game)
     */
    public BodiesTreeTable(LivingHistoryData data, LocalDate date, Function<Body, List<Club>> clubs,
            BiFunction<Club, String, VisLabel> clubLink) {
        this(data, date, clubs, clubLink, null);
    }

    /** ASM-02: with the holders of the offices that have terms ("President: X (since 1967)"). */
    public BodiesTreeTable(LivingHistoryData data, LocalDate date, Function<Body, List<Club>> clubs,
            BiFunction<Club, String, VisLabel> clubLink,
            BiFunction<Body, LivingHistoryData.Office, com.rndmodgames.futtoboru.engine.era.OfficeHolders.Holder> holders) {
        this(data, date, clubs, clubLink, holders, null);
    }

    /** ASM-03: with one ready line per bloc of the body's country ("The big clubs: 5 clubs"). */
    public BodiesTreeTable(LivingHistoryData data, LocalDate date, Function<Body, List<Club>> clubs,
            BiFunction<Club, String, VisLabel> clubLink,
            BiFunction<Body, LivingHistoryData.Office, com.rndmodgames.futtoboru.engine.era.OfficeHolders.Holder> holders,
            Function<Body, List<String>> blocLines) {
        this.blocLines = blocLines;
        this.holders = holders;
        this.data = data;
        this.date = date;
        this.clubs = clubs;
        this.clubLink = clubLink;
        rebuild();
    }

    /** ASM-06: offers the lobby actions under each bloc line */
    public BodiesTreeTable withLobbying(Lobbying lobbying) {
        this.lobbying = lobbying;
        rebuild();
        return this;
    }

    /** ASM-17: offers the player-president's "table a format proposal" form on his body's card */
    public BodiesTreeTable withFormatting(Formatting formatting) {
        this.formatting = formatting;
        rebuild();
        return this;
    }

    private void rebuild() {
        clear();
        top().left();
        defaults().left();
        float gap = UiTheme.space("xs");
        add(CompetitionUi.heading(LanguageModLoader.format("gbh_tree_heading", GameFormat.mediumDate(date)))).growX()
                .row();
        add(line(LanguageModLoader.getValue("gbh_tree_intro"), true)).width(CompetitionUi.PARAGRAPH_WIDTH).left()
                .padTop(gap).row();
        VisTextButton toggle = new VisTextButton(
                LanguageModLoader.getValue(showHidden ? "gbh_hidden_hide" : "gbh_hidden_show"));
        toggle.setName(HIDDEN_TOGGLE);
        toggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showHidden = !showHidden;
                rebuild();
            }
        });
        add(toggle).left().padTop(gap).padBottom(gap).row();
        for (BodyTree.Node node : BodyTree.build(data, date, showHidden, homeCountry)) {
            add(card(node)).left().padTop(gap).row();
        }
    }

    private VisTable card(BodyTree.Node node) {
        Body b = node.body();
        VisTable row = new VisTable();
        row.top().left();
        row.defaults().left();
        row.add().width(node.depth() * UiTheme.size("col.mid") / 2f);
        VisTable box = new VisTable();
        box.top().left();
        box.defaults().left();
        box.background(CompetitionUi.card());
        float pad = UiTheme.space("xs");
        box.pad(pad);
        float w = CompetitionUi.PARAGRAPH_WIDTH;

        VisLabel name = new WrapLabel(datedName(b));
        name.setName(BODY_NAME + b.id());
        name.setFontScale(UiTheme.fontScale("subheading"));
        if (!node.alive()) {
            name.setColor(UiTheme.color("text.secondary"));
        }
        box.add(name).left().row();
        box.add(line(kindLine(b), true)).width(w).left().row();
        if (node.parentId() != null) {
            box.add(line(LanguageModLoader.format("gbh_under", bodyName(node.parentId())), true)).width(w).left()
                    .row();
        }
        if (!node.alive()) {
            boolean notYet = date.isBefore(b.from());
            box.add(line(LanguageModLoader.format(notYet ? "gbh_not_yet" : "gbh_dissolved",
                    GameFormat.mediumDate(notYet ? b.from() : b.dissolved())), true)).width(w).left().row();
        } else {
            box.add(line(powersLine(node), false)).width(w).left().row();
            box.add(line(majorityLine(node), false)).width(w).left().row();
            if (!b.offices().isEmpty()) {
                box.add(line(LanguageModLoader.format("gbh_offices", offices(b)), false)).width(w).left().row();
                for (LivingHistoryData.Office o : b.offices()) {
                    com.rndmodgames.futtoboru.engine.era.OfficeHolders.Holder h = holders == null ? null
                            : holders.apply(b, o);
                    if (h != null) {
                        VisLabel holder = line(LanguageModLoader.format("asm_holder_line", Character.toUpperCase(
                                word("gbh_office_", o.id()).charAt(0)) + word("gbh_office_", o.id()).substring(1),
                                h.name(), h.since().getYear()), false);
                        holder.setName(HOLDER_LINE + b.id() + "/" + o.id());
                        box.add(holder).width(w).left().row();
                        if (!h.generated() && o.holderOn(date) != null) { // POL67-02: why there is no vote, and when one comes
                            LocalDate vote = com.rndmodgames.futtoboru.engine.era.Presidency.firstVoteAfterSourced(o, date);
                            VisLabel why = line(vote == null ? LanguageModLoader.getValue("pol6702_no_vote")
                                    : LanguageModLoader.format("pol6702_first_vote", GameFormat.mediumDate(vote)), false);
                            why.setName(SOURCED_LINE + b.id() + "/" + o.id());
                            box.add(why).width(w).left().row();
                        }
                    }
                }
            }
            for (String bl : blocLines == null ? List.<String>of() : blocLines.apply(b)) {
                int bar = bl.indexOf('|');
                VisLabel bloc = line(bl.substring(bar + 1), false);
                bloc.setName(BLOC_LINE + b.id() + "/" + bl.substring(0, bar));
                box.add(bloc).width(w).left().row();
                String id = bl.substring(0, bar);
                if (lobbying != null && !id.startsWith("forecast-") && !id.startsWith("vote-") && !id.startsWith("promise-")) {
                    box.add(lobbyButtons(b, id)).left().row();
                }
            }
            if (lobbyResult.containsKey(b.id())) {
                VisLabel result = line(lobbyResult.get(b.id()), false);
                result.setName(LOBBY_RESULT + b.id());
                box.add(result).width(w).left().row();
            }
            if (formatting != null && formatting.offered(b)) {
                box.add(formatForm(b)).left().padTop(pad).row();
            }
            String meeting = node.nextMeeting() == null ? LanguageModLoader.getValue("gbh_no_meeting")
                    : LanguageModLoader.format("gbh_next_meeting", GameFormat.mediumDate(node.nextMeeting()));
            box.add(line(meeting, false)).width(w).left().row();
            box.add(members(node)).left().padTop(pad).row();
        }
        row.add(box).left();
        return row;
    }

    private VisTable formatForm(Body b) {
        VisTable t = new VisTable(true);
        t.defaults().left();
        float w = CompetitionUi.PARAGRAPH_WIDTH;
        int[] d = drafts.get(b.id());
        VisTextButton open = new VisTextButton(d == null ? LanguageModLoader.getValue("fmt_btn_open") : LanguageModLoader.getValue("fmt_btn_close"));
        open.setName(FORMAT_OPEN + b.id());
        open.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (drafts.containsKey(b.id())) {
                    drafts.remove(b.id());
                } else {
                    drafts.put(b.id(), new int[] { formatting.current(b), 1, 2, 2 });
                }
                rebuild();
            }
        });
        t.add(open).left().row();
        if (formatResult.containsKey(b.id())) {
            VisLabel result = line(formatResult.get(b.id()), false);
            result.setName(FORMAT_RESULT + b.id());
            t.add(result).width(w).left().row();
        }
        if (d == null) {
            return t;
        }
        t.add(line(LanguageModLoader.format("fmt_form_head", formatting.current(b), formatting.fromYear()), false))
                .width(w).left().row();
        String[] keys = { "fmt_form_size", "fmt_form_sections", "fmt_form_up", "fmt_form_down" };
        int[] lo = { com.rndmodgames.futtoboru.engine.era.FormatProposal.MIN_SIZE, 1, 0, 0 };
        int[] hi = { com.rndmodgames.futtoboru.engine.era.FormatProposal.MAX_SIZE,
                com.rndmodgames.futtoboru.engine.era.FormatProposal.MAX_SECTIONS,
                com.rndmodgames.futtoboru.engine.era.FormatProposal.MAX_PLACES,
                com.rndmodgames.futtoboru.engine.era.FormatProposal.MAX_PLACES };
        int[] step = { 2, 1, 1, 1 };
        for (int i = 0; i < 4; i++) {
            final int k = i;
            VisTable row = new VisTable(true);
            row.defaults().left();
            row.add(WrapLabel.wrapped(LanguageModLoader.format(keys[i], d[i]))).width(UiTheme.size("col.xwide")).left();
            for (int sign : new int[] { -1, 1 }) {
                VisTextButton b2 = new VisTextButton(sign < 0 ? LanguageModLoader.getValue("fmt_step_less") : LanguageModLoader.getValue("fmt_step_more"));
                b2.setName(FORMAT_STEP + b.id() + "/" + k + (sign < 0 ? "-" : "+"));
                b2.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        d[k] = Math.max(lo[k], Math.min(hi[k], d[k] + sign * step[k]));
                        rebuild();
                    }
                });
                row.add(b2);
            }
            t.add(row).left().row();
        }
        t.add(line(LanguageModLoader.getValue("fmt_form_forecast"), true)).width(w).left().row();
        for (String f : formatting.forecast(b, d[0], d[1], d[2], d[3])) {
            VisLabel fl = line(f, false);
            fl.setName(FORMAT_FORECAST + b.id());
            t.add(fl).width(w).left().row();
        }
        List<String> effects = formatting.effects(b, d[0], d[1], d[2], d[3]);
        if (!effects.isEmpty()) {
            t.add(line(LanguageModLoader.getValue("fmt_form_effects"), true)).width(w).left().row();
            for (String f : effects) {
                VisLabel el = line(f, false);
                el.setName(FORMAT_EFFECT + b.id());
                t.add(el).width(w).left().row();
            }
        }
        VisTextButton vote = new VisTextButton(LanguageModLoader.getValue("fmt_btn_vote"));
        vote.setName(FORMAT_VOTE + b.id());
        vote.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                formatResult.put(b.id(), formatting.table(b, d[0], d[1], d[2], d[3]));
                drafts.remove(b.id());
                rebuild();
            }
        });
        t.add(vote).left().row();
        return t;
    }

    private VisTable lobbyButtons(Body b, String bloc) {
        VisTable t = new VisTable(true);
        t.defaults().left();
        float w = CompetitionUi.PARAGRAPH_WIDTH;
        float used = 0;
        int inRow = 0;
        for (String action : lobbying.actions()) {
            VisTextButton button = new VisTextButton(LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.era.Lobby.buttonKey(action)));
            button.setName(LOBBY_BUTTON + b.id() + "/" + bloc + "/" + action);
            button.setDisabled(!lobbying.can(b, bloc, action));
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (!button.isDisabled()) {
                        lobbyResult.put(b.id(), lobbying.take(b, bloc, action));
                        rebuild();
                    }
                }
            });
            if ((used + button.getPrefWidth() > w || inRow >= 3) && used > 0) { // UXP-27b: three to a row; the skin widens the buttons after this measure // wrap into the next row, never wider than the box
                t.row();
                used = 0;
                inRow = 0;
            }
            t.add(button).left();
            inRow++;
            used += button.getPrefWidth() + UiTheme.space("xs");
        }
        return t;
    }

    private static VisLabel line(String text, boolean dim) {
        VisLabel l = WrapLabel.wrapped(text);
        if (dim) {
            l.setColor(UiTheme.color("text.secondary"));
        }
        return l;
    }

    private VisTable members(BodyTree.Node node) {
        Body b = node.body();
        List<String> seatNames = new ArrayList<>();
        for (LivingHistoryData.Member m : b.membersOn(date)) {
            seatNames.add(bodyName(m.id()));
        }
        List<Club> memberClubs = clubs.apply(b);
        int count = seatNames.size() + memberClubs.size();
        if (count == 0 && b.members().isEmpty() && b.memberClubs() == null) {
            count = b.seats();
        }
        VisTable t = new VisTable();
        t.top().left();
        t.defaults().left();
        boolean open = expanded.contains(b.id());
        VisTextButton button = new VisTextButton(
                LanguageModLoader.format(open ? "gbh_members_hide" : "gbh_members_show", count));
        button.setName(MEMBERS_BUTTON + b.id());
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!expanded.remove(b.id())) {
                    expanded.add(b.id());
                }
                rebuild();
            }
        });
        t.add(button).left().row();
        if (!open) {
            return t;
        }
        float gap = UiTheme.space("xs");
        if (!seatNames.isEmpty()) {
            t.add(line(LanguageModLoader.format("gbh_members_seats", String.join(", ", seatNames)), false))
                    .width(CompetitionUi.PARAGRAPH_WIDTH).left().padTop(gap).row();
        }
        if (!memberClubs.isEmpty()) {
            VisTable grid = new VisTable(true);
            grid.top().left();
            grid.defaults().left();
            int i = 0;
            for (Club c : memberClubs) {
                grid.add(clubLink.apply(c, c.getName())).width(UiTheme.size("col.club") * 0.8f).left();
                if (++i % CLUB_COLUMNS == 0) {
                    grid.row();
                }
            }
            t.add(grid).left().padTop(gap).row();
        } else if (seatNames.isEmpty()) {
            t.add(line(count == 0 ? LanguageModLoader.getValue("gbh_members_none")
                    : LanguageModLoader.format("gbh_members_anonymous", count), true))
                    .width(CompetitionUi.PARAGRAPH_WIDTH).left().padTop(gap).row();
        }
        return t;
    }

    private String kindLine(Body b) {
        String kind = word("gbh_kind_", b.kind());
        // FU-SUCCESSOR: the state today (the DFB reads Germany from 3 Oct 1990)
        String country = b.country() == null ? null : word("gbh_country_", com.rndmodgames.futtoboru.system.data.StatesByDate
                .countryIdOn(b.country(), date, id -> com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getCountryByDataId(id)));
        if (kind == null) {
            return country == null ? LanguageModLoader.getValue("gbh_kind_none") : country;
        }
        return country == null ? kind : LanguageModLoader.format("gbh_kind_country", kind, country);
    }

    private String powersLine(BodyTree.Node node) {
        if (node.powers().isEmpty()) {
            return LanguageModLoader.getValue("gbh_powers_none");
        }
        List<String> words = new ArrayList<>();
        for (String p : node.powers()) {
            words.add(word("gbh_power_", p));
        }
        return LanguageModLoader.format("gbh_powers", String.join(", ", words));
    }

    private String majorityLine(BodyTree.Node node) {
        Body b = node.body();
        StringBuilder sb = new StringBuilder(LanguageModLoader.format("gbh_majority", percent(b.majority())));
        for (String p : BodyTree.overriddenPowers(b, node.powers())) {
            sb.append(LanguageModLoader.format("gbh_majority_for", word("gbh_power_", p), percent(b.majority(p))));
        }
        return sb.toString();
    }

    private static String percent(double share) {
        return LanguageModLoader.format("gbh_percent", Math.round(share * 100));
    }

    private static String offices(Body b) {
        List<String> out = new ArrayList<>();
        for (LivingHistoryData.Office o : b.offices()) {
            out.add(word("gbh_office_", o.id()));
        }
        return String.join(", ", out);
    }

    /** ARG67R-06: the name the body bore on the date (the AFA of 1967 is the Asociacion del Futbol Argentino) */
    private String datedName(Body b) {
        String dated = data.nameOn(b.id(), date);
        return dated == null ? b.name() : dated;
    }

    /** ARG67R-06: the career's country: its bodies are listed first */
    public BodiesTreeTable withHomeCountry(String country) {
        this.homeCountry = country;
        rebuild();
        return this;
    }

    private String homeCountry;

    private String bodyName(String id) {
        Body b = data.body(id);
        return b == null ? word("gbh_member_", id) : datedName(b);
    }

    /** the bundle word for {@code prefix + id}, else the id with a capital (data the bundle does not know yet) */
    private static String word(String prefix, String id) {
        if (id == null) {
            return null;
        }
        String v = LanguageModLoader.getValue(prefix + id);
        if (!v.equals(prefix + id)) {
            return v;
        }
        String s = id.replace('-', ' ');
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
