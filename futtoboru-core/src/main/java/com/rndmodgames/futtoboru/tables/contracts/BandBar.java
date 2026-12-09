package com.rndmodgames.futtoboru.tables.contracts;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.engine.contracts.RetainedTerms;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * RET-02d: the club's wage band drawn as a bar, floor on the left and ceiling on the right; the wage offered fills
 * it (green when it reaches his ask, amber below), and a tick above marks what he asks. Built from the skin's white
 * drawable, so headless runs need no texture of their own.
 */
public class BandBar extends VisTable {

    private final RetainedTerms.BandMarks marks;

    public BandBar(RetainedTerms.BandMarks marks) {
        this.marks = marks;
        setName("band-bar");
        float w = UiTheme.size("attr.bar.w") * 2;
        float h = UiTheme.size("attr.bar.h");
        float tick = UiTheme.space("xxs");
        float ask = marks.share(marks.ask()) * (w - tick);
        float offer = marks.share(marks.offer()) * w;

        VisTable tickRow = new VisTable();
        tickRow.add().width(Math.max(0f, ask));
        tickRow.add(new Image(VisUI.getSkin().newDrawable("white", UiTheme.color("state.winner")))).size(tick, h);
        tickRow.add().expandX();

        VisTable bar = new VisTable();
        String fill = marks.offer() >= marks.ask() ? "state.positive" : "state.warning";
        if (offer > 0) {
            bar.add(new Image(VisUI.getSkin().newDrawable("white", UiTheme.color(fill)))).size(offer, h);
        }
        if (w - offer > 0) {
            bar.add(new Image(VisUI.getSkin().newDrawable("white", UiTheme.color("text.muted")))).size(w - offer, h);
        }

        float gap = UiTheme.space("xs");
        add();
        add(tickRow).width(w).left();
        add();
        row();
        add(new WrapLabel(Money.format(ContractBand.ofShillings(marks.floor())))).right().padRight(gap);
        add(bar).width(w).left();
        add(new WrapLabel(Money.format(ContractBand.ofShillings(marks.ceiling())))).left().padLeft(gap);
    }

    /** @return the marks drawn (for tests) */
    public RetainedTerms.BandMarks marks() {
        return marks;
    }
}
