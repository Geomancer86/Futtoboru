package com.rndmodgames.futtoboru.tables.schedule;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * The Schedule screen (U-08): the club's calendar on the left, the form to arrange a friendly on the right.
 */
public class ScheduleScreenTable extends VisTable {

    private Club currentClub;

    final FixturesTable fixturesTable;
    final ArrangeFriendlyTable arrangeFriendlyTable;

    public ScheduleScreenTable(Game parent) {
        super(true);
        Futtoboru game = (Futtoboru) parent;

        fixturesTable = new FixturesTable(game, this);
        com.kotcrab.vis.ui.widget.VisScrollPane fixturesScrollPane = UiScroll.vertical(fixturesTable);
        fixturesScrollPane.setScrollingDisabled(true, false); // U-20 polish: the weeks fit the width, they scroll down
        fixturesScrollPane.setFadeScrollBars(false);
        arrangeFriendlyTable = new ArrangeFriendlyTable(game, this);

        this.row();
        this.add(fixturesScrollPane).fill().expand();
        // U-20 polish: the form has a width of its own (its hint used to ask for 500 px and push the panel sideways)
        this.add(arrangeFriendlyTable).top().width(UiTheme.size("schedule.form.w")).padLeft(UiTheme.space("md"));
    }

    public void updateDynamicComponents() {
        fixturesTable.setCurrentClub(currentClub);
        arrangeFriendlyTable.setCurrentClub(currentClub);
        arrangeFriendlyTable.setSelectedDate(fixturesTable.getSelectedDate());
        fixturesTable.updateDynamicComponents();
        arrangeFriendlyTable.updateDynamicComponents();
    }

    public Club getCurrentClub() {
        return currentClub;
    }

    public void setCurrentClub(Club currentClub) {
        this.currentClub = currentClub;
    }
}
