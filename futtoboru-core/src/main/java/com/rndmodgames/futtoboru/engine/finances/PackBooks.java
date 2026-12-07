package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubMembership;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG65-08 (START_1965): the books a start pack states in its own money (a squad entry's {@code currency},
 * {@code balance}, {@code wageBill}, {@code socios}, {@code president}: the 1965 Argentine pack's m$n). Stored values
 * are never converted from pounds: {@link BookMoney#assign} turns every club's pound books into its money once, so
 * this step runs right after it and sets the pack's figures back as they are written (the balance, the committee's
 * start balance), scales the opening contracts so the playing week's pay is the pack's wage bill over 52 weeks, counts
 * the pack's socios for the monthly dues ({@link MemberClubs}) and seats the pack's president at the head of the
 * comision. AI clubs are treated alike (D31). A club of a pack that states none is untouched.
 */
public final class PackBooks {

    /** one squad entry's books: the money, the balance and annual wage bill in it, the socios, the president's person id */
    public record Row(String currency, BigDecimal balance, BigDecimal wageBill, int socios, String president) {
    }

    private PackBooks() {
    }

    /**
     * Sets the pack's books on every club that has a row and keeps its books in the row's money.
     *
     * @param people the president's person by data id (may be null)
     * @return how many clubs were set
     */
    public static int apply(SaveGame game, Map<String, Row> rows,
            java.util.function.Function<String, Person> people) {
        if (game == null || rows == null || rows.isEmpty()) {
            return 0;
        }
        int n = 0;
        RandomSource root = game.getSeed() != null ? RandomSource.seeded(game.getSeed()) : null;
        for (Club club : game.getAllClubs()) {
            Row r = club == null ? null : rows.get(club.getDataId());
            if (r == null || r.currency() == null || !r.currency().equals(club.getBookCurrency())) {
                continue; // a club whose books are in another money than the pack's: nothing stated applies
            }
            club.setClubBalance(r.balance());
            if (club.getCommittee() != null) {
                setStart(club.getCommittee(), r.balance());
            }
            scaleWages(club, r.wageBill());
            if (r.socios() > 0) {
                ClubMembership m = club.getMembership() != null ? club.getMembership() : new ClubMembership();
                m.setSocios(r.socios());
                m.setSociosBefore(r.socios());
                club.setMembership(m);
            }
            seatPresident(game, club, root, people != null && r.president() != null ? people.apply(r.president()) : null);
            n++;
        }
        return n;
    }

    private static void setStart(ClubCommittee c, BigDecimal balance) {
        c.setStartBalance(balance);
    }

    /** the contracts' money fields times what makes the playing week's pay the wage bill over 52 weeks */
    static void scaleWages(Club club, BigDecimal annualBill) {
        if (annualBill == null || annualBill.signum() <= 0) {
            return;
        }
        BigDecimal now = ContractTerms.wageBill(club, false);
        if (now == null || now.signum() <= 0) {
            return;
        }
        BigDecimal week = annualBill.divide(BigDecimal.valueOf(52), 6, RoundingMode.HALF_UP);
        BigDecimal factor = week.divide(now, 8, RoundingMode.HALF_UP);
        BookMoney.scaleContracts(club, factor);
        // FIX-ARG-WAGES: later bands (signings, renewals, AI offers) are scaled the same way, and the bill is a year's
        // pay: the club pays the playing wage the year round (ContractTerms.weeklyPay)
        club.setWageScale(factor);
    }

    /** the pack's president heads the comision (the seeded one gives way); no person, no change */
    private static void seatPresident(SaveGame game, Club club, RandomSource root, Person president) {
        if (president == null || root == null || !CommitteeBodies.COMISION_DIRECTIVA.equals(
                CommitteeBodies.kindOf(game, club))) {
            return;
        }
        ClubCommittee c = CommitteeManager.ensure(game, club, root);
        CommitteeMember chair = CommitteeBodies.chair(c.getMembers());
        if (chair != null) {
            chair.setName(president.getName());
            chair.setLastname(president.getLastname());
            if (president.getBirthDate() != null) {
                chair.setBirthYear(president.getBirthDate().getYear());
            }
        }
    }
}
