package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.report.MatchRatings;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * NAT-15 (D88): the national manager's pool. It lists every man the side may pick (the very men {@link
 * NationalSelection#choose} weighs for an AI side: same nationality, availability, bans and losses, with no cap and no
 * minimum), with filters, his rating as the manager sees it (words + stars, D46: a man he has watched or named is seen
 * closely, any other with a wide spread), and the player's watch list, named squad and XI ({@link NationalSideState}).
 * {@link #picks} is what the daily call-up uses for the player's side: the men he named who are still fit and free,
 * topped up by the selectors, so a hurt man never leaves a hole.
 */
public final class NationalPool {

    /** The XI: eleven men take the field. */
    public static final int XI = CallUps.SIDE;
    /** Placeholder (D30): the ability (0..1) cuts of the stars 2 to 5. */
    public static final double[] ABILITY_CUTS = { 0.40, 0.50, 0.60, 0.70 };
    /** Placeholder (D30): the doubt (attribute points) of a man he has seen, and of one he knows by report. */
    static final double SPREAD_SEEN = 0.5;
    static final double SPREAD_UNSEEN = 1.5;
    /** Placeholder (D30): the average mark (of the last {@link #FORM_MATCHES}) from which a man is "in form". */
    public static final double IN_FORM = 6.5;
    static final int FORM_MATCHES = 3;
    /** Placeholder (D30): the age bands' edges: young below the first, prime up to the second, then senior. */
    public static final int YOUNG_BELOW = 23;
    public static final int SENIOR_FROM = 30;

    private NationalPool() {
    }

    /** The age filter. */
    public enum AgeBand {
        ANY, YOUNG, PRIME, SENIOR;

        boolean accepts(int age) {
            return switch (this) {
                case ANY -> true;
                case YOUNG -> age < YOUNG_BELOW;
                case PRIME -> age >= YOUNG_BELOW && age < SENIOR_FROM;
                case SENIOR -> age >= SENIOR_FROM;
            };
        }
    }

    /**
     * The filters: a line (null = any), a club id (null = any), an age band, in form only, watch list only.
     */
    public record Filter(Position.Line line, Long clubId, AgeBand age, boolean inFormOnly, boolean watchedOnly) {
        public static final Filter NONE = new Filter(null, null, AgeBand.ANY, false, false);
    }

    /** One man of the pool as the manager sees him. */
    public record Row(Player player, Club club, int age, double form, int band, PerceptionStars.Rating rating,
            boolean watched, boolean named, boolean inXi) {
    }

    /** @return the squad size N of {@code country} for {@code fixture} (the dated selection row's, D80) */
    public static int squadSize(String country, CallUps.Fixture fixture, LocalDate day) {
        NationalData.Selection row = CallUps.rule(CallUps.national(), country, fixture != null ? fixture.date() : day);
        NationalData.SelectionRules rules = row == null ? null : row.rules();
        String kind = fixture != null && rules != null && fixture.competition() != null
                && rules.squads().containsKey(fixture.competition()) ? fixture.competition() : CallUps.KIND;
        return NationalSelection.Params.of(rules, kind, CallUps.SIDE, 0, null, CallUps.SCORE_MIN).size();
    }

    /** @return every eligible man of {@code country} on {@code day}, best first (the selectors' order) */
    public static List<NationalSelection.Chosen> eligible(SaveGame game, String country, LocalDate day) {
        NationalData.Selection row = CallUps.rule(CallUps.national(), country, day);
        NationalSelection.Params wide = new NationalSelection.Params(Integer.MAX_VALUE, 0, null, -1e9,
                row == null ? null : row.rules());
        List<Club> clubs = CallUps.withMen(game, NationalCapped.uniqueClubs(game, day));
        return NationalSelection.choose(clubs, country, day, wide, p -> false).men();
    }

    /** @return the pool of the player's side under {@code filter}, best first */
    public static List<Row> pool(SaveGame game, String country, LocalDate day, Filter filter) {
        NationalSideState state = NationalSideState.peek(game, country);
        Set<Long> watch = state == null ? Set.of() : new HashSet<>(state.watch());
        Set<Long> squad = state == null ? Set.of() : new HashSet<>(state.squad());
        Set<Long> xi = state == null ? Set.of() : new HashSet<>(state.xi());
        List<Row> out = new ArrayList<>();
        for (NationalSelection.Chosen c : eligible(game, country, day)) {
            Player p = c.player();
            Long id = p.getId();
            boolean watched = id != null && watch.contains(id);
            boolean named = id != null && squad.contains(id);
            int age = age(p, day);
            double form = form(c.club(), id, day);
            if (filter.line() != null && (p.getPosition() == null || p.getPosition().getLine() != filter.line())
                    || filter.clubId() != null && !filter.clubId().equals(c.club().getId())
                    || !filter.age().accepts(age) || filter.inFormOnly() && form < IN_FORM
                    || filter.watchedOnly() && !watched) {
                continue;
            }
            double ability = ContractTerms.ability(p);
            PerceptionStars.Rating rating = PerceptionStars.around(ability, ABILITY_CUTS,
                    watched || named ? SPREAD_SEEN : SPREAD_UNSEEN);
            out.add(new Row(p, c.club(), age, form, PerceptionStars.band(ability, ABILITY_CUTS), rating, watched, named,
                    id != null && xi.contains(id)));
        }
        return out;
    }

    /** @return his age on {@code day} (0 when his birth is not known) */
    public static int age(Player p, LocalDate day) {
        if (p.getPerson() == null || p.getPerson().getBirthDate() == null) {
            return 0;
        }
        return (int) ChronoUnit.YEARS.between(p.getPerson().getBirthDate().toLocalDate(), day);
    }

    /** @return his average mark over his last {@link #FORM_MATCHES} rated matches, 0 when he has fewer */
    public static double form(Club club, Long playerId, LocalDate day) {
        if (club == null || playerId == null || club.getPlayedMatches() == null || club.getId() == null) {
            return 0;
        }
        List<Match> played = new ArrayList<>();
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getMatchDateTime() != null && !m.getMatchDateTime().toLocalDate().isAfter(day)) {
                played.add(m);
            }
        }
        played.sort((a, b) -> b.getMatchDateTime().compareTo(a.getMatchDateTime()));
        double sum = 0;
        int n = 0;
        for (Match m : played) {
            double r = MatchRatings.ratingOf(m, club.getId().equals(m.getHomeClubId()), playerId);
            if (r > 0) {
                sum += r;
                if (++n >= FORM_MATCHES) {
                    break;
                }
            }
        }
        return n < FORM_MATCHES ? 0 : sum / n;
    }

    /** Adds the man to the watch list, or takes him off. @return true when he is on the list now */
    public static boolean toggleWatch(SaveGame game, String country, Long playerId) {
        List<Long> watch = NationalSideState.of(game, country).watch();
        if (watch.remove(playerId)) {
            return false;
        }
        watch.add(playerId);
        return true;
    }

    /**
     * Names the man to the squad (at most {@code size}), or drops him (and from the XI). The first eleven named go to
     * the XI as long as it has room.
     *
     * @return true when he is in the squad now (false: dropped, or the squad is full)
     */
    public static boolean toggleSquad(SaveGame game, String country, Long playerId, int size) {
        NationalSideState s = NationalSideState.of(game, country);
        if (s.squad().remove(playerId)) {
            s.xi().remove(playerId);
            return false;
        }
        if (s.squad().size() >= size) {
            return false;
        }
        s.squad().add(playerId);
        if (s.xi().size() < CallUps.SIDE) {
            s.xi().add(playerId);
        }
        return true;
    }

    /** Moves a named man into the XI or out of it to the bench. @return true when he is in the XI now */
    public static boolean toggleXi(SaveGame game, String country, Long playerId) {
        NationalSideState s = NationalSideState.of(game, country);
        if (!s.squad().contains(playerId)) {
            return false;
        }
        if (s.xi().remove(playerId)) {
            return false;
        }
        if (s.xi().size() >= CallUps.SIDE) {
            return false;
        }
        s.xi().add(playerId);
        return true;
    }

    /**
     * The men the daily call-up sends for {@code country}'s fixture: for the player's side with a named squad, the
     * named men who are still eligible (XI first), filled up to the squad size by the selectors; else the selectors'.
     */
    static List<CallUps.Pick> picks(SaveGame game, List<Club> pool, CallUps.Fixture f, String country, NationalData nat,
            ToDoubleFunction<NationalSelection.Chosen> nudge) {
        List<CallUps.Pick> auto = CallUps.choose(pool, f, country, nat, nudge);
        NationalSideState state = country.equals(NationalJob.country(game)) ? NationalSideState.peek(game, country) : null;
        if (state == null || !state.named()) {
            return auto;
        }
        NationalData.Selection row = CallUps.rule(nat, country, f.date());
        NationalSelection.Params wide = new NationalSelection.Params(Integer.MAX_VALUE, 0, null, -1e9,
                row == null ? null : row.rules());
        List<NationalSelection.Chosen> able = NationalSelection.choose(pool, country, f.date(), wide,
                p -> p.getCallUpDate() != null && p.getCallUpDate().toLocalDate().equals(f.date()), nudge).men();
        int size = squadSize(country, f, f.date());
        List<CallUps.Pick> out = new ArrayList<>();
        Set<Long> taken = new HashSet<>();
        for (Long id : ordered(state)) {
            for (NationalSelection.Chosen c : able) {
                if (id.equals(c.player().getId()) && out.size() < size && taken.add(id)) {
                    out.add(new CallUps.Pick(c.player(), c.club(), f, country));
                }
            }
        }
        for (CallUps.Pick p : auto) {
            if (out.size() < size && taken.add(p.player().getId())) {
                out.add(p);
            }
        }
        return out;
    }

    /**
     * After the player changes his named squad: when the men for his next international were already called (the
     * letters go a week ahead), calls them again from the named squad, as long as none has left yet. Before that day
     * the daily call-up reads the named squad itself.
     */
    public static void refresh(SaveGame game, LocalDate day) {
        String country = NationalJob.country(game);
        NationalDesk desk = country == null || day == null ? null : NationalDesk.of(game, day);
        CallUps.Fixture f = desk == null ? null : desk.next();
        if (f == null || f.id() == null) {
            return;
        }
        List<Player> called = new ArrayList<>();
        for (Club club : NationalCapped.uniqueClubs(game, day)) {
            if (club == null || club.getPlayers() == null) {
                continue;
            }
            for (Player p : club.getPlayers()) {
                if (p != null && f.id().equals(p.getCallUpMatch()) && country.equals(NationalSelection.nationality(p))) {
                    if (p.isCallUpActive()) {
                        return; // the men have met: too late to change
                    }
                    called.add(p);
                }
            }
        }
        if (called.isEmpty()) {
            return;
        }
        for (Player p : called) {
            p.setCallUp(null, null);
            p.setCallUpWindow(null, null);
        }
        NationalData nat = CallUps.national();
        AwayWindows.Span span = AwayWindows.current().span(f, country);
        boolean matchDayOnly = span.assemble().equals(f.date()) && span.release().equals(f.date());
        List<Club> pool = CallUps.withMen(game, NationalCapped.uniqueClubs(game, day));
        for (CallUps.Pick pick : picks(game, pool, f, country, nat, CallUps.managerNudge(game, nat, f, country))) {
            pick.player().setCallUp(f.date().atStartOfDay(), f.id());
            pick.player().setCallUpWindow(matchDayOnly ? null : span.assemble().atStartOfDay(),
                    matchDayOnly ? null : span.release().atStartOfDay());
        }
    }

    /** the named ids, the XI first in the order named, then the bench */
    private static List<Long> ordered(NationalSideState s) {
        List<Long> ids = new ArrayList<>(s.xi());
        for (Long id : s.squad()) {
            if (!ids.contains(id)) {
                ids.add(id);
            }
        }
        return ids;
    }

    /**
     * NAT66C-04: the player's named men who are fit and free on the match day but were not in the called-up squad
     * (named after the letters went, or called by the selectors in their place) join it, so the XI he named is the XI
     * that plays. Other sides, and a side with no named squad, are returned as they are.
     */
    static NationalSelection.Squad withNamed(SaveGame game, String country, LocalDate day, NationalSelection.Squad squad) {
        NationalSideState state = country.equals(NationalJob.country(game)) ? NationalSideState.peek(game, country) : null;
        if (state == null || !state.named()) {
            return squad;
        }
        Set<Long> have = new HashSet<>();
        for (NationalSelection.Chosen c : squad.men()) {
            have.add(c.player().getId());
        }
        List<NationalSelection.Chosen> men = new ArrayList<>(squad.men());
        List<NationalSelection.Chosen> able = null;
        for (Long id : ordered(state)) {
            if (have.contains(id)) {
                continue;
            }
            able = able != null ? able : eligible(game, country, day);
            for (NationalSelection.Chosen c : able) {
                if (id.equals(c.player().getId())) {
                    men.add(c);
                    have.add(id);
                    break;
                }
            }
        }
        return men.size() == squad.men().size() ? squad : new NationalSelection.Squad(men);
    }

    /** NAT66C-04: the named XI's ids, in the order named (empty with no named side). */
    static List<Long> namedXi(SaveGame game, String country) {
        NationalSideState state = NationalSideState.peek(game, country);
        return state == null || !state.named() ? List.of() : new ArrayList<>(state.xi());
    }

    /**
     * The squad on the day of the match in the order the player named it: his XI first (those who came), then the
     * bench as the selectors ranked it. Other sides, and a side with no named squad, keep the selectors' order.
     */
    static NationalSelection.Squad order(SaveGame game, String country, NationalSelection.Squad squad) {
        NationalSideState state = country.equals(NationalJob.country(game)) ? NationalSideState.peek(game, country) : null;
        if (state == null || !state.named()) {
            return squad;
        }
        List<Long> ids = ordered(state);
        List<NationalSelection.Chosen> men = new ArrayList<>(squad.men());
        men.sort(Comparator.comparingInt((NationalSelection.Chosen c) -> {
            int i = ids.indexOf(c.player().getId());
            return i < 0 ? Integer.MAX_VALUE : i;
        }));
        return new NationalSelection.Squad(men); // stable: unnamed men keep their order
    }
}
