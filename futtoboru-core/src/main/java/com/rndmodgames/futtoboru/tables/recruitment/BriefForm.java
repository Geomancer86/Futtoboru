package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisDialog;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisSlider;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Continent;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SigningBrief;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.recruitment.SigningBriefs;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * BRIEF-01 (QOL_SIGNINGS_1210 section 3): the form of a signing brief, every filter on one page: the places, the role
 * (first choice, squad man, prospect), the age range, nationality or region, a floor for each key attribute in words
 * and stars (D46), the fee and wage caps (never above what the club's transfer and wage budgets allow), the deadline
 * and "sign automatically". It says who gets the brief (the holder of the club's transfer-fees power) and files it
 * with a letter. Esc closes (one modal, {@link UiDialogs}). The page scrolls down, never sideways.
 */
public final class BriefForm extends VisDialog {

    public static final String NAME = "brief-form";
    public static final String POSITION_PREFIX = "brief-pos-";
    public static final String ROLE = "brief-role";
    public static final String MIN_AGE = "brief-min-age";
    public static final String MAX_AGE = "brief-max-age";
    public static final String NATION = "brief-nation";
    public static final String ATTR_PREFIX = "brief-attr-";
    public static final String FEE = "brief-fee";
    public static final String WAGE = "brief-wage";
    public static final String DEADLINE = "brief-deadline";
    public static final String AUTO = "brief-auto";
    public static final String FILE = "brief-file";
    public static final String CANCEL = "brief-cancel";
    public static final String PROBLEM = "brief-problem";
    public static final String HOLDER = "brief-holder";

    private static final int SLIDER_STEPS = 20;

    private final SaveGame save;
    private final Club club;
    private final LocalDateTime now;
    private final SigningBrief brief;
    private final Runnable filed;
    private final List<String> nations = new ArrayList<>();
    private final List<VisCheckBox> placeBoxes = new ArrayList<>();
    private final List<Position> places;
    private final VisLabel problem = new WrapLabel("");
    private VisSelectBox<String> role;
    private VisSelectBox<String> nation;
    private VisSelectBox<String> deadline;
    private final List<VisSelectBox<String>> attrBoxes = new ArrayList<>();
    private VisSlider minAge;
    private VisSlider maxAge;
    private VisSlider fee;
    private VisSlider wage;
    private VisCheckBox auto;
    private long feeStep = 1;
    private long wageStep = 1;

    private BriefForm(SaveGame save, Club club, LocalDateTime now, Runnable filed) {
        super(LanguageModLoader.getValue("brief_form_title"));
        this.save = save;
        this.club = club;
        this.now = now;
        this.filed = filed;
        this.brief = SigningBriefs.draft(save, club, now.toLocalDate());
        this.places = SigningBriefs.positionsFor(club);
        setModal(true);
        setMovable(false);
    }

    /** opens the form on {@code stage}; {@code filed} runs after a brief is filed (the panel redraws) */
    public static BriefForm open(Stage stage, SaveGame save, Club club, Runnable filed) {
        if (stage == null || save == null || club == null) {
            return null;
        }
        LocalDateTime now = save.getGameDate() != null ? save.getGameDate() : LocalDateTime.now();
        BriefForm form = new BriefForm(save, club, now, filed);
        form.build(stage.getHeight());
        UiDialogs.show(stage, form);
        form.centerWindow();
        return form;
    }

    private void build(float stageHeight) {
        setName(NAME);
        VisTable t = new VisTable(true);
        float wide = UiTheme.size("col.wide");
        VisLabel to = new WrapLabel(LanguageModLoader.format("brief_form_to",
                SigningBriefs.holderText(save, club, SigningBriefs.holderOf(save, club))));
        to.setName(HOLDER);
        to.setWrap(true);
        t.add(to).left().colspan(2).width(UiTheme.size("panel.list")).minWidth(WrapLabel.narrowest()).row();

        // the places
        t.add(heading("brief_form_places")).left().top();
        VisTable grid = new VisTable(true);
        int n = 0;
        for (Position p : places) {
            VisCheckBox box = new VisCheckBox(LanguageModLoader.getValue(p.labelKey(now.toLocalDate())));
            box.setName(POSITION_PREFIX + p.name());
            placeBoxes.add(box);
            grid.add(box).left();
            if (++n % 3 == 0) {
                grid.row();
            }
        }
        t.add(grid).left().row();

        // the role
        role = new VisSelectBox<>();
        role.setName(ROLE);
        String[] roleWords = new String[SigningBriefs.ROLES.size()];
        for (int i = 0; i < roleWords.length; i++) {
            roleWords[i] = LanguageModLoader.getValue(SigningBriefs.roleKey(SigningBriefs.ROLES.get(i)));
        }
        role.setItems(roleWords);
        t.add(heading("brief_form_role")).left();
        t.add(role).left().width(wide).row();

        // the ages
        minAge = ageSlider(MIN_AGE, brief.getMinAge());
        maxAge = ageSlider(MAX_AGE, brief.getMaxAge());
        t.add(heading("brief_form_age")).left();
        VisTable ages = new VisTable(true);
        VisLabel ageText = new WrapLabel("");
        Runnable showAges = () -> ageText.setText(LanguageModLoader.format("brief_form_age_range",
                (int) minAge.getValue(), (int) maxAge.getValue()));
        minAge.addListener(changed(showAges));
        maxAge.addListener(changed(showAges));
        showAges.run();
        ages.add(minAge).width(wide / 2f);
        ages.add(maxAge).width(wide / 2f);
        ages.add(ageText).left();
        t.add(ages).left().row();

        // nationality or region
        nation = new VisSelectBox<>();
        nation.setName(NATION);
        List<String> words = new ArrayList<>();
        addNation(words, SigningBrief.NATION_ANY, LanguageModLoader.getValue("brief_nation_any"));
        addNation(words, SigningBrief.NATION_HOME, LanguageModLoader.getValue("brief_nation_home"));
        addNation(words, SigningBrief.NATION_ABROAD, LanguageModLoader.getValue("brief_nation_abroad"));
        DatabaseLoader db = DatabaseLoader.getInstance();
        if (db != null) {
            for (Continent c : db.getContinents()) {
                if (c.getDataId() != null && c.getName() != null) {
                    addNation(words, "continent:" + c.getDataId(), LanguageModLoader.format("brief_nation_region", c.getName()));
                }
            }
            List<Country> countries = new ArrayList<>(db.getCountries());
            countries.sort(java.util.Comparator.comparing(c -> c.getNameOn(now.toLocalDate()) == null ? "" : c.getNameOn(now.toLocalDate())));
            for (Country c : countries) {
                if (c.getDataId() != null && c.getNameOn(now.toLocalDate()) != null) {
                    addNation(words, "country:" + c.getDataId(), c.getNameOn(now.toLocalDate()));
                }
            }
        }
        nation.setItems(words.toArray(new String[0]));
        t.add(heading("brief_form_nation")).left();
        t.add(nation).left().width(wide).row();

        // the attribute floors, in words and stars
        t.add(heading("brief_form_attributes")).left().top();
        VisTable attrs = new VisTable(true);
        int k = 0;
        for (String a : SigningBriefs.ATTRIBUTES) {
            VisSelectBox<String> box = new VisSelectBox<>();
            box.setName(ATTR_PREFIX + a);
            String[] opts = new String[6];
            opts[0] = LanguageModLoader.getValue("brief_attr_any");
            for (int s = 1; s <= 5; s++) {
                String bandKey = "perceive_band_" + s;
                opts[s] = PerceptionStars.withText(LanguageModLoader.getValue(bandKey),
                        PerceptionStars.whole(s));
            }
            box.setItems(opts);
            attrBoxes.add(box);
            String attrKey = "attr_" + a;
            attrs.add(new WrapLabel(LanguageModLoader.getValue(attrKey))).left();
            attrs.add(box).left().width(wide * 0.75f);
            if (++k % 2 == 0) {
                attrs.row();
            }
        }
        t.add(attrs).left().row();

        // the caps, inside the budgets
        SigningBriefs.Caps caps = SigningBriefs.caps(save, club);
        long feeMax = caps.fee() != null ? caps.fee() : 0L;
        long wageMax = caps.wage() != null ? caps.wage()
                : Math.max(0L, ContractTerms.wageBill(club, false).longValue());
        feeStep = Math.max(1L, feeMax / SLIDER_STEPS);
        wageStep = Math.max(1L, wageMax / SLIDER_STEPS);
        fee = moneySlider(FEE, brief.getFeeCap(), feeMax, feeStep);
        wage = moneySlider(WAGE, brief.getWageCap(), wageMax, wageStep);
        VisLabel feeText = new WrapLabel("");
        VisLabel wageText = new WrapLabel("");
        Runnable showMoney = () -> {
            feeText.setText(LanguageModLoader.format("brief_form_fee_of", SigningBriefs.money(club, feeValue()),
                    SigningBriefs.money(club, feeMax)));
            wageText.setText(LanguageModLoader.format("brief_form_wage_of", SigningBriefs.money(club, wageValue()),
                    SigningBriefs.money(club, wageMax)));
        };
        fee.addListener(changed(showMoney));
        wage.addListener(changed(showMoney));
        showMoney.run();
        t.add(heading("brief_form_fee")).left();
        VisTable feeRow = new VisTable(true);
        feeRow.add(fee).width(wide);
        feeRow.add(feeText).left();
        t.add(feeRow).left().row();
        t.add(heading("brief_form_wage")).left();
        VisTable wageRow = new VisTable(true);
        wageRow.add(wage).width(wide);
        wageRow.add(wageText).left();
        t.add(wageRow).left().row();

        // the deadline
        deadline = new VisSelectBox<>();
        deadline.setName(DEADLINE);
        LocalDate today = now.toLocalDate();
        String[] when = new String[SigningBriefs.DEADLINE_DAYS.size()];
        for (int i = 0; i < when.length; i++) {
            int d = SigningBriefs.DEADLINE_DAYS.get(i);
            when[i] = d == 0 ? LanguageModLoader.format("brief_deadline_season", com.rndmodgames.localization.GameFormat.mediumDate(SigningBriefs.deadline(club, today, 0)))
                    : LanguageModLoader.format("brief_deadline_days", d, com.rndmodgames.localization.GameFormat.mediumDate(SigningBriefs.deadline(club, today, d)));
        }
        deadline.setItems(when);
        deadline.setSelectedIndex(when.length - 1);
        t.add(heading("brief_form_deadline")).left();
        t.add(deadline).left().width(wide * 1.5f).row();

        auto = new VisCheckBox(LanguageModLoader.getValue("brief_form_auto"));
        auto.setName(AUTO);
        t.add(auto).left().colspan(2).row();
        VisLabel why = new WrapLabel(LanguageModLoader.getValue("brief_form_auto_why"));
        why.setWrap(true);
        why.setColor(UiTheme.color("text.secondary"));
        t.add(why).left().colspan(2).width(UiTheme.size("panel.list")).minWidth(WrapLabel.narrowest()).row();
        problem.setName(PROBLEM);
        problem.setWrap(true);
        problem.setColor(UiTheme.color("state.negative"));
        t.add(problem).left().colspan(2).width(UiTheme.size("panel.list")).minWidth(WrapLabel.narrowest()).row();

        VisScrollPane pane = new VisScrollPane(t);
        pane.setScrollingDisabled(true, false);
        pane.setFadeScrollBars(false);
        float high = Math.min(UiTheme.size("col.wide") * 2.5f, 0.6f * stageHeight);
        getContentTable().add(pane).width(UiTheme.size("text.wrap") + UiTheme.size("col.short")).height(high).row();

        VisTextButton file = new VisTextButton(LanguageModLoader.getValue("brief_form_file"));
        file.setName(FILE);
        file.addListener(changed(this::file));
        VisTextButton cancel = new VisTextButton(LanguageModLoader.getValue("brief_form_cancel"));
        cancel.setName(CANCEL);
        cancel.addListener(changed(UiDialogs::closeOpen));
        getButtonsTable().add(file);
        getButtonsTable().add(cancel);
        pack();
    }

    private void addNation(List<String> words, String id, String word) {
        nations.add(id);
        words.add(word);
    }

    private VisLabel heading(String key) {
        VisLabel l = new WrapLabel(LanguageModLoader.getValue(key));
        l.setColor(UiTheme.color("text.secondary"));
        return l;
    }

    private VisSlider ageSlider(String name, int value) {
        VisSlider s = new VisSlider(SigningBriefs.YOUNGEST, SigningBriefs.OLDEST, 1, false);
        s.setName(name);
        s.setValue(value);
        return s;
    }

    private VisSlider moneySlider(String name, long value, long max, long step) {
        VisSlider s = new VisSlider(0, Math.max(step, max), step, false);
        s.setName(name);
        s.setValue(value);
        s.setDisabled(max <= 0);
        return s;
    }

    private long feeValue() {
        return Math.round(fee.getValue());
    }

    private long wageValue() {
        return Math.round(wage.getValue());
    }

    private static ChangeListener changed(Runnable action) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        };
    }

    /** what the form holds now, as a brief to file */
    SigningBrief read() {
        SigningBrief b = SigningBriefs.draft(save, club, now.toLocalDate());
        b.setPositions(new ArrayList<>());
        for (int i = 0; i < places.size(); i++) {
            if (placeBoxes.get(i).isChecked()) {
                b.getPositions().add(places.get(i).name());
            }
        }
        b.setRole(SigningBriefs.ROLES.get(Math.max(0, role.getSelectedIndex())));
        b.setMinAge((int) minAge.getValue());
        b.setMaxAge((int) maxAge.getValue());
        b.setNation(nations.get(Math.max(0, nation.getSelectedIndex())));
        for (int i = 0; i < attrBoxes.size(); i++) {
            b.setStars(SigningBriefs.ATTRIBUTES.get(i), attrBoxes.get(i).getSelectedIndex());
        }
        b.setFeeCap(feeValue());
        b.setWageCap(wageValue());
        int days = SigningBriefs.DEADLINE_DAYS.get(Math.max(0, deadline.getSelectedIndex()));
        b.setDeadline(SigningBriefs.deadline(club, now.toLocalDate(), days).toString());
        b.setAutoSign(auto.isChecked());
        return b;
    }

    private void file() {
        SigningBriefs.Result r = SigningBriefs.file(save, club, read(), now);
        if (!r.filed()) {
            problem.setText(LanguageModLoader.getValue(r.problemKey()));
            return;
        }
        UiDialogs.closeOpen();
        if (filed != null) {
            filed.run();
        }
    }
}
