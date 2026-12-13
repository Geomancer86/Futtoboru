package com.rndmodgames.futtoboru.tables.club;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingGrids;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-11: the top of the Training screen. One action card (one obvious primary button with a line on why: find a trainer,
 * a lighter week for tired men, a light week between matches, approve the trainer's plan, else look at the squad), then
 * a card of the men who need attention (injured, tired, low in heart), each a person link with a one-line why.
 */
final class TrainingDesk {

    static final String ACTIONS = "uxp11.actions";
    static final String PRIMARY = "uxp11.primary";
    static final String SECONDARY = "uxp11.secondary";
    static final String WHY = "uxp11.why";
    static final String ATTENTION = "uxp11.attention";
    static final String ATTENTION_NONE = "uxp11.attention.none";
    static final String EFFECT = "uxp11.effect";
    /** tired men (word "tired" or worse) that make the lighter week the primary */
    static final int TIRED_MEN = 3;
    /** days in which two matches make a light week the primary */
    static final int MATCH_WINDOW = 4;
    /** most men listed before "and N more" */
    static final int LISTED = 6;

    /** what the primary button does */
    enum Primary {
        FIND_TRAINER, LIGHTER_WEEK, BETWEEN_MATCHES, APPROVE_PLAN, SQUAD
    }

    private TrainingDesk() {
    }

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** the men whose fatigue reads tired or worse (the injured are listed as injured) */
    static List<Player> tired(Club club) {
        List<Player> out = new ArrayList<>();
        double cut = Fatigue.cut(2);
        for (Player p : players(club)) {
            if (p.getInjury() == null && Fatigue.of(p) >= cut) {
                out.add(p);
            }
        }
        return out;
    }

    static List<Player> injured(Club club) {
        List<Player> out = new ArrayList<>();
        for (Player p : players(club)) {
            if (p.getInjury() != null) {
                out.add(p);
            }
        }
        return out;
    }

    static List<Player> low(Club club) {
        List<Player> out = new ArrayList<>();
        double line = Spirits.rules().get(Spirits.WHY_LOW);
        for (Player p : players(club)) {
            if (p.getInjury() == null && Spirits.of(p) < line) {
                out.add(p);
            }
        }
        return out;
    }

    private static List<Player> players(Club club) {
        List<Player> out = new ArrayList<>();
        for (Player p : club.getPlayers() != null ? club.getPlayers() : List.<Player>of()) {
            if (p != null && p.getId() != null && p.getPerson() != null) {
                out.add(p);
            }
        }
        return out;
    }

    /** matches the club plays in the {@link #MATCH_WINDOW} days from {@code today} */
    static int matchesSoon(Club club, LocalDate today) {
        int n = 0;
        for (int d = 0; d < MATCH_WINDOW; d++) {
            if (Training.hasMatchOn(club, today.plusDays(d))) {
                n++;
            }
        }
        return n;
    }

    static Primary primaryOf(boolean hasTrainer, boolean hasRecovery, boolean onRecovery, int tired, int matchesSoon,
            boolean settled) {
        if (!hasTrainer) {
            return Primary.FIND_TRAINER;
        }
        if (hasRecovery && !onRecovery && tired >= TIRED_MEN) {
            return Primary.LIGHTER_WEEK;
        }
        if (hasRecovery && !onRecovery && !settled && matchesSoon >= 2) {
            return Primary.BETWEEN_MATCHES;
        }
        return settled ? Primary.SQUAD : Primary.APPROVE_PLAN;
    }

    private static VisTextButton button(String text, String name, boolean primary, String tip, Runnable go) {
        VisTextButton b = primary ? new VisTextButton(text, UiTheme.style("button.primary")) : new VisTextButton(text);
        b.setName(name);
        UiTooltips.tip(b, tip);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                go.run();
            }
        });
        return b;
    }

    /** the action card; {@code refresh} rebuilds the page after a plan was set */
    static VisTable actions(SaveGame game, Club club, MainMenuManager menu, TrainingRules rules, Runnable refresh) {
        ClubTraining training = Training.of(club);
        LocalDateTime now = game.getGameDate();
        LocalDate today = now.toLocalDate();
        boolean trainer = StaffRoles.trainerOf(game, club) != null;
        boolean hasRecovery = rules.template(Training.RECOVERY) != null;
        boolean onRecovery = Training.RECOVERY.equals(training.getTemplate());
        int tired = tired(club).size();
        int soon = matchesSoon(club, today);
        Primary primary = primaryOf(trainer, hasRecovery, onRecovery, tired, soon, training.isSettled());
        Runnable toStaff = () -> {
            if (menu != null) {
                menu.setActiveMainScreen(GameScreenId.STAFF);
            }
        };
        Runnable toSquad = () -> {
            if (menu != null) {
                menu.setActiveMainScreen(GameScreenId.MAIN_SQUAD);
            }
        };
        VisTable buttons = new VisTable(true);
        String why;
        switch (primary) {
        case FIND_TRAINER:
            buttons.add(button(t("uxp11_find_trainer"), PRIMARY, true, "tip_uxp11_find_trainer", toStaff));
            why = t("uxp11_why_no_trainer");
            break;
        case LIGHTER_WEEK:
            buttons.add(button(t("uxp11_lighter"), PRIMARY, true, "tip_uxp11_lighter", () -> {
                Training.applyTemplate(club, Training.RECOVERY, rules);
                refresh.run();
            }));
            buttons.add(button(t("uxp11_squad"), SECONDARY, false, "tip_uxp11_squad", toSquad));
            why = LanguageModLoader.format("uxp11_why_lighter", tired);
            break;
        case BETWEEN_MATCHES:
            buttons.add(button(t("uxp11_between"), PRIMARY, true, "tip_uxp11_between", () -> {
                Training.applyTemplate(club, Training.RECOVERY, rules);
                refresh.run();
            }));
            buttons.add(button(t("uxp11_approve"), SECONDARY, false, "tip_uxp11_approve",
                    () -> approve(club, rules, now, refresh)));
            why = LanguageModLoader.format("uxp11_why_between", soon, MATCH_WINDOW);
            break;
        case APPROVE_PLAN:
            buttons.add(button(t("uxp11_approve"), PRIMARY, true, "tip_uxp11_approve",
                    () -> approve(club, rules, now, refresh)));
            why = t("uxp11_why_approve");
            break;
        default:
            buttons.add(button(t("uxp11_squad"), PRIMARY, true, "tip_uxp11_squad", toSquad));
            why = t(tired > 0 || !injured(club).isEmpty() ? "uxp11_why_squad_some" : "uxp11_why_squad_ok");
            break;
        }
        VisTable card = Cards.card();
        card.setName(ACTIONS);
        card.add(buttons).left().row();
        WrapLabel line = new WrapLabel(why);
        line.setName(WHY);
        line.setColor(UiTheme.color("text.secondary"));
        card.add(line).left().growX().minWidth(WrapLabel.narrowest()).row();
        return card;
    }

    private static void approve(Club club, TrainingRules rules, LocalDateTime now, Runnable refresh) {
        TrainingGrids.setGrid(club, TrainingGrids.gridOn(club, now.toLocalDate(), rules).copy(), true, now);
        refresh.run();
    }

    /** the card of the men who need attention: injured, tired, low in heart */
    static VisTable attention(Club club, MainMenuManager menu) {
        VisTable card = Cards.card();
        card.setName(ATTENTION);
        card.add(Cards.header(t("uxp11_attention_title"))).left().row();
        List<Player> hurt = injured(club);
        List<Player> worn = tired(club);
        List<Player> glum = low(club);
        int total = hurt.size() + worn.size() + glum.size();
        if (total == 0) {
            WrapLabel none = new WrapLabel(t("uxp11_attention_none"));
            none.setName(ATTENTION_NONE);
            none.setColor(UiTheme.color("text.secondary"));
            card.add(none).left().growX().minWidth(WrapLabel.narrowest()).row();
            return card;
        }
        int shown = 0;
        for (Player p : hurt) {
            if (shown++ >= LISTED) {
                break;
            }
            String until = p.getInjury().getUntil() != null
                    ? GameFormat.mediumDate(p.getInjury().getUntil().toLocalDate()) : "?";
            line(card, menu, p, LanguageModLoader.format("uxp11_why_injured", until), "state.negative");
        }
        for (Player p : worn) {
            if (shown++ >= LISTED) {
                break;
            }
            line(card, menu, p, LanguageModLoader.format("uxp11_why_tired", t(Fatigue.wordKey(Fatigue.of(p)))),
                    "state.warning");
        }
        for (Player p : glum) {
            if (shown++ >= LISTED) {
                break;
            }
            line(card, menu, p, t("uxp11_why_low"), "state.warning");
        }
        if (total > LISTED) {
            card.add(new WrapLabel(LanguageModLoader.format("uxp11_attention_more", total - LISTED))).left()
                    .growX().minWidth(WrapLabel.narrowest()).row();
        }
        return card;
    }

    private static void line(VisTable card, MainMenuManager menu, Player p, String why, String colour) {
        VisTable row = new VisTable(true);
        row.top().left();
        row.add(EntityLink.toPlayer(menu, p, Training.nameOf(p))).left().top().width(UiTheme.size("col.club"));
        WrapLabel w = new WrapLabel(why);
        w.setColor(UiTheme.color(colour));
        row.add(w).left().growX().minWidth(WrapLabel.narrowest());
        card.add(row).left().growX().row();
    }
}
