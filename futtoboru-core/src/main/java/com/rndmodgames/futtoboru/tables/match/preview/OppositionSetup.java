package com.rndmodgames.futtoboru.tables.match.preview;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SetPieceTakers;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.club.BoardTraits;
import com.rndmodgames.futtoboru.engine.tactics.AiLeanings;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC66AI-01 (D86, D46): the other side's modern setup on the opposition card, read from the very sheet the preview
 * shows ({@code TeamSheets.preview}: the pick the club makes at kick-off, same seed): the press, tempo, full-backs and
 * the back line in words and stars (how hard they go: 1 to 5), the other steps they play in words, the corner
 * set-up, their roles and a named marker, and a why line (the club's sourced identity of the day, else its manager's
 * trait, else "no settled habits"). Empty on a sheet the modern era has not opened (the legacy shape and style line
 * stands alone). Pure over the sheet: no draw. Texts are bundle keys (fragment {@code FIX-TAC66AI-A}).
 */
public final class OppositionSetup {

    /** Settings whose steps read as an intensity, lowest to highest (the default step counts when unset). */
    private static final Map<String, List<String>> INTENSITY = Map.of(
            "closing", List.of("wait", "goToMan", "pressHigh"),
            "tempo", List.of("patient", "usual", "quick"),
            "backs", List.of("stayHome", "usual", "playUp"),
            "fullBacks", List.of("stay", "asShape", "push", "overlap"));
    /** The order of the lines: the intensities first, then the other steps the side plays. */
    private static final List<String> ORDER = List.of("closing", "tempo", "fullBacks", "backs", "transition",
            "leadPlay", "corners", "cornerDefence", "freeKicks", "throwIns", "setPieces", "interchange");

    /** One line: the setting's label key, the step's label key, and its stars (null: no scale, words only). */
    public record Line(String settingKey, String stepKey, PerceptionStars.Rating stars) {
    }

    /** The whole setup; {@code lines} is empty when nothing modern is shown. */
    public record Setup(List<Line> lines, List<OppositionData.Text> men, OppositionData.Text why) {
        public boolean isEmpty() {
            return lines.isEmpty() && men.isEmpty();
        }

        /** @return every text of the setup, rendered (the layout test reads them for raw keys) */
        public List<String> texts() {
            List<String> all = new ArrayList<>();
            for (Line l : lines) {
                all.add(LanguageModLoader.getValue(l.settingKey()));
                all.add(LanguageModLoader.getValue(l.stepKey()));
            }
            for (OppositionData.Text t : men) {
                all.add(OppositionData.render(t));
            }
            if (why != null) {
                all.add(OppositionData.render(why));
            }
            return all;
        }
    }

    public static final Setup NONE = new Setup(List.of(), List.of(), null);

    private OppositionSetup() {
    }

    /**
     * The setup of {@code sheet} for {@code opponent} on {@code day}.
     *
     * @param manOf an opponent's player by id (for the names of the roles and the marker); may return null
     */
    public static Setup of(TeamSheet sheet, Club opponent, LocalDate day, java.util.function.Function<Long, Player> manOf) {
        if (sheet == null || opponent == null || day == null) {
            return NONE;
        }
        String country = opponent.getCountry() != null ? opponent.getCountry().getDataId() : null;
        int season = TacticContext.seasonOf(day.atStartOfDay());
        if (!TacticEra.modernSheet(season, country)) {
            return NONE;
        }
        Tactic tactic = sheet.getTactic();
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        List<Line> lines = new ArrayList<>();
        for (String id : ORDER) {
            TacticCatalogue.Setting setting = catalogue.setting(id);
            if (setting == null) {
                continue;
            }
            List<String> scale = INTENSITY.get(id);
            String stepId = tactic.getStep(id);
            if (stepId == null && scale == null) {
                continue; // a plain setting left as usual is not news
            }
            TacticCatalogue.Step step = stepId != null ? setting.step(stepId) : setting.defaultStep();
            if (step == null || !step.allowedIn(season, country)) {
                continue;
            }
            PerceptionStars.Rating stars = null;
            if (scale != null && scale.contains(step.id())) {
                stars = PerceptionStars.whole(1 + Math.round(4f * scale.indexOf(step.id()) / (scale.size() - 1)));
            }
            lines.add(new Line(setting.labelKey(), step.labelKey(), stars));
        }
        List<OppositionData.Text> men = new ArrayList<>();
        RoleCatalogue roles = RoleCatalogue.loadDefault();
        for (Map.Entry<Integer, String> e : new java.util.TreeMap<>(rolesBySlot(tactic)).entrySet()) {
            RoleCatalogue.Role role = roles.role(e.getValue());
            Long id = sheet.getPlayerId(e.getKey());
            Player p = id != null && manOf != null ? manOf.apply(id) : null;
            if (role != null && p != null) {
                men.add(OppositionData.Text.of("opp_setup_role", name(p), OppositionData.Text.of(role.labelKey())));
            }
        }
        SetPieceTakers named = sheet.getSetPieceTakers();
        if (named != null && named.getMarkerId() != null && named.getMarkTargetId() != null && manOf != null) {
            Player marker = manOf.apply(named.getMarkerId());
            if (marker != null) {
                men.add(OppositionData.Text.of("opp_setup_marker", name(marker)));
            }
        }
        return new Setup(lines, men, why(opponent, day, tactic, sheet.getShape()));
    }

    private static Map<Integer, String> rolesBySlot(Tactic tactic) {
        Map<Integer, String> out = new java.util.HashMap<>();
        for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
            String r = tactic.getRole(slot);
            if (r != null) {
                out.put(slot, r);
            }
        }
        return out;
    }

    private static String name(Player p) {
        return p.getPerson() != null ? p.getPerson().getName() : String.valueOf(p.getId());
    }

    /** The why line: the club's sourced identity of the day, else its manager's trait, else no settled habits. */
    static OppositionData.Text why(Club opponent, LocalDate day, Tactic tactic, TeamShape shape) {
        AiLeanings.Identity identity = opponent.getDataId() != null
                ? AiLeanings.loadDefault().identity(opponent.getDataId(), day) : null;
        if (identity != null) {
            if (!identity.tags().isEmpty()) {
                return OppositionData.Text.of("opp_setup_why_identity_tags", String.join(", ", identity.tags()));
            }
            return OppositionData.Text.of("opp_setup_why_identity");
        }
        String trait = BoardTraits.managerOf(opponent);
        if (trait != null && AiLeanings.loadDefault().trait(trait) != null
                && !AiLeanings.loadDefault().trait(trait).settings().isEmpty()) {
            return OppositionData.Text.of("opp_setup_why_trait", OppositionData.Text.of("opp_trait_" + trait));
        }
        return OppositionData.Text.of("opp_setup_why_plain");
    }
}
