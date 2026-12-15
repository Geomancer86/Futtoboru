package com.rndmodgames.futtoboru.tables.tactics;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.PlayLike;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticSheetView;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.ui.SlimGauge;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC66-30 (TACTICS_MODERN.md 10.3): the "Play like..." card of the modern tactics sheet. The famous sides the game
 * date and the player's country open, each with its why line and how well the squad suits it (word and stars, D46);
 * "Play like this" puts its shape, roles and instructions on the tactic being edited, which stays editable. The sides
 * the date or country keep closed are listed below, dim, each with the reason. All rules are {@link PlayLike}'s.
 */
public class PlayLikePanel extends VisTable {

    /** Actor names for the headless tests. */
    public static final String NAME = "tac-like", PICK = "tac-like-pick", APPLY = "tac-like-apply",
            WHY = "tac-like-why", SUIT = "tac-like-suit", CLOSED = "tac-like-closed-";

    /** an entry in the choice box */
    private record Item(PlayLike.Entry entry, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * @param entries  {@link PlayLike#entries} for the game date and the club's country
     * @param selected the entry id kept from the last build (null: the first)
     * @param onPick   called with the entry id when the player changes the choice
     * @param onApply  called with the entry to put on the tactic
     */
    public PlayLikePanel(Club club, TeamSheet sheet, Tactic tactic, TacticCatalogue catalogue, List<PlayLike.Entry> entries,
            String selected, int season, String country, Consumer<String> onPick, Consumer<PlayLike.Entry> onApply) {
        super(true);
        setName(NAME);
        top().left();
        setBackground(CompetitionUi.card());
        pad(UiTheme.space("xs"));
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("tac_like_title"));
        title.setColor(UiTheme.color("text.heading"));
        add(title).left().growX().row();

        List<PlayLike.Entry> open = new ArrayList<>();
        List<PlayLike.Entry> closed = new ArrayList<>();
        for (PlayLike.Entry e : entries) {
            (e.available() ? open : closed).add(e);
        }
        if (open.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("tac_like_none"));
            none.setName(WHY);
            none.setColor(UiTheme.color("text.secondary"));
            add(none).left().growX().row();
        } else {
            Array<Item> items = new Array<>();
            Item chosen = null;
            for (PlayLike.Entry e : open) {
                Item item = new Item(e, label(e));
                items.add(item);
                if (e.id().equals(selected)) {
                    chosen = item;
                }
            }
            VisSelectBox<Item> box = new VisSelectBox<>();
            box.setName(PICK);
            box.setItems(items);
            if (chosen != null) {
                box.setSelected(chosen);
            }
            Item shown = box.getSelected();
            box.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    onPick.accept(box.getSelected().entry().id());
                }
            });
            PlayLike.Entry e = shown.entry();
            VisTable pickRow = new VisTable(true);
            pickRow.add(box).width(UiTheme.size("col.wide"));
            VisTextButton apply = new VisTextButton(LanguageModLoader.getValue("tac_like_apply"));
            apply.setName(APPLY);
            apply.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    onApply.accept(e);
                }
            });
            pickRow.add(apply);
            add(pickRow).left().row();
            VisLabel why = new WrapLabel(why(e, catalogue));
            why.setName(WHY);
            why.setWrap(true);
            why.setColor(UiTheme.color("text.secondary"));
            add(why).left().growX().minWidth(WrapLabel.narrowest()).row();
            // how well the squad suits it: the side applied to a copy
            Tactic copy = tactic.copy();
            PlayLike.apply(copy, e.identity(), sheet, TeamSheets.squadById(club), season, country, catalogue);
            TacticSheetView.Rated suit = PlayLike.suit(club, sheet, copy, catalogue);
            SlimGauge gauge = new SlimGauge(LanguageModLoader.getValue("tac_like_suit"),
                    LanguageModLoader.getValue(suit.wordKey()), suit.stars());
            gauge.setName(SUIT);
            add(gauge).left().growX().row();
        }
        int i = 0;
        for (PlayLike.Entry e : closed) {
            VisLabel line = new WrapLabel(LanguageModLoader.format("tac_like_closed", label(e),
                    LanguageModLoader.format(stateKey(e.state()),
                            String.valueOf(e.from().getYear()), String.valueOf(e.until().getYear()))));
            line.setName(CLOSED + i++);
            line.setWrap(true);
            line.setColor(UiTheme.color("text.muted"));
            add(line).left().growX().minWidth(WrapLabel.narrowest()).row();
        }
    }

    private static String stateKey(PlayLike.State state) {
        return switch (state) {
            case FUTURE -> "tac_like_state_future";
            case ENDED -> "tac_like_state_ended";
            case OTHER_COUNTRY -> "tac_like_state_other_country";
            default -> "tac_like_state_not_in_game";
        };
    }

    static String label(PlayLike.Entry e) {
        return LanguageModLoader.format("tac_like_name", e.clubName(), years(e.from(), e.until()));
    }

    private static String years(LocalDate from, LocalDate until) {
        return from.getYear() == until.getYear() ? String.valueOf(from.getYear())
                : from.getYear() + "-" + until.getYear();
    }

    /** the why line: the style words, the shape and the roles the side is known for, and a note when unsourced */
    static String why(PlayLike.Entry e, TacticCatalogue catalogue) {
        var id = e.identity();
        StringBuilder sb = new StringBuilder();
        sb.append(id.tags().isEmpty() ? LanguageModLoader.getValue("tac_like_no_tags")
                : LanguageModLoader.format("tac_like_known_for", String.join(", ", id.tags())));
        if (id.shape() != null) {
            TacticCatalogue.Step s = catalogue.shapeStep(id.shape());
            if (s != null) {
                sb.append(' ').append(LanguageModLoader.format("tac_like_shape",
                        com.rndmodgames.futtoboru.engine.tactics.TacticWords.text(s.labelKey(), true)));
            }
        }
        List<String> roles = new ArrayList<>();
        for (String r : id.roles()) {
            RoleCatalogue.Role role = RoleCatalogue.loadDefault().role(r);
            if (role != null) {
                roles.add(LanguageModLoader.getValue(role.labelKey()));
            }
        }
        if (!roles.isEmpty()) {
            sb.append(' ').append(LanguageModLoader.format("tac_like_roles", String.join(", ", roles)));
        }
        if (!e.sourced()) {
            sb.append(' ').append(LanguageModLoader.getValue("tac_like_unsourced"));
        }
        return sb.toString();
    }
}
