package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets;
import com.rndmodgames.futtoboru.engine.recruitment.TransferWindow;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-1211a: what the Registrations screen says about signing a man today and who of the squad may play, read only
 * and by the club's own country's rules (a Boca Juniors 1965 career reads the AFA's and Argentina's market row, a
 * Liverpool one the FA's, the League's and England's): professionals or not, the wait a newcomer's papers take, the
 * signing window, the league's transfer deadline, the foreigner rule, and each man of the squad with his state.
 */
public final class RegistrationEligibility {

    /** one man of the squad: foreign by his club's body, his papers' approval day (null: registered), residency */
    public record Man(Player player, String name, boolean foreigner, LocalDate due, boolean residencyBarred) {

        /** @return true when his registration lets him play today */
        public boolean eligible() {
            return due == null && !residencyBarred;
        }
    }

    /**
     * The day's picture.
     *
     * @param professionals  professionals may be engaged (the country's rule, the body not strictly amateur)
     * @param waitDays       the days a professional newcomer's papers take (0: he plays at once)
     * @param playsFrom      the day such a man signed today may play
     * @param windowClosed   no signing today (the Nacional's block)
     * @param reopens        the day the window opens again, or null
     * @param deadline       the league's transfer deadline of the season, or null for none
     * @param deadlinePassed the deadline is behind us
     * @param foreignImport  the market row's foreigner rule (OPEN, QUOTA, RESIDENCY, CLOSED), or null for no row
     * @param foreignQuota   the most foreigners a club may hold (QUOTA), or null
     * @param foreignOnField the most foreigners on the field in a league match, 0 for no limit
     * @param men            the squad, by name
     */
    public record Day(boolean professionals, int waitDays, LocalDate playsFrom, boolean windowClosed,
            LocalDate reopens, LocalDate deadline, boolean deadlinePassed, String foreignImport, Integer foreignQuota,
            int foreignOnField, List<Man> men) {

        public int eligibleCount() {
            int n = 0;
            for (Man m : men) {
                n += m.eligible() ? 1 : 0;
            }
            return n;
        }

        public int foreignCount() {
            int n = 0;
            for (Man m : men) {
                n += m.foreigner() ? 1 : 0;
            }
            return n;
        }
    }

    private RegistrationEligibility() {
    }

    /** @return the picture for {@code club} on {@code day}, or null for no club or day */
    public static Day of(SaveGame game, Club club, LocalDate day) {
        if (game == null || club == null || day == null) {
            return null;
        }
        boolean pro = Registrations.professionalsAllowed(game, club, day);
        int wait = Registrations.newcomerWaitDays(game, club, day);
        boolean closed = TransferWindow.closed(game, club, day);
        LocalDate reopens = closed ? TransferWindow.reopens(game, club, day) : null;
        LocalDate deadline = TransferDeadline.deadlineFor(game, club, day);
        TransferMarkets.Market m = TransferMarkets.of(TransferMarkets.all(), Registrations.countryOf(club), day);
        int onField = ForeignSheet.limit(club, day, TransferDeadline.leagueOf(game, club));
        List<Man> men = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p == null || p.getPerson() == null) {
                continue;
            }
            LocalDate due = p.getRegistrationDue() != null && p.getRegistrationDue().toLocalDate().isAfter(day)
                    ? p.getRegistrationDue().toLocalDate() : null;
            men.add(new Man(p, p.getPerson().getName(), ForeignSheet.foreigner(p, club, day), due,
                    ForeignSheet.residencyBarred(p, club, day)));
        }
        men.sort(Comparator.comparing(Man::name, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
        return new Day(pro, wait, day.plusDays(wait), closed, reopens, deadline,
                deadline != null && day.isAfter(deadline), m != null ? m.foreignImport() : null,
                m != null ? m.foreignQuota() : null, onField, men);
    }
}
