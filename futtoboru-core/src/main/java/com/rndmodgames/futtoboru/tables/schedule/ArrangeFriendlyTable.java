package com.rndmodgames.futtoboru.tables.schedule;

import java.time.LocalDate;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.grounds.Floodlights;
import com.rndmodgames.futtoboru.engine.grounds.KickOffLight;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionArranger;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.engine.temporal.GalaArranger;
import com.rndmodgames.futtoboru.engine.temporal.GalaKinds;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyMotive;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Arrange a friendly (U-08): the day comes from a click on the calendar ({@link MonthView} on the Schedule screen), then the ground
 * and the opponent. "Send the invitation" puts the friendly in the club's proposed list
 * ({@link FriendlyArranger#propose}); the other club answers by letter the next day.
 */
public class ArrangeFriendlyTable extends VisTable {

    private final Futtoboru game;
    private final ScheduleScreenTable parentTable;

    private Club currentClub;
    /** Set from the calendar */
    private LocalDateTime selectedDate;
    /** The clubs behind the opponent select box (index 0 is "Choose a club") */
    private final List<Club> opponents = new ArrayList<>();

    private final VisLabel selectedDateLabel = new WrapLabel();
    private final VisSelectBox<String> groundSelectBox = new VisSelectBox<>();
    private final VisSelectBox<String> opponentSelectBox = new VisSelectBox<>();
    /** FC-01d: the club's open Saturdays and the filter of the opponent list */
    private final VisSelectBox<String> openSelectBox = new VisSelectBox<>();
    private final VisSelectBox<String> filterSelectBox = new VisSelectBox<>();
    /** The Saturdays behind the open select box (index 0 is "Choose a Saturday") */
    private final List<LocalDate> openDays = new ArrayList<>();
    private boolean refreshing;
    /** FRIENDLY-MOTIVE: the aim the committee arranges friendlies for (No preference / Earn money / Match fitness). */
    private final VisSelectBox<String> motiveSelectBox = new VisSelectBox<>();
    private final VisLabel motiveNote = new WrapLabel("", UiTheme.style("label.small"));
    private final VisLabel statusLabel = new WrapLabel();
    /** FC-01c: what the fixture should bring at the gate, once the day and the ground are known */
    private final VisLabel expectedLabel = new WrapLabel("", UiTheme.style("label.small"));
    /** E-05 S11: "Under lamps": shown only when every gate of {@link ExhibitionArranger#check} passes for the day */
    private final VisTable lampsTable = new VisTable();
    private final VisCheckBox lampsBox = new VisCheckBox(text("friendly_lamps_label"));
    private final VisSelectBox<String> lampsKindBox = new VisSelectBox<>();
    private final VisLabel lampsLabel = new WrapLabel("", UiTheme.style("label.small"));
    private final List<ExhibitionKinds.Kind> lampKinds = new ArrayList<>();
    private com.badlogic.gdx.scenes.scene2d.ui.Cell<VisTable> lampsCell;
    /** GALA-01: "Gala and display": shown only when every gate of {@link GalaArranger#check} passes for the day */
    private final VisTable galaTable = new VisTable();
    private final VisCheckBox galaBox = new VisCheckBox(text("friendly_gala_label"));
    private final VisSelectBox<String> galaKindBox = new VisSelectBox<>();
    private final VisLabel galaLabel = new WrapLabel("", UiTheme.style("label.small"));
    private final List<GalaKinds.Kind> galaKinds = new ArrayList<>();
    private com.badlogic.gdx.scenes.scene2d.ui.Cell<VisTable> galaCell;
    private final VisTextButton sendButton = new VisTextButton(text("friendly_send"),
            UiTheme.style("button.primary"));
    /** POL-KICKOFF-LIGHT: the afternoon kick-off ({@link KickOffLight#CHOICES}), the light at the ground and the why */
    private final VisSelectBox<String> kickOffBox = new VisSelectBox<>();
    /** DATA-DARKPARAMS: the afternoon kick-offs the box lists, from the era data of the club's country. */
    private List<LocalTime> kickOffChoices = List.of();
    private final VisTable lightRow = new VisTable();
    private final VisLabel lightLabel = new WrapLabel("", UiTheme.style("label.small"));
    private final VisLabel kickOffWhy = new WrapLabel("", UiTheme.style("label.small"));

    public ArrangeFriendlyTable(Futtoboru parent, ScheduleScreenTable scheduleScreenTable) {
        super(true);
        this.game = parent;
        this.parentTable = scheduleScreenTable;

        // U-21: a card: the title, then label | field rows with one label column, the hint, the buttons
        this.pad(UiTheme.space("sm"));
        VisLabel title = new WrapLabel(text("arrange_friendly"));
        title.setFontScale(UiTheme.fontScale("subheading"));
        this.add(title).colspan(2).left().padBottom(UiTheme.space("xs"));

        // FRIENDLY-MOTIVE: the aim the committee arranges friendlies for; "No preference" leaves arranging unchanged
        motiveSelectBox.setItems(text("friendly_motive_none"), text("friendly_motive_money"),
                text("friendly_motive_fitness"));
        motiveSelectBox.setName("friendly-motive");
        this.row();
        this.add(fieldLabel("friendly_motive_label")).left().minWidth(UiTheme.size("col.number"));
        this.add(motiveSelectBox).growX().minWidth(UiTheme.space("none"));
        motiveSelectBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!refreshing) {
                    applyMotive();
                }
            }
        });
        motiveNote.setWrap(true);
        motiveNote.setName("friendly-motive-note");
        motiveNote.setColor(UiTheme.color("text.muted"));
        this.row();
        this.add(motiveNote).colspan(2).left().growX();

        this.row();
        // UX-SWEEP: the label column is at least col.number wide and grows to its longest label (never clipped)
        this.add(fieldLabel("friendly_date")).left().minWidth(UiTheme.size("col.number"));
        selectedDateLabel.setWrap(true);
        this.add(selectedDateLabel).left().growX().minWidth(UiTheme.space("none"));

        this.row();
        this.add(fieldLabel("friendly_open_label")).left().minWidth(UiTheme.size("col.number"));
        this.add(openSelectBox).growX().minWidth(UiTheme.space("none"));
        openSelectBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int i = openSelectBox.getSelectedIndex();
                if (!refreshing && i > 0 && i <= openDays.size()) {
                    selectedDate = openDays.get(i - 1).atStartOfDay();
                    selectedDateLabel.setText(describeDay(selectedDate.toLocalDate()));
                    updateSendButton();
                }
            }
        });

        filterSelectBox.setItems(text("friendly_filter_all"), text("friendly_filter_league"),
                text("friendly_filter_region"));
        this.row();
        this.add(fieldLabel("friendly_filter_label")).left().minWidth(UiTheme.size("col.number"));
        this.add(filterSelectBox).growX().minWidth(UiTheme.space("none"));
        filterSelectBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!refreshing) {
                    updateDynamicComponents();
                }
            }
        });

        groundSelectBox.setItems(text("friendly_ground_home"), text("friendly_ground_away"));
        this.row();
        this.add(fieldLabel("friendly_ground")).left().minWidth(UiTheme.size("col.number"));
        this.add(groundSelectBox).growX().minWidth(UiTheme.space("none"));

        this.row();
        this.add(fieldLabel("friendly_opponent")).left().minWidth(UiTheme.size("col.number"));
        this.add(opponentSelectBox).growX().minWidth(UiTheme.space("none"));

        // POL-KICKOFF-LIGHT: the kick-off the secretary sets, the sunset and the light's risk, and the gate's trade-off
        kickOffChoices = com.rndmodgames.futtoboru.engine.simulation.DarkParams.at(currentClub, null).choices();
        String[] times = new String[kickOffChoices.size()];
        for (int i = 0; i < times.length; i++) {
            LocalTime t = kickOffChoices.get(i);
            String shown = com.rndmodgames.localization.GameFormat.time(t);
            times[i] = t.equals(KickOffLight.USUAL) ? LanguageModLoader.format("kickoff_time_usual", shown) : shown;
        }
        kickOffBox.setItems(times);
        kickOffBox.setSelectedIndex(kickOffChoices.indexOf(KickOffLight.USUAL));
        kickOffBox.setName("friendly-kickoff");
        this.row();
        this.add(fieldLabel("kickoff_time_label")).left().minWidth(UiTheme.size("col.number"));
        this.add(kickOffBox).growX().minWidth(UiTheme.space("none"));
        lightLabel.setWrap(true);
        lightLabel.setName("friendly-light");
        lightLabel.setColor(UiTheme.color("text.secondary"));
        lightRow.setName("friendly-light-row");
        this.row();
        this.add(lightRow).colspan(2).left().growX().minWidth(UiTheme.space("none"));
        kickOffWhy.setWrap(true);
        kickOffWhy.setName("friendly-kickoff-why");
        kickOffWhy.setColor(UiTheme.color("text.muted"));
        this.row();
        this.add(kickOffWhy).colspan(2).left().growX().minWidth(UiTheme.space("none"));

        ChangeListener validate = new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!refreshing && selectedDate != null) {
                    selectedDateLabel.setText(describeDay(selectedDate.toLocalDate())); // the home ground lights it
                }
                updateSendButton();
            }
        };
        opponentSelectBox.addListener(validate);
        groundSelectBox.addListener(validate);
        kickOffBox.addListener(validate);

        lampsTable.add(lampsBox).left();
        lampsTable.add(lampsKindBox).growX().padLeft(UiTheme.space("sm"));
        lampsTable.row();
        lampsLabel.setWrap(true);
        lampsLabel.setColor(UiTheme.color("text.secondary"));
        lampsTable.add(lampsLabel).colspan(2).left().growX();
        lampsBox.addListener(validate);
        lampsKindBox.addListener(validate);
        lampsTable.setVisible(false);
        this.row();
        lampsCell = this.add(lampsTable).colspan(2).left().growX().height(UiTheme.space("none"));

        galaBox.setName("friendly-gala-box");
        galaKindBox.setName("friendly-gala-kind");
        galaLabel.setName("friendly-gala-note");
        galaTable.setName("friendly-gala");
        galaTable.add(galaBox).left();
        galaTable.add(galaKindBox).growX().padLeft(UiTheme.space("sm")).minWidth(UiTheme.space("none"));
        galaTable.row();
        galaLabel.setWrap(true);
        galaLabel.setColor(UiTheme.color("text.secondary"));
        galaTable.add(galaLabel).colspan(2).left().growX().minWidth(UiTheme.space("none"));
        galaBox.addListener(validate);
        galaKindBox.addListener(validate);
        galaTable.setVisible(false);
        this.row();
        galaCell = this.add(galaTable).colspan(2).left().growX().height(UiTheme.space("none"));

        expectedLabel.setWrap(true);
        expectedLabel.setColor(UiTheme.color("text.secondary"));
        this.row();
        this.add(expectedLabel).colspan(2).left().growX();

        VisLabel hint = new WrapLabel(text("friendly_hint"), UiTheme.style("label.small"));
        hint.setWrap(true);
        hint.setColor(UiTheme.color("text.muted"));
        this.row();
        this.add(hint).colspan(2).left().growX(); // U-20 polish: wraps to the form's width

        statusLabel.setWrap(true);
        this.row();
        this.add(statusLabel).colspan(2).left().growX();

        sendButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                send();
            }
        });
        VisTextButton clearButton = new VisTextButton(text("friendly_clear"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(clearButton, "tip_ux_friendly_clear");
        clearButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                statusLabel.setText("");
                clearForm();
            }
        });

        this.row().padTop(UiTheme.space("lg"));
        this.add(sendButton).bottom().left();
        this.add(clearButton).bottom().right();
        this.align(Align.top);

        updateDynamicComponents();
    }

    /** U-21: the card on the theme's box; null or the classic theme: plain */
    void setSkin(com.rndmodgames.futtoboru.ui.shell.ShellSkin skin) {
        setBackground(skin != null && !skin.isStock() ? skin.box : null);
    }

    private static VisLabel fieldLabel(String key) {
        VisLabel label = new WrapLabel(text(key));
        label.setColor(UiTheme.color("text.secondary"));
        return label;
    }

    /** FRIENDLY-MOTIVE: stores the picked aim on the club; "No preference" (index 0) clears it. */
    private void applyMotive() {
        if (currentClub == null) {
            return;
        }
        FriendlyMotive.Motive motive = motiveOf(motiveSelectBox.getSelectedIndex());
        FriendlyMotive.set(currentClub, motive);
        updateMotiveNote(motive);
    }

    private static FriendlyMotive.Motive motiveOf(int index) {
        return index == 1 ? FriendlyMotive.Motive.EARN_MONEY
                : index == 2 ? FriendlyMotive.Motive.MATCH_FITNESS : null;
    }

    private void updateMotiveNote(FriendlyMotive.Motive motive) {
        String key = motive == FriendlyMotive.Motive.EARN_MONEY ? "friendly_motive_note_money"
                : motive == FriendlyMotive.Motive.MATCH_FITNESS ? "friendly_motive_note_fitness"
                        : "friendly_motive_note_none";
        motiveNote.setText(text(key));
    }

    private Club selectedOpponent() {
        int index = opponentSelectBox.getSelectedIndex();
        return index > 0 && index < opponents.size() ? opponents.get(index) : null;
    }

    private void updateSendButton() {
        sendButton.setDisabled(currentClub == null || selectedDate == null || selectedOpponent() == null);
        com.rndmodgames.futtoboru.ui.UiTooltips.whyOff(sendButton, selectedDate == null
                ? "tip_help_friendly_pick_date" : "tip_help_friendly_pick_opponent", null); // HELP-CTX-02
        updateLamps();
        updateGala();
        updateLight();
        updateExpected();
    }

    /** POL-KICKOFF-LIGHT: the host of the picked ground (null away with no opponent picked yet). */
    private Club host() {
        return groundSelectBox.getSelectedIndex() == 0 ? currentClub : selectedOpponent();
    }

    /** POL-KICKOFF-LIGHT: the picked afternoon kick-off, or null when the day's kick-off is not the secretary's. */
    LocalTime pickedKickOff() {
        if (selectedDate == null || lampsBox.isChecked() && lampsTable.isVisible()
                || !KickOffLight.settable(host(), selectedDate.toLocalDate())) {
            return null;
        }
        int i = kickOffBox.getSelectedIndex();
        return i >= 0 && i < kickOffChoices.size() ? kickOffChoices.get(i) : KickOffLight.USUAL;
    }

    /**
     * POL-KICKOFF-LIGHT: "Sunset 15:52; the light may fail" with its stars (D46), from DarkStops' own maths for the
     * host's ground and the picked kick-off, and the why of the time: an earlier kick-off beats the dusk but the works
     * are not out (a smaller gate); a later one brings more in but the dusk comes sooner.
     */
    private void updateLight() {
        LocalTime time = pickedKickOff();
        kickOffBox.setDisabled(time == null);
        lightRow.clearChildren();
        com.rndmodgames.futtoboru.system.data.GameData data = com.rndmodgames.futtoboru.system.DatabaseLoader
                .getInstance().getGameData();
        KickOffLight.Reading r = time == null ? null
                : KickOffLight.read(data != null ? data.atmosphere() : null, host(), selectedDate.toLocalDate()
                        .atTime(time));
        String line = KickOffLight.line(r);
        if (!line.isEmpty()) {
            lightLabel.setText(line);
            lightLabel.setColor(UiTheme.color(r.law() && r.band() >= 4 ? "state.negative"
                    : r.law() && r.band() == 3 ? "state.warning" : "text.secondary"));
            lightRow.add(lightLabel).left().growX().minWidth(UiTheme.space("none"));
            if (r.law()) {
                com.rndmodgames.futtoboru.tables.recruitment.StarRating stars = com.rndmodgames.futtoboru.tables
                        .recruitment.PerceptionCard.stars(KickOffLight.stars(r));
                stars.setName("friendly-light-stars");
                lightRow.add(stars).left().padLeft(UiTheme.space("sm"));
            }
        }
        kickOffWhy.setText(time == null ? "" : kickOffWhy(time,
                com.rndmodgames.futtoboru.engine.simulation.DarkParams.at(host(), selectedDate.toLocalDate())));
        invalidateHierarchy();
    }

    /** The trade-off of a kick-off: the gate it loses or wins against the usual one, and why. */
    static String kickOffWhy(LocalTime time, com.rndmodgames.futtoboru.engine.simulation.DarkParams p) {
        long percent = Math.round(Math.abs(KickOffLight.gateFactor(time, p) - 1) * 100);
        if (time.isBefore(KickOffLight.USUAL)) {
            return LanguageModLoader.format("kickoff_time_why_early", com.rndmodgames.localization.GameFormat.integer(
                    percent));
        }
        return time.isAfter(KickOffLight.USUAL)
                ? LanguageModLoader.format("kickoff_time_why_late", com.rndmodgames.localization.GameFormat.integer(
                        percent))
                : text("kickoff_time_why_usual");
    }

    private GalaKinds.Kind pickedGala() {
        return galaBox.isChecked() && galaTable.isVisible() && !galaKinds.isEmpty()
                ? galaKinds.get(Math.max(0, galaKindBox.getSelectedIndex())) : null;
    }

    /**
     * GALA-01: the "Gala and display" line. It shows only when a kind passes every gate of
     * {@link GalaArranger#check} for the picked day and the club at home (era window and months, a Saturday, notice, one
     * a season, the League cap, the cost in the purse); the why line gives the cost, the bonus at the gate and a word
     * with stars on whether the day pays for itself.
     */
    private void updateGala() {
        com.rndmodgames.futtoboru.system.SaveGame save = game.getSession().getGame();
        com.rndmodgames.futtoboru.system.data.GameData data = com.rndmodgames.futtoboru.system.DatabaseLoader
                .getInstance().getGameData();
        List<GalaKinds.Kind> now = new ArrayList<>();
        if (save != null && data != null && currentClub != null && selectedDate != null
                && groundSelectBox.getSelectedIndex() == 0) {
            now.addAll(GalaArranger.offered(save, data, currentClub, selectedDate.toLocalDate()));
        }
        boolean same = now.size() == galaKinds.size();
        for (int i = 0; same && i < now.size(); i++) {
            same = now.get(i).id().equals(galaKinds.get(i).id());
        }
        if (!same) {
            galaKinds.clear();
            galaKinds.addAll(now);
            String[] names = new String[now.size()];
            for (int i = 0; i < names.length; i++) {
                names[i] = now.get(i).name();
            }
            galaKindBox.setItems(names);
        }
        boolean show = !galaKinds.isEmpty();
        if (!show) {
            galaBox.setChecked(false);
        }
        galaTable.setVisible(show);
        galaCell.height(show ? galaTable.getPrefHeight() : UiTheme.space("none"));
        if (show) {
            GalaKinds.Kind kind = galaKinds.get(Math.max(0, galaKindBox.getSelectedIndex()));
            galaLabel.setText(galaWhy(save, kind));
        }
        invalidateHierarchy();
    }

    /** The why line of a gala kind: its cost, what it should add at the gate and the word with stars (D46). */
    private String galaWhy(com.rndmodgames.futtoboru.system.SaveGame save, GalaKinds.Kind kind) {
        String cost = com.rndmodgames.futtoboru.engine.finances.Money.format(GalaArranger.costPounds(kind));
        GalaArranger.Outlook outlook = GalaArranger.outlook(save, currentClub, selectedDate.toLocalDate(), kind);
        if (outlook == null) {
            return FriendlyArranger.fill(text("friendly_gala_cost"), cost);
        }
        int stars = GalaArranger.starsOf(outlook.worth());
        String word = com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.withText(
                text(stars >= 5 ? "friendly_gala_word_5" : stars == 4 ? "friendly_gala_word_4" : stars == 3 ? "friendly_gala_word_3" : stars == 2 ? "friendly_gala_word_2" : "friendly_gala_word_1"),
                com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(stars));
        return FriendlyArranger.fill(text("friendly_gala_why"), cost,
                com.rndmodgames.futtoboru.engine.finances.Money.format(outlook.extra()),
                Math.round(kind.gateBonus() * 100), word);
    }

    /**
     * E-05 S11: the "Under lamps" line. It shows only when the lamp kinds in range pass every gate of
     * {@link ExhibitionArranger#check} for the picked day and the club at home (era, month and weekday, notice, one a
     * season, the League cap, the hire in the purse); the failure risk is in words, never a number.
     */
    private void updateLamps() {
        com.rndmodgames.futtoboru.system.SaveGame save = game.getSession().getGame();
        com.rndmodgames.futtoboru.system.data.GameData data = com.rndmodgames.futtoboru.system.DatabaseLoader
                .getInstance().getGameData();
        List<ExhibitionKinds.Kind> now = new ArrayList<>();
        if (save != null && data != null && currentClub != null && selectedDate != null
                && groundSelectBox.getSelectedIndex() == 0) {
            for (ExhibitionKinds.Kind k : data.exhibitions().availableOn(selectedDate.toLocalDate())) {
                if (ExhibitionArranger.check(save, data, currentClub, selectedOpponent(),
                        selectedDate.toLocalDate(), k, true) == ExhibitionArranger.Refusal.NONE) {
                    now.add(k);
                }
            }
        }
        boolean same = now.size() == lampKinds.size();
        for (int i = 0; same && i < now.size(); i++) {
            same = now.get(i).id().equals(lampKinds.get(i).id());
        }
        if (!same) {
            lampKinds.clear();
            lampKinds.addAll(now);
            String[] names = new String[now.size()];
            for (int i = 0; i < names.length; i++) {
                names[i] = now.get(i).name();
            }
            lampsKindBox.setItems(names);
        }
        boolean show = !lampKinds.isEmpty();
        if (!show) {
            lampsBox.setChecked(false);
        }
        lampsTable.setVisible(show);
        lampsCell.height(show ? lampsTable.getPrefHeight() : UiTheme.space("none"));
        if (show) {
            ExhibitionKinds.Kind kind = lampKinds.get(Math.max(0, lampsKindBox.getSelectedIndex()));
            lampsLabel.setText(FriendlyArranger.fill(text("friendly_lamps_cost"),
                    com.rndmodgames.futtoboru.engine.finances.Money.format(ExhibitionArranger.hirePounds(kind)))
                    + " " + text("friendly_lamps_risk"));
        }
        invalidateHierarchy();
    }

    /** FC-01c: the gate book's forecast for the picked day and ground (read only; nothing is stored here). */
    private void updateExpected() {
        com.rndmodgames.futtoboru.system.SaveGame save = game.getSession().getGame();
        Club home = groundSelectBox.getSelectedIndex() == 0 ? currentClub : selectedOpponent();
        ExhibitionKinds.Kind lamps = lampsBox.isChecked() && lampsTable.isVisible() && !lampKinds.isEmpty()
                ? lampKinds.get(Math.max(0, lampsKindBox.getSelectedIndex())) : null;
        GalaKinds.Kind gala = groundSelectBox.getSelectedIndex() == 0 ? pickedGala() : null;
        com.rndmodgames.futtoboru.data.ExpectedGate gate = selectedDate == null ? null
                : gala != null && home != null ? GateBook.forecastGala(save, home, selectedDate.toLocalDate(), gala)
                : lamps != null && home != null
                        ? GateBook.forecastExhibition(save, home, selectedDate.toLocalDate(), lamps)
                        : GateBook.forecastFriendly(save, home, selectedDate.toLocalDate(), pickedKickOff());
        String expected = GateBook.describe(gate);
        String clash = allianceClashLine(save);
        expectedLabel.setText(expected.isEmpty() ? clash.trim() : expected + clash);
    }

    /** ALL-01e: the warning when the picked day is the club's Alliance match day (a friendly then is fined). */
    private String allianceClashLine(com.rndmodgames.futtoboru.system.SaveGame save) {
        if (save == null || currentClub == null || selectedDate == null) {
            return "";
        }
        Match fixture = new FriendlyArranger(game).allianceClashOn(currentClub, selectedDate.toLocalDate());
        if (fixture == null) {
            return "";
        }
        Long rivalId = currentClub.getId().equals(fixture.getHomeClubId()) ? fixture.getAwayClubId()
                : fixture.getHomeClubId();
        Club rival = save.getClubById(rivalId);
        return "\n" + FriendlyArranger.fill(text("friendly_alliance_clash"), rival != null ? rival.getName() : "?",
                com.rndmodgames.futtoboru.engine.finances.Money.format(
                        com.rndmodgames.futtoboru.engine.discipline.AllianceFines.CLASH_FINE));
    }

    private void send() {
        Club opponent = selectedOpponent();
        if (currentClub == null || selectedDate == null || opponent == null) {
            return;
        }
        FriendlyArranger arranger = new FriendlyArranger(game);
        FriendlyArranger.Reason reason = arranger.check(currentClub, opponent, selectedDate.toLocalDate());
        if (reason != FriendlyArranger.Reason.NONE) {
            statusLabel.setColor(UiTheme.color("state.negative"));
            statusLabel.setText(text(reason.key));
            return;
        }
        boolean atHome = groundSelectBox.getSelectedIndex() == 0;
        ExhibitionKinds.Kind lamps = atHome && lampsBox.isChecked() && lampsTable.isVisible() && !lampKinds.isEmpty()
                ? lampKinds.get(Math.max(0, lampsKindBox.getSelectedIndex())) : null;
        GalaKinds.Kind gala = atHome ? pickedGala() : null;
        LocalTime kickOff = pickedKickOff();
        Match match = lamps != null
                ? arranger.propose(currentClub, opponent, selectedDate.toLocalDate(), atHome, lamps)
                : gala != null ? arranger.propose(currentClub, opponent, selectedDate.toLocalDate(), atHome, gala)
                        : arranger.propose(currentClub, opponent, selectedDate.toLocalDate(), atHome, kickOff);
        if (match == null) {
            return;
        }
        if (gala != null && kickOff != null && !kickOff.equals(match.getMatchDateTime().toLocalTime())) {
            match.setMatchDateTime(selectedDate.toLocalDate().atTime(kickOff)); // POL-KICKOFF-LIGHT
            match.setExpectedGate(null);
            GateBook.fix(game.getSession().getGame(), match);
        }
        statusLabel.setColor(UiTheme.color("state.positive"));
        statusLabel.setText(FriendlyArranger.fill(text("friendly_sent"), opponent.getName(),
                FriendlyArranger.formatDate(match.getMatchDateTime())));
        clearForm();
    }

    /** Clears the day and the opponent, here and on the calendar. */
    public void clearForm() {
        selectedDate = null;
        parentTable.clearSelectedDate();
        updateDynamicComponents();
        opponentSelectBox.setSelectedIndex(0);
        updateSendButton();
    }

    public void updateDynamicComponents() {
        selectedDateLabel.setText(selectedDate != null ? describeDay(selectedDate.toLocalDate())
                : text("select_a_date"));

        refreshing = true;
        // FRIENDLY-MOTIVE: reflect the club's stored aim in the picker (and keep the note in step)
        FriendlyMotive.Motive motive = currentClub != null ? FriendlyMotive.motiveOf(currentClub) : null;
        motiveSelectBox.setSelectedIndex(motive == FriendlyMotive.Motive.EARN_MONEY ? 1
                : motive == FriendlyMotive.Motive.MATCH_FITNESS ? 2 : 0);
        updateMotiveNote(motive);
        Club kept = selectedOpponent();
        opponents.clear();
        opponents.add(null);
        List<String> names = new ArrayList<>();
        names.add(text("friendly_choose_opponent"));
        openDays.clear();
        List<String> days = new ArrayList<>();
        days.add(text("friendly_open_choose"));
        if (currentClub != null && game.getSession().getGame() != null) {
            FriendlyChoices.Filter filter = FriendlyChoices.Filter.values()[Math.max(filterSelectBox.getSelectedIndex(), 0)];
            List<Club> possible = new FriendlyArranger(game).possibleOpponents(currentClub);
            for (FriendlyChoices.Opponent o : FriendlyChoices.opponents(currentClub, possible, filter)) {
                opponents.add(o.club());
                names.add(describe(o));
            }
            // FIX-ARG65-POOLS: no club in the club's region: say the list is its country's
            if (filter == FriendlyChoices.Filter.REGION && FriendlyChoices.regionFallsBack(currentClub, possible)) {
                names.set(0, text("friendly_region_fallback"));
            }
            openDays.addAll(FriendlyChoices.openSaturdays(currentClub, game.getSession().getGame().getGameDate().toLocalDate()));
            for (LocalDate day : openDays) {
                days.add(describeDay(day));
            }
        }
        opponentSelectBox.setItems(names.toArray(new String[0]));
        int index = kept != null ? opponents.indexOf(kept) : 0;
        opponentSelectBox.setSelectedIndex(Math.max(index, 0));
        openSelectBox.setItems(days.toArray(new String[0]));
        int open = selectedDate != null ? openDays.indexOf(selectedDate.toLocalDate()) + 1 : 0;
        openSelectBox.setSelectedIndex(Math.max(open, 0));
        refreshing = false;
        updateSendButton();
    }

    /**
     * FIX-FLOODTIME: the day and the kick-off the friendly will get there, from the rule the match is made by
     * ({@link Floodlights#kickOff}: 19:30 at a lit ground on a weekday, else the afternoon). The home ground is the
     * picked one; away with no opponent picked yet, the afternoon.
     */
    public String describeDay(LocalDate day) {
        Club home = groundSelectBox.getSelectedIndex() == 0 ? currentClub : selectedOpponent();
        LocalDateTime when = home != null ? Floodlights.kickOff(home, day)
                : day.atTime(FriendlyArranger.KICK_OFF_HOUR, 0);
        int picked = kickOffBox.getSelectedIndex();
        if (KickOffLight.settable(home, day) && picked >= 0 && picked < kickOffChoices.size()) {
            when = day.atTime(kickOffChoices.get(picked)); // POL-KICKOFF-LIGHT: the secretary's time
        }
        return FriendlyArranger.fill(text("friendly_date_kickoff"), FriendlyArranger.formatDate(when),
                com.rndmodgames.localization.GameFormat.time(when));
    }

    /** "Bootle (First Division, Liverpool)": the club, its league and its region. */
    private static String describe(FriendlyChoices.Opponent o) {
        String league = o.club().getCurrentLeague() != null ? o.club().getCurrentLeague().getName() : null;
        String extra = league != null && o.region() != null ? league + ", " + o.region()
                : league != null ? league : o.region();
        return extra != null ? o.club().getName() + " (" + extra + ")" : o.club().getName();
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    public Club getCurrentClub() {
        return currentClub;
    }

    public void setCurrentClub(Club currentClub) {
        this.currentClub = currentClub;
    }

    public LocalDateTime getSelectedDate() {
        return selectedDate;
    }

    public void setSelectedDate(LocalDateTime selectedDate) {
        this.selectedDate = selectedDate;
    }
}
