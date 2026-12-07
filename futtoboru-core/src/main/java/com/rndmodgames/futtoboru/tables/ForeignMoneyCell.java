package com.rndmodgames.futtoboru.tables;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.finances.ForeignMoney;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-07: "ours (theirs)": a sum in our money in normal type with the same sum in the other club's money after it in
 * small type (the theme's {@code label.small}), on the transfer market, the offers and the books. The one cell all
 * three share. The small part follows on the same line when both fit in {@code maxWidth}, else drops under it, so a
 * narrow column never clips either.
 */
public final class ForeignMoneyCell {

    public static final String OURS = "foreign-ours";
    public static final String THEIRS = "foreign-theirs";

    private ForeignMoneyCell() {
    }

    /** @return {@code ours} followed by the small "(theirs)", or {@code ours} alone when {@code theirs} is null */
    public static com.badlogic.gdx.scenes.scene2d.Actor of(Label ours, String theirs, float maxWidth) {
        if (ours.getName() == null) {
            ours.setName(OURS);
        }
        if (theirs == null) {
            return ours;
        }
        VisLabel small = new WrapLabel(LanguageModLoader.format("pol07_theirs", theirs), UiTheme.style("label.small"));
        small.setName(THEIRS);
        small.setColor(UiTheme.color("text.secondary"));
        float gap = UiTheme.space("xs");
        VisTable t = new VisTable();
        t.add(ours).left();
        if (ours.getPrefWidth() + gap + small.getPrefWidth() <= maxWidth) {
            t.add(small).left().padLeft(gap);
        } else {
            t.row();
            t.add(small).left();
        }
        return t;
    }

    /**
     * @return a wrapped sentence {@code ours} of {@code width} with the small "(theirs)" at its foot (one column that
     *         never runs past {@code width}); {@code ours} in a cell of its own width when {@code theirs} is null
     */
    public static VisTable sentence(Label ours, String theirs, float width) {
        VisTable t = new VisTable();
        t.add(ours).left().width(width).minWidth(WrapLabel.narrowest());
        if (theirs != null) {
            VisLabel small = new WrapLabel(LanguageModLoader.format("pol07_theirs", theirs),
                    UiTheme.style("label.small"));
            small.setName(THEIRS);
            small.setColor(UiTheme.color("text.secondary"));
            small.setWrap(true);
            t.row();
            t.add(small).left().width(width).minWidth(WrapLabel.narrowest());
        }
        return t;
    }

    /** @return {@link #of(Label, String, float)} with the pair's texts (a null pair: {@code ours} text alone) */
    public static com.badlogic.gdx.scenes.scene2d.Actor of(String oursText, ForeignMoney pair, float maxWidth) {
        return of(new WrapLabel(pair != null ? pair.ours() : oursText), pair != null ? pair.theirs() : null, maxWidth);
    }
}
