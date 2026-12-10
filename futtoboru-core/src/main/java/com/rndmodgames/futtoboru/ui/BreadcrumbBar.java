package com.rndmodgames.futtoboru.ui;

import java.util.List;
import java.util.function.IntConsumer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.menu.Breadcrumb.Crumb;

/**
 * UX-01: the breadcrumb under the top bar: "Home > Squad > J. Goodall > Preston North End", each earlier page a
 * click away. The labels ellipsise when the row is wider than the window (1280x720, a large UI scale): the cells give
 * way together, never push the window wider, and the full title is its tooltip. Colour changes on hover are instant.
 */
public class BreadcrumbBar extends VisTable {

    /** name of the bar, and the prefix of a crumb's name ({@code breadcrumb-<history index>}), for the tests */
    public static final String BAR_NAME = "breadcrumb-bar";
    public static final String CRUMB_PREFIX = "breadcrumb-";

    private final IntConsumer onPick;

    /** @param onPick what a click on the crumb of history index {@code i} does */
    public BreadcrumbBar(IntConsumer onPick) {
        super(false);
        this.onPick = onPick;
        setName(BAR_NAME);
        left();
    }

    private com.rndmodgames.futtoboru.menu.GameScreenId helpScreen;

    /** HELP-CTX-01: the screen whose "?" button ends the bar (null: none); takes effect at the next {@link #show} */
    public void setHelpScreen(com.rndmodgames.futtoboru.menu.GameScreenId screen) {
        this.helpScreen = screen;
    }

    /** Shows {@code crumbs}, oldest first. */
    public void show(List<Crumb> crumbs) {
        clearChildren();
        boolean first = true;
        for (Crumb crumb : crumbs) {
            if (!first) {
                VisLabel sep = new WrapLabel(">");
                sep.setColor(UiTheme.color("text.secondary"));
                add(sep).padLeft(UiTheme.space("xs")).padRight(UiTheme.space("xs"));
            }
            first = false;
            add(label(crumb)).minWidth(UiTheme.space("none")).left();
        }
        add().growX();
        com.kotcrab.vis.ui.widget.VisTextButton help = HelpPanel.button(helpScreen);
        if (help != null) {
            add(help).right().padLeft(UiTheme.space("xs"));
        }
        invalidateHierarchy();
    }

    private VisLabel label(Crumb crumb) {
        String token = crumb.current() ? "text.primary" : "text.secondary";
        VisLabel label = new WrapLabel(crumb.label());
        label.setName(CRUMB_PREFIX + crumb.index());
        label.setColor(UiTheme.color(token));
        label.setEllipsis(true);
        label.setAlignment(Align.left);
        if (crumb.current()) {
            UiTooltips.tipText(label, crumb.label());
            return label;
        }
        label.setTouchable(Touchable.enabled);
        label.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                onPick.accept(crumb.index());
            }

            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                super.enter(event, x, y, pointer, fromActor);
                if (pointer == -1) {
                    label.setColor(UiTheme.color("accent"));
                    if (Gdx.graphics != null) {
                        Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Hand);
                    }
                }
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                super.exit(event, x, y, pointer, toActor);
                if (pointer == -1) {
                    label.setColor(UiTheme.color(token));
                    if (Gdx.graphics != null) {
                        Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
                    }
                }
            }
        });
        if (!crumb.folded()) {
            UiTooltips.tipText(label, crumb.label());
        }
        return label;
    }
}
