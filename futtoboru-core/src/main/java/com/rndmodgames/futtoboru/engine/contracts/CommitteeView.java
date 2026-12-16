package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.PlayerContractGenerator;

/**
 * RET-02b: what a club's committee would do with each man whose engagement ends with a season, computed without
 * changing anything. The 1 May rollover ({@link ContractManager#committeeDecides}) applies this view to the men left
 * undecided, and {@link RetainedAdvice} reads it as the committee's advice, so "the committee would let him go" in
 * April is what happens on 1 May if the secretary leaves him undecided (on the same state).
 *
 * <p>The rule: the committee ranks the men by its judges' estimate of their ability (SCT-03; ties by id) and keeps
 * them up to its band's squad size, but lets veterans and, on a seeded whim, a few others outside its best eleven go.
 * A kept professional is offered about his asking wage (seeded noise) with summer pay if he had it; the offers of the
 * men the committee decides are then cut to the club's means ({@link StartingTerms#meansOf}). Draws come from the
 * stream {@code contracts:committee:<season>:<club>:<player>} only, so computing the view twice gives the same view.
 */
public final class CommitteeView {

    /** Why the committee lets a man go (null when it keeps him) */
    public enum Release { SQUAD_FULL, VETERAN, WHIM }

    /** The committee's view of one man. */
    public static final class Choice {
        private final PlayerContract contract;
        private final Player player;
        private final int rank;
        private final boolean undecided;
        private final Release release;
        private final BigDecimal asking;
        private final BigDecimal offeredBeforeCut;
        private BigDecimal wage;
        private BigDecimal summer;
        private boolean meansCapped;

        Choice(PlayerContract contract, Player player, int rank, boolean undecided, Release release,
                BigDecimal asking, BigDecimal wage, BigDecimal summer) {
            this.contract = contract;
            this.player = player;
            this.rank = rank;
            this.undecided = undecided;
            this.release = release;
            this.asking = asking;
            this.offeredBeforeCut = wage;
            this.wage = wage;
            this.summer = summer;
        }

        public PlayerContract contract() {
            return contract;
        }

        public Player player() {
            return player;
        }

        /** 0 for the man the committee rates best */
        public int rank() {
            return rank;
        }

        /** True when the secretary has not marked him: the committee's view is what happens to him on 1 May */
        public boolean undecided() {
            return undecided;
        }

        public boolean keep() {
            return release == null;
        }

        /** Why it lets him go, or null when it keeps him */
        public Release release() {
            return release;
        }

        /** His asking wage for next season (zero for an amateur or a band without wages) */
        public BigDecimal asking() {
            return asking;
        }

        /** The weekly wage it would offer (after the cut to its means for an undecided man), or null if let go */
        public BigDecimal wage() {
            return wage;
        }

        /** The summer pay it would offer, or null if let go */
        public BigDecimal summer() {
            return summer;
        }

        /** FIX-LINDEBT2: true when the committee keeps this professional on expenses only (the books carry no wage) */
        public boolean onExpenses() {
            return release == null && !contract.isAmateur() && wage != null && wage.signum() == 0;
        }

        /**
         * True when the club's means lowered the offer: the cut to its means, or (FIX-FAST-591B) an ask stopped at them
         * (ARG68-09, {@link StartingTerms#meansBand}) that leaves him less than he is paid now.
         */
        public boolean cut() {
            return wage != null && (offeredBeforeCut != null && wage.compareTo(offeredBeforeCut) < 0
                    || meansCapped && contract.getWeeklyWage() != null && wage.compareTo(contract.getWeeklyWage()) < 0);
        }
    }

    private final List<Choice> choices;
    private final Map<PlayerContract, Choice> byContract;
    private final ContractBand band;
    private final BigDecimal means;
    private final BigDecimal bill;
    private final int kept;

    private CommitteeView(List<Choice> choices, ContractBand band, BigDecimal means, BigDecimal bill, int kept) {
        this.choices = Collections.unmodifiableList(choices);
        this.byContract = new IdentityHashMap<>();
        for (Choice c : choices) {
            byContract.put(c.contract, c);
        }
        this.band = band;
        this.means = means;
        this.bill = bill;
        this.kept = kept;
    }

    /** In the committee's rank order */
    public List<Choice> choices() {
        return choices;
    }

    /** The committee's view of one engagement, or null when it is not among the ending ones (or has no man) */
    public Choice of(PlayerContract c) {
        return byContract.get(c);
    }

    /** The club's wage band for next season */
    public ContractBand band() {
        return band;
    }

    /** What the committee may spend a playing week next season, or null when it has no cap */
    public BigDecimal means() {
        return means;
    }

    /** Next season's weekly wage bill as the list stands, before the committee's cut (wages and expenses) */
    public BigDecimal bill() {
        return bill;
    }

    /** True when the list as it stands is over the committee's means */
    public boolean overMeans() {
        return means != null && bill.compareTo(means) > 0;
    }

    /** Men the committee keeps (its own choices for the undecided, the secretary's marks for the others) */
    public int kept() {
        return kept;
    }

    /**
     * @param ending the club's engagements ending with {@code season} ({@link ContractManager#endingOf})
     * @param day the day the decision is (or would be) taken: ages and asking wages are reckoned on it
     */
    public static CommitteeView of(SaveGame g, RandomSource root, Club club, List<PlayerContract> ending, int season,
            LocalDate day) {
        ContractBand full = ContractManager.bandOf(g, club, season + 1);
        ContractBand band = StartingTerms.meansBand(g, club, full, season + 1, day);
        List<Player> ranked = new ArrayList<>();
        for (PlayerContract c : ending) {
            Player p = ContractManager.playerOf(club, c);
            if (p != null) {
                ranked.add(p);
            }
        }
        ClubJudges judges = ClubJudges.of(g, club, root);
        ranked.sort(Comparator.comparingDouble((Player p) -> -judges.clubAbility(p))
                .thenComparing(ContractManager::idOf, Comparator.nullsLast(Comparator.naturalOrder())));
        List<Choice> choices = new ArrayList<>();
        List<Choice> offers = new ArrayList<>(); // the undecided professionals it keeps: their offers may be cut
        for (int i = 0; i < ranked.size(); i++) {
            Player p = ranked.get(i);
            PlayerContract c = contractOf(ending, p);
            if (c == null) {
                continue;
            }
            RandomSource rng = root.fork("contracts:committee:" + season + ":" + club.getId() + ":"
                    + ContractManager.idOf(p));
            Release release = i < band.getSquadSize() ? null : Release.SQUAD_FULL;
            if (i >= 11 && ContractTerms.age(p, day) >= ContractManager.COMMITTEE_VETERAN_AGE) {
                release = Release.VETERAN;
            }
            if (i >= 11 && rng.nextDouble() < ContractManager.COMMITTEE_WHIM) {
                release = Release.WHIM;
            }
            BigDecimal asking = c.isAmateur() ? BigDecimal.ZERO : StartingTerms.askNear(club, p, band, day);
            BigDecimal wage = null;
            BigDecimal summer = null;
            if (release == null) {
                if (c.isAmateur()) {
                    wage = BigDecimal.ZERO;
                    summer = BigDecimal.ZERO;
                } else {
                    wage = PlayerContractGenerator.withNoise(asking, 0.25 + 0.5 * rng.nextDouble(), band);
                    summer = c.hasSummerPay() ? ContractTerms.summerFor(wage, band) : BigDecimal.ZERO;
                }
            }
            Choice choice = new Choice(c, p, i, c.getRetain() == null, release, asking, wage, summer);
            choice.meansCapped = band != full && !c.isAmateur();
            choices.add(choice);
            if (choice.undecided && release == null && !c.isAmateur()) {
                offers.add(choice);
            }
        }
        Map<PlayerContract, Choice> undecided = new IdentityHashMap<>();
        int kept = 0;
        for (Choice c : choices) {
            if (c.undecided) {
                undecided.put(c.contract, c);
            }
            if (c.undecided ? c.keep() : c.contract.getRetain() == PlayerContract.Retain.RETAINED) {
                kept++;
            }
        }
        BigDecimal means = StartingTerms.engagingMeans(g, club, season + 1, day); // FIX-DEBT: and its books
        BigDecimal offered = BigDecimal.ZERO;
        for (Choice c : offers) {
            offered = offered.add(c.wage);
        }
        BigDecimal spent = spent(club, undecided);
        if (StartingTerms.booksBare(club, season + 1, day)) {
            onExpenses(offers); // FIX-LINDEBT2: the books carry no wage: kept on expenses only
        } else if (means != null && !offers.isEmpty()) {
            cutToMeans(offers, means.subtract(spent), offered);
        }
        return new CommitteeView(choices, band, means, spent.add(offered), kept);
    }

    /**
     * FIX-STOKE-2: what the club's other engagements cost a playing week next season (the old
     * {@code cutOffersToMeans} count, unchanged): every active engagement not let go, at its offered wage when retained with an offer (an
     * amateur kept by the committee is offered nothing), else at its wage, plus expenses; the undecided professionals
     * the committee keeps are the offers, not counted here.
     */
    private static BigDecimal spent(Club club, Map<PlayerContract, Choice> undecided) {
        BigDecimal spent = BigDecimal.ZERO;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c == null || !Boolean.TRUE.equals(c.getIsActive())) {
                continue;
            }
            Choice choice = undecided.get(c);
            BigDecimal wage;
            if (choice != null) {
                if (!choice.keep() || !c.isAmateur()) {
                    continue; // let go, or one of the offers
                }
                wage = BigDecimal.ZERO;
            } else {
                if (c.getRetain() == PlayerContract.Retain.NOT_RETAINED) {
                    continue;
                }
                wage = c.getRetain() == PlayerContract.Retain.RETAINED && c.getOfferedWage() != null
                        ? c.getOfferedWage() : c.getWeeklyWage();
            }
            spent = spent.add(wage != null ? wage : BigDecimal.ZERO)
                    .add(c.getWeeklyExpenses() != null ? c.getWeeklyExpenses() : BigDecimal.ZERO);
        }
        return spent;
    }

    /**
     * FIX-DEBT (D31): an AI club that followed its trainer still pays no more than its means: the offers drafted for
     * {@code offered} (professionals retained at a wage) are cut by the same share as the committee cuts its own,
     * so the club's whole bill next season (its other men at their offer or wage) fits {@code means}. No draw.
     *
     * @return how many offers were lowered
     */
    static int trimOffers(Club club, List<PlayerContract> offered, BigDecimal means) {
        if (means == null || offered.isEmpty()) {
            return 0;
        }
        java.util.Set<PlayerContract> mine = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        List<PlayerContract> ordered = new ArrayList<>(); // list order, never the set's
        BigDecimal sum = BigDecimal.ZERO;
        for (PlayerContract c : offered) {
            if (c != null && !c.isAmateur() && c.getOfferedWage() != null && c.getOfferedWage().signum() > 0
                    && mine.add(c)) {
                ordered.add(c);
                sum = sum.add(c.getOfferedWage());
            }
        }
        BigDecimal others = BigDecimal.ZERO;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c == null || !Boolean.TRUE.equals(c.getIsActive()) || mine.contains(c)
                    || c.getRetain() == PlayerContract.Retain.NOT_RETAINED) {
                continue;
            }
            BigDecimal wage = c.getRetain() == PlayerContract.Retain.RETAINED && c.getOfferedWage() != null
                    ? c.getOfferedWage() : c.getWeeklyWage();
            others = others.add(wage != null ? wage : BigDecimal.ZERO)
                    .add(c.getWeeklyExpenses() != null ? c.getWeeklyExpenses() : BigDecimal.ZERO);
        }
        BigDecimal room = means.subtract(others);
        if (sum.signum() <= 0 || sum.compareTo(room) <= 0) {
            return 0;
        }
        double share = Math.max(0, room.doubleValue()) / sum.doubleValue();
        int cut = 0;
        for (PlayerContract c : ordered) {
            BigDecimal wage = StartingTerms.cutWage(c.getOfferedWage(), share);
            if (wage.compareTo(c.getOfferedWage()) < 0) {
                cut++;
            }
            c.setOfferedSummerWage(StartingTerms.cutSummer(c.getOfferedSummerWage(), share, wage));
            c.setOfferedWage(wage);
        }
        return cut;
    }

    /**
     * FIX-LINDEBT2 (D31): the committee keeps these professionals on amateur terms, expenses only ({@link
     * StartingTerms#booksBare}): offered no wage and no summer pay, which the rollover renews as an amateur engagement.
     */
    private static void onExpenses(List<Choice> offers) {
        for (Choice c : offers) {
            c.wage = BigDecimal.ZERO;
            c.summer = BigDecimal.ZERO;
        }
    }

    /**
     * FIX-LINDEBT2 (D31): the trainer's offers of an AI club whose books carry no wage ({@link
     * StartingTerms#booksBare}) go out on expenses only, as {@link #onExpenses(List)} does for the committee's own.
     *
     * @return how many professionals' offers were turned to expenses only
     */
    static int toExpenses(List<PlayerContract> offered) {
        int turned = 0;
        for (PlayerContract c : offered) {
            if (c != null && !c.isAmateur()) {
                c.setOfferedWage(BigDecimal.ZERO);
                c.setOfferedSummerWage(BigDecimal.ZERO);
                turned++;
            }
        }
        return turned;
    }

    /** The same share less for every offer (no draw), never below {@link StartingTerms#MIN_WAGE_SHILLINGS} */
    private static void cutToMeans(List<Choice> offers, BigDecimal room, BigDecimal offered) {
        if (offered.signum() <= 0 || offered.compareTo(room) <= 0) {
            return;
        }
        double share = Math.max(0, room.doubleValue()) / offered.doubleValue();
        for (Choice c : offers) {
            BigDecimal wage = StartingTerms.cutWage(c.wage, share);
            c.summer = StartingTerms.cutSummer(c.summer, share, wage);
            c.wage = wage;
        }
    }

    private static PlayerContract contractOf(List<PlayerContract> contracts, Player p) {
        Long id = ContractManager.idOf(p);
        for (PlayerContract c : contracts) {
            if (c.getPlayerId() != null && c.getPlayerId().equals(id)) {
                return c;
            }
        }
        return null;
    }
}
