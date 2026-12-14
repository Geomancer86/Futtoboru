package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-07 (D88): the day step {@code internationals.play}. On the day of an international fixture (Home Championship,
 * friendlies, every {@code international_match} row) it plays the match through {@link InternationalMatch} with the
 * men {@link CallUps} already called up for it, and keeps the result in the {@link NationalRecord}. A day with no
 * international does nothing; a match whose side has fewer men than a side needs is not played.
 */
public final class InternationalPlay {

    private InternationalPlay() {
    }

    /** The day's step on the loaded data. */
    public static List<NationalRecord.Entry> daily(SaveGame game, LocalDateTime today, RandomSource root) {
        List<CallUps.Fixture> sourced = CallUps.current();
        return daily(game, today, root,
                today == null ? sourced : CallUps.withAi(game, today.toLocalDate(), sourced));
    }

    /** @return the results recorded today */
    public static List<NationalRecord.Entry> daily(SaveGame game, LocalDateTime today, RandomSource root,
            List<CallUps.Fixture> fixtures) {
        return daily(game, today, root, fixtures, null);
    }

    /** NAT-22: the day's step with the letters of the club levers (hurt with the country) going to {@code messages}. */
    public static List<NationalRecord.Entry> daily(SaveGame game, LocalDateTime today, RandomSource root,
            MessageManager messages) {
        List<CallUps.Fixture> sourced = CallUps.current();
        return daily(game, today, root, today == null ? sourced : CallUps.withAi(game, today.toLocalDate(), sourced),
                messages);
    }

    static List<NationalRecord.Entry> daily(SaveGame game, LocalDateTime today, RandomSource root,
            List<CallUps.Fixture> fixtures, MessageManager messages) {
        List<NationalRecord.Entry> played = new ArrayList<>();
        if (game == null || today == null || root == null || fixtures == null || fixtures.isEmpty()) {
            return played;
        }
        LocalDate day = today.toLocalDate();
        List<CallUps.Fixture> todays = new ArrayList<>();
        for (CallUps.Fixture f : fixtures) {
            if (f.id() != null && f.date().equals(day) &&!NationalRecord.has(game, f.id())
                    && !NationalMatchDay.holds(game, f)) { // NAT-19: the player's own international waits for him
                todays.add(f);
            }
        }
        if (todays.isEmpty()) {
            return played;
        }
        List<Club> clubs = NationalCapped.uniqueClubs(game, todays.get(0).date());
        for (CallUps.Fixture f : todays) {
            NationalData nat = CallUps.national();
            NationalManagers.Post homeManager = NationalManagers.ensure(game, nat, f.home(), f.date());
            NationalManagers.Post awayManager = NationalManagers.ensure(game, nat, f.away(), f.date());
            // FIX-NATREV-B (NATREV-05, NAT-21 Q-NAT-4 A): a side short of men is made up with generated men, as for the
            // player's own match, so no fixture of the calendar can never be played
            NationalSelection.Squad home = NationalPool.order(game, f.home(), NationalGenerated.topUp(game, f.home(), f.date(),
                    squad(clubs, f, f.home(), NationalManagers.nudge(homeManager, f.home()))));
            NationalSelection.Squad away = NationalPool.order(game, f.away(), NationalGenerated.topUp(game, f.away(), f.date(),
                    squad(clubs, f, f.away(), NationalManagers.nudge(awayManager, f.away()))));
            if (home.men().size() < CallUps.SIDE || away.men().size() < CallUps.SIDE) {
                Log.info(Log.ENGINE_MATCH, "InternationalPlay", "International " + f.id() + " not played: "
                        + home.men().size() + " and " + away.men().size() + " men called up");
                continue;
            }
            InternationalMatch.Result r = InternationalMatch.play(game, root, null, f, home, away,
                    NationalManagers.tactic(homeManager, f.date().atStartOfDay()),
                    NationalManagers.tactic(awayManager, f.date().atStartOfDay()));
            played.add(record(game, root, f, home, away, r, messages));
        }
        return played;
    }

    /**
     * Keeps a played international: the national record, the caps, the club levers' knocks and the managers' run of
     * results. The one path both the day's background play and the player's own match day (NAT-19) end in.
     */
    static NationalRecord.Entry record(SaveGame game, RandomSource root, CallUps.Fixture f,
            NationalSelection.Squad home, NationalSelection.Squad away, InternationalMatch.Result r,
            MessageManager messages) {
        NationalRecord.Entry e = new NationalRecord.Entry(f.id(), f.date().toString(), f.competition(), f.venue(),
                r.home(), r.away(), r.homeGoals(), r.awayGoals(),
                withOwnGoals(names(home, r.homeScorerIds()), r.homeGoals()),
                withOwnGoals(names(away, r.awayScorerIds()), r.awayGoals()), r.homeGoalMinutes(), r.awayGoalMinutes(), r.engine());
        game.getNationalRecord().add(e);
        Caps.award(xi(home), r.homeScorerIds(), r.home(), r.away(), e.date());
        Caps.award(xi(away), r.awayScorerIds(), r.away(), r.home(), e.date());
        matchFees(game, CallUps.national(), f);
        matchCosts(game, CallUps.national(), f); // NATARG-04: the trip and the camp of the match
        matchGate(game, CallUps.national(), f, TournamentPlay.gateHolder(game, f)); // NAT66B-10: the gate share
        // NAT-17: each Association pays its XI's match fees
        ClubLevers.afterMatch(game, root, f, xi(home), xi(away), messages); // NAT-22: hurt and tired men
        NationalManagers.result(game, CallUps.national(), e); // NAT-13: the run of results judges a generated manager
        return e;
    }

    /** NAT-17: each Association pays the match fee of its selection row for every man of its XI. */
    private static void matchFees(SaveGame game, NationalData nat, CallUps.Fixture f) {
        for (String country : new String[] { f.home(), f.away() }) {
            NationalData.Selection sel = CallUps.rule(nat, country, f.date());
            NationalData.SelectionRules rules = sel == null ? null : sel.rules();
            if (rules == null || rules.matchFee() <= 0) {
                continue;
            }
            NationalData.Posts row = NationalBudget.row(country, f.date());
            double each = NationalBudget.convert(rules.matchFee(), rules.feeCurrency() == null ? "gbp" : rules.feeCurrency(),
                    NationalBudget.currency(row), f.date());
            String other = country.equals(f.home()) ? f.away() : f.home();
            NationalBudget.charge(game, row, country, f.date(), NationalBudget.FEE, other, each * CallUps.SIDE);
        }
    }

    /** NAT66B-10 placeholder (D30): pounds of gate an Association keeps from a match at home (its engine pounds, converted). */
    static final double HOME_GATE_POUNDS = 6000;
    /** NAT66B-10 placeholder (D30): pounds of gate the host's Association keeps from a match of a tournament it hosts. */
    static final double HOST_GATE_POUNDS = 12000;

    /**
     * NAT66B-10: the gate share the Association of {@code holder} (the home side of a match at home, or the host of a
     * tournament) keeps: booked to its ledger as income in the row's money; nothing without a row or a holder.
     */
    static void matchGate(SaveGame game, NationalData nat, CallUps.Fixture f, String holder) {
        if (holder == null || f == null) {
            return;
        }
        NationalData.Posts row = NationalBudget.row(holder, f.date());
        if (row == null || row.currency() == null) {
            return;
        }
        String other = holder.equals(f.home()) ? f.away() : f.home();
        boolean hosted = TournamentPlay.isTournament(game, f) && !TournamentPlay.calledUp(f);
        NationalBudget.charge(game, row, holder, f.date(), NationalBudget.GATE, other,
                NationalBudget.fromPounds(row, hosted ? HOST_GATE_POUNDS : HOME_GATE_POUNDS, f.date()));
    }

    /** NATARG-04 placeholder (D30): a camp costs this share of the row's near-trip cost, for each match */
    static final double CAMP_SHARE = 0.5;

    /**
     * NATARG-04: what a match costs each Association beyond the XI's fees: the away side's trip (a neutral ground
     * sends both; near or far by continent, the row's rates) and the camp of every match. A friendly or tour the
     * player arranged paid its trip when it was arranged ({@link NationalFriendlies}). Placeholder rates (D30).
     */
    static void matchCosts(SaveGame game, NationalData nat, CallUps.Fixture f) {
        boolean neutral = TournamentPlay.neutral(game, f);
        for (String country : new String[] { f.home(), f.away() }) {
            NationalData.Posts row = NationalBudget.row(country, f.date());
            if (row == null || row.currency() == null) {
                continue;
            }
            String other = country.equals(f.home()) ? f.away() : f.home();
            boolean travels = neutral || country.equals(f.away());
            boolean paid = f.id() != null && f.id().startsWith("arr-") && NationalJob.holds(game, country);
            if (travels && !paid) {
                boolean far = !String.valueOf(NationalFriendlies.continent(country))
                        .equals(String.valueOf(NationalFriendlies.continent(other)));
                NationalBudget.charge(game, row, country, f.date(), NationalBudget.TRAVEL, other,
                        far ? row.travelFar() : row.travelNear());
            }
            NationalBudget.charge(game, row, country, f.date(), NationalBudget.CAMP, other, row.travelNear() * CAMP_SHARE);
        }
    }

    /** The men the selectors called up for {@code f} for {@code country}, best first (the order of the choice). */
    static NationalSelection.Squad squad(List<Club> clubs, CallUps.Fixture f, String country) {
        return squad(clubs, f, country, null);
    }

    static NationalSelection.Squad squad(List<Club> clubs, CallUps.Fixture f, String country,
            java.util.function.ToDoubleFunction<NationalSelection.Chosen> nudge) {
        NationalData.Selection row = CallUps.rule(CallUps.national(), country, f.date());
        NationalData.SelectionRules rules = row == null ? null : row.rules();
        List<NationalSelection.Chosen> men = new ArrayList<>();
        for (Club club : clubs) {
            if (club == null || club.getPlayers() == null) {
                continue;
            }
            for (Player p : club.getPlayers()) {
                if (p != null && f.id().equals(p.getCallUpMatch()) && country.equals(NationalSelection.nationality(p))) {
                    men.add(new NationalSelection.Chosen(p, club));
                }
            }
        }
        men.sort(Comparator.comparingDouble((NationalSelection.Chosen c) -> -(NationalSelection.score(c.player(), rules)
                + (nudge == null ? 0 : nudge.applyAsDouble(c))))
                .thenComparing(c -> c.player().getId() != null ? c.player().getId() : Long.MAX_VALUE));
        return new NationalSelection.Squad(men);
    }

    /** The XI the stand-in fielded: the squad's first men (see {@code NationalStandIn}). */
    private static List<Player> xi(NationalSelection.Squad squad) {
        List<Player> out = new ArrayList<>();
        for (NationalSelection.Chosen c : squad.men()) {
            if (out.size() < CallUps.SIDE) {
                out.add(c.player());
            }
        }
        return out;
    }

    /** NAT66C-05: the label of a goal no man of the side scored (the engine names no scorer for an own goal). */
    public static String ownGoal() {
        return com.rndmodgames.localization.LanguageModLoader.getValue("nat66c_own_goal");
    }

    /** NAT66C-05: a goal with no scorer is an own goal: the side's list always holds one name per goal. */
    static List<String> withOwnGoals(List<String> names, int goals) {
        List<String> out = new ArrayList<>(names);
        while (out.size() < goals) {
            out.add(ownGoal());
        }
        return out;
    }

    static List<String> names(NationalSelection.Squad squad, List<Long> personIds) {
        List<String> out = new ArrayList<>();
        for (Long id : personIds) {
            String name = String.valueOf(id);
            for (NationalSelection.Chosen c : squad.men()) {
                Person person = c.player().getPerson();
                if (person != null && id.equals(person.getId())) {
                    name = CallUps.fullNameOf(person); // NAT66C-04: the full name, never the surname alone
                    break;
                }
            }
            out.add(name);
        }
        return out;
    }
}
