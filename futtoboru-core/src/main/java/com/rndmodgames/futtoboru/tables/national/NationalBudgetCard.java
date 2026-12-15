package com.rndmodgames.futtoboru.tables.national;

import java.time.LocalDate;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.internationals.NationalSideState;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalBudget;
import com.rndmodgames.futtoboru.engine.internationals.NationalStaff;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-17 (D88): the Association's money for the side on the national desk: what is left this year in words with stars
 * (D46) and in numbers, and the year's ledger rows (wages, away trips, match fees), newest first.
 */
final class NationalBudgetCard {

    static final String CARD_NAME = "nat-budget-card";
    static final String LEFT_NAME = "nat-budget-left";
    static final String LEDGER_NAME = "nat-budget-ledger";
    static final String ROW_NAME = "nat-budget-row-";
    /** rows shown; older ones are counted */
    static final int ROWS = 12;

    /** the words of the money bands 1..5 (D46: a word with its stars) */
    private static final String[] WORDS = { "nat17_word_1", "nat17_word_2", "nat17_word_3", "nat17_word_4",
            "nat17_word_5" };

    private NationalBudgetCard() {
    }

    private static String roleKey(String role) {
        return switch (role) {
        case NationalStaff.ASSISTANT -> "nat_staff_role_assistant";
        case NationalStaff.TRAINER -> "nat_staff_role_trainer";
        case NationalStaff.PHYSIO -> "nat_staff_role_physio";
        case NationalStaff.DOCTOR -> "nat_staff_role_doctor";
        default -> "nat_staff_role_scout";
        };
    }

    static final String ASK_NAME = "nat-budget-ask-";
    static final String LETTER_NAME = "nat-budget-letter";
    static final String ASK_WHY_NAME = "nat-budget-ask-why";

    /** NAT-17 (Q-NAT-6 A): ask the Association for more this year, and read its last letter. */
    private static VisTable requestBox(SaveGame save, String country, LocalDate day, float wide, Runnable rebuild) {
        VisTable box = new VisTable(true);
        box.top().left();
        NationalSideState s = NationalSideState.peek(save, country);
        NationalData.Posts row = NationalBudget.row(country, day);
        if (s != null && s.answer() != null && s.answerDay() != null) {
            String key = switch (s.answer()) {
            case NationalBudget.GRANTED -> "nat17_letter_granted";
            case NationalBudget.PART -> "nat17_letter_part";
            default -> "nat17_letter_refused";
            };
            VisLabel letter = Cards.prose(LanguageModLoader.format(key, GameFormat.mediumDate(LocalDate.parse(s.answerDay())),
                    NationalBudget.format(row, s.answerUnits(), day)), "text.primary");
            letter.setName(LETTER_NAME);
            box.add(letter).left().width(wide).minWidth(WrapLabel.narrowest()).row();
        }
        String may = NationalBudget.mayAsk(save, country, day);
        if (!NationalBudget.R_ASKED.equals(may)) {
            String key = NationalBudget.R_PENDING.equals(may) ? "nat17_ask_pending"
                    : NationalBudget.R_ONCE.equals(may) ? "nat17_ask_once" : "nat17_ask_nobudget";
            VisLabel why = Cards.prose(LanguageModLoader.getValue(key), "text.secondary");
            why.setName(ASK_WHY_NAME);
            box.add(why).left().width(wide).minWidth(WrapLabel.narrowest()).row();
            return box;
        }
        box.add(Cards.prose(LanguageModLoader.getValue("nat17_ask_hint"), "text.secondary")).left().width(wide)
                .minWidth(WrapLabel.narrowest()).row();
        VisTable buttons = new VisTable(true);
        for (int i = 0; i < NationalBudget.STEPS.length; i++) {
            double share = NationalBudget.STEPS[i];
            VisTextButton b = new VisTextButton(LanguageModLoader.format("nat17_ask_button",
                    NationalBudget.format(row, row.perYear() * share, day)));
            b.setName(ASK_NAME + i);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    NationalBudget.ask(save, country, day, share);
                    rebuild.run();
                }
            });
            buttons.add(b).left();
        }
        box.add(buttons).left().row();
        return box;
    }

    static VisTable build(SaveGame save, String country, LocalDate day, Runnable rebuild) {
        VisTable card = new VisTable(true);
        card.setName(CARD_NAME);
        card.top().left();
        card.add(CompetitionUi.heading(LanguageModLoader.getValue("nat17_heading"))).growX().left().row();
        float wide = UiTheme.size("text.wrap");
        NationalData.Posts row = NationalBudget.row(country, day);
        NationalBudget.Position pos = NationalBudget.position(save, country, day);
        VisTable left = new VisTable(true);
        left.setName(LEFT_NAME);
        if (pos.budget() == null) {
            left.add(Cards.prose(LanguageModLoader.format("nat17_nocap", NationalBudget.format(row, pos.spent(), day)),
                    "text.secondary")).left().width(wide).minWidth(WrapLabel.narrowest());
        } else {
            int band = pos.left() <= 0 ? 1 : Math.max(2, Math.min(5, 1 + (int) Math.ceil(pos.share() * 4)));
            String word = LanguageModLoader.getValue(WORDS[band - 1]);
            String why = LanguageModLoader.getValue(pos.left() <= 0 ? "nat17_word_over" : "nat17_word_ok");
            left.add(Cards.prose(PerceptionStars.withText(word, PerceptionStars.whole(band)) + ". "
                    + LanguageModLoader.format("nat17_left", NationalBudget.format(row, Math.max(0, pos.left()), day),
                            NationalBudget.format(row, pos.budget(), day), why),
                    pos.left() <= 0 ? "state.warning" : "text.primary")).left().width(wide)
                    .minWidth(WrapLabel.narrowest());
        }
        card.add(left).left().padLeft(UiTheme.space("md")).row();

        card.add(requestBox(save, country, day, wide, rebuild)).left().padLeft(UiTheme.space("md")).row();

        VisTable ledger = new VisTable(true);
        ledger.setName(LEDGER_NAME);
        ledger.top().left();
        ledger.add(Cards.heading(LanguageModLoader.getValue("nat17_ledger"), "subheading")).left().row();
        List<NationalBudget.Entry> rows = NationalBudget.ledger(save, country, day.getYear());
        if (rows.isEmpty()) {
            ledger.add(Cards.prose(LanguageModLoader.getValue("nat17_ledger_none"), "text.secondary")).left().width(wide)
                    .minWidth(WrapLabel.narrowest()).row();
        }
        for (int i = 0; i < rows.size() && i < ROWS; i++) {
            NationalBudget.Entry e = rows.get(i);
            String what = switch (e.kind()) {
            case NationalBudget.WAGE -> LanguageModLoader.format("nat17_wage",
                    LanguageModLoader.getValue(roleKey(e.detail())));
            case NationalBudget.GRANT -> LanguageModLoader.getValue("nat17_grant");
            case NationalBudget.TRAVEL -> LanguageModLoader.format("nat17_travel", CallUps.countryName(e.detail()));
            case NationalBudget.GATE -> LanguageModLoader.format("nat66fb_gate", CallUps.countryName(e.detail()));
            case NationalBudget.CAMP -> LanguageModLoader.format("nat17_camp", CallUps.countryName(e.detail()));
            default -> LanguageModLoader.format("nat17_fee", CallUps.countryName(e.detail()));
            };
            VisTable line = new VisTable(true);
            line.setName(ROW_NAME + i);
            line.add(Cards.prose(LanguageModLoader.format("nat17_row_line", GameFormat.mediumDate(e.day()), what,
                    NationalBudget.format(row, e.amount(), day)), "text.primary")).left().width(wide)
                    .minWidth(WrapLabel.narrowest());
            ledger.add(line).left().row();
        }
        if (rows.size() > ROWS) {
            ledger.add(Cards.prose(LanguageModLoader.format("nat17_more", rows.size() - ROWS), "text.secondary")).left()
                    .width(wide).minWidth(WrapLabel.narrowest()).row();
        }
        card.add(ledger).left().padLeft(UiTheme.space("md")).row();
        return card;
    }
}
