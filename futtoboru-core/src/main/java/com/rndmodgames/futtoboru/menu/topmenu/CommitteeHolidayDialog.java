package com.rndmodgames.futtoboru.menu.topmenu;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiConsumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisDialog;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisRadioButton;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.components.DayPicker;
import com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday;
import com.rndmodgames.futtoboru.engine.holiday.Milestones;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * S2-HOLIDAY: "Let the committee run the club until..." from the top bar's Options: the end of this season (1 May), the
 * start of the next League season (its first Saturday), or a day the secretary writes. Hand over starts the holiday
 * ({@code onStart}); Cancel or Esc closes it.
 */
public final class CommitteeHolidayDialog extends VisDialog {

    /** actor names the tests find the parts by */
    public static final String CHOICE = "holiday-until-";
    public static final String DATE_FIELD = "holiday-date";
    public static final String START = "holiday-start";
    public static final String CANCEL = "holiday-cancel";
    public static final String ERROR = "holiday-error";

    private final LocalDate today;
    private final Milestones.Milestone milestone;
    private final Map<CommitteeHoliday.Until, VisRadioButton> choices = new EnumMap<>(CommitteeHoliday.Until.class);
    private final DayPicker dateField;
    private final VisLabel error = new WrapLabel("");

    public CommitteeHolidayDialog(LocalDate today, BiConsumer<CommitteeHoliday.Until, LocalDate> onStart) {
        this(today, null, onStart);
    }

    /**
     * ARG-PLAY-8 (D71 Q5): with a milestone, a fourth choice "Jump ahead to the next milestone" (the founding of a
     * league, the club's first League match) is offered and ticked first; without one the dialog is as before.
     */
    public CommitteeHolidayDialog(LocalDate today, Milestones.Milestone milestone,
            BiConsumer<CommitteeHoliday.Until, LocalDate> onStart) {
        super(LanguageModLoader.getValue("holiday_title"));
        this.today = today;
        this.milestone = milestone != null && milestone.day() != null && milestone.day().isAfter(today) ? milestone
                : null;
        // QOL2-U5: a day is picked, never typed; the years cover the two seasons the holiday may last
        dateField = new DayPicker(GameFormat.locale(), today.getYear(), 3, today.plusDays(28));
        setModal(true);
        setMovable(false);

        VisTable body = new VisTable(true);
        float wrap = UiTheme.size("text.wrap.narrow");
        body.add(new WrapLabel(LanguageModLoader.getValue("holiday_intro"))).width(wrap).left().row();

        ButtonGroup<VisRadioButton> group = new ButtonGroup<>();
        for (CommitteeHoliday.Until u : CommitteeHoliday.Until.values()) {
            if (u == CommitteeHoliday.Until.MILESTONE && this.milestone == null) {
                continue;
            }
            String text = u == CommitteeHoliday.Until.MILESTONE ? milestoneText(this.milestone)
                    : u == CommitteeHoliday.Until.DATE ? LanguageModLoader.getValue("holiday_until_date")
                    : LanguageModLoader.format(u == CommitteeHoliday.Until.SEASON_END ? "holiday_until_season_end"
                            : "holiday_until_league_opening",
                            GameFormat.mediumDate(CommitteeHoliday.dateFor(today, u, null)));
            VisRadioButton b = new VisRadioButton(text);
            b.setName(CHOICE + u.name());
            group.add(b);
            choices.put(u, b);
            body.add(b).left().row();
        }
        choices.get(this.milestone != null ? CommitteeHoliday.Until.MILESTONE : CommitteeHoliday.Until.LEAGUE_OPENING)
                .setChecked(true);

        dateField.setName(DATE_FIELD);
        VisTable dateRow = new VisTable(true);
        dateRow.add(dateField).left();
        dateRow.add(new com.rndmodgames.futtoboru.ui.WrapLabel(LanguageModLoader.getValue("holiday_date_hint"))).left();
        body.add(dateRow).left().padLeft(UiTheme.space("lg")).row();

        error.setName(ERROR);
        error.setColor(UiTheme.color("text.secondary"));
        body.add(error).width(wrap).left().row();

        ChangeListener sync = new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                dateField.setDisabled(!choices.get(CommitteeHoliday.Until.DATE).isChecked());
                error.setText("");
            }
        };
        for (VisRadioButton b : choices.values()) {
            b.addListener(sync);
        }
        dateField.setDisabled(true);

        getContentTable().add(body).pad(UiTheme.space("md"));

        VisTextButton start = new VisTextButton(LanguageModLoader.getValue("holiday_start"));
        start.setName(START);
        VisTextButton cancel = new VisTextButton(LanguageModLoader.getValue("holiday_cancel"));
        cancel.setName(CANCEL);
        start.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                CommitteeHoliday.Until u = chosen();
                LocalDate picked = u == CommitteeHoliday.Until.DATE ? pickedDate()
                        : u == CommitteeHoliday.Until.MILESTONE ? CommitteeHolidayDialog.this.milestone.day() : null;
                if (u == CommitteeHoliday.Until.DATE && picked == null) {
                    error.setText(LanguageModLoader.getValue("holiday_date_bad"));
                    return;
                }
                close();
                onStart.accept(u, picked);
            }
        });
        cancel.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                close();
            }
        });
        getButtonsTable().add(start).padRight(UiTheme.space("sm"));
        getButtonsTable().add(cancel);
        getButtonsTable().pad(UiTheme.space("sm"));
        UiDialogs.closeOnEscape(this, this::close);
        pack();
    }

    /** ARG-PLAY-8: the milestone's line ("Jump ahead to the next milestone: the ... is founded (7 Mar 1891)") */
    static String milestoneText(Milestones.Milestone m) {
        String name = m.name() != null ? m.name() : "";
        return LanguageModLoader.format(m.kind() == Milestones.Kind.LEAGUE_FOUNDED ? "holiday_until_milestone_founded"
                : "holiday_until_milestone_match", GameFormat.mediumDate(m.day()), name);
    }

    /** The choice ticked. */
    public CommitteeHoliday.Until chosen() {
        for (Map.Entry<CommitteeHoliday.Until, VisRadioButton> e : choices.entrySet()) {
            if (e.getValue().isChecked()) {
                return e.getKey();
            }
        }
        return CommitteeHoliday.Until.LEAGUE_OPENING;
    }

    /** The day written in the field, or null when it is not a valid end. */
    LocalDate pickedDate() {
        LocalDate d = dateField.getDate();
        return CommitteeHoliday.validDate(today, d) ? d : null;
    }
}
