package com.rndmodgames.futtoboru.tables.club;

import java.time.LocalDate;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.time.LocalDateTime;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.IndividualWork;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.training.IndividualTraining;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingGrids;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TR-IND (D46): a man's individual work as the Training screen and his player page show it: the kind and how long, the
 * trainer's forecast for the week in words and stars (the gain, or the legs for the recovery kinds, and the knock
 * risk; spread by the trainer's skill) and a why line; and the controls to give or stop it.
 */
public final class IndividualWorkPanel {

    private static final String KIND = "training_ind_kind_";
    private static final String WHY = "training_ind_why_";
    private static final String LEN = "training_ind_len_";
    private static final String FOCUS = "training_ind_focus_";
    private static final String LEGS = "training_grid_legs_";
    private static final String RISK = "training_grid_risk_";
    private static final String PROGRESS = "training_ind_progress_";

    private IndividualWorkPanel() {
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** @return the kind's words */
    public static String kindLabel(String id) {
        return text(KIND + IndividualTraining.keyOf(id));
    }

    /** @return the work and how long it runs, in words */
    public static String standing(IndividualWork w) {
        return w.getUntil() == null ? LanguageModLoader.format("training_ind_until_stopped", kindLabel(w.getKind()))
                : LanguageModLoader.format("training_ind_until", kindLabel(w.getKind()),
                        GameFormat.mediumDate(w.getUntil().toLocalDate()));
    }

    /** @return the length choices' words, in {@link IndividualTraining#LENGTHS} order */
    public static String[] lengthLabels() {
        String[] out = new String[IndividualTraining.LENGTHS.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = text(LEN + IndividualTraining.LENGTHS[i]);
        }
        return out;
    }

    /** @return the words of a refused request, or null (it was set) */
    public static String refusal(IndividualTraining.Outcome o) {
        if (o == IndividualTraining.Outcome.FULL) {
            return LanguageModLoader.format("training_ind_full", IndividualTraining.maxMen());
        }
        return o == IndividualTraining.Outcome.KEEPER_ONLY ? text("training_ind_keeper_only") : null;
    }

    /** @return the why line of the week's forecast */
    public static String why(IndividualTraining.Forecast fc) {
        String line = LanguageModLoader.format(WHY + IndividualTraining.keyOf(fc.kind().id()),
                fc.days());
        return fc.paused() > 0 ? line + " " + LanguageModLoader.format("training_ind_why_paused", fc.paused()) : line;
    }

    /**
     * The forecast of the man's work this week: two verdicts (the gain or the legs, the knock risk) and the why line
     * (named {@code indWhy_<man id>}); empty when he has none.
     */
    public static VisTable forecast(SaveGame game, Club club, Player p, TrainingRules rules) {
        VisTable out = new VisTable(true);
        out.top().left();
        LocalDate monday = TrainingGrids.monday(game.getGameDate().toLocalDate());
        IndividualTraining.Forecast fc = IndividualTraining.forecast(game, club, p, monday, rules);
        if (fc == null) {
            return out;
        }
        int skill = Training.trainerSkill(game, club, fc.kind().group().equals(TrainingRules.TECHNICAL)
                ? TrainingRules.TECHNICAL : TrainingRules.PHYSICAL);
        VisTable verdicts = new VisTable(true);
        if (fc.kind().extra()) {
            verdicts.add(PerceptionCard.verdict(text(FOCUS + fc.focusBand()),
                    TrainingGrids.stars(fc.focusBand(), skill), null, false)).left();
        }
        verdicts.add(PerceptionCard.verdict(text(LEGS + fc.legsBand()),
                TrainingGrids.stars(fc.legsBand(), skill), null, false)).left();
        verdicts.add(PerceptionCard.verdict(text(RISK + fc.riskBand()),
                TrainingGrids.stars(6 - fc.riskBand(), skill), null, false)).left();
        out.add(verdicts).left();
        out.row();
        IndividualWork w = IndividualTraining.workOf(club, p);
        if (fc.kind().extra() && w != null && w.getBase() != null) { // DEPTH-INDIV: how far he has come since it began
            Actor progress = PerceptionCard.verdict(
                    LanguageModLoader.format("training_ind_progress", text(PROGRESS + IndividualTraining.progressBand(p, w))),
                    IndividualTraining.progressStars(game, club, p, w), null, false);
            progress.setName("indProgress_" + p.getId());
            out.add(progress).left();
            out.row();
        }
        VisLabel why = Cards.dim(why(fc));
        why.setName("indWhy_" + p.getId());
        why.setWrap(true);
        out.add(why).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest());
        out.row();
        return out;
    }

    /**
     * The controls for one man (his player page): his work and a Stop button, or a kind and a length to pick and Set;
     * a refused request's words under them. {@code refresh} rebuilds the page.
     */
    public static VisTable editor(SaveGame game, Club club, Player p, TrainingRules rules, String[] refused,
            Runnable refresh) {
        VisTable out = new VisTable(true);
        out.top().left();
        IndividualWork w = IndividualTraining.workOf(club, p);
        if (w != null) {
            out.add(new WrapLabel(standing(w))).left();
            VisTextButton stop = new VisTextButton(text("training_ind_stop"));
            stop.setName("indStop");
            stop.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    IndividualTraining.stopByPlayer(club, p);
                    refused[0] = null;
                    refresh.run();
                }
            });
            out.add(stop).left();
            out.row();
            out.add(forecast(game, club, p, rules)).colspan(2).left();
            out.row();
            return out;
        }
        out.add(Cards.dim(text("player_ind_none"))).colspan(2).left();
        out.row();
        List<IndividualTraining.Kind> kinds = IndividualTraining.kindsFor(p);
        String[] labels = new String[kinds.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = kindLabel(kinds.get(i).id());
        }
        VisSelectBox<String> kind = new VisSelectBox<>();
        kind.setName("indKind");
        kind.setItems(labels);
        out.add(kind).colspan(2).left();
        out.row();
        VisSelectBox<String> length = new VisSelectBox<>();
        length.setName("indLength");
        length.setItems(lengthLabels());
        out.add(length).left();
        VisTextButton set = new VisTextButton(text("training_ind_set"));
        set.setName("indSet");
        set.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                LocalDateTime today = game.getGameDate();
                IndividualTraining.Outcome o = IndividualTraining.setByPlayer(club, p,
                        kinds.get(Math.max(0, kind.getSelectedIndex())).id(),
                        IndividualTraining.LENGTHS[Math.max(0, length.getSelectedIndex())], today);
                refused[0] = refusal(o);
                refresh.run();
            }
        });
        out.add(set).left();
        out.row();
        if (refused[0] != null) {
            VisLabel no = new WrapLabel(refused[0]);
            no.setName("indRefused");
            no.setWrap(true);
            no.setColor(UiTheme.color("state.negative"));
            out.add(no).colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest());
            out.row();
        }
        return out;
    }
}
