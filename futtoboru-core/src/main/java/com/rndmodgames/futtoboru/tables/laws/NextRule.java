package com.rndmodgames.futtoboru.tables.laws;

import java.time.LocalDate;
import java.time.MonthDay;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.era.LawsPage;
import com.rndmodgames.futtoboru.engine.era.LawsPage.Change;
import com.rndmodgames.futtoboru.engine.era.LawsPage.Line;
import com.rndmodgames.futtoboru.engine.era.MeetingCard;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-23: the one rule that matters to the player next, for the Laws and Authority screens: the nearest of the
 * signing deadline of his league (a dated law), the next change of a law this season (the era events) and the next
 * meeting of his governing body (the meeting card). All of it is read from the dated data; nothing is named here.
 */
public final class NextRule {

    /** what the pick is about */
    public enum Kind {
        DEADLINE, CHANGE, MEETING, NONE
    }

    /** the pick: its day (null for none), the words of the primary action and its why line */
    public record Pick(Kind kind, LocalDate day, String text, String why) {
    }

    public static final String PRIMARY_NAME = "rule-primary";
    public static final String WHY_NAME = "rule-primary-why";

    private NextRule() {
    }

    /** @return the nearest of the three, from {@code today} on (the first of a tie: deadline, change, meeting) */
    public static Pick of(SaveGame save, LocalDate today) {
        Pick best = null;
        for (LawsScreenTable.Group group : LawsScreenTable.groups(save, today)) {
            for (Line line : group.laws().inForce()) {
                if ("season_laws_deadline".equals(line.key()) && !line.args().isEmpty()
                        && line.args().get(0) instanceof MonthDay md) {
                    LocalDate day = md.atYear(md.getMonthValue() <= 6 ? group.laws().seasonEnd().getYear()
                            : group.laws().seasonEnd().getYear() - 1); // SEASON-WINDOW-OK within the laws' year
                    if (!day.isBefore(today) && (best == null || day.isBefore(best.day()))) {
                        best = new Pick(Kind.DEADLINE, day,
                                LanguageModLoader.format("uxp23_next_deadline", GameFormat.weekdayDate(day)),
                                LanguageModLoader.getValue("uxp23_why_deadline"));
                    }
                }
            }
            for (Change change : group.laws().changes()) {
                if (best == null || change.from().isBefore(best.day())) {
                    best = new Pick(Kind.CHANGE, change.from(),
                            LanguageModLoader.format("uxp23_next_change", GameFormat.weekdayDate(change.from()),
                                    LanguageModLoader.getValue(LawsPage.topicKey(change.line().topic()))),
                            LanguageModLoader.format("uxp23_why_change",
                                    LawsScreenTable.text(change.line(), group.laws().seasonEnd())));
                }
            }
        }
        MeetingCard meeting = MeetingCard.of(save);
        if (meeting != null && meeting.next() != null && !meeting.next().isBefore(today)
                && (best == null || meeting.next().isBefore(best.day()))) {
            best = new Pick(Kind.MEETING, meeting.next(),
                    LanguageModLoader.format("uxp23_next_meeting", meeting.bodyName(), GameFormat.weekdayDate(meeting.next())),
                    LanguageModLoader.getValue("uxp23_why_meeting"));
        }
        return best != null ? best : new Pick(Kind.NONE, null, LanguageModLoader.getValue("uxp23_next_none"),
                LanguageModLoader.getValue("uxp23_why_none_rule"));
    }

    /**
     * the primary button and its why line; the click opens {@code target} through {@code menu}
     *
     * @param opposite what a law's change or the meeting opens: the screen of the other half of the pair
     */
    public static VisTable widget(Pick pick, GameScreenId opposite, GameScreenId meetingScreen, MainMenuManager menu) {
        GameScreenId target = switch (pick.kind()) {
        case DEADLINE -> GameScreenId.TRANSFERS;
        case MEETING -> meetingScreen;
        default -> opposite;
        };
        VisTable box = new VisTable();
        box.top().left();
        VisTextButton button = new VisTextButton(pick.text(), CompetitionUi.PRIMARY);
        button.setName(PRIMARY_NAME);
        UiTooltips.tip(button, "tip_uxp23_next_rule");
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (menu != null) {
                    menu.openMenuEntry(target);
                }
            }
        });
        box.add(button).left().row();
        VisLabel why = new WrapLabel(pick.why());
        why.setWrap(true);
        why.setColor(UiTheme.color("text.secondary"));
        why.setName(WHY_NAME);
        box.add(why).left().growX().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();
        return box;
    }
}
