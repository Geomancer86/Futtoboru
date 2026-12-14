package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubMembership;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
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
    public record Row(String currency, BigDecimal balance, BigDecimal wageBill, int socios, String president,
            boolean fitToMeans) {
        /** a row whose bill is the pack's own figure */
        public Row(String currency, BigDecimal balance, BigDecimal wageBill, int socios, String president) {
            this(currency, balance, wageBill, socios, president, false);
        }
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
            // FIX-REV3-MONEY (REV3-08): a bill drawn up for a full league year, at a small league's share of it
            double share = com.rndmodgames.futtoboru.engine.contracts.StartingTerms.seasonShare(game, club);
            BigDecimal bill = r.wageBill() == null || share >= 1.0 ? r.wageBill()
                    : r.wageBill().multiply(BigDecimal.valueOf(share)).setScale(0, RoundingMode.HALF_UP);
            scaleWages(club, fitToMeans(game, club, r, bill), plainBand(game, club));
            if (r.socios() > 0) {
                ClubMembership m = club.getMembership() != null ? club.getMembership() : new ClubMembership();
                m.setSocios(r.socios());
                m.setSociosBefore(r.socios());
                m.setSociosStated(r.socios());
                m.setStatedStature(0);
                club.setMembership(m);
            }
            seatPresident(game, club, root, people != null && r.president() != null ? people.apply(r.president()) : null);
            n++;
        }
        return n;
    }

    /**
     * FIX-NAC67-I (NAC67-25, D31): a bill the data marks as a band's placeholder median ({@code wageBillFit: means}) never
     * exceeds what the club's own ground carries ({@link com.rndmodgames.futtoboru.engine.contracts.StartingTerms#placeholderAllowance}),
     * in the club's money. A small interior club opened on the bill of a Primera B side and ran m$n 10M a year into debt.
     * A sourced or anchored bill is never marked. Draw-free; every club alike.
     */
    static BigDecimal fitToMeans(SaveGame game, Club club, Row r, BigDecimal bill) {
        if (!r.fitToMeans() || bill == null || bill.signum() <= 0 || game == null || game.getGameDate() == null) {
            return bill;
        }
        com.rndmodgames.futtoboru.data.League own = com.rndmodgames.futtoboru.engine.season.Leagues.of(game, club);
        int homeGames = own == null || own.getLeagueClubs() == null ? 0 : own.getLeagueClubs().size() - 1;
        java.time.LocalDate day = game.getGameDate().toLocalDate();
        BigDecimal pounds = com.rndmodgames.futtoboru.engine.contracts.StartingTerms.placeholderAllowance(club,
                ClubEconomies.of(game, club, day), homeGames, day); // ECO-ARG-MEANS: at the gate's own price
        BigDecimal allowed = pounds == null ? BigDecimal.ZERO : BookMoney.toBooks(club, pounds, day);
        // the members' dues are the larger part of a small club's receipts: the same wage share of a year of them
        MemberClubs.Row member = MemberClubs.memberRow(game, club, day);
        if (member != null && r.socios() > 0) {
            allowed = allowed.add(MemberClubs.dues(game, club, member, r.socios(), day).multiply(BigDecimal.valueOf(12))
                    .multiply(BigDecimal.valueOf(com.rndmodgames.futtoboru.engine.contracts.StartingTerms.WAGE_SHARE)));
        }
        return allowed.signum() <= 0 ? bill : bill.min(allowed.setScale(0, RoundingMode.HALF_UP));
    }

    private static void setStart(ClubCommittee c, BigDecimal balance) {
        c.setStartBalance(balance);
    }

    /**
     * FIX-ARG-LONG: the club's band in its own money at the plain rate (no pack scale yet), the band its later
     * engagements are priced from; null without a game
     */
    static ContractBand plainBand(SaveGame game, Club club) {
        if (game == null || game.getGameDate() == null) {
            return null;
        }
        club.setWageScale(null);
        return ContractManager.bandOf(game, club, ContractCalendar.seasonOf(club, game.getGameDate().toLocalDate()));
    }

    /**
     * The contracts' money fields times what makes the playing week's pay the wage bill over 52 weeks; the club's
     * later bands (signings, renewals, AI offers, the rollover's re-engagements) are priced on the pack's level.
     * <p>
     * FIX-ARG-LONG (D31): the later bands' scale is measured against {@code band} (the club's band at the plain rate):
     * a man at the band's middle asks the pack's average weekly wage. It used to be the opening contracts' factor, but
     * the start squad's terms were fitted to the pack's m$n bill as if it were pounds and then turned into m$n once
     * more (about 480 times too much; FIX-START-TERMS-MN fits them in pounds now, so the opening factor is about 1
     * and agrees with this scale, which stays as the exact measure), so that factor was about 1/480 and every engagement after the first rollover
     * cost m$n 1 a week: the clubs' wage bills vanished and their books ran past m$n 100 million by 1967. Without a
     * paid band (or no band) the opening factor stands, as before.
     */
    static void scaleWages(Club club, BigDecimal annualBill, ContractBand band) {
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
        // FIX-ARG-WAGES: the bill is a year's pay: the club pays the playing wage the year round (ContractTerms.weeklyPay)
        club.setWageScale(bandScale(club, week, band, factor));
    }

    /** FIX-ARG-LONG: the scale that puts the middle of {@code band} at the pack's average weekly wage per paid man */
    static BigDecimal bandScale(Club club, BigDecimal week, ContractBand band, BigDecimal fallback) {
        int paid = 0;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && Boolean.TRUE.equals(c.getIsActive()) && c.getWeeklyWage() != null
                    && c.getWeeklyWage().signum() > 0) {
                paid++;
            }
        }
        if (band == null || paid == 0) {
            return fallback;
        }
        BigDecimal mid = band.getSeasonWageMin().add(band.getSeasonWageMax()).divide(BigDecimal.valueOf(2), 6,
                RoundingMode.HALF_UP);
        if (mid.signum() <= 0) {
            return fallback;
        }
        BigDecimal perMan = week.divide(BigDecimal.valueOf(paid), 6, RoundingMode.HALF_UP);
        return perMan.divide(mid, 8, RoundingMode.HALF_UP);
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
