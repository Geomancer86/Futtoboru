package com.rndmodgames.futtoboru.autotest;

import com.rndmodgames.futtoboru.DumpStamp;
import com.rndmodgames.futtoboru.ReviewDump;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;

/**
 * REV-ENG65-MONEY: plays an England 1965-66 career (instant result) to {@code -Deng65m.to} (default 15 Jan 1966) and
 * writes target/eng65-money/{club}.txt: start means v bill, signing votes, asks v means, balances, gates per head.
 * Review dump, not an assertion test.
 */
@ReviewDump
class Eng65MoneyReviewTest {

    /** ENG65C-01b: income and spend since {@code from} by ledger line; "other" is what no book line explains. */
    static void breakdown(StringBuilder o, String tag, Club c, LocalDateTime from, BigDecimal startBalance) {
        Map<String, BigDecimal> in = new TreeMap<>();
        BigDecimal listedIn = BigDecimal.ZERO;
        for (com.rndmodgames.futtoboru.data.MatchIncome m : c.getMatchIncomes()) {
            if (m == null || m.getMatchDate() == null || m.getMatchDate().isBefore(from)) {
                continue;
            }
            String comp = m.getCompetitionName() != null ? m.getCompetitionName() : "type" + m.getMatchType();
            BigDecimal gate = m.getTicketRevenue() != null ? m.getTicketRevenue() : BigDecimal.ZERO;
            BigDecimal g = m.getGuarantee() != null ? m.getGuarantee() : BigDecimal.ZERO;
            in.merge("gate[" + comp + "/t" + m.getMatchType() + "]", gate.add(g), BigDecimal::add);
            in.merge("n[" + comp + "/t" + m.getMatchType() + "]", BigDecimal.ONE, BigDecimal::add);
            listedIn = listedIn.add(gate).add(g);
        }
        Map<String, BigDecimal> oneOffIn = new TreeMap<>();
        Map<String, BigDecimal> oneOffOut = new TreeMap<>();
        BigDecimal subs = BigDecimal.ZERO;
        BigDecimal oth = BigDecimal.ZERO;
        BigDecimal[] sp = new BigDecimal[9];
        java.util.Arrays.fill(sp, BigDecimal.ZERO);
        for (com.rndmodgames.futtoboru.data.ClubExpenses e : c.getExpensesHistory()) {
            if (e == null || e.getPeriodStart() == null || e.getPeriodStart().isBefore(from)) {
                continue;
            }
            if (e.getOtherIncome().signum() > 0) {
                oneOffIn.merge(e.getTag() + "|" + e.getMemo(), e.getOtherIncome(), BigDecimal::add);
            }
            if ("ONE_OFF".equals(e.getPeriodType()) && e.getTotalExpenses().signum() > 0) {
                oneOffOut.merge(e.getTag() + "|" + e.getMemo(), e.getTotalExpenses(), BigDecimal::add);
            }
            subs = subs.add(e.getSubscriptions());
            oth = oth.add(e.getOtherIncome());
            sp[0] = sp[0].add(e.getPlayerWages());
            sp[1] = sp[1].add(e.getStaffWages()).add(e.getSecretaryWage());
            sp[2] = sp[2].add(e.getStadiumMaintenance()).add(e.getPitchMaintenance()).add(e.getStadiumRent());
            sp[3] = sp[3].add(e.getTravelExpenses());
            sp[4] = sp[4].add(e.getMatchdayExpenses());
            sp[5] = sp[5].add(e.getMaterialsEquipment()).add(e.getAdministrativeExpenses());
            sp[6] = sp[6].add(e.getOtherExpenses()).add(e.getMenExpenses());
            sp[7] = sp[7].add(e.getInterestExpenses());
            sp[8] = sp[8].add(e.getTotalExpenses());
        }
        BigDecimal listed = listedIn.add(subs).subtract(sp[8]);
        BigDecimal delta = c.getClubBalance().subtract(startBalance);
        o.append(tag).append(' ').append(c.getName()).append(" groundValue ")
                .append(c.getStadium() != null ? c.getStadium().getValue() : null).append(" owned ")
                .append(c.getStadium() != null && c.getStadium().isOwned()).append(" delta ").append(delta).append(" gates+guar ").append(listedIn)
                .append(" subs ").append(subs).append(" otherIncomeBook ").append(oth).append(" | wagesPl ").append(sp[0])
                .append(" staff ").append(sp[1]).append(" ground ").append(sp[2]).append(" travel ").append(sp[3])
                .append(" matchday ").append(sp[4]).append(" admin/kit ").append(sp[5]).append(" otherExp ").append(sp[6])
                .append(" interest ").append(sp[7]).append(" totalExp ").append(sp[8]).append(" | UNBOOKED(transfers,prize,"
                        + "events,tickets..) ").append(delta.subtract(listed)).append(" prizeSeason ").append(c.getSeasonPrizeIncome())
                .append('\n');
        o.append("  ").append(tag).append(" gates by competition ").append(in).append('\n');
        o.append("  ").append(tag).append(" one-off income by tag|memo ").append(oneOffIn).append('\n');
        o.append("  ").append(tag).append(" one-off spend by tag|memo ").append(oneOffOut).append('\n');
    }

    private static void play(String club) throws Exception {
        CupSeam65 seam = CupSeam65.start(club, false);
        StringBuilder o = new StringBuilder();
        try {
            Career1965 r = seam.run;
            LocalDate to = LocalDate.parse(System.getProperty("eng65m.to", "1966-01-15"));
            Club mine = r.game.getCurrentClub();
            int season = ContractCalendar.seasonOf(r.today());
            o.append("CLUB ").append(mine.getName()).append(" ").append(r.today()).append("\n");
            snapshot(o, r, mine, season, "START");
            List<Club> sample = new ArrayList<>();
            for (Club c : r.game.getAllClubs()) {
                if (c != mine && sample.size() < 400) {
                    sample.add(c);
                }
            }
            aiSigning(o, r, sample, season, "START");
            LocalDate startDay = r.today();
            BigDecimal mineStart = mine.getClubBalance();
            Map<Club, BigDecimal> startBal = new java.util.LinkedHashMap<>();
            for (Club c : sample) {
                startBal.put(c, c.getClubBalance());
            }
            com.rndmodgames.futtoboru.engine.recruitment.AiBidTally.enable(true); // FIX-AIBUY: where AI bids stop
            com.rndmodgames.futtoboru.engine.report.AiLedger.enable(true); // AI-LEDGER-1: what AI clubs do, per league
            LocalDate nextWeek = r.today();
            Map<String, Integer> letters = new TreeMap<>();
            Set<Long> seen = new HashSet<>();
            while (r.problems.isEmpty() && !seam.today().isAfter(to)) {
                seam.day(null);
                if (!seam.today().isBefore(nextWeek)) {
                    o.append("BAL ").append(seam.today()).append(' ').append(mine.getClubBalance()).append(" bill ")
                            .append(ContractTerms.wageBill(mine, false)).append('\n');
                    nextWeek = seam.today().plusDays(14);
                }
                for (Message m : r.game.getAllMessages()) {
                    if (m != null && seen.add(m.getId())) {
                        letters.merge(m.getMessageType() + "", 1, Integer::sum);
                    }
                }
            }
            int s2 = ContractCalendar.seasonOf(r.today());
            snapshot(o, r, mine, s2, "END");
            aiSigning(o, r, sample, s2, "END");
            // ENG65MB-05: the richest AI clubs' balances, start to end (do they have the sinks the player's club lacks?)
            startBal.entrySet().stream().sorted((a, b) -> b.getValue().compareTo(a.getValue())).limit(10)
                    .forEach(e -> o.append("AIBAL ").append(e.getKey().getName()).append(' ').append(e.getValue())
                            .append(" -> ").append(e.getKey().getClubBalance()).append(" seasonIncome ").append(e.getKey().getSeasonIncome())
                            .append(" seasonSpend ").append(e.getKey().getSeasonExpenditure()).append(" prize ")
                            .append(e.getKey().getSeasonPrizeIncome()).append(" bill/wk ")
                            .append(ContractTerms.wageBill(e.getKey(), false)).append(" men ")
                            .append(e.getKey().getPlayers() != null ? e.getKey().getPlayers().size() : 0).append(" richFactor ")
                            .append(com.rndmodgames.futtoboru.engine.recruitment.AiOffers.richFactor(e.getKey())).append('\n'));
            // ENG65C-01b: the ledger lines behind each AIBAL line, and the player's club on the same lines
            LocalDateTime t0 = startDay.atStartOfDay();
            List<Club> shown = new ArrayList<>();
            startBal.entrySet().stream().sorted((a, b) -> b.getValue().compareTo(a.getValue())).limit(10)
                    .forEach(e -> shown.add(e.getKey()));
            for (Club c : shown) {
                breakdown(o, "AILINES", c, t0, startBal.get(c));
            }
            breakdown(o, "MYLINES", mine, t0, mineStart);
            o.append("AIBIDGATES ").append(com.rndmodgames.futtoboru.engine.recruitment.AiBidTally.counts()).append('\n');
            com.rndmodgames.futtoboru.engine.recruitment.AiBidTally.enable(false);
            o.append(com.rndmodgames.futtoboru.engine.report.AiLedger.print(r.game, c -> c == mine));
            com.rndmodgames.futtoboru.engine.report.AiLedger.enable(false);
            o.append("LETTERS by type ").append(letters).append(" total ").append(seen.size()).append('\n');
            // gates per head, home sides, dedup
            Set<Long> ids = new HashSet<>();
            Map<String, double[]> gate = new TreeMap<>();
            Set<Long> continentalHosts = new HashSet<>();
            for (Club c : r.game.getAllClubs()) {
                for (Match m : c.getPlayedMatches()) {
                    if (m.isContinental() && m.getHomeClubId() != null) {
                        continentalHosts.add(m.getHomeClubId());
                    }
                }
            }
            int detail = 0;
            for (Club c : r.game.getAllClubs()) {
                for (Match m : c.getPlayedMatches()) {
                    if (m.getAttendance() == null || m.getAttendance() <= 0 || m.getMatchRevenue() == null
                            || !ids.add(m.getId())) {
                        continue;
                    }
                    String cup = seam.cupOf(m);
                    if (m.isContinental() && detail++ < 25) {
                        Club hc = r.game.getClubById(m.getHomeClubId());
                        o.append("EURTIE ").append(hc != null ? hc.getName() : "?").append(" att ").append(m.getAttendance())
                                .append(" rev ").append(m.getMatchRevenue()).append(" price ").append(m.getAdmissionCharged())
                                .append(" missing ").append(m.getGateMissing()).append(" cap ")
                                .append(hc != null && hc.getStadium() != null ? hc.getStadium().getCapacity() : null)
                                .append(" round ").append(m.getRound()).append(" venue ").append(m.getVenue())
                                .append(" holders ").append(com.rndmodgames.futtoboru.engine.finances.SeasonTickets.holdersAt(hc, m))
                                .append(" date ").append(m.getMatchDateTime()).append('\n');
                    }
                    if (m.isContinental() == false && cup == null && m.getVenue() == null && continentalHosts.contains(m.getHomeClubId())) {
                        double[] h = gate.computeIfAbsent("league/other AT CLUBS WITH EUROPEAN TIES", k -> new double[3]);
                        h[0]++;
                        h[1] += m.getAttendance();
                        h[2] += m.getMatchRevenue().doubleValue();
                    }
                    String kind = (cup != null ? cup : "league/other") + (m.getVenue() != null ? " NEUTRAL" : "");
                    double[] a = gate.computeIfAbsent(kind, k -> new double[3]);
                    a[0]++;
                    a[1] += m.getAttendance();
                    a[2] += m.getMatchRevenue().doubleValue();
                }
            }
            for (var e : gate.entrySet()) {
                double[] a = e.getValue();
                o.append(String.format("GATE %-40s n=%d avgAtt=%.0f revenue/head=%.4f GBP%n", e.getKey(), (int) a[0],
                        a[1] / a[0], a[2] / a[1]));
            }
            // player's own matches
            for (Match m : mine.getPlayedMatches()) {
                o.append("MINE ").append(seam.describe(m)).append('\n');
            }
            o.append("PROBLEMS ").append(r.problems).append('\n');
            Path file = Path.of("target", "eng65-money", club + ".txt");
            Files.createDirectories(file.getParent());
            DumpStamp.write(file, o);
            com.rndmodgames.futtoboru.tables.inbox.ReviewLetters.write(r.game, "Eng65Money-" + club, Path.of("target", "review-letters"));
        } finally {
            seam.finish();
        }
    }

    private static void snapshot(StringBuilder o, Career1965 r, Club mine, int season, String tag) {
        LocalDate day = r.today();
        ContractBand band = ContractManager.bandOf(r.game, mine, season + 1);
        ContractBand mb = StartingTerms.meansBand(r.game, mine, band, season + 1, day);
        BigDecimal means = StartingTerms.engagingMeans(r.game, mine, season, day);
        BigDecimal bill = ContractTerms.wageBill(mine, false);
        o.append(tag).append(" balance ").append(mine.getClubBalance()).append(" bill/wk ").append(bill)
                .append(" engagingMeans/wk ").append(means).append(" band ").append(band.getSeasonWageMin()).append('-')
                .append(band.getSeasonWageMax()).append(" squadSize ").append(band.getSquadSize()).append(" meansBand max ")
                .append(mb.getSeasonWageMax()).append(" capNow ").append(com.rndmodgames.futtoboru.engine.contracts.WageCap.onDay(day))
                .append('\n');
        List<Double> ratios = new ArrayList<>();
        List<String> low = new ArrayList<>();
        for (Player p : mine.getPlayers()) {
            PlayerContract c = mine.getContractForPlayer(p.getId());
            if (c == null || c.getWeeklyWage() == null || c.getWeeklyWage().signum() <= 0) {
                continue;
            }
            BigDecimal ask = StartingTerms.askNear(mine, p, mb, day); // ENG65MC-01: the ask the renewal path reads
            double ratio = ask.doubleValue() / c.getWeeklyWage().doubleValue();
            ratios.add(ratio);
            if (ratio < 0.7 || ratio > 1.6) {
                low.add(p.getId() + " wage " + c.getWeeklyWage() + " ask " + ask);
            }
        }
        ratios.sort(null);
        if (!ratios.isEmpty()) {
            o.append(tag).append(" ask/current n=").append(ratios.size()).append(" min ")
                    .append(String.format("%.2f", ratios.get(0))).append(" median ")
                    .append(String.format("%.2f", ratios.get(ratios.size() / 2))).append(" max ")
                    .append(String.format("%.2f", ratios.get(ratios.size() - 1))).append(" outliers ").append(low.size())
                    .append(low.size() > 8 ? low.subList(0, 8) : low).append('\n');
        }
        BigDecimal mid = band.getSeasonWageMin().add(band.getSeasonWageMax()).divide(BigDecimal.valueOf(2));
        o.append(tag).append(" previewSigning at band mid ").append(mid).append(" -> ")
                .append(Committee.previewSigning(r.game, mine, mid)).append('\n');
        o.append(tag).append(" previewSigning at meansBand mid -> ").append(Committee.previewSigning(r.game, mine,
                mb.getSeasonWageMin().add(mb.getSeasonWageMax()).divide(BigDecimal.valueOf(2)))).append('\n');
    }

    private static void aiSigning(StringBuilder o, Career1965 r, List<Club> clubs, int season, String tag) {
        int n = 0, billOver = 0, yes = 0, yesMin = 0, refused = 0, rMoney = 0, rBand = 0, rMeans = 0, rMen = 0;
        List<String> why = new ArrayList<>();
        double minRatio = 9, sum = 0;
        List<String> worst = new ArrayList<>();
        for (Club c : clubs) {
            if (c.getPlayers() == null || c.getPlayers().isEmpty()) {
                continue;
            }
            ContractBand band = ContractManager.bandOf(r.game, c, season + 1);
            if (band == null || band.getSeasonWageMax().signum() <= 0) {
                continue;
            }
            n++;
            BigDecimal means = StartingTerms.engagingMeans(r.game, c, season, r.today());
            BigDecimal bill = ContractTerms.wageBill(c, false);
            if (means != null && bill.compareTo(means) > 0) {
                billOver++;
                double q = bill.doubleValue() / means.doubleValue();
                if (worst.size() < 6) {
                    worst.add(c.getName() + " bill " + bill + " means " + means);
                }
                sum += q;
            }
            ContractBand mb = StartingTerms.meansBand(r.game, c, band, season + 1, r.today());
            BigDecimal mid = mb.getSeasonWageMin().add(mb.getSeasonWageMax()).divide(BigDecimal.valueOf(2));
            Committee.WageDecision d = Committee.previewSigning(r.game, c, mid);
            if (d.approved()) {
                yes++;
            } else { // ENG65MB-01: why a club refuses
                refused++;
                BigDecimal bandW = Committee.bandWeekly(c);
                boolean overBand = mid.compareTo(bandW) > 0;
                boolean overMeans = means != null && bill.add(mid).compareTo(means) > 0;
                if (d.shortOfMoney()) {
                    rMoney++;
                }
                if (overBand) {
                    rBand++;
                }
                if (overMeans) {
                    rMeans++;
                }
                if (d.shortOfMen() > 0) {
                    rMen++;
                }
                if (why.size() < 8) {
                    why.add(c.getName() + " mid " + mid + " band " + bandW + " bill " + bill + " means " + means
                            + " bal " + c.getClubBalance() + " needed " + Signings.needed(c, mid) + " vote "
                            + d.yes() + "-" + d.no() + (d.shortOfMoney() ? " SHORTMONEY" : ""));
                }
            }
            if (Committee.previewSigning(r.game, c, mb.getSeasonWageMin()).approved()) {
                yesMin++;
            }
        }
        o.append(tag).append(" AI clubs n=").append(n).append(" billOverMeans ").append(billOver)
                .append(" (mean ratio ").append(billOver == 0 ? 0 : sum / billOver).append(") sign at meansBand mid ")
                .append(yes).append(" sign at min ").append(yesMin).append(" ").append(worst).append('\n');
        o.append(tag).append(" REFUSED ").append(refused).append(" shortOfMoney ").append(rMoney).append(" midOverBand ")
                .append(rBand).append(" billPlusMidOverMeans ").append(rMeans).append(" shortOfMen ").append(rMen).append('\n');
        for (String w : why) {
            o.append(tag).append(" WHY ").append(w).append('\n');
        }
    }

    @Test
    void liverpool() throws Exception {
        play("liverpool");
    }

    @Test
    void hullCity() throws Exception {
        play("hull-city");
    }

    @Test
    void lincoln() throws Exception {
        play("lincoln-city");
    }

    /** ECO-SCO65: the same dump for a Scottish First and Second Division club (writes target/eng65-money/{club}.txt) */
    @Test
    void celtic() throws Exception {
        play("celtic");
    }

    @Test
    void brechinCity() throws Exception {
        play("brechin-city");
    }

    @Test
    void hibernian() throws Exception {
        play("hibernian");
    }
}
