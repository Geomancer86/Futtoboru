package com.rndmodgames.futtoboru.tables.club;

import java.time.LocalDateTime;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.SpecialTrainingWeek;
import com.rndmodgames.futtoboru.data.TrainingGrid;
import com.rndmodgames.futtoboru.data.TrainingWeekReport;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.training.AwayVenues;
import com.rndmodgames.futtoboru.engine.training.SessionLead;
import com.rndmodgames.futtoboru.engine.team.MatchFitness;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.engine.training.IndividualTraining;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.MethodArrivals;
import com.rndmodgames.futtoboru.engine.training.TrainingMethods;
import com.rndmodgames.futtoboru.engine.training.TrainingGrids;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.SideBySide;
import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * G-09: the Training screen of the player's club (club menu): the trainer and the squad's condition in words, the
 * week's plan (an activity a day Monday to Saturday, Sunday rest) and its intensity, a special week away before the
 * next cup tie, and what the last weeks did, in period words. TR-2: the plan is a week grid (a morning and an
 * afternoon a day, each with its pace), with the trainer's forecast of each day in words and stars and a why line,
 * applied to every week or to this week only.
 */
public class TrainingScreenTable extends VisTable {

    private static final String[] DAY_KEYS = { "training_day_mon", "training_day_tue", "training_day_wed",
            "training_day_thu", "training_day_fri", "training_day_sat" };
    /** Bundle key prefixes of the data ids (keys in all four bundles, checked by TrainingTests). */
    private static final String CAPTAIN_WORD = "training_captain_";
    private static final String ACTIVITY = "training_activity_";
    private static final String INTENSITY = "training_intensity_";
    private static final String TEMPLATE = "training_template_";
    /** UXP-11: the template's effect in words (keys in all four bundles for every template id) */
    private static final String TEMPLATE_EFFECT = "uxp11_effect_";
    private static final String METHOD = "training_method_";
    private static final String METHOD_KIND = "training_method_kind_";
    private static final String METHOD_WHY = "training_method_why_";
    private static final String METHOD_LATER = "training_method_later_";
    private static final String BOOKING = "training_booking_";
    private static final String WEEK_NAME = "training_week_name_";
    private static final String WEEK_EXAMPLE = "training_week_example_";
    private static final String WEEK_WHY = "training_week_why_";
    /** TR-2: the grid's key prefixes (keys in all four bundles, checked by TrainingGridTests) */
    private static final String WHY_AM = "training_grid_why_am_";
    private static final String WHY_PM = "training_grid_why_pm_";
    private static final String GRID_LEGS = "training_grid_legs_";
    private static final String GRID_SHARP = "training_grid_sharp_";
    private static final String GRID_RISK = "training_grid_risk_";
    private static final String GRID_PACE = "training_grid_pace_";

    private final Futtoboru game;
    /** The last booking's answer (shown once after the button). */
    private Training.Booking lastBooking;
    /** TR-2: the grid being edited, not yet applied (null: none). */
    private TrainingGrid draft;
    /** TRN-01: the committee's last answer about an applicant (shown once). */
    private TrainerHiring.Outcome lastEngage;

    public TrainingScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** @return the bundle key part of a data id ({@code ball-practice} -> {@code ball_practice}) */
    static String keyOf(String id) {
        return id.replace('-', '_');
    }

    public void updateDynamicComponents() {
        clear();
        SaveGame current = game.getSession().getGame();
        Club club = current != null ? current.getCurrentClub() : null;
        if (club == null) {
            add(new WrapLabel(text("club_none_selected"))).pad(UiTheme.space("lg"));
            return;
        }
        TrainingRules rules = TrainingRules.of(game.getSession().database());
        ClubTraining training = Training.of(club);
        int year = current.getGameDate().getYear();

        VisTable body = new VisTable(true);
        // FIX-TRAINUI: the page is held in a pane that cannot scroll sideways, so the grid must stay left-anchored;
        // a Table centres its rows by default, which (when a row is wider than the panel) spilled the left columns
        // over the nav. Anchoring top-left keeps every column inside the panel.
        body.top().left();
        VisLabel header = new WrapLabel(LanguageModLoader.format("training_title", club.getName()));
        header.setFontScale(UiTheme.fontScale("heading"));
        header.setColor(UiTheme.color("text.heading"));
        body.add(header).colspan(2).left().padBottom(UiTheme.space("xs"));
        body.row();
        // RES-03b: the page is a flow of cards, side by side where the window is wide (one column at 1280)
        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md")).columnCap(780f);
        body.add(flow).colspan(2).growX().left();
        body.row();
        final VisTable whole = body;
        // UXP-11: the action card (one primary with its why line) and the men who need attention come first
        com.rndmodgames.futtoboru.menu.MainMenuManager deskMenu = game.getGameEngine() == null ? null
                : game.getGameEngine().getMainMenuManager();
        flow.with(TrainingDesk.actions(current, club, deskMenu, rules, this::updateDynamicComponents));
        flow.with(TrainingDesk.attention(club, deskMenu));
        body = card(flow);

        // the trainer and the men
        Person trainer = StaffRoles.trainerOf(current, club);
        int skill = Training.trainerSkill(current, club, TrainingRules.PHYSICAL);
        if (trainer != null) {
            // UI-LINKS-A (LINK-02): his name opens his person page; STARS-02 (D46): his words and the committee's stars
            com.rndmodgames.futtoboru.menu.MainMenuManager menu = game.getGameEngine() == null ? null
                    : game.getGameEngine().getMainMenuManager();
            String name = (trainer.getName() + " " + trainer.getLastname()).trim();
            VisTable value = new VisTable(true);
            value.add(com.rndmodgames.futtoboru.tables.widgets.EntityLink.toPerson(menu, trainer, name)).left()
                    .padRight(UiTheme.space("sm"));
            value.add(PerceptionCard.verdict(text(Training.trainerKey(skill)), trainerStars(skill), null, false)).left();
            pair(body, text("training_trainer"), value);
        } else {
            row(body, text("training_trainer"), text("training_trainer_none"));
        }
        double condition = Training.meanCondition(club, rules);
        row(body, text("training_squad_condition"), text(Training.conditionKey(condition)),
                PerceptionStars.onScale(condition, Training.CONDITION_STAR_CUTS));
        // TR-3a: how fresh and how sharp the men are for Saturday, and what the weather did to today's work
        double fatigue = Fatigue.mean(club);
        row(body, text("training_squad_freshness"), text(Fatigue.wordKey(fatigue)), Fatigue.freshStars(fatigue));
        double edge = Fatigue.meanEdge(club, current.getGameDate().toLocalDate());
        row(body, text("training_squad_sharpness"), text(MatchFitness.wordKey(edge)), MatchFitness.stars(edge));
        Fatigue.Ground ground = Fatigue.groundOn(game.random(), club, current.getGameDate().toLocalDate());
        if (ground != Fatigue.Ground.FINE) {
            wrap(body, text(ground == Fatigue.Ground.FROST ? "training_ground_frost" : "training_ground_heavy"));
        }
        body = card(flow);
        trainerPost(body, current, club);
        market(body, current);
        StaffPostsCard.add(body, current, club, this, this::updateDynamicComponents); // MGR-09: the coaching staff

        plan(card(flow), club, training, rules, year);
        individual(card(flow), current, club, rules);
        lead(card(flow), current, club, training, rules);
        regime(card(flow), current, club, rules, year);
        weekAway(card(flow), current, club, rules);
        note(card(flow), current, club);
        reports(card(flow), training);
        body = whole;
        // FIX-TRAINUI: growX so the body fills the panel width and the grid shrinks its columns to fit (its minimum
        // now fits a 1280-wide window), instead of sitting at an over-wide preferred width and spilling past the panel.
        add(body).growX().top().left().pad(UiTheme.space("md"));
    }

    // ------------------------------------------------------------------------------------- individual work

    /** TR-IND: the picks of the "give a man work" row and a refused request's words (kept across rebuilds). */
    private int indMan;
    private int indKind;
    private int indLength;
    private final String[] indRefused = new String[1];
    /** UXP-18: whether Set was greyed when the section was built */
    private boolean indLocked;

    /** UXP-18: the man or kind picked; the page is rebuilt only when Set turns locked or open */
    private void lockChanged(Club club, List<Player> men, List<IndividualTraining.Kind> kinds) {
        boolean now = IndividualTraining.whyNot(club, men.get(Math.min(indMan, men.size() - 1)),
                kinds.get(Math.min(indKind, kinds.size() - 1)).id()) != null;
        if (now != indLocked) {
            updateDynamicComponents();
        }
    }

    /**
     * TR-IND: the men on work of their own (the work, until when, a Stop button, the week's forecast in words and
     * stars and its why line), then a row to give a man work: the man, the kind, the length, Set.
     */
    private void individual(VisTable body, SaveGame current, Club club, TrainingRules rules) {
        section(body, text("training_ind_title"));
        wrap(body, LanguageModLoader.format("training_ind_hint", IndividualTraining.maxMen()));
        List<Player> men = new ArrayList<>();
        for (Player p : club.getPlayers() != null ? club.getPlayers() : List.<Player>of()) {
            if (p != null && p.getId() != null && p.getPerson() != null) {
                men.add(p);
            }
        }
        boolean any = false;
        for (Player p : men) {
            com.rndmodgames.futtoboru.data.IndividualWork w = IndividualTraining.workOf(club, p);
            if (w == null) {
                continue;
            }
            any = true;
            VisTable cell = new VisTable(true);
            cell.top().left();
            cell.add(new WrapLabel(IndividualWorkPanel.standing(w))).left();
            VisTextButton stop = new VisTextButton(text("training_ind_stop"));
            stop.setName("indStop_" + p.getId());
            stop.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    IndividualTraining.stopByPlayer(club, p);
                    indRefused[0] = null;
                    updateDynamicComponents();
                }
            });
            cell.add(stop).left();
            cell.row();
            cell.add(IndividualWorkPanel.forecast(current, club, p, rules)).colspan(2).left();
            cell.row();
            pair(body, Training.nameOf(p), cell);
        }
        if (!any) {
            wrap(body, text("training_ind_none"));
        }
        if (men.isEmpty()) {
            return;
        }
        String[] names = new String[men.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = Training.nameOf(men.get(i));
        }
        List<IndividualTraining.Kind> kinds = IndividualTraining.kinds();
        String[] kindLabels = new String[kinds.size()];
        for (int i = 0; i < kindLabels.length; i++) {
            kindLabels[i] = IndividualWorkPanel.kindLabel(kinds.get(i).id());
        }
        VisTable pick = new VisTable(true);
        pick.top().left();
        VisSelectBox<String> man = new VisSelectBox<>();
        man.setName("indMan");
        man.setItems(names);
        man.setSelectedIndex(Math.min(indMan, names.length - 1));
        pick.add(man).left().width(UiTheme.size("col.club"));
        VisSelectBox<String> kind = new VisSelectBox<>();
        kind.setName("indKind");
        kind.setItems(kindLabels);
        kind.setSelectedIndex(Math.min(indKind, kindLabels.length - 1));
        pick.add(kind).left().width(UiTheme.size("col.club"));
        pick.row();
        VisSelectBox<String> length = new VisSelectBox<>();
        length.setName("indLength");
        length.setItems(IndividualWorkPanel.lengthLabels());
        length.setSelectedIndex(Math.min(indLength, IndividualTraining.LENGTHS.length - 1));
        pick.add(length).left().width(UiTheme.size("col.club"));
        VisTextButton set = new VisTextButton(text("training_ind_set"));
        set.setName("indSet");
        pick.add(set).left();
        pick.row();
        man.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                indMan = Math.max(0, man.getSelectedIndex());
                lockChanged(club, men, kinds);
            }
        });
        // UXP-18: Set greyed, with the one check Set itself makes and its words
        IndividualTraining.Outcome blocked = IndividualTraining.whyNot(club,
                men.get(Math.min(indMan, men.size() - 1)), kinds.get(Math.min(indKind, kinds.size() - 1)).id());
        indLocked = blocked != null;
        if (blocked != null) {
            set.setDisabled(true);
            com.rndmodgames.futtoboru.ui.UiTooltips.tipText(set, IndividualWorkPanel.refusal(blocked));
        }
        kind.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                indKind = Math.max(0, kind.getSelectedIndex());
                lockChanged(club, men, kinds);
            }
        });
        length.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                indLength = Math.max(0, length.getSelectedIndex());
            }
        });
        set.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Player p = men.get(Math.max(0, man.getSelectedIndex()));
                IndividualTraining.Outcome o = IndividualTraining.setByPlayer(club, p,
                        kinds.get(Math.max(0, kind.getSelectedIndex())).id(),
                        IndividualTraining.LENGTHS[Math.max(0, length.getSelectedIndex())], current.getGameDate());
                indRefused[0] = IndividualWorkPanel.refusal(o);
                updateDynamicComponents();
            }
        });
        pair(body, text("training_ind_man"), pick);
        if (blocked != null && IndividualWorkPanel.refusal(blocked) != null) {
            VisLabel why = new WrapLabel(IndividualWorkPanel.refusal(blocked));
            why.setName("lockwhy.ind");
            why.setWrap(true);
            why.setColor(UiTheme.color("text.muted"));
            body.add(why).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
            body.row();
        } else if (indRefused[0] != null) {
            VisLabel no = new WrapLabel(indRefused[0]);
            no.setName("indRefused");
            no.setWrap(true);
            no.setColor(UiTheme.color("state.negative"));
            body.add(no).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
            body.row();
        }
    }

    // ---------------------------------------------------------------------------------------------- the plan

    private void plan(VisTable body, Club club, ClubTraining training, TrainingRules rules, int year) {
        section(body, text("training_plan"));

        // TRAIN-AUTO: hand the week to the trainer (a standing policy). When on, he sets the week's plan and
        // intensity by rule every Monday, and the secretary is not asked each week until he takes it back.
        final SaveGame current = game.getSession().getGame();
        boolean delegated = com.rndmodgames.futtoboru.engine.inbox.TrainingDelegate.isDelegated(current, club);
        VisCheckBox auto = new VisCheckBox(text("training_auto_toggle"));
        auto.setName("trainAutoToggle");
        auto.setChecked(delegated);
        auto.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (auto.isChecked()) {
                    com.rndmodgames.futtoboru.engine.inbox.TrainingDelegate.delegate(current, club,
                            current.getGameDate());
                } else {
                    com.rndmodgames.futtoboru.engine.inbox.TrainingDelegate.takeBack(current, club);
                }
                updateDynamicComponents();
            }
        });
        body.add(auto).colspan(2).left();
        body.row();
        if (delegated) {
            VisLabel on = new WrapLabel(text("training_auto_on"));
            on.setName("trainAutoNote");
            on.setWrap(true);
            on.setColor(UiTheme.color("text.secondary"));
            body.add(on).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
            body.row();
        }

        String whoKey = training.isChosen() ? "training_plan_own" : "training_plan_era";
        VisLabel who = new WrapLabel(text(whoKey));
        who.setWrap(true);
        who.setColor(UiTheme.color("text.secondary"));
        body.add(who).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
        body.row();

        // TR-2: the week grid, Monday to Saturday by morning and afternoon, each cell a session and its pace, with
        // the trainer's forecast of each day (legs, sharpening, risk) in words and stars and a why line
        java.time.LocalDate today = current.getGameDate().toLocalDate();
        final TrainingGrid grid = draft != null ? draft : TrainingGrids.gridOn(club, today, rules).copy();
        List<TrainingRules.Activity> activities = rules.activities();
        String[] labels = new String[activities.size()];
        String[] pmLabels = new String[activities.size() + 1];
        pmLabels[0] = text("training_grid_pm_none");
        for (int i = 0; i < labels.length; i++) {
            labels[i] = text(ACTIVITY + keyOf(activities.get(i).id()));
            pmLabels[i + 1] = labels[i];
        }
        List<TrainingRules.Intensity> intensities = rules.intensities();
        String[] paces = new String[intensities.size() + 1];
        paces[0] = text("training_grid_pace_week");
        for (int i = 0; i < intensities.size(); i++) {
            paces[i + 1] = text(GRID_PACE + keyOf(intensities.get(i).id()));
        }
        int skill = Training.trainerSkill(current, club, TrainingRules.PHYSICAL);
        java.time.LocalDate monday = TrainingGrids.monday(today);
        for (int d = 0; d < ClubTraining.DAYS; d++) {
            final int weekday = d;
            VisTable cell = new VisTable(true);
            cell.top().left();
            TrainingGrids.DayForecast fc = TrainingGrids.forecast(club, grid, d, monday, rules);
            if (fc.matchDay()) {
                cell.add(Cards.dim(text("training_grid_match_day"))).colspan(3).left();
                cell.row();
            } else {
                cell.add(Cards.dim(text("training_grid_am"))).left().width(UiTheme.size("col.mid"));
                VisSelectBox<String> am = new VisSelectBox<>();
                am.setName("gridAm_" + d);
                am.setItems(labels);
                am.setSelectedIndex(Math.max(0, indexOf(activities, grid.am(d))));
                cell.add(am).left().width(UiTheme.size("col.club"));
                VisSelectBox<String> amPace = paceBox(paces, intensities, grid.amPace(d));
                amPace.setName("gridAmPace_" + d);
                cell.add(amPace).left().width(UiTheme.size("col.long"));
                cell.row();
                am.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        edit(grid).setAm(weekday, activities.get(Math.max(0, am.getSelectedIndex())).id());
                        updateDynamicComponents();
                    }
                });
                amPace.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        edit(grid).setAmPace(weekday, paceOf(intensities, amPace.getSelectedIndex()));
                        updateDynamicComponents();
                    }
                });
                cell.add(Cards.dim(text("training_grid_pm"))).left().width(UiTheme.size("col.mid"));
                VisSelectBox<String> pm = new VisSelectBox<>();
                pm.setName("gridPm_" + d);
                pm.setItems(pmLabels);
                pm.setSelectedIndex(grid.pm(d) == null ? 0 : Math.max(0, indexOf(activities, grid.pm(d))) + 1);
                pm.setDisabled(fc.eve());
                cell.add(pm).left().width(UiTheme.size("col.club"));
                VisSelectBox<String> pmPace = paceBox(paces, intensities, grid.pmPace(d));
                pmPace.setName("gridPmPace_" + d);
                pmPace.setDisabled(fc.eve() || grid.pm(d) == null);
                cell.add(pmPace).left().width(UiTheme.size("col.long"));
                cell.row();
                pm.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        int i = pm.getSelectedIndex();
                        edit(grid).setPm(weekday, i <= 0 ? null : activities.get(i - 1).id());
                        updateDynamicComponents();
                    }
                });
                pmPace.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        edit(grid).setPmPace(weekday, paceOf(intensities, pmPace.getSelectedIndex()));
                        updateDynamicComponents();
                    }
                });
                // FIX-TRAIN960: the three verdicts in a line where they fit, one under another where not
                float gap = Math.max(cell.defaults().getSpaceLeft(), cell.defaults().getSpaceRight());
                SideBySide legsSharp = new SideBySide(PerceptionCard.verdict(text(GRID_LEGS + fc.legsBand()),
                        TrainingGrids.stars(fc.legsBand(), skill), null, false),
                        PerceptionCard.verdict(text(GRID_SHARP + fc.sharpBand()),
                                TrainingGrids.stars(fc.sharpBand(), skill), null, false), gap, 0f, false);
                SideBySide verdicts = new SideBySide(legsSharp, PerceptionCard.verdict(text(GRID_RISK + fc.riskBand()),
                        TrainingGrids.stars(6 - fc.riskBand(), skill), null, false), gap, 0f, false);
                cell.add(verdicts).colspan(3).left().growX();
                cell.row();
            }
            VisLabel why = Cards.dim(whyOf(training, grid, d, fc, rules));
            why.setName("gridWhy_" + d);
            why.setWrap(true);
            cell.add(why).colspan(3).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest());
            cell.row();
            // FIX-TRAIN960: a select box may narrow to its widest item, no further (it is drawn at its own size)
            pair(body, text(DAY_KEYS[d]), UiFit.fit(cell));
        }
        pair(body, text("training_day_sun"), new WrapLabel(text("training_activity_rest")));

        int chosen = 0;
        String now = grid.getIntensity() != null ? grid.getIntensity() : Training.intensityOf(club, year, rules);
        String[] levels = new String[intensities.size()];
        for (int i = 0; i < levels.length; i++) {
            levels[i] = text(INTENSITY + keyOf(intensities.get(i).id()));
            if (intensities.get(i).id().equals(now)) {
                chosen = i;
            }
        }
        VisSelectBox<String> intensity = new VisSelectBox<>();
        intensity.setName("gridWeekPace");
        intensity.setItems(levels);
        intensity.setSelectedIndex(chosen);
        intensity.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                edit(grid).setIntensity(intensities.get(Math.max(0, intensity.getSelectedIndex())).id());
                updateDynamicComponents();
            }
        });
        pair(body, text("training_intensity"), intensity);
        if (draft != null) {
            wrap(body, text("training_grid_unsaved"));
        }

        VisTable buttons = new VisTable(true);
        VisTextButton save = new VisTextButton(text("training_save"));
        save.setName("gridEveryWeek");
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(save, "tip_ux_training_save");
        save.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                TrainingGrids.setGrid(club, grid, true, current.getGameDate());
                draft = null;
                updateDynamicComponents();
            }
        });
        VisTextButton once = new VisTextButton(text("training_grid_this_week"));
        once.setName("gridThisWeek");
        once.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                TrainingGrids.setGrid(club, grid, false, current.getGameDate());
                draft = null;
                updateDynamicComponents();
            }
        });
        VisTextButton era = new VisTextButton(text("training_use_era"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(era, "tip_ux_training_use_era");
        era.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Training.useEraPlan(club);
                draft = null;
                updateDynamicComponents();
            }
        });
        buttons.add(save).left();
        buttons.add(once).left();
        buttons.add(era).left();
        body.add(buttons).colspan(2).left().padTop(UiTheme.space("xs"));
        body.row();

        // TR-2t: a week in one press
        VisTable templates = new VisTable(true);
        for (TrainingRules.Template tpl : rules.templates()) {
            VisTextButton button = new VisTextButton(text(TEMPLATE + keyOf(tpl.id())));
            button.setDisabled(tpl.id().equals(training.getTemplate()));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(button, tpl.id().equals(training.getTemplate())
                    ? "tip_uxp11_template_now" : "tip_uxp11_template_" + keyOf(tpl.id()));
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    Training.applyTemplate(club, tpl.id(), rules);
                    draft = null;
                    updateDynamicComponents();
                }
            });
            templates.add(button).left();
        }
        pair(body, text("training_template_title"), templates);
        String shownTemplate = training.getTemplate();
        if (shownTemplate != null && rules.template(shownTemplate) != null) {
            VisLabel effect = new WrapLabel(text(TEMPLATE_EFFECT + keyOf(shownTemplate)));
            effect.setName(TrainingDesk.EFFECT);
            effect.setColor(UiTheme.color("text.secondary"));
            body.add(effect).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
            body.row();
        }
    }

    // ------------------------------------------------------------------------------- the captain, the walks

    /** TR-5a: hand a day's session to the captain; ask a committee man to the walks; today's line. */
    private void lead(VisTable body, SaveGame current, Club club, ClubTraining training, TrainingRules rules) {
        section(body, text("training_lead_title"));
        Player captain = SessionLead.captainOf(club);
        if (captain == null) {
            row(body, text("training_lead_captain"), text("training_lead_captain_none"));
        } else {
            double lead = SessionLead.leadershipOf(captain);
            int word = lead >= 18 ? 4 : lead >= 14 ? 3 : lead >= 9 ? 2 : 1;
            row(body, text("training_lead_captain"), Training.nameOf(captain) + ": " + text(CAPTAIN_WORD + word),
                    PerceptionStars.onScale(lead, Training.TRAINER_STAR_CUTS));
        }
        // FIX-TRAIN960: Monday to Wednesday and Thursday to Saturday side by side where they fit, stacked where not
        VisTable early = new VisTable(true);
        VisTable late = new VisTable(true);
        for (int d = 0; d < ClubTraining.DAYS; d++) {
            VisTable days = d < ClubTraining.DAYS / 2 ? early : late;
            final int weekday = d;
            VisCheckBox box = new VisCheckBox(text(DAY_KEYS[d]));
            box.setName("captainDay" + d);
            box.setChecked(training.isCaptainDay(d));
            box.setDisabled(captain == null);
            box.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    training.setCaptainDay(weekday, box.isChecked());
                    updateDynamicComponents();
                }
            });
            days.add(box).left();
        }
        pair(body, text("training_lead_hand"), new SideBySide(early, late, 0f, 0f, false));

        List<CommitteeMember> members = club.getCommittee() != null ? club.getCommittee().getMembers()
                : new ArrayList<>();
        if (!members.isEmpty()) {
            String[] names = new String[members.size()];
            int asked = -1;
            LocalDateTime week = Training.weekStartOf(current.getGameDate());
            for (int i = 0; i < names.length; i++) {
                names[i] = members.get(i).getFullName();
                if (names[i].equals(training.getGuest()) && week.equals(training.getGuestWeek())) {
                    asked = i;
                }
            }
            VisSelectBox<String> who = new VisSelectBox<>();
            who.setName("guestBox");
            who.setItems(names);
            who.setSelectedIndex(Math.max(0, asked));
            VisTextButton ask = new VisTextButton(text("training_guest_invite"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(ask, "tip_ux_training_guest_invite");
            ask.setName("guestAsk");
            ask.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    training.setGuest(names[Math.max(0, who.getSelectedIndex())], week);
                    updateDynamicComponents();
                }
            });
            VisTextButton withdraw = new VisTextButton(text("training_guest_withdraw"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(withdraw, "tip_ux_training_guest_withdraw");
            withdraw.setName("guestWithdraw");
            withdraw.setDisabled(asked < 0);
            withdraw.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    training.setGuest(null, null);
                    updateDynamicComponents();
                }
            });
            VisTable asking = new VisTable(true);
            asking.add(who).left();
            asking.add(ask).left();
            asking.add(withdraw).left();
            pair(body, text("training_guest_title"), asking);
            wrap(body, asked >= 0 ? LanguageModLoader.format("training_guest_asked", names[asked])
                    : text("training_guest_none"));
        }
        String today = SessionLead.line(current, club, current.getGameDate().toLocalDate(), rules);
        VisLabel line = new WrapLabel(today != null ? today : text("training_lead_plain"));
        line.setName("leadToday");
        line.setWrap(true);
        line.setColor(UiTheme.color("text.secondary"));
        body.add(line).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
        body.row();
    }

    // ---------------------------------------------------------------------------------------------- the methods

    /** TRN-03a: the trainer's methods: one pick for each kind (the era's only), what it costs and why, his advice. */
    private void regime(VisTable body, SaveGame current, Club club, TrainingRules rules, int year) {
        section(body, text("training_regime"));
        wrap(body, text("training_regime_intro"));
        int men = TrainingMethods.squadSize(club);
        for (String kind : TrainingMethods.KINDS) {
            List<TrainingMethods.Method> options = TrainingMethods.available(club, kind, year);
            String[] labels = new String[options.size()];
            TrainingMethods.Method now = TrainingMethods.methodOf(club, kind, year);
            int chosen = 0;
            for (int i = 0; i < labels.length; i++) {
                TrainingMethods.Method m = options.get(i);
                labels[i] = m.costPence() > 0 ? LanguageModLoader.format("training_method_priced",
                        text(METHOD + keyOf(m.id())), Money.format(Shortlists.pounds(TrainingMethods.weekCostPence(m, men))))
                        : text(METHOD + keyOf(m.id()));
                if (m.id().equals(now.id())) {
                    chosen = i;
                }
            }
            VisSelectBox<String> box = new VisSelectBox<>();
            box.setItems(labels);
            box.setSelectedIndex(chosen);
            box.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    TrainingMethods.set(club, options.get(Math.max(0, box.getSelectedIndex())).id(), year);
                    updateDynamicComponents();
                }
            });
            pair(body, text(METHOD_KIND + kind), box);
            String why = text(METHOD_WHY + keyOf(now.id()));
            if (!TrainingMethods.knows(current, club, now)) {
                why = why + " " + text("training_method_unknown");
            }
            VisLabel whyLabel = new WrapLabel(why);
            whyLabel.setWrap(true);
            whyLabel.setColor(UiTheme.color("text.secondary"));
            // FIX-TRAINUI: the why line on its own full-width row (as the locked-method lines below), not squeezed
            // into two columns at a fixed 600, which widened the whole grid past the panel.
            body.add(whyLabel).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
            body.row();
            // TR-7a: a method of a later year is shown locked, with the year it reaches this club and why not yet
            for (TrainingMethods.Method later : MethodArrivals.locked(club, kind, year)) {
                String key = keyOf(later.id());
                // UXP-18: a greyed pick with a tooltip and its why line (the same arrival check that hides it)
                lockedPick(body, "method." + later.id(), "locked_" + later.id(), text(METHOD + key), LanguageModLoader.format(
                        "training_method_locked", text(METHOD + key), MethodArrivals.arrivalYear(club, later),
                        MethodArrivals.districtName(game.getSession().database(), MethodArrivals.originOf(later)),
                        text(METHOD_LATER + key)));
            }
        }
        int cost = TrainingMethods.weekCostPence(club, year);
        wrap(body, LanguageModLoader.format("training_regime_cost", Money.format(Shortlists.pounds(cost)), men));
        if (Training.of(club).isRegimeLapsed()) {
            wrap(body, text("training_regime_lapsed"));
        }
        if (TrainingMethods.trainer(current, club) != null) {
            int agree = TrainingMethods.agreeing(current, club, year);
            VisTable advice = new VisTable(true);
            advice.add(PerceptionCard.verdict(text(TrainingMethods.fitKey(agree)),
                    PerceptionStars.onScale(agree, TrainingMethods.FIT_CUTS), null, false)).left()
                    .padRight(UiTheme.space("sm"));
            VisTextButton take = new VisTextButton(text("training_regime_take"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(take, "tip_ux_training_regime_take");
            take.setDisabled(agree == TrainingMethods.KINDS.size());
            take.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (!take.isDisabled()) {
                        TrainingMethods.clear(club);
                        for (String id : TrainingMethods.adviceFor(current, club, year).values()) {
                            TrainingMethods.set(club, id, year);
                        }
                        updateDynamicComponents();
                    }
                }
            });
            advice.add(take).left();
            pair(body, text("training_regime_advice"), advice);
        } else {
            lockedPick(body, "advice", "lockwhy.advice", text("training_regime_take"), text("uxp18_lock_advice"));
        }
    }

    /** TR-2: the draft being edited (the shown grid becomes it on the first change) */
    private TrainingGrid edit(TrainingGrid shown) {
        if (draft == null) {
            draft = shown;
        }
        return draft;
    }

    private static VisSelectBox<String> paceBox(String[] paces, List<TrainingRules.Intensity> intensities,
            String pace) {
        VisSelectBox<String> box = new VisSelectBox<>();
        box.setItems(paces);
        int at = 0;
        for (int i = 0; i < intensities.size(); i++) {
            if (intensities.get(i).id().equals(pace)) {
                at = i + 1;
            }
        }
        box.setSelectedIndex(at);
        return box;
    }

    /** @return the pace id of a pace box's index (0: the week's, null) */
    private static String paceOf(List<TrainingRules.Intensity> intensities, int index) {
        return index <= 0 ? null : intensities.get(index - 1).id();
    }

    /** TR-2 (D46): one line on why the day's cells do what they do */
    static String whyOf(ClubTraining training, TrainingGrid grid, int d, TrainingGrids.DayForecast fc,
            TrainingRules rules) {
        if (fc.matchDay()) {
            return text("training_grid_why_match");
        }
        StringBuilder s = new StringBuilder(text(WHY_AM + whyKind(rules.activity(grid.am(d)))));
        if (training.isCaptainDay(d) && !TrainingRules.REST.equals(rules.activity(grid.am(d)).group())) {
            s.append(' ').append(text("training_grid_why_captain"));
        }
        if (fc.eve()) {
            s.append(' ').append(text("training_grid_why_eve"));
        } else if (grid.pm(d) != null) {
            s.append(' ').append(text(WHY_PM + whyKind(rules.activity(grid.pm(d)))));
        }
        return s.toString();
    }

    private static String whyKind(TrainingRules.Activity a) {
        if (TrainingRules.REST.equals(a.group())) {
            return "rest";
        }
        return TrainingRules.TECHNICAL.equals(a.group()) ? "ball" : "sprints".equals(a.id()) ? "sprints" : "runs";
    }

    private static int indexOf(List<TrainingRules.Activity> activities, String id) {
        for (int i = 0; i < activities.size(); i++) {
            if (activities.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    // ----------------------------------------------------------------------------------------- the trainer's post

    /** TRN-01: give notice, advertise, read the applicants, engage one (the committee votes his wage). */
    private void trainerPost(VisTable body, SaveGame current, Club club) {
        if (lastEngage != null) {
            int yes = lastEngage.vote() != null ? lastEngage.vote().yes() : 0;
            int no = lastEngage.vote() != null ? lastEngage.vote().no() : 0;
            String key;
            switch (lastEngage.result()) {
            case ENGAGED:
                key = "training_trainer_result_engaged";
                break;
            case VOTED_DOWN:
                key = "training_trainer_result_voted_down";
                break;
            case NOT_AVAILABLE:
                key = "training_trainer_result_not_available";
                break;
            default:
                key = "training_trainer_result_no_search";
                break;
            }
            String band = lastEngage.vote() != null && lastEngage.vote().bandWeekly() != null
                    ? com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(lastEngage.vote().bandWeekly())
                    : "-"; // FIX-WAGEBAND65: the band is in the club's money
            VisLabel answer = new WrapLabel(LanguageModLoader.format(key, yes, no, band));
            answer.setWrap(true);
            answer.setColor(UiTheme.color(lastEngage.result() == TrainerHiring.Result.ENGAGED ? "state.positive"
                    : "state.warning"));
            body.add(answer).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
            body.row();
            lastEngage = null;
        }
        Person trainer = StaffRoles.trainerOf(current, club);
        TrainerSearch search = TrainerHiring.searchOf(current, club);
        LocalDateTime today = current.getGameDate();
        if (search == null) {
            if (trainer != null) {
                String name = (trainer.getName() + " " + trainer.getLastname()).trim();
                VisTextButton dismiss = new VisTextButton(text("training_trainer_dismiss"));
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(dismiss, "tip_ux_training_trainer_dismiss");
                dismiss.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        SpendConfirm.dismissTrainer(getStage(), name, () -> {
                            TrainerHiring.dismiss(current, club, today);
                            updateDynamicComponents();
                        });
                    }
                });
                body.add(dismiss).colspan(2).left();
                body.row();
            } else {
                advertiseButton(body, current, club, today);
            }
            return;
        }
        if (search.getOutgoing() != null && search.getNoticeEnds() != null) {
            Person out = trainerOf(current, search.getOutgoing());
            wrap(body, LanguageModLoader.format("training_trainer_notice",
                    out != null ? (out.getName() + " " + out.getLastname()).trim() : "?",
                    GameFormat.mediumDate(search.getNoticeEnds().toLocalDate())));
        } else if (trainer == null) {
            wrap(body, text("training_trainer_vacant"));
        }
        if (search.getAdvertised() == null) {
            advertiseButton(body, current, club, today);
            return;
        }
        if (!search.isApplicantsIn()) {
            wrap(body, LanguageModLoader.format("training_trainer_applicants_due",
                    GameFormat.mediumDate(search.getApplicantsDue().toLocalDate())));
            return;
        }
        section(body, text("training_trainer_applicants"));
        for (int i = 0; i < search.getApplicants().size(); i++) {
            Long id = search.getApplicants().get(i);
            Person man = trainerOf(current, id);
            if (man == null) {
                continue;
            }
            VisTable line = new VisTable(true);
            String words = TrainerHiring.describe(current, man, search.getAsks().get(i));
            String poach = TrainerHiring.poachNote(current, search, id);
            if (poach != null) {
                words = words + " " + poach; // TRN-02: another club's trainer, who would leave it
            }
            if (search.getVoted().contains(id)) {
                words = words + " " + text("training_trainer_voted_down_mark");
            }
            VisLabel label = new WrapLabel(words);
            label.setWrap(true);
            line.add(label).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
            // STARS-02 (D46): his skill as stars, as unsure as a letter is
            line.add(PerceptionCard.stars(applicantStars(TrainerHiring.skillOf(man)))).left();
            VisTextButton engage = new VisTextButton(text("training_trainer_engage"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(engage, "tip_ux_training_trainer_engage");
            engage.setDisabled(search.getEngaged() != null || search.getVoted().contains(id));
            engage.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (!engage.isDisabled()) {
                        lastEngage = TrainerHiring.engage(current, club, id, today);
                        updateDynamicComponents();
                    }
                }
            });
            line.add(engage).left();
            body.add(line).colspan(2).left();
            body.row();
        }
        if (search.getEngaged() != null) {
            Person man = trainerOf(current, search.getEngaged());
            wrap(body, LanguageModLoader.format("training_trainer_engaged_line",
                    man != null ? (man.getName() + " " + man.getLastname()).trim() : "?",
                    GameFormat.mediumDate(search.getStartsOn().toLocalDate()),
                    Money.format(Shortlists.pounds(search.getEngagedPence()))));
        }
    }

    /** TRN-02: the trainers out of work whom a club let go, each with the club, the day and the reason. */
    private void market(VisTable body, SaveGame current) {
        section(body, text("training_trainer_market"));
        java.util.List<TrainerHiring.MarketMan> men = TrainerHiring.market(current, TrainerHiring.MARKET_LINES);
        if (men.isEmpty()) {
            wrap(body, text("training_trainer_market_none"));
            return;
        }
        for (TrainerHiring.MarketMan m : men) {
            VisTable line = new VisTable(true);
            VisLabel label = new WrapLabel(TrainerHiring.marketLine(m));
            label.setWrap(true);
            line.add(label).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
            // STARS-02 (D46): known by hearsay, as an applicant is
            line.add(PerceptionCard.stars(applicantStars(TrainerHiring.skillOf(m.man())))).left();
            body.add(line).colspan(2).left();
            body.row();
        }
    }

    private void advertiseButton(VisTable body, SaveGame current, Club club, LocalDateTime today) {
        VisTextButton advertise = new VisTextButton(LanguageModLoader.format("training_trainer_advertise",
                Money.format(Shortlists.pounds(TrainerHiring.advertPence(current, today.toLocalDate())))));
        String whyNot = SpendConfirm.whyNot(club, TrainerHiring.advertPence(current, today.toLocalDate()));
        advertise.setDisabled(whyNot != null);
        advertise.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!advertise.isDisabled()) {
                    SpendConfirm.spend(getStage(), club, TrainerHiring.advertPence(current, today.toLocalDate()), () -> {
                        TrainerHiring.advertise(current, club, today);
                        updateDynamicComponents();
                    });
                }
            }
        });
        body.add(advertise).colspan(2).left();
        body.row();
        if (whyNot != null) {
            wrap(body, whyNot);
        }
    }

    private static Person trainerOf(SaveGame current, Long id) {
        for (Person p : current.getAllPersons()) {
            if (p != null && id != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------ the week away

    private void weekAway(VisTable body, SaveGame current, Club club, TrainingRules rules) {
        section(body, text("training_week_away"));
        if (lastBooking != null) {
            VisLabel answer = new WrapLabel(text(BOOKING + lastBooking.name().toLowerCase()));
            answer.setColor(UiTheme.color(lastBooking == Training.Booking.BOOKED ? "state.positive" : "state.warning"));
            body.add(answer).colspan(2).left();
            body.row();
            lastBooking = null;
        }
        Match tie = Training.bookableTie(club, current.getGameDate().toLocalDate(), rules);
        if (tie == null) {
            wrap(body, text("training_week_no_tie"));
        } else {
            Long otherId = club.getId().equals(tie.getHomeClubId()) ? tie.getAwayClubId() : tie.getHomeClubId();
            Club other = current.getClubById(otherId);
            wrap(body, LanguageModLoader.format("training_week_tie", other != null ? other.getName() : "",
                    GameFormat.mediumDate(tie.getMatchDateTime().toLocalDate())));
        }
        SpecialTrainingWeek booked = Training.bookedFor(club, tie);
        if (booked != null) {
            wrap(body, LanguageModLoader.format("training_week_booked",
                    text(WEEK_NAME + keyOf(booked.getWeek())),
                    GameFormat.mediumDate(booked.getStart().toLocalDate()),
                    GameFormat.mediumDate(booked.getEnd().toLocalDate()),
                    Money.format(Shortlists.pounds(booked.getTotalPence()))));
            if (booked.getResort() != null) {
                wrap(body, LanguageModLoader.format("training_week_resort", booked.getResort()));
            }
            return;
        }
        for (TrainingRules.Week w : AwayVenues.offers(rules)) {
            Training.Quote q = Training.quote(club, w.id(), current.getGameDate(), rules);
            VisTable line = new VisTable(true);
            VisLabel name = new WrapLabel(LanguageModLoader.format("training_week_offer",
                    text(WEEK_NAME + keyOf(w.id())), text(AwayVenues.exampleKey(w, current.getGameDate().getYear(), WEEK_EXAMPLE + keyOf(w.id()))),
                    q != null ? Money.format(Shortlists.pounds(q.totalPence())) : "-") + " "
                    + awayDetail(current, club, rules, w, q));
            name.setWrap(true);
            line.add(name).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
            VisTextButton book = new VisTextButton(text("training_week_book"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(book, "tip_ux_training_week_book");
            // UXP-18: the offer stays, greyed, with what it needs (the check the booking itself makes)
            Training.Booking no = Training.whyNotBook(club, w.id(), current.getGameDate(), rules);
            if (no != null) {
                book.setName("lock.away." + w.id());
                book.setDisabled(true);
                com.rndmodgames.futtoboru.ui.UiTooltips.tipText(book, text("uxp18_lock_away") + " "
                        + text(BOOKING + no.name().toLowerCase()));
            }
            book.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    lastBooking = Training.requestWeek(current, club, w.id(), current.getGameDate(), rules,
                            game.getGameEngine() != null ? game.getGameEngine().getMessageManager() : null);
                    updateDynamicComponents();
                }
            });
            line.add(book).left();
            body.add(line).colspan(2).left();
            body.row();
            if (no != null) {
                VisLabel why = new WrapLabel(text("uxp18_lock_away") + " " + text(BOOKING + no.name().toLowerCase()));
                why.setName("lockwhy.away." + w.id());
                why.setWrap(true);
                why.setColor(UiTheme.color("text.muted"));
                body.add(why).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
                body.row();
            }
        }
    }

    /**
     * TR-4b: the days, board a man a day, the road, the wages made good, what it gives, the risk of the spree, in
     * words, the why line and whether the committee votes it.
     */
    private static String awayDetail(SaveGame current, Club club, TrainingRules rules, TrainingRules.Week w,
            Training.Quote q) {
        double chance = TrainingMethods.spreeChance(current, club, w.id(), current.getGameDate().getYear(), rules);
        String risk = chance >= 0.008 ? "training_spree_high" : chance >= 0.003 ? "training_spree_some"
                : "training_spree_low";
        AwayVenues.Tier tier = AwayVenues.tier(w.id());
        int days = q != null ? q.days() : w.days();
        String gain = tier == null || tier.conditionMul() <= 1 && tier.spiritsMul() <= 1 ? "training_gain_modest"
                : tier.conditionMul() > 1 ? "training_gain_best" : "training_gain_good";
        String vote = "";
        if (q != null) {
            vote = q.needsVote()
                    ? LanguageModLoader.format("training_week_vote",
                            Money.format(Shortlists.pounds(AwayVenues.committeeBandPence())),
                            text(Motions.forecastBooking(club, q.totalPence())))
                    : LanguageModLoader.format("training_week_no_vote",
                            Money.format(Shortlists.pounds(AwayVenues.committeeBandPence())));
        }
        return LanguageModLoader.format("training_week_detail", days,
                tier != null ? Money.format(Shortlists.pounds(tier.perManDayPence())) : "-",
                text(tier != null && tier.travelDays() > 0 ? "training_travel_1" : "training_travel_0"),
                Money.format(Shortlists.pounds(Training.awayWagesPence(club, days))), text(gain), text(risk),
                text(WEEK_WHY + keyOf(w.id())) + " " + vote);
    }

    // ------------------------------------------------------------------------------------------- the reports

    private void note(VisTable body, SaveGame current, Club club) {
        String note = Training.latestNote(current, club, TrainingRules.of(game.getSession().database()));
        section(body, text("trainer_note_heading"));
        wrap(body, note != null ? note : text("trainer_note_none"));
    }

    private void reports(VisTable body, ClubTraining training) {
        section(body, text("training_reports"));
        List<TrainingWeekReport> weeks = new ArrayList<>();
        if (training.getCurrent() != null) {
            weeks.add(training.getCurrent());
        }
        for (int i = training.getReports().size() - 1; i >= 0; i--) {
            weeks.add(training.getReports().get(i));
        }
        if (weeks.isEmpty()) {
            wrap(body, text("training_reports_none"));
            return;
        }
        // FIX-TRAINUI: the five-column reports grid lives in its own table added as one cell, so its fifth column
        // (injuries) does not add a column to the main grid and push the page past the right of the panel.
        VisTable grid = new VisTable(true);
        for (String key : new String[] { "training_col_week", "training_col_condition", "training_col_fatigue",
                "training_col_effect", "training_col_injuries" }) {
            VisLabel col = WrapLabel.wrapped(text(key));
            col.setColor(UiTheme.color("text.secondary"));
            reportCell(grid, col);
        }
        grid.row();
        boolean first = training.getCurrent() != null;
        for (TrainingWeekReport r : weeks) {
            String week = first ? text("training_this_week")
                    : GameFormat.mediumDate(r.getWeekStart().toLocalDate());
            String special = r.getSpecial() != null
                    ? " " + LanguageModLoader.format("training_week_was_away",
                            text(WEEK_NAME + keyOf(r.getSpecial())))
                    : "";
            reportCell(grid, WrapLabel.wrapped(week + special));
            reportCell(grid, WrapLabel.wrapped(r.getCondition() != null
                    ? text(Training.conditionKey(r.getCondition())) : text("training_condition_pending")));
            reportCell(grid, WrapLabel.wrapped(r.getFatigue() != null ? text(Fatigue.wordKey(r.getFatigue()))
                    : text("training_condition_pending")));
            reportCell(grid, WrapLabel.wrapped(text(Training.effectKey(r))));
            reportCell(grid, WrapLabel.wrapped(r.getInjuries() == 0 ? text("training_injuries_none")
                    : LanguageModLoader.format("training_injuries_some", r.getInjuries())));
            grid.row();
            first = false;
        }
        // FIX-TRAIN960: five fixed columns that wrap their words and may narrow (UiFit) to fit a 960x540 panel
        UiFit.fit(grid);
        body.add(grid).colspan(2).left();
        body.row();
    }

    // ------------------------------------------------------------------------------------------------ layout

    /** a cell of the reports grid: a {@code col.label} column, its words wrapping inside */
    private static void reportCell(VisTable grid, VisLabel label) {
        grid.add(label).left().top().width(UiTheme.size("col.label"));
    }

    private static void row(VisTable body, String label, String value) {
        pair(body, label, new WrapLabel(value));
    }

    /** STARS-02 (D46): a row whose value is a judgement: its words, then its stars */
    private static void row(VisTable body, String label, String value, PerceptionStars.Rating stars) {
        pair(body, label, PerceptionCard.verdict(value, stars, null, false));
    }

    /**
     * FIX-TRAINUI / FIX-TRAIN960 (D31): a row of the page, its label in a fixed {@code col.wide} column (a long label
     * wraps inside it) and its value beside it where the panel is wide enough, under it where not: a 960x540 window
     * gives a ~650 panel, and the week's plan and the regime's picks beside a 200 label wanted ~890.
     */
    private static void pair(VisTable body, String label, Actor value) {
        VisLabel text = Cards.dim(label);
        text.setWrap(true);
        VisTable holder = new VisTable();
        holder.top().left();
        holder.add(text).left().top().width(UiTheme.size("col.wide"));
        float gap = Math.max(body.defaults().getSpaceLeft(), body.defaults().getSpaceRight());
        body.add(new SideBySide(holder, value, gap, 0f, false)).colspan(2).left().growX();
        body.row();
    }

    /** STARS-02: the trainer's skill as the committee knows it (they see him at work every week): exact stars */
    public static PerceptionStars.Rating trainerStars(int skill) {
        return skill < 0 ? PerceptionStars.NONE
                : PerceptionStars.onScale(skill, Training.TRAINER_STAR_CUTS);
    }

    /**
     * STARS-02: an applicant's skill as the secretary reads it from his letter and his name in the game: a range
     * {@link Training#HEARSAY_POINTS} either side of the truth, so the stars show the doubt (no new draw).
     */
    public static PerceptionStars.Rating applicantStars(int skill) {
        return PerceptionStars.onScale(com.rndmodgames.futtoboru.engine.recruitment.Perception.seen(
                skill - Training.HEARSAY_POINTS, skill + Training.HEARSAY_POINTS, skill), Training.TRAINER_STAR_CUTS);
    }

    private static void wrap(VisTable body, String value) {
        VisLabel label = new WrapLabel(value);
        label.setWrap(true);
        body.add(label).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
        body.row();
    }

    /** RES-03b: a new card in the flow, laid out like the page's two-column body */
    private static VisTable card(com.rndmodgames.futtoboru.ui.CardFlow flow) {
        VisTable c = Cards.card();
        flow.with(c);
        return c;
    }

    /**
     * UXP-18: a pick the secretary cannot make now: a greyed button (named {@code lock.<id>}) with a tooltip and the
     * why line under it (named {@code lockwhy.<id>}), so a locked pick never vanishes without a word.
     */
    private static void lockedPick(VisTable body, String id, String whyName, String pick, String why) {
        VisTextButton button = new VisTextButton(pick);
        button.setName("lock." + id);
        button.setDisabled(true);
        com.rndmodgames.futtoboru.ui.UiTooltips.tipText(button, why);
        body.add(button).colspan(2).left();
        body.row();
        VisLabel line = new WrapLabel(why);
        line.setName(whyName);
        line.setWrap(true);
        line.setColor(UiTheme.color("text.muted"));
        body.add(line).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
        body.row();
    }

    private static void section(VisTable body, String title) {
        if (body.getRows() > 0) {
            body.addSeparator().colspan(2).padTop(UiTheme.space("sm")).padBottom(UiTheme.space("xs"));
            body.row();
        }
        VisLabel header = new WrapLabel(title);
        header.setFontScale(UiTheme.fontScale("subheading"));
        header.setColor(UiTheme.color("text.heading"));
        body.add(header).colspan(2).left();
        body.row();
    }
}
