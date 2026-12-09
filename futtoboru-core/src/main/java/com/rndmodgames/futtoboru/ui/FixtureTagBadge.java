package com.rndmodgames.futtoboru.ui;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.schedule.FixtureTags;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SCHED-TAGS (playtest QoL): the small themed badge for a fixture's {@link FixtureTags.Tag}s - a colour swatch and the
 * tag's word ("Derby", "Cup") in the tag's theme colour - shared by the schedule, the calendar and the home next-match
 * widget so the mark reads the same everywhere. Theme colours only (no literals); the word ellipses rather than widen a
 * narrow calendar cell past its column.
 */
public final class FixtureTagBadge {

    private FixtureTagBadge() {
    }

    /** A left-packed row of badges for {@code tags}; an empty table when there are none. */
    public static VisTable badges(List<FixtureTags.Tag> tags) {
        return badges(tags, null);
    }

    /**
     * ARGD-05: as {@link #badges(List)}; a derby badge reads the rivalry's own name ("Superclasico") when
     * {@code rivalryName} is not null, else the plain word.
     */
    public static VisTable badges(List<FixtureTags.Tag> tags, String rivalryName) {
        VisTable row = new VisTable();
        row.left();
        if (tags != null) {
            for (FixtureTags.Tag tag : tags) {
                row.add(badge(tag, tag == FixtureTags.Tag.DERBY ? rivalryName : null)).left().padRight(UiTheme.space("xs")).minWidth(UiTheme.space("none"));
            }
        }
        return row;
    }

    /** One badge: the tag's colour swatch and its word, both in the tag's theme colour. */
    public static VisTable badge(FixtureTags.Tag tag) {
        return badge(tag, null);
    }

    /** One badge with {@code label} in place of the tag's word when it is not null (ARGD-05). */
    public static VisTable badge(FixtureTags.Tag tag, String label) {
        VisTable pill = new VisTable();
        pill.add(new Image(fill(tag.colorToken()))).size(UiTheme.size("preview.swatch"))
                .padRight(UiTheme.space("xxs"));
        VisLabel word = new WrapLabel(label != null ? label : LanguageModLoader.getValue(tag.wordKey()), UiTheme.style("label.small"));
        word.setColor(UiTheme.color(tag.colorToken()));
        word.setEllipsis(true);
        word.setAlignment(Align.left);
        pill.add(word).left().minWidth(UiTheme.space("none"));
        return pill;
    }

    private static Drawable fill(String colorToken) {
        return VisUI.getSkin().newDrawable("white", UiTheme.color(colorToken));
    }
}
