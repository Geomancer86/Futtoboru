package com.rndmodgames.futtoboru.tables.inbox;

import java.util.List;
import java.util.function.UnaryOperator;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.era.Advisors;
import com.rndmodgames.futtoboru.engine.era.Counsel;
import com.rndmodgames.futtoboru.engine.era.VisionQuiz;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-16 (D89): the short panel under a decision's letter where each hired advisor of the player speaks one line in his
 * voice (the line's words follow his portfolio and his alignment, how sure he sounds follows his skill in words and
 * 1-5 stars, D46), then a warning for each answer that strays from the vision the president stated or hurts an axis
 * whose indicator is low. Nothing is shown when he has hired no one. The advice is {@link Counsel}'s.
 */
public final class CounselPanel {

    public static final String PANEL_NAME = "advisor-counsel";
    /** a voice's line: this + the portfolio */
    public static final String LINE_NAME = "advisor-counsel-";
    /** a warning's line: this + the answer id + "-" + kind */
    public static final String WARN_NAME = "advisor-counsel-warn-";

    /** bundle key prefixes (the stars or the portfolio follows) */
    private static final String LEVEL_KEY = "indicator_level_";
    private static final String SURE_KEY = "asm16_sure_";
    private static final String PORTFOLIO_KEY = "asm15_portfolio_";

    private CounselPanel() {
    }

    /**
     * The panel for a yes/no question, or null when the player has no advisor.
     *
     * @param label the words of an answer (by its id)
     */
    public static VisTable question(SaveGame game, String bodyId, String questionId, int season, UnaryOperator<String> label) {
        List<String> vision = VisionQuiz.stated(game, bodyId);
        List<Counsel.Voice> voices = Counsel.onQuestion(game, Advisors.PLAYER, bodyId, questionId, season, vision);
        if (voices.isEmpty()) {
            return null;
        }
        VisTable t = frame();
        for (Counsel.Voice v : voices) {
            line(t, v, LanguageModLoader.format("asm16_act_vote", label.apply(v.option())), vision);
        }
        for (Counsel.Warning w : Counsel.warnings(game, questionId, vision)) {
            String answer = label.apply(w.option());
            String axis = LanguageModLoader.getValue(VisionQuiz.PREFIX + "_axis_" + w.axis());
            String text = "vision".equals(w.kind()) ? LanguageModLoader.format("asm16_warn_vision", answer, axis)
                    : LanguageModLoader.format("asm16_warn_indicator", answer, axis,
                            LanguageModLoader.getValue(LEVEL_KEY + w.stars()));
            VisLabel l = new WrapLabel(text);
            l.setName(WARN_NAME + w.option() + "-" + w.kind());
            l.setColor(UiTheme.color("state.warning"));
            t.add(l).left().width(width()).row();
        }
        return t;
    }

    /** The panel for the agenda: each man names the pending question he would put first; null when he has no advisor. */
    public static VisTable agenda(SaveGame game, String bodyId, int season, List<String> pending,
            UnaryOperator<String> title) {
        List<String> vision = VisionQuiz.stated(game, bodyId);
        List<Counsel.Voice> voices = Counsel.onAgenda(game, Advisors.PLAYER, bodyId, pending, season, vision);
        if (voices.isEmpty()) {
            return null;
        }
        VisTable t = frame();
        for (Counsel.Voice v : voices) {
            line(t, v, LanguageModLoader.format("asm16_act_agenda", title.apply(v.option())), vision);
        }
        return t;
    }

    private static VisTable frame() {
        VisTable t = new VisTable(true);
        t.setName(PANEL_NAME);
        t.left();
        VisLabel head = Cards.dim(LanguageModLoader.getValue("asm16_title"));
        t.add(head).left().row();
        return t;
    }

    private static float width() {
        return UiTheme.size("col.wide") * 2;
    }

    private static void line(VisTable t, Counsel.Voice v, String action, List<String> vision) {
        String sure = PerceptionStars.withText(LanguageModLoader.getValue(SURE_KEY + v.sureStars()),
                PerceptionStars.whole(v.sureStars()));
        String who = LanguageModLoader.format("asm16_who", v.man().name(),
                LanguageModLoader.getValue(PORTFOLIO_KEY + v.portfolio()), sure);
        String why = vision.isEmpty() ? LanguageModLoader.getValue("asm16_no_vision") : VisionQuiz.words(vision);
        VisLabel l = new WrapLabel(LanguageModLoader.format(v.sayKey(), who, action, why));
        l.setName(LINE_NAME + v.portfolio());
        t.add(l).left().width(width()).row();
    }
}
