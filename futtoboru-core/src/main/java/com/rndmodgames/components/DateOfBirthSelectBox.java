package com.rndmodgames.components;

import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;

/**
 * PT1-01: the date of birth as three select boxes (day, month, year) in the order of the game language: month first
 * for American English, day first for the others. Only real dates can be picked: the days follow the month and leap
 * years, and the years keep the manager {@value #MIN_AGE} to {@value #MAX_AGE} years old when the career starts.
 * {@link #getText()} gives the date as {@code dd/MM/yyyy}, as the career builder reads it.
 */
public class DateOfBirthSelectBox extends VisTable {

    /** the youngest and oldest a secretary of the time could start at (placeholder, D30) */
    public static final int MIN_AGE = com.rndmodgames.futtoboru.system.OwnerAge.MIN_AGE;
    public static final int MAX_AGE = com.rndmodgames.futtoboru.system.OwnerAge.MAX_AGE;
    /** the age the year box starts at (FIX-OWNER-AGE: about 35 before the start) */
    public static final int DEFAULT_AGE = com.rndmodgames.futtoboru.system.OwnerAge.DEFAULT_AGE;

    public static final String DAY = "day";
    public static final String MONTH = "month";
    public static final String YEAR = "year";

    private final VisSelectBox<Integer> dayBox = new VisSelectBox<>();
    private final VisSelectBox<String> monthBox = new VisSelectBox<>();
    private final VisSelectBox<Integer> yearBox = new VisSelectBox<>();
    private final List<String> order;
    private boolean filling;

    /** the boxes for this locale; the years for a career starting in {@code careerStartYear} */
    public DateOfBirthSelectBox(Locale locale, int careerStartYear) {
        super(true);
        this.order = order(locale);
        monthBox.setItems(monthNames(locale));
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
            add(box(field));
        }
        setCareerStartYear(careerStartYear);
    }

    private VisSelectBox<?> box(String field) {
        return DAY.equals(field) ? dayBox : MONTH.equals(field) ? monthBox : yearBox;
    }

    /** the years for a career starting in this year; the date picked stays when its year is still offered */
    public void setCareerStartYear(int careerStartYear) {
        int[] range = yearRange(careerStartYear);
        Integer keep = yearBox.getSelected();
        if (keep != null && keep >= range[0] && keep <= range[1] && yearBox.getItems().size == range[1] - range[0] + 1
                && yearBox.getItems().first() == range[0]) {
            return;
        }
        Integer[] years = new Integer[range[1] - range[0] + 1];
        for (int i = 0; i < years.length; i++) {
            years[i] = range[0] + i;
        }
        filling = true;
        yearBox.setItems(years);
        int pick = keep != null && keep >= range[0] && keep <= range[1] ? keep : careerStartYear - DEFAULT_AGE;
        yearBox.setSelected(pick);
        filling = false;
        fillDays();
    }

    /** back to the 1st of January of the default year */
    public void reset() {
        filling = true;
        monthBox.setSelectedIndex(0);
        Integer first = yearBox.getItems().size > 0 ? yearBox.getItems().first() : null;
        if (first != null) {
            yearBox.setSelected(first + MAX_AGE - DEFAULT_AGE);
        }
        filling = false;
        fillDays();
        dayBox.setSelectedIndex(0);
    }

    /** the days of the chosen month and year; the day chosen stays, or the month's last day when it is shorter */
    private void fillDays() {
        Integer kept = dayBox.getSelected();
        int days = daysIn(selectedYear(), monthBox.getSelectedIndex() + 1);
        Integer[] items = new Integer[days];
        for (int i = 0; i < days; i++) {
            items[i] = i + 1;
        }
        dayBox.setItems(items);
        dayBox.setSelected(kept == null ? 1 : Math.min(kept, days));
    }

    private int selectedYear() {
        Integer year = yearBox.getSelected();
        return year != null ? year : 2000; // a leap year: every day offered until a year is set
    }

    /** the date picked */
    public LocalDate getDate() {
        return LocalDate.of(selectedYear(), monthBox.getSelectedIndex() + 1, dayBox.getSelected());
    }

    /** the date picked as {@code dd/MM/yyyy} (what {@code NewCareerBuilder} parses) */
    public String getText() {
        LocalDate date = getDate();
        return String.format(Locale.ROOT, "%02d/%02d/%04d", date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }

    /** picks this date (its year must be offered; the day is clamped to the month) */
    public void setDate(LocalDate date) {
        filling = true;
        yearBox.setSelected(date.getYear());
        monthBox.setSelectedIndex(date.getMonthValue() - 1);
        filling = false;
        fillDays();
        dayBox.setSelected(date.getDayOfMonth());
    }

    /** the boxes' order, left to right ({@link #DAY}, {@link #MONTH}, {@link #YEAR}) */
    public List<String> order() {
        return order;
    }

    /** the days the day box offers now */
    public int dayCount() {
        return dayBox.getItems().size;
    }

    /** the years the year box offers now, first and last */
    public int[] years() {
        return new int[] { yearBox.getItems().first(), yearBox.getItems().peek() };
    }

    // ------------------------------------------------------------------ rules (no widgets)

    /** month-day-year for the United States, day-month-year everywhere else */
    public static List<String> order(Locale locale) {
        if (locale != null && "US".equals(locale.getCountry())) {
            return Arrays.asList(MONTH, DAY, YEAR);
        }
        return Arrays.asList(DAY, MONTH, YEAR);
    }

    /** the days of a month (1-12) in a year, leap years included */
    public static int daysIn(int year, int month) {
        return YearMonth.of(year, month).lengthOfMonth();
    }

    /** the first and last year of birth offered for a career starting in this year */
    public static int[] yearRange(int careerStartYear) {
        // FIX-OWNER-AGE: the last year born late in December is still MIN_AGE on an early start day
        return new int[] { careerStartYear - MAX_AGE, careerStartYear - MIN_AGE - 1 };
    }

    /** the month names of the locale, capitalised (Latin American Spanish uses Spain's names) */
    public static String[] monthNames(Locale locale) {
        Locale names = locale == null ? Locale.UK : locale;
        if ("es".equals(names.getLanguage())) {
            names = new Locale("es", "ES");
        }
        String[] out = new String[12];
        for (Month month : Month.values()) {
            String name = month.getDisplayName(TextStyle.FULL_STANDALONE, names);
            if (name.isEmpty() || Character.isDigit(name.charAt(0))) {
                name = month.getDisplayName(TextStyle.FULL, names);
            }
            out[month.ordinal()] = name.substring(0, 1).toUpperCase(names) + name.substring(1);
        }
        return out;
    }
}
