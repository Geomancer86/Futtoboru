package com.rndmodgames.futtoboru.engine.club;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.WageBudget;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR65-DESK (D78): the chairman's first-week letter to a player who starts in the manager's rung (a 1965 English
 * club): the board writes about the wage budget and the squad, as a chairman writes to his manager, with a line on the
 * League's wage rule (no maximum wage since 1961). Era-gated by the rung: a secretary (1888) gets no such letter, so
 * those careers read exactly as before.
 */
public final class ChairmanLetter {

    public static final String MESSAGE_TYPE = "CHAIRMAN_FIRST_WEEK";

    private ChairmanLetter() {
    }

    /** @return true when the chairman writes about budget and squad (the manager's rung) */
    public static boolean applies(String rung) {
        return ClubRoles.isManager(rung);
    }

    /** @return the letter, or null for a rung that is not the manager's, or a game with no club or day */
    public static Message letter(SaveGame game, Club club, String rung) {
        if (!applies(rung) || game == null || club == null || game.getGameDate() == null) {
            return null;
        }
        LocalDate day = game.getGameDate().toLocalDate();
        Person owner = game.getOwner();
        String name = owner != null && owner.getLastname() != null && !owner.getLastname().isEmpty()
                ? owner.getLastname() : LanguageModLoader.getValue("chairman_letter_default_name");
        WageBudget wages = WageBudget.of(game, club);
        String budget = wages != null ? BookMoney.text(club, wages.budget()) : "?";
        String bill = wages != null ? BookMoney.text(club, wages.bill()) : "?";
        int squad = club.getPlayers() != null ? club.getPlayers().size() : 0;
        Message m = new Message();
        m.setCategory(MessageCategory.LEAGUE);
        m.setMessageType(MESSAGE_TYPE);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.getValue("chairman_letter_title"));
        // LINK-ALL-01: the chairman and the club named in the text are links
        LetterTokens.set(m, LanguageModLoader.format("chairman_letter_body", LetterTokens.person(owner, name),
                LetterTokens.club(club), budget, bill, wageRule(day, club) + basisLine(wages), Integer.toString(squad),
                LanguageModLoader.getValue("chairman_letter_signed")));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** FIX-REV3-MONEY (REV3-01): " " and what the budget is reckoned on (the Finances line says the same), or "" */
    static String basisLine(WageBudget wages) {
        return wages != null && wages.basisKey() != null ? " " + LanguageModLoader.getValue(wages.basisKey()) : "";
    }

    /** the line on the League's wage rule on the day: no maximum wage, or the cap still in force */
    static String wageRule(LocalDate day, Club club) {
        String country = club.getCountry() != null ? club.getCountry().getDataId() : null;
        // DC-06w (D80): the top division of the country's pyramid (pyramids.json), null for a country with none
        String league = com.rndmodgames.futtoboru.engine.season.Pyramids.topOfCountry(country);
        EraProfile.Resolved era = EraRules.at(day, country, league);
        boolean capped = era.has("league.maxWagePerWeek") && era.getInt("league.maxWagePerWeek") > 0;
        if (capped) {
            return LanguageModLoader.getValue("chairman_letter_wage_capped");
        }
        // ARG67R-12 (D80): "since <year>" only where the country's own dated era row lifted the cap
        Integer since = freeSince(day, country, league);
        return since == null ? LanguageModLoader.getValue("chairman_letter_wage_free")
                : LanguageModLoader.format("chairman_letter_wage_free_since", Integer.toString(since));
    }

    /** the year the era row that lifted the country's maximum wage took effect (latest on or before {@code day}), or null */
    public static Integer freeSince(LocalDate day, String country, String league) {
        String family = league == null ? null : EraRules.competitionScope(league)[1];
        Integer year = null;
        LocalDate best = null;
        for (EraProfile.Event e : EraRules.profile().events()) {
            boolean sets = e.effects().stream().anyMatch(f -> "league.maxWagePerWeek".equals(f.param()));
            if (!sets || e.effective().isAfter(day) || (best != null && !e.effective().isAfter(best))
                    || (!e.countries().isEmpty() && !e.countries().contains(country))
                    || (!e.competitions().isEmpty() && !e.competitions().contains(league)
                            && (family == null || !e.competitions().contains(family)))) {
                continue;
            }
            best = e.effective();
            year = e.effective().getYear();
        }
        return year;
    }
}
