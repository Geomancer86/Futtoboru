package com.rndmodgames.components;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;

/**
 * QOL2-U5: a day to pick as three select boxes (day, month, year) in the order of the game language, like the date of
 * birth in New Career ({@link DateOfBirthSelectBox}) but for a day ahead: the years run from {@code firstYear} for
 * {@code yearCount} years. Only real days can be picked (the days follow the month and leap years). Nobody types a day.
 */
public class DayPicker extends VisTable {

    private final VisSelectBox<Integer> dayBox = new VisSelectBox<>();
    private final VisSelectBox<String> monthBox = new VisSelectBox<>();
    private final VisSelectBox<Integer> yearBox = new VisSelectBox<>();
    private final List<String> order;
    private boolean filling;
    private boolean disabled;

    public DayPicker(Locale locale, int firstYear, int yearCount, LocalDate initial) {
        super(true);
        order = DateOfBirthSelectBox.order(locale);
        monthBox.setItems(DateOfBirthSelectBox.monthNames(locale));
        Integer[] years = new Integer[yearCount];
        for (int i = 0; i < yearCount; i++) {
            years[i] = firstYear + i;
        }
        yearBox.setItems(years);
        ChangeListener refill = new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!filling) {
                    fillDays();
                }
            }
        };
        monthBox.addListener(refill);
        yearBox.addListener(refill);
        for (String field : order) {
            add(DateOfBirthSelectBox.DAY.equals(field) ? dayBox : DateOfBirthSelectBox.MONTH.equals(field) ? monthBox : yearBox);
        }
        setDate(initial);
    }

    private void fillDays() {
        Integer kept = dayBox.getSelected();
        int days = DateOfBirthSelectBox.daysIn(yearBox.getSelected(), monthBox.getSelectedIndex() + 1);
        Integer[] items = new Integer[days];
        for (int i = 0; i < days; i++) {
            items[i] = i + 1;
        }
        dayBox.setItems(items);
        dayBox.setSelected(kept == null ? 1 : Math.min(kept, days));
    }

    /** the day picked */
    public LocalDate getDate() {
        return LocalDate.of(yearBox.getSelected(), monthBox.getSelectedIndex() + 1, dayBox.getSelected());
    }

    /** picks this day; a year that is not offered is clamped to the nearest one */
    public void setDate(LocalDate date) {
        filling = true;
        int first = yearBox.getItems().first();
        int last = yearBox.getItems().peek();
        yearBox.setSelected(Math.max(first, Math.min(last, date.getYear())));
        monthBox.setSelectedIndex(date.getMonthValue() - 1);
        filling = false;
        fillDays();
        dayBox.setSelected(Math.min(date.getDayOfMonth(), dayBox.getItems().size));
    }

    public void setDisabled(boolean disabled) {
        this.disabled = disabled;
        dayBox.setDisabled(disabled);
        monthBox.setDisabled(disabled);
        yearBox.setDisabled(disabled);
    }

    public boolean isDisabled() {
        return disabled;
    }

    /** the boxes' order, left to right ({@link DateOfBirthSelectBox#DAY}, {@link DateOfBirthSelectBox#MONTH}, {@link DateOfBirthSelectBox#YEAR}) */
    public List<String> order() {
        return order;
    }

    /** the days the day box offers now */
    public int dayCount() {
        return dayBox.getItems().size;
    }
}
