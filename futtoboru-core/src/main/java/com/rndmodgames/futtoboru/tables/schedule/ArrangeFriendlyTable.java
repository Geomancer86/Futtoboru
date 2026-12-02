package com.rndmodgames.futtoboru.tables.schedule;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.Log;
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

    private final VisLabel selectedDateLabel = new VisLabel();
    private final VisSelectBox<String> groundSelectBox = new VisSelectBox<>();
    private final VisSelectBox<String> opponentSelectBox = new VisSelectBox<>();
    private final VisLabel statusLabel = new VisLabel();
    /** FC-01c: what the fixture should bring at the gate, once the day and the ground are known */
    private final VisLabel expectedLabel = new VisLabel("", UiTheme.style("label.small"));
    private final VisTextButton sendButton = new VisTextButton(text("friendly_send"),
            UiTheme.style("button.primary"));

    public ArrangeFriendlyTable(Futtoboru parent, ScheduleScreenTable scheduleScreenTable) {
        super(true);
        this.game = parent;
        this.parentTable = scheduleScreenTable;

        // U-21: a card: the title, then label | field rows with one label column, the hint, the buttons
        this.pad(UiTheme.space("sm"));
        VisLabel title = new VisLabel(text("arrange_friendly"));
        title.setFontScale(UiTheme.fontScale("subheading"));
        this.add(title).colspan(2).left().padBottom(UiTheme.space("xs"));

        this.row();
        this.add(fieldLabel("friendly_date")).left().width(UiTheme.size("col.number"));
        selectedDateLabel.setWrap(true);
        this.add(selectedDateLabel).left().growX().minWidth(UiTheme.space("none"));

        groundSelectBox.setItems(text("friendly_ground_home"), text("friendly_ground_away"));
        this.row();
        this.add(fieldLabel("friendly_ground")).left().width(UiTheme.size("col.number"));
        this.add(groundSelectBox).growX().minWidth(UiTheme.space("none"));

        this.row();
        this.add(fieldLabel("friendly_opponent")).left().width(UiTheme.size("col.number"));
        this.add(opponentSelectBox).growX().minWidth(UiTheme.space("none"));

        ChangeListener validate = new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                updateSendButton();
            }
        };
        opponentSelectBox.addListener(validate);
        groundSelectBox.addListener(validate);

        expectedLabel.setWrap(true);
        expectedLabel.setColor(UiTheme.color("text.secondary"));
        this.row();
        this.add(expectedLabel).colspan(2).left().growX();

        VisLabel hint = new VisLabel(text("friendly_hint"), UiTheme.style("label.small"));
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
        VisLabel label = new VisLabel(text(key));
        label.setColor(UiTheme.color("text.secondary"));
        return label;
    }

    private Club selectedOpponent() {
        int index = opponentSelectBox.getSelectedIndex();
        return index > 0 && index < opponents.size() ? opponents.get(index) : null;
    }

    private void updateSendButton() {
        sendButton.setDisabled(currentClub == null || selectedDate == null || selectedOpponent() == null);
        updateExpected();
    }

    /** FC-01c: the gate book's forecast for the picked day and ground (read only; nothing is stored here). */
    private void updateExpected() {
        com.rndmodgames.futtoboru.system.SaveGame save = game.getSession().getGame();
        Club home = groundSelectBox.getSelectedIndex() == 0 ? currentClub : selectedOpponent();
        com.rndmodgames.futtoboru.data.ExpectedGate gate = selectedDate != null
                ? GateBook.forecastFriendly(save, home, selectedDate.toLocalDate()) : null;
        expectedLabel.setText(GateBook.describe(gate));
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
        Match match = arranger.propose(currentClub, opponent, selectedDate.toLocalDate(), atHome);
        if (match == null) {
            return;
        }
        Log.info(Log.UI_SCHEDULE, "ArrangeFriendlyTable: invitation " + match.getId() + " sent to " + opponent.getName());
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
        selectedDateLabel.setText(selectedDate != null ? FriendlyArranger.formatDate(selectedDate)
                : text("select_a_date"));

        Club kept = selectedOpponent();
        opponents.clear();
        opponents.add(null);
        List<String> names = new ArrayList<>();
        names.add(text("friendly_choose_opponent"));
        if (currentClub != null && game.getSession().getGame() != null) {
            for (Club club : new FriendlyArranger(game).possibleOpponents(currentClub)) {
                opponents.add(club);
                names.add(club.getName());
            }
        }
        opponentSelectBox.setItems(names.toArray(new String[0]));
        int index = kept != null ? opponents.indexOf(kept) : 0;
        opponentSelectBox.setSelectedIndex(Math.max(index, 0));
        updateSendButton();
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
