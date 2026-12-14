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
    public static final String COUNT = "loading-count";

    private final ProgressSource steps;
    private final VisProgressBar bar;
    private final WrapLabel stepLabel;
    private final WrapLabel countLabel;

    /** @param titleKey the language key of the title line, or null for none */
    public LoadingPanel(ShellSkin skin, String titleKey, ProgressSource steps, float width) {
        this(skin, titleKey, null, steps, width);
    }

    /** FIX-LOADING: {@code titleText} (already in words, e.g. "Getting Liverpool to the pre-season...") wins over the key */
    public LoadingPanel(ShellSkin skin, String titleKey, String titleText, ProgressSource steps, float width) {
        this.steps = steps;
        setName(NAME);
        String title = titleText != null ? titleText : titleKey != null ? LanguageModLoader.getValue(titleKey) : null;
        if (title != null) {
            add(new WrapLabel(title, skin.headingStyle)).width(width).row();
        }
        bar = new VisProgressBar(0f, 1f, 0.001f, false);
        bar.setName(BAR);
        add(bar).width(width).padTop(UiTheme.space("md")).row();
        stepLabel = new WrapLabel("", skin.dimStyle);
        stepLabel.setName(STEP);
        add(stepLabel).width(width).padTop(UiTheme.space("sm")).row();
        // LOAD-H1: what the step has counted so far, a line of its own so the panel never changes height
        countLabel = new WrapLabel(" ", skin.dimStyle);
        countLabel.setName(COUNT);
        add(countLabel).width(width).padTop(UiTheme.space("xs"));
        refresh();
    }

    /** the bar and the step line follow the steps done */
    public void refresh() {
        bar.setValue(steps.fraction());
        String key = steps.currentKey();
        stepLabel.setText(key == null ? "" : LanguageModLoader.getValue(key));
        String counted = countText(steps.progressCount());
        counted = counted.isEmpty() ? " " : counted; // a blank line keeps the height
        if (!counted.contentEquals(countLabel.getText())) {
            countLabel.setText(counted);
        }
    }

    /** LOAD-H1: "People: 12,400 of 31,000"; empty when the step counts nothing */
    public static String countText(LoadProgress.Count count) {
        if (count == null || count.total() <= 0) {
            return "";
        }
        return LanguageModLoader.format("load_count", LanguageModLoader.getValue(count.nounKey()),
                com.rndmodgames.localization.GameFormat.integer(count.done()),
                com.rndmodgames.localization.GameFormat.integer(count.total()));
    }

    public String countText() {
        return countLabel.getText().toString().trim();
    }

    public float fraction() {
        return bar.getValue();
    }

    public String stepText() {
        return stepLabel.getText().toString();
    }
}
