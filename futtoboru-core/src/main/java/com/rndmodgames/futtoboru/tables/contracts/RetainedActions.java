package com.rndmodgames.futtoboru.tables.contracts;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.contracts.RetainedTerms;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-24: the action card at the top of the retained list: one primary button with a line on why. Men still undecided:
 * take the trainer's word on them (it only drafts; every man can still be changed); none undecided but terms drafted:
 * send them; everything sent or settled: back to the squad. The closed register points at the squad too.
 */
public final class RetainedActions {

    public static final String PRIMARY = "ret-primary";
    public static final String WHY = "ret-primary-why";
    public static final String CARD = "ret-actions";

    /** which thing comes first */
    public enum Kind {
        DECIDE("uxp24_ret_decide", "uxp24_ret_why_decide", "tip_uxp24_ret_decide"),
        SEND("uxp24_ret_send", "uxp24_ret_why_send", "tip_uxp24_ret_send"),
        DONE("uxp24_ret_done", "uxp24_ret_why_done", "tip_uxp24_ret_done"),
        /** the register is read-only (RET-02a): no button, only the line that says why and where to go */
        CLOSED(null, "uxp24_ret_why_closed", null);

        private final String label;
        private final String why;
        private final String tip;

        Kind(String label, String why, String tip) {
            this.label = label;
            this.why = why;
            this.tip = tip;
        }
    }

    private RetainedActions() {
    }

    /** the first thing to do with the open list, by its header counts */
    public static Kind pick(RetainedTerms.Counts counts) {
        if (counts.toDecide() > 0) {
            return Kind.DECIDE;
        }
        return counts.ready() > 0 ? Kind.SEND : Kind.DONE;
    }

    /** the number the label and the why line speak of */
    static int count(Kind kind, RetainedTerms.Counts counts) {
        return kind == Kind.DECIDE ? counts.toDecide() : kind == Kind.SEND ? counts.ready() : counts.sent();
    }

    /** the card: the primary button beside its why line (none on the read-only register); {@code go} is what it does */
    public static VisTable card(Kind kind, int count, Runnable go) {
        VisTable card = Cards.card();
        card.setName(CARD);
        card.pad(UiTheme.space("sm")); // slim: the open list is tight at 1280x720
        if (kind.label != null) {
            VisTextButton primary = new VisTextButton(LanguageModLoader.format(kind.label, count),
                    UiTheme.style("button.primary"));
            primary.setName(PRIMARY);
            UiTooltips.tip(primary, kind.tip);
            primary.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    go.run();
                }
            });
            card.add(primary).left().top().padRight(UiTheme.space("md"));
        }
        WrapLabel why = new WrapLabel(LanguageModLoader.format(kind.why, count));
        why.setName(WHY);
        why.setColor(UiTheme.color("text.secondary"));
        why.setWrap(true);
        card.add(why).left().growX().minWidth(WrapLabel.narrowest()).row();
        return card;
    }
}
