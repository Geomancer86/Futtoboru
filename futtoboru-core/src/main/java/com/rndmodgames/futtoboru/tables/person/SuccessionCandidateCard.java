package com.rndmodgames.futtoboru.tables.person;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.language.LanguageSkill;
import com.rndmodgames.futtoboru.engine.career.CareerLevels;
import com.rndmodgames.futtoboru.engine.career.CraftLearning;
import com.rndmodgames.futtoboru.engine.career.Inheritance;
import com.rndmodgames.futtoboru.engine.jobs.Succession;
import com.rndmodgames.futtoboru.engine.jobs.SuccessionChoices;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-04 (D83, docs/design/SUCCESSION_V2.md 5): the card of a successor of a kind (heir, protege, ex-player, local,
 * stranger): the man in words and stars (D46), his kind and why line, then from {@link Succession#preview} exactly what
 * passes and what is lost: per skill the level and XP kept, the levels and XP lost and those left to relearn, the
 * languages, and the legacy (fame, committee trust, fans; a negative one in red, with its why and the early hand-over
 * cost when there is one). Numbers are the preview's; nothing is drawn here.
 */
public final class SuccessionCandidateCard {

    /** the cuts of a craft level as stars (the five words of {@code CraftLearning.wordKey}) */
    static final double[] LEVEL_CUTS = { 7, 11, 15, 19 };
    /** placeholder (D30): the old man's doubt, in attribute points, about a man by how well he knows him */
    static final double SPREAD_KNOWN = 0.5;
    static final double SPREAD_FAIR = 1.0;
    static final double SPREAD_HEARSAY = 2.0;

    public static final String SKILL_NAME = "succession-card-skill-";
    public static final String LEGACY_NAME = "succession-card-legacy-";
    public static final String LANGUAGES_NAME = "succession-card-languages";
    public static final String LEGACY_COST_NAME = "succession-card-legacy-cost";

    private SuccessionCandidateCard() {
    }

    /** @return true for a kinded card (not the committee's plain man) */
    public static boolean isKinded(SuccessionChoices.Choice choice) {
        return Inheritance.isKind(choice.kind());
    }

    /** @return the observer's doubt about a man of a kind: his own and his staff well, a stranger by hearsay */
    static double spread(String kind) {
        if (Inheritance.HEIR.equals(kind) || Inheritance.PROTEGE.equals(kind)) {
            return SPREAD_KNOWN;
        }
        return Inheritance.STRANGER.equals(kind) ? SPREAD_HEARSAY : SPREAD_FAIR;
    }

    /** the card of a kinded {@code choice}, its take button named {@code takeName}, run by {@code onTake} */
    public static VisTable of(SaveGame save, SuccessionChoices.Choice choice, String takeName, Runnable onTake) {
        Person man = choice.man();
        String kind = choice.kind();
        Inheritance.Preview pass = Succession.preview(save, man, kind);
        VisTable card = Cards.card();
        VisTable text = new VisTable(true);
        text.left();
        VisLabel name = WrapLabel.wrapped(choice.title(save));
        name.setColor(UiTheme.color("text.primary"));
        text.add(name).left().growX().row();
        text.add(WrapLabel.wrapped(choice.why(save))).left().growX().row();
        int fame = Succession.managerialFame(save, man);
        text.add(PerceptionCard.verdict(LanguageModLoader.getValue(ManagerDetailsData.reputationKey(fame)),
                ManagerDetailsData.reputationStars(fame, spread(kind)), GameFormat.integer(fame), false)).left().row();
        if (Succession.knownAsPlayer(save, man)) { // FIX-SUCC-FAME: his playing name, a line of its own
            int played = man.getReputation() == null ? 50 : man.getReputation();
            text.add(Cards.dim(LanguageModLoader.getValue("succession_card_known_player")))
                    .left().growX().row();
            text.add(PerceptionCard.verdict(LanguageModLoader.getValue(ManagerDetailsData.reputationKey(played)),
                    ManagerDetailsData.reputationStars(played, spread(kind)), GameFormat.integer(played), false))
                    .left().row();
        }
        for (String line : choice.details(save)) {
            text.add(Cards.dim(line)).left().growX().row();
        }
        if (pass != null) {
            skills(text, pass);
            languages(text, pass);
            legacy(text, save, man, pass);
        }
        card.add(text).left().growX();
        VisTextButton take = new VisTextButton(LanguageModLoader.getValue("succession_choose_button"));
        take.setName(takeName);
        take.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onTake.run();
            }
        });
        card.add(take).right().top();
        return card;
    }

    private static void skills(VisTable text, Inheritance.Preview pass) {
        text.add(Cards.titleLabel(LanguageModLoader.getValue("succession_card_passes"))).left().growX()
                .padTop(UiTheme.space("xs")).row();
        for (String skill : CraftLearning.SKILLS) {
            CareerLevels.LevelPass l = pass.level(skill);
            if (l == null) {
                continue;
            }
            VisTable row = new VisTable(true);
            row.setName(SKILL_NAME + skill);
            row.left();
            row.add(Cards.dim(LanguageModLoader.getValue(CraftLearning.skillKey(skill)))).left()
                    .width(UiTheme.size("col.label"));
            row.add(PerceptionCard.verdict(LanguageModLoader.getValue(CraftLearning.wordKey(l.keptLevel())),
                    PerceptionStars.around(l.keptLevel(), LEVEL_CUTS, 0), null, false)).left()
                    .width(UiTheme.size("col.label"));
            row.add(WrapLabel.wrapped(skillLine(l))).left().growX();
            text.add(row).left().growX().row();
        }
    }

    /** the words of one skill: levels and XP kept, lost and left to relearn (from the preview) */
    public static String skillLine(CareerLevels.LevelPass l) {
        if (l.levelsLost() == 0 && l.lostXp() == 0) {
            return LanguageModLoader.format("succession_card_pass_all", l.ownLevel(), l.keptLevel(), l.keptXp());
        }
        return LanguageModLoader.format("succession_card_pass", l.ownLevel(), l.keptLevel(), l.oldLevel(), l.keptXp(),
                l.levelsLost(), l.lostXp(), l.relearnXp());
    }

    private static void languages(VisTable text, Inheritance.Preview pass) {
        StringBuilder sb = new StringBuilder();
        for (LanguageSkill s : pass.languages()) {
            if (sb.length() > 0) {
                sb.append("; ");
            }
            sb.append(PlayerDetailScreenTable.languageName(s.getLanguage())).append(" (").append(LanguageModLoader
                    .getValue(PlayerDetailScreenTable.LANGUAGE_LEVEL_KEY + Math.max(0, Math.min(4, s.getSpeak()))))
                    .append(')');
        }
        VisLabel label = WrapLabel.wrapped(LanguageModLoader.format("succession_card_languages",
                sb.length() == 0 ? LanguageModLoader.getValue("player_languages_none") : sb.toString()));
        label.setName(LANGUAGES_NAME);
        text.add(label).left().growX().padTop(UiTheme.space("xs")).row();
    }

    private static void legacy(VisTable text, SaveGame save, Person man, Inheritance.Preview pass) {
        text.add(Cards.titleLabel(LanguageModLoader.getValue("succession_card_legacy"))).left().growX()
                .padTop(UiTheme.space("xs")).row();
        VisTable row = new VisTable(true);
        row.left();
        legacyFigure(row, "fame", "succession_card_legacy_fame", pass.fame());
        legacyFigure(row, "trust", "succession_card_legacy_trust", pass.committeeTrust());
        legacyFigure(row, "fans", "succession_card_legacy_fans", pass.fans());
        text.add(row).left().row();
        Inheritance.Rules rules = Succession.previewRules(save, man);
        String end = rules.end() == null ? "" : LanguageModLoader.getValue(Succession.reasonKey("reason", rules.end()));
        text.add(Cards.dim(LanguageModLoader.format("succession_card_legacy_why", rules.seasons(), rules.honours(),
                end))).left().growX().row();
        if (pass.fame() < 0 || pass.committeeTrust() < 0 || pass.fans() < 0) {
            text.add(Cards.dim(LanguageModLoader.getValue("succession_card_legacy_stained"))).left().growX().row();
        }
        int percent = Succession.legacyPercent(save);
        if (percent < 100) {
            VisLabel cost = WrapLabel.wrapped(LanguageModLoader.format("succession_card_legacy_cost", percent,
                    100 - percent));
            cost.setName(LEGACY_COST_NAME);
            text.add(cost).left().growX().row();
        }
    }

    private static void legacyFigure(VisTable row, String id, String key, int value) {
        VisLabel label = new WrapLabel(LanguageModLoader.format(key, value > 0 ? "+" + value : String.valueOf(value)));
        label.setName(LEGACY_NAME + id);
        if (value < 0) {
            label.setColor(UiTheme.color("state.negative"));
        }
        row.add(label).left().padRight(UiTheme.space("sm"));
    }
}
