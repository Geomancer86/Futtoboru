package com.rndmodgames.futtoboru.tables.tactics;

import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC66-13 (TACTICS_MODERN.md 2): the role of one slot of the shape on the modern tactics sheet. A drop-down of "the
 * shape's own duty" and the roles the slot's place fits and the season's laws allow ({@link RoleCatalogue#offered}),
 * and under it a short line for the role picked: what he does and why the game had him. A role sits on the slot of the
 * tactic, not on a man.
 */
public class SlotRolePanel extends VisTable {

    /** Actor names for the headless tests. */
    public static final String NAME = "tac-role-panel", PICK = "tac-role-pick", LINE = "tac-role-line";

    /** a role (null: the shape's own duty) in the drop-down */
    private record Item(RoleCatalogue.Role role, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * @param placeLabel the slot's place in the day's words ("Right back")
     * @param onChange   called after a role is set or cleared on {@code tactic}
     */
    public SlotRolePanel(Tactic tactic, int slot, String placeLabel, int season, String country,
            Consumer<Integer> onChange) {
        super(true);
        setName(NAME);
        top().left();
        Position position = tactic.getShape().slot(slot);
        List<RoleCatalogue.Role> offered = RoleCatalogue.loadDefault().offered(position, season, country);
        add(new WrapLabel(LanguageModLoader.format("tac_m_role_of", placeLabel))).left().row();
        if (offered.isEmpty()) {
            add(new WrapLabel(LanguageModLoader.getValue("tac_m_role_none"))).left()
                    .width(UiTheme.size("tactics.side.w")).minWidth(WrapLabel.narrowest()).row();
            return;
        }
        Array<Item> items = new Array<>();
        Item own = new Item(null, LanguageModLoader.getValue("tac_m_role_own"));
        items.add(own);
        Item selected = own;
        String held = tactic.getRole(slot);
        for (RoleCatalogue.Role r : offered) {
            Item item = new Item(r, LanguageModLoader.getValue(r.labelKey()));
            items.add(item);
            if (r.id().equals(held)) {
                selected = item;
            }
        }
        VisSelectBox<Item> box = new VisSelectBox<>();
        box.setName(PICK);
        box.setItems(items);
        box.setSelected(selected);
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                RoleCatalogue.Role r = box.getSelected().role();
                tactic.setRole(slot, r == null ? null : r.id());
                onChange.accept(slot);
            }
        });
        add(box).left().width(UiTheme.size("col.wide")).row();
        RoleCatalogue.Role r = selected.role();
        WrapLabel line = new WrapLabel(r == null ? LanguageModLoader.getValue("tac_m_role_own_does")
                : LanguageModLoader.format("tac_m_does_why", LanguageModLoader.getValue(r.doesKey()),
                        LanguageModLoader.getValue(r.whyKey())));
        line.setName(LINE);
        line.setWrap(true);
        line.setColor(UiTheme.color("text.secondary"));
        add(line).left().width(UiTheme.size("tactics.side.w")).minWidth(WrapLabel.narrowest()).row();
    }
}
