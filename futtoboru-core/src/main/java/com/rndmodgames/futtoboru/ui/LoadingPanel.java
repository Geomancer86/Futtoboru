package com.rndmodgames.futtoboru.ui;

import com.kotcrab.vis.ui.widget.VisProgressBar;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.system.LoadProgress;
import com.rndmodgames.futtoboru.system.ProgressSource;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-LOADING: the progress of a {@link LoadProgress} as a title (optional), a bar and the step now running, in the
 * period's voice ("Drawing up the fixtures..."). Shared by the splash and the {@link LoadingOverlay}. The text wraps
 * ({@link WrapLabel}) and the bar takes the width it is given, so it fits 960x540 and up.
 */
public class LoadingPanel extends VisTable {

    public static final String NAME = "loading-panel";
    public static final String BAR = "loading-bar";
    public static final String STEP = "loading-step";

    private final ProgressSource steps;
    private final VisProgressBar bar;
    private final WrapLabel stepLabel;

    /** @param titleKey the language key of the title line, or null for none */
    public LoadingPanel(ShellSkin skin, String titleKey, ProgressSource steps, float width) {
        this.steps = steps;
        setName(NAME);
        if (titleKey != null) {
            add(new WrapLabel(LanguageModLoader.getValue(titleKey), skin.headingStyle)).width(width).row();
        }
        bar = new VisProgressBar(0f, 1f, 0.001f, false);
        bar.setName(BAR);
        add(bar).width(width).padTop(UiTheme.space("md")).row();
        stepLabel = new WrapLabel("", skin.dimStyle);
        stepLabel.setName(STEP);
        add(stepLabel).width(width).padTop(UiTheme.space("sm"));
        refresh();
    }

    /** the bar and the step line follow the steps done */
    public void refresh() {
        bar.setValue(steps.fraction());
        String key = steps.currentKey();
        stepLabel.setText(key == null ? "" : LanguageModLoader.getValue(key));
    }

    public float fraction() {
        return bar.getValue();
    }

    public String stepText() {
        return stepLabel.getText().toString();
    }
}
