package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.club.ChairmanLetter;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.WageBudget;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMoney;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * ARG67R-02/07 (D85, D31): Talleres 1967 reads one wage budget in the first letter, Finances and June; the rival
 * trainers' news is a few letters and a digest; generated trainers carry their club's country's names; a pase between
 * two Argentine clubs is quoted in m$n.
 */
@Tag("long")
class Arg67rCareerTest {

    @Test
    void talleres1967() {
        Career1965 run = Career1965.start("1967", "argentina", "talleres-cordoba", List.of("argentina"), false);
        try {
            Club talleres = run.game.getCurrentClub();
            LocalDate day = run.today();

            // ARG67R-02: letter = Finances = committee on day one, and June reads the same story
            WageBudget first = WageBudget.of(run.game, talleres);
            assertNotNull(first);
            BigDecimal committee = StartingTerms.engagingMeans(run.game, talleres, WageBudget.budgetSeason(talleres, day),
                    day);
            assertEquals(0, first.budget().compareTo(committee), "Finances and the committee read one budget");
            Message letter = run.game.getAllMessages().stream()
                    .filter(m -> ChairmanLetter.MESSAGE_TYPE.equals(m.getMessageType())).findFirst().orElse(null);
            assertNotNull(letter, "the chairman writes in the first week");
            assertTrue(letter.getPlainTextMessage().contains(BookMoney.text(talleres, first.budget())),
                    "the letter's figure is Finances': " + letter.getPlainTextMessage());
            run.playTo(LocalDate.of(1967, 6, 15));
            WageBudget june = WageBudget.of(run.game, talleres);
            assertNotNull(june);
            BigDecimal juneCommittee = StartingTerms.engagingMeans(run.game, talleres,
                    WageBudget.budgetSeason(talleres, run.today()), run.today());
            assertEquals(0, june.budget().compareTo(juneCommittee), "in June Finances and the committee still agree");
            // the figure may move with the season's own gates and socios; each reading is one story (asserted above)
            System.out.println("ARG67R-02 talleres budget " + first.budget() + " (" + first.basis() + ") -> " + june.budget() + " (" + june.basis() + ")");

            // ARG67R-07: the trainers of every club carry a name of its country's pool, not an English one
            Country england = DatabaseLoader.getInstance().getCountryByDataId("england");
            Set<String> english = new HashSet<>(DatabaseLoader.getInstance().getLastNames(england));
            StaffRoles.ensure(run.game, run.game.getGameDate(), run.app.random());
            int seen = 0;
            for (Club c : ContractManager.uniqueClubs(run.game)) {
                Person man = c.getCountry() != null ? StaffRoles.trainerOf(run.game, c) : null;
                if (man != null && man.getCountry() != null) {
                    if (c.getCountry().getDataId().equals("argentina") || c.getCountry().getDataId().equals("paraguay")) {
                        assertFalse(english.contains(man.getLastname()),
                                c.getName() + ": " + man.getName() + " " + man.getLastname() + " (" + man.getCountry().getDataId() + ")");
                    }
                    seen++;
                }
            }
            assertTrue(seen > 10, "trainers seen: " + seen);

            // ARG67R-07: one day of notices: a few letters, the rest in the digest
            LocalDateTime now = run.game.getGameDate();
            int changes = 0;
            for (Club c : ContractManager.uniqueClubs(run.game)) {
                if (c != talleres && TrainerHiring.canDismiss(run.game, c)) {
                    TrainerHiring.dismiss(run.game, c, now);
                    changes++;
                }
            }
            long inTray = run.game.getAllMessages().stream()
                    .filter(m -> TrainerHiring.MSG_RIVAL.equals(m.getMessageType()) && m.getFoldedInto() == null).count();
            assertTrue(changes > 10, "many notices: " + changes);
            assertTrue(inTray <= TrainerHiring.RIVAL_LETTERS_PER_WEEK, "at most a few letters in the tray: " + inTray);

            // ARG67R-07: a pase between two Argentine clubs reads in m$n
            Club other = ContractManager.uniqueClubs(run.game).stream()
                    .filter(c -> c != talleres && c.getCountry() == talleres.getCountry()).findFirst().orElseThrow();
            String fee = TransferMoney.sellerText(talleres, other, 2034 * 240, run.today());
            assertTrue(fee.startsWith("m$n "), fee);
            assertFalse(fee.contains("£"), fee);
        } finally {
            Career1965.finish();
            com.rndmodgames.futtoboru.engine.finances.CareerCurrency.useGame(null); // no peso career leaks into the next test class
        }
    }
}
