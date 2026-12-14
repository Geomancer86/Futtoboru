package com.rndmodgames.futtoboru.tables.authority;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.era.Advisors;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-15 (D89): a president's advisors of one body: a card per portfolio with the man who holds it (his alignment in
 * words, his skill in words and 1-5 stars, his wage) and a dismiss button, or, for a vacant one, a hire picker: the
 * alignment cell to look in and three candidates priced by cell and skill, hired within the body's advisors' budget.
 * Stars follow the observer (D46): a candidate not yet known shows his stars with a doubt, a man he employs exactly.
 */
public class AdvisorsPanel extends VisTable {

    /** headless tests find the panel, the hire button of a vacant portfolio and the cell picker by these names */
    public static final String PANEL_NAME = "advisors-panel";
    public static final String OPEN_PREFIX = "advisor-open-";
    public static final String CELL_PICKER = "advisor-cell";
    public static final String HIRE_PREFIX = "advisor-hire-";
    public static final String DISMISS_PREFIX = "advisor-dismiss-";

    /** bundle key prefixes (the portfolio, the reason or the alignment cell follows) */
    private static final String PORTFOLIO_KEY = "asm15_portfolio_";
    private static final String WHY_KEY = "asm15_why_";
    private static final String ALIGN_KEY = "asm15_align_";

    /** the doubt, in attribute points, about a man not yet employed */
    private static final float DOUBT = 2f;
    private static final float[] CUTS = { 7f, 11f, 15f, 19f };

    private final SaveGame save;
    private final LivingHistoryData data;
    private final Body body;
    private final LocalDate today;
    private final RandomSource rng;
    private final Runnable changed;
    private String open;
    private int cell;

    public AdvisorsPanel(SaveGame save, LivingHistoryData data, Body body, LocalDate today, RandomSource rng,
            Runnable changed) {
        super(false);
        this.save = save;
        this.data = data;
        this.body = body;
        this.today = today;
        this.rng = rng;
        this.changed = changed;
        setName(PANEL_NAME);
        build();
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** POL67-03: the why of a refused hire; a wage over the allowance says how far over, in money */
    private String whyText(String why, Advisors.Candidate c) {
        if ("budget".equals(why)) {
            return LanguageModLoader.format("fixpol67_why_budget_short", GameFormat.money(BigDecimal.valueOf(c.wage())),
                    GameFormat.money(BigDecimal.valueOf(Math.max(0, Advisors.room(save, Advisors.PLAYER, body.id())))),
                    GameFormat.money(BigDecimal.valueOf(Advisors.shortfall(save, Advisors.PLAYER, body.id(), c))));
        }
        return text(WHY_KEY + why);
    }

    private void build() {
        clear();
        top().left();
        defaults().left();
        add(new WrapLabel(LanguageModLoader.format("asm15_budget", GameFormat.money(BigDecimal.valueOf(
                Advisors.committed(save, Advisors.PLAYER, body.id()))), GameFormat.money(BigDecimal.valueOf(Advisors.budget())),
                GameFormat.money(BigDecimal.valueOf(Advisors.paid(save, Advisors.PLAYER, body.id())))))).growX()
                        .padBottom(UiTheme.space("xs")).row();
        Map<String, Advisors.Advisor> held = Advisors.held(save, Advisors.PLAYER, body.id());
        for (String portfolio : Advisors.portfolios()) {
            add(card(portfolio, held.get(portfolio))).growX().padBottom(UiTheme.space("xs")).row();
        }
    }

    private VisTable card(String portfolio, Advisors.Advisor a) {
        VisTable t = new VisTable(false);
        t.setBackground(CompetitionUi.card());
        t.pad(UiTheme.space("xs"));
        t.top().left();
        t.defaults().left();
        t.add(PerceptionCard.strong(text(PORTFOLIO_KEY + portfolio))).growX().row();
        if (a != null) {
            t.add(new WrapLabel(LanguageModLoader.format("asm15_held", a.name(), alignment(a.law(), a.ethic()),
                    GameFormat.money(BigDecimal.valueOf(a.wage()))))).growX().row();
            t.add(skill(a.skill(), 0f)).row();
            VisTextButton dismiss = new VisTextButton(text("asm15_dismiss"));
            dismiss.setName(DISMISS_PREFIX + portfolio);
            dismiss.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    Advisors.dismiss(save, Advisors.PLAYER, body.id(), portfolio);
                    refresh();
                }
            });
            t.add(dismiss).padTop(UiTheme.space("xxs")).row();
        } else if (!portfolio.equals(open)) {
            t.add(CompetitionUi.dim(text("asm15_vacant"))).row();
            VisTextButton hire = new VisTextButton(text("asm15_hire"));
            hire.setName(OPEN_PREFIX + portfolio);
            hire.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    open = portfolio;
                    refresh();
                }
            });
            t.add(hire).padTop(UiTheme.space("xxs")).row();
        } else {
            t.add(candidates(portfolio)).growX().row();
        }
        return t;
    }

    private VisTable candidates(String portfolio) {
        VisTable t = new VisTable(false);
        t.top().left();
        t.defaults().left();
        List<Advisors.Cell> cells = Advisors.cells();
        VisSelectBox<String> picker = new VisSelectBox<>();
        picker.setName(CELL_PICKER);
        String[] items = new String[cells.size()];
        for (int i = 0; i < items.length; i++) {
            items[i] = alignment(cells.get(i).law(), cells.get(i).ethic());
        }
        picker.setItems(items);
        picker.setSelectedIndex(Math.min(cell, items.length - 1));
        picker.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                cell = picker.getSelectedIndex();
                refresh();
            }
        });
        t.add(new WrapLabel(text("asm15_alignment_pick"))).growX().row();
        t.add(picker).padBottom(UiTheme.space("xxs")).row();
        Advisors.Cell chosen = cells.get(Math.min(cell, cells.size() - 1));
        int n = 0;
        for (Advisors.Candidate c : Advisors.candidates(data, body, portfolio, chosen.law(), chosen.ethic(), today, rng)) {
            VisTable row = new VisTable(false);
            row.left();
            row.add(new WrapLabel(LanguageModLoader.format("asm15_candidate", c.name(),
                    GameFormat.money(BigDecimal.valueOf(c.wage()))))).growX().row();
            row.add(skill(c.skill(), DOUBT)).row();
            VisTextButton hire = new VisTextButton(text("asm15_hire_him"));
            hire.setName(HIRE_PREFIX + portfolio + "-" + n++);
            String why = Advisors.why(save, Advisors.PLAYER, body.id(), portfolio, c);
            hire.setDisabled(why != null);
            if (why != null) {
                row.add(new WrapLabel(whyText(why, c))).growX().row();
            }
            hire.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    if (!hire.isDisabled() && Advisors.hire(save, data, body, Advisors.PLAYER, portfolio, c, today) == null) {
                        open = null;
                        refresh();
                    }
                }
            });
            row.add(hire).padBottom(UiTheme.space("xs")).row();
            t.add(row).growX().row();
        }
        VisTextButton close = new VisTextButton(text("asm15_close"));
        close.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                open = null;
                refresh();
            }
        });
        t.add(close).row();
        return t;
    }

    /** the skill in words and stars: exact for a man he employs, with a doubt for a man he only sees */
    private static VisTable skill(int skill, float doubt) {
        Perception.Range r = Perception.seen(skill - doubt, skill + doubt, skill);
        PerceptionStars.Rating rating = doubt <= 0 ? PerceptionStars.exact(skill)
                : PerceptionStars.around(skill, new double[] { CUTS[0], CUTS[1], CUTS[2], CUTS[3] }, doubt);
        return PerceptionCard.verdict(text(Perception.bandKey(r)), rating, null, false);
    }

    /** the alignment in words ("Lawful good", "True neutral") */
    static String alignment(String law, String ethic) {
        return text(ALIGN_KEY + law + "_" + ethic);
    }

    private void refresh() {
        build();
        if (changed != null) {
            changed.run();
        }
    }
}
