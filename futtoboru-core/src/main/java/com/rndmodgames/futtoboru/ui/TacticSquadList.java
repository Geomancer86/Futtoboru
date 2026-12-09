package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TB-03 (D90): the squad beside the {@link TacticBoard}: each man with his stars where he stands (or where he does
 * best, on the bench), as his observer sees them (a range for a man poorly known, D46). Click a man and the board
 * glows by how he would do in every place (the band word on each disc); click again to let go. The stars and
 * bands come from the {@link TacticBoard.Model}; no number is shown and no rule lives here.
 */
public class TacticSquadList extends VisTable {

    /** Actor names for the headless tests. */
    public static final String NAME = "tactic-squad", STARS = "tactic-squad-stars-";

    private final TacticBoard board;
    private int picked = -1;

    public TacticSquadList(TacticBoard board) {
        this.board = board;
        setName(NAME);
        top().left();
        rebuild();
    }

    private void rebuild() {
        clearChildren();
        add(CompetitionUi.dim(LanguageModLoader.getValue("tac_squad_title"))).left().colspan(2).row();
        for (int i = 0; i < board.model().squad().size(); i++) {
            TacticBoard.Man man = board.model().squad().get(i);
            int slot = man.bestSlot();
            VisLabel name = new WrapLabel(man.name());
            name.setWrap(false);
            name.setEllipsis(true);
            name.setColor(UiTheme.color(man.placedSlot() >= 0 ? "text.primary" : "text.secondary"));
            add(name).left().width(UiTheme.size("tactics.squad.name")).padRight(UiTheme.space("xs"));
            Actor stars = PerceptionCard.stars(man.rating(slot));
            stars.setName(STARS + i);
            add(stars).left().row();
            int index = i;
            name.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    pick(index);
                }
            });
        }
    }

    /** glow the board for this man of the list (a second pick of the same man lets go) */
    public void pick(int index) {
        picked = picked == index ? -1 : index;
        board.focus(picked < 0 ? null : board.model().squad().get(picked));
        rebuild();
    }

    /** @return the man picked in the list, or -1 */
    public int picked() {
        return picked;
    }
}
