package com.rndmodgames.futtoboru.engine.simulation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.injuries.HurtMen;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;

/**
 * SUB-03 (D73, docs/design/ERA_RULES_1946_1966.md 6.2-6.4): the substitutions of one side in an instant result. The
 * referee's check of 6.2 ({@code rules.substituteReason} of the fixture's scoped era read): {@code GOALKEEPER_INJURY}
 * replaces only the hurt keeper (slot 0), {@code INJURY} any man carried off or a passenger (a knock does not count),
 * {@code ANY} a hurt man and, with the bench still unused, a tired man after the hour; at most
 * {@code rules.maxSubstitutes}, the man replaced never returns, the substitute takes his slot so the side never
 * exceeds eleven. The substitute comes on at the next stoppage, a few minutes after the injury.
 *
 * <p>Identity (6.3): a side with an empty bench (every shipped era names none) or an era that allows none returns no
 * substitution without reading anything random; the side's stream ({@code "subs:home"} / {@code "subs:away"}, forked
 * only when a substitution is made) never touches the match's other draws.
 *
 * <p>Simplifications (placeholders, D30): every substitution is decided at kick-off from the injuries rolled before
 * it, so a passenger is replaced only when hurt before {@link #PASSENGER_LATEST} (6.4's "later if leading or level"
 * needs the score of the minute); a keeper replaced by an outfield man puts the substitute in goal (out of position
 * cost in {@code TeamStrength}), not the best-handling outfield man.
 *
 * <p>SUB-04 (D73, 6.3 "Interval"): a passenger hurt in the first half is not replaced at kick-off: what becomes of him
 * is the interval's call ({@link HurtCall#SUBSTITUTE} offered by {@link #atInterval}, the trainer's advice for every
 * side, D31), and {@link #settle} brings the substitute on at the change of ends. A man carried off is replaced at
 * once as before. The first half's substitutions are the same draw for draw either way.
 */
public final class InstantSubstitutes {

    /** placeholder (D30): most minutes from the injury to the stoppage at which the substitute comes on. */
    static final int STOPPAGE_DELAY_MAX = 2;
    /** 6.4: a passenger is replaced only when hurt before this minute (placeholder, D30). */
    static final int PASSENGER_LATEST = 70;
    /** placeholder (D30): under ANY, the first minute of a tactical change for a tired man (6.4: after 60'). */
    static final int TACTICAL_FROM = 60;
    /** placeholder (D30): the tactical change falls in {@code [TACTICAL_FROM, TACTICAL_FROM + TACTICAL_SPAN)}. */
    static final int TACTICAL_SPAN = 21;

    /** The rule of a fixture: who may be replaced and how many men may come on. */
    public record Rule(SubstituteReason reason, int max) {
        public static final Rule NONE = new Rule(SubstituteReason.NONE, 0);

        public boolean allows() {
            return reason != null && reason != SubstituteReason.NONE && max > 0;
        }
    }

    /**
     * FIX-QUOTA (TRF-12): the foreigners-per-sheet limit of one side ({@code ForeignSheet}): a foreign substitute
     * comes on only while the eleven stays within {@code limit} foreigners. {@link #NONE} (no limit) changes no pick.
     */
    public record Quota(int limit, Predicate<Player> foreigner) {
        public static final Quota NONE = new Quota(0, p -> false);

        boolean bites() {
            return limit > 0 && foreigner != null;
        }

        boolean foreign(Player p) {
            return bites() && p != null && foreigner.test(p);
        }

        /** @return true when {@code on} may replace {@code off} with {@code held} foreigners on the field */
        boolean allows(Player on, Player off, int held) {
            return !foreign(on) || held - (foreign(off) ? 1 : 0) + 1 <= limit;
        }
    }

    private InstantSubstitutes() {
    }

    /** FIX-QUOTA: the side's foreigners-per-sheet limit for the fixture (every club alike, D31). */
    static Quota quota(MatchFixture fixture, boolean home) {
        Club club = home ? fixture.home() : fixture.away();
        java.time.LocalDate day = fixture.kickOff() != null ? fixture.kickOff().toLocalDate() : null;
        int limit = ForeignSheet.limit(club, day, fixture.competition());
        return limit > 0 ? new Quota(limit, ForeignSheet.foreignerTest(club, day)) : Quota.NONE;
    }

    /** The fixture's scoped era read (its date and competition, ER65-01). */
    static Rule rule(MatchFixture fixture) {
        return rule(fixture.kickOff() != null ? fixture.kickOff().toLocalDate() : null, fixture.competition());
    }

    /** SUB-04: the rule of a day for a competition data id (null: a friendly), the scoped era read (ER65-01). */
    public static Rule rule(java.time.LocalDate date, String competition) {
        com.rndmodgames.futtoboru.system.data.EraProfile.Resolved r = EraRules.at(date, null, competition);
        return new Rule(PostwarRules.substituteReason(r), PostwarRules.maxSubstitutes(r));
    }

    /**
     * The substitutions of one side of {@code fixture} ({@code home} or not), on the stream {@code random.fork("subs:"
     * + side)} taken only when one is made. Nothing is read (era or stream) when the side's bench is empty.
     */
    static List<Substitution> of(MatchFixture fixture, boolean home, RandomSource random) {
        return of(fixture, home, random, Set.of());
    }

    /** SUB-04: as {@link #of(MatchFixture, boolean, RandomSource)} with the men brought on for at the interval. */
    private static List<Substitution> of(MatchFixture fixture, boolean home, RandomSource random, Set<Long> atHalf) {
        TeamSheet sheet = home ? fixture.homeSheet() : fixture.awaySheet();
        if (sheet == null || sheet.getBench().isEmpty()) {
            return List.of();
        }
        Rule rule = rule(fixture);
        if (!rule.allows()) {
            return List.of();
        }
        String stream = "subs:" + (home ? "home" : "away");
        List<MatchInjury> injuries = home ? fixture.homeInjuries() : fixture.awayInjuries();
        return decide(rule, sheet, home ? fixture.home() : fixture.away(), injuries, () -> random.fork(stream),
                deferred(injuries), atHalf, quota(fixture, home));
    }

    /** SUB-04: the men whose fate the interval decides (passengers hurt in the first half), by person id. */
    static Set<Long> deferred(List<MatchInjury> injuries) {
        Set<Long> out = new TreeSet<>();
        for (MatchInjury i : injuries != null ? injuries : List.<MatchInjury>of()) {
            if (i != null && i.getPersonId() != null && i.getKindEnum() == InjuryKind.PASSENGER
                    && i.getMinute() != null && i.getMinute() <= HurtMen.HALF) {
                out.add(i.getPersonId());
            }
        }
        return out;
    }

    /**
     * SUB-04: one side's bench at the change of ends.
     *
     * @param rule       the rule of the day
     * @param left       men who may still come on (the rule's most, the unused bench, less the first half's)
     * @param offered    the hurt men standing at the interval the substitute may replace (person ids, in order)
     * @param replaced   the men hurt in the first half already replaced by then (person ids)
     * @param keeperOnly true when the rule allows one only for the goalkeeper (the "why" line)
     */
    public record AtInterval(Rule rule, int left, Set<Long> offered, Set<Long> replaced, boolean keeperOnly,
            Set<Long> overQuota) {
        public static final AtInterval NONE = new AtInterval(Rule.NONE, 0, Set.of(), Set.of(), false, Set.of());

        /** As before FIX-QUOTA: nobody kept back by the foreigners-per-sheet limit. */
        public AtInterval(Rule rule, int left, Set<Long> offered, Set<Long> replaced, boolean keeperOnly) {
            this(rule, left, offered, replaced, keeperOnly, Set.of());
        }

        /** @return true when the substitute may come on for this man (person id) */
        public boolean offers(Long personId) {
            return personId != null && offered.contains(personId);
        }

        /**
         * The "why" line's key for a man the substitute may not replace when the rules have one, null when he may or
         * the rules allow none (nothing to explain before them).
         */
        public String whyNotKey(Long personId) {
            if (!rule.allows() || offers(personId)) {
                return null;
            }
            if (left <= 0) {
                return "interval_sub_none_left";
            }
            if (overQuota != null && overQuota.contains(personId)) {
                return "interval_sub_quota";
            }
            return keeperOnly ? "interval_sub_keeper_only" : null;
        }
    }

    /**
     * SUB-04: the side's bench at the change of ends: whether the substitute may come on for each man standing hurt
     * ({@link HurtMen#standingAtInterval}, not already replaced). Reads nothing random (the first half's substitutions
     * are counted on a throwaway stream: their number never depends on the draws). Without a named bench the rule
     * still shows (the "why" line) with nobody left to come on.
     */
    public static AtInterval atInterval(MatchFixture fixture, boolean home) {
        TeamSheet sheet = fixture == null ? null : home ? fixture.homeSheet() : fixture.awaySheet();
        if (sheet == null) {
            return AtInterval.NONE;
        }
        if (sheet.getBench().isEmpty()) {
            return AtInterval.NONE; // identity: nothing read without a bench
        }
        Rule rule = rule(fixture);
        if (!rule.allows()) {
            return AtInterval.NONE;
        }
        return atInterval(rule, sheet, home ? fixture.home() : fixture.away(),
                home ? fixture.homeInjuries() : fixture.awayInjuries(), quota(fixture, home));
    }

    /** SUB-04: {@link #atInterval(MatchFixture, boolean)} for a rule, a sheet and the side's injuries. */
    public static AtInterval atInterval(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries) {
        return atInterval(rule, sheet, club, injuries, Quota.NONE);
    }

    /**
     * FIX-QUOTA: as {@link #atInterval(Rule, TeamSheet, Club, List)} under the side's foreigners-per-sheet limit: a
     * man only foreigners left on the bench could replace (one more would break the limit) is not offered.
     */
    public static AtInterval atInterval(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries,
            Quota quota) {
        if (rule == null || !rule.allows() || sheet == null || club == null) {
            return AtInterval.NONE;
        }
        boolean keeperOnly = rule.reason() == SubstituteReason.GOALKEEPER_INJURY;
        Map<Long, Player> squad = TeamSheets.squadById(club);
        int bench = 0;
        for (Long id : sheet.getBench()) {
            if (squad.get(id) != null && !sheet.isSelected(id)) {
                bench++;
            }
        }
        List<MatchInjury> firstHalf = new ArrayList<>();
        for (MatchInjury i : injuries != null ? injuries : List.<MatchInjury>of()) {
            if (i != null && i.getMinute() != null && i.getMinute() <= HurtMen.HALF) {
                firstHalf.add(i);
            }
        }
        Quota q = quota != null ? quota : Quota.NONE;
        List<Substitution> made = decide(rule, sheet, club, firstHalf, () -> RandomSource.seeded(0),
                deferred(injuries), Set.of(), q);
        int left = Math.max(0, Math.min(rule.max(), bench) - made.size());
        Set<Long> replaced = new LinkedHashSet<>();
        Set<Long> cameOn = new LinkedHashSet<>();
        for (Substitution s : made) {
            Player p = squad.get(s.getOffId());
            if (p != null && p.getPerson() != null) {
                replaced.add(p.getPerson().getId());
            }
            cameOn.add(s.getOnId());
        }
        // FIX-QUOTA: the foreigners on the field as decide() counts them (every foreigner brought on by then)
        int held = 0;
        if (q.bites()) {
            held = foreignersOn(sheet, squad, q);
            for (Long id : cameOn) {
                held += q.foreign(squad.get(id)) ? 1 : 0;
            }
        }
        Set<Long> offered = new LinkedHashSet<>();
        Set<Long> overQuota = new LinkedHashSet<>();
        if (left > 0) {
            for (MatchInjury i : HurtMen.standingAtInterval(injuries)) {
                int slot = slotOf(sheet, squad, i.getPersonId());
                if (!replaced.contains(i.getPersonId()) && replaceable(i) && slot >= 0
                        && (!keeperOnly || slot == 0)) {
                    Player off = squad.get(sheet.getPlayerId(slot));
                    if (q.bites() && !anyAllowed(sheet, squad, cameOn, off, held, q)) {
                        overQuota.add(i.getPersonId());
                    } else {
                        offered.add(i.getPersonId());
                    }
                }
            }
        }
        return new AtInterval(rule, left, offered, replaced, keeperOnly, overQuota);
    }

    /**
     * SUB-04: the interval's calls on one side as they stand and the side's substitutions for the whole match.
     *
     * @param calls the calls to play the second half on (by person id)
     * @param subs  the side's substitutions, null when unchanged from kick-off's
     */
    public record Settled(Map<Long, HurtCall> calls, List<Substitution> subs, Set<Long> refused) {

        /** As before FIX-QUOTA2: nobody's call refused by the foreigners-per-sheet limit. */
        public Settled(Map<Long, HurtCall> calls, List<Substitution> subs) {
            this(calls, subs, Set.of());
        }

        /**
         * FIX-QUOTA2: the "why" line's key for a man whose substitute was refused at the change of ends (the limit took
         * the last place a foreigner could fill), null for any other man.
         */
        public String whyNotKey(Long personId) {
            return personId != null && refused != null && refused.contains(personId) ? "interval_sub_quota" : null;
        }
    }

    /**
     * SUB-04: the substitute called on at the interval. A man the substitute may replace ({@link #atInterval}) with no
     * call takes it (the trainer's way, as SUB-03 would have); {@link HurtCall#SUBSTITUTE} is granted in person-id
     * order while men may come on, and a call the rules or the bench refuse becomes the trainer's other advice. With a
     * substitute granted, the side's substitutions are worked out again on the same stream: the first half's are the
     * same, the interval's come on at the change of ends, the second half's follow with the bench that is left.
     */
    static Settled settle(MatchFixture fixture, boolean home, Map<Long, HurtCall> calls, RandomSource random) {
        boolean asked = calls != null && calls.containsValue(HurtCall.SUBSTITUTE);
        AtInterval at = atInterval(fixture, home);
        if (at.offered().isEmpty() && !asked) {
            return new Settled(calls, null);
        }
        String stream = "subs:" + (home ? "home" : "away");
        return settle(at, home ? fixture.homeSheet() : fixture.awaySheet(), home ? fixture.home() : fixture.away(),
                home ? fixture.homeInjuries() : fixture.awayInjuries(), quota(fixture, home), calls,
                () -> random.fork(stream));
    }

    /**
     * SUB-04 / FIX-QUOTA2: {@link #settle(MatchFixture, boolean, Map, RandomSource)} for a side's bench at the interval
     * ({@code at}), sheet, club, injuries and foreigners-per-sheet limit. Each man is offered on his own, so two calls
     * may want the one place a foreigner could fill: a call {@link #decide} refuses is not a substitution (he stays on
     * with the trainer's other advice, {@link Settled#refused} names him for the "why" line). The refused man is passed
     * over without a draw, so the substitutions are those of the calls granted alone.
     */
    static Settled settle(AtInterval at, TeamSheet sheet, Club club, List<MatchInjury> injuries, Quota quota,
            Map<Long, HurtCall> calls, Supplier<RandomSource> stream) {
        Map<Long, HurtCall> out = new LinkedHashMap<>(calls != null ? calls : Map.of());
        Set<Long> granted = new TreeSet<>();
        for (Long id : new TreeSet<>(at.offered())) {
            HurtCall c = out.get(id);
            if ((c == null || c == HurtCall.SUBSTITUTE) && granted.size() < at.left()) {
                granted.add(id);
                out.put(id, HurtCall.SUBSTITUTE);
            }
        }
        for (Map.Entry<Long, HurtCall> e : out.entrySet()) {
            if (e.getValue() == HurtCall.SUBSTITUTE && !granted.contains(e.getKey())) {
                e.setValue(IntervalWords.trainerCall(club, e.getKey(), false));
            }
        }
        if (granted.isEmpty()) {
            return new Settled(out, null);
        }
        List<Substitution> subs = decide(at.rule(), sheet, club, injuries, stream, deferred(injuries), granted,
                quota);
        // FIX-QUOTA2: the record says what happened: a man decide() kept on (the limit) is no substitution
        Map<Long, Player> squad = TeamSheets.squadById(club);
        Set<Long> wentOff = new LinkedHashSet<>();
        for (Substitution s : subs) {
            wentOff.add(s.getOffId());
        }
        Set<Long> refused = new TreeSet<>();
        for (Long id : granted) {
            int slot = slotOf(sheet, squad, id);
            if (slot < 0 || !wentOff.contains(sheet.getPlayerId(slot))) {
                refused.add(id);
                out.put(id, IntervalWords.trainerCall(club, id, false));
            }
        }
        boolean none = refused.size() == granted.size();
        return new Settled(out, none ? null : subs, refused.isEmpty() ? Set.of() : refused);
    }

    /**
     * The referee's check and the side's choices (6.2, 6.4) for {@code sheet} of {@code club}: the hurt men first, in
     * the order they were hurt, then (ANY) a tactical change. {@code stream} is called once, at the first substitution
     * made. Substitutions are in minute order; the ids are player ids.
     */
    public static List<Substitution> decide(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries,
            Supplier<RandomSource> stream) {
        return decide(rule, sheet, club, injuries, stream, Set.of(), Set.of(), Quota.NONE);
    }

    /**
     * FIX-QUOTA: as {@link #decide(Rule, TeamSheet, Club, List, Supplier)} under the side's foreigners-per-sheet limit:
     * a foreign substitute who would take the eleven past it is passed over for a home man on the bench, and with none
     * the substitution is not made (every club alike, D31).
     */
    public static List<Substitution> decide(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries,
            Supplier<RandomSource> stream, Quota quota) {
        return decide(rule, sheet, club, injuries, stream, Set.of(), Set.of(), quota);
    }

    /**
     * SUB-04: as {@link #decide(Rule, TeamSheet, Club, List, Supplier)}, the men of {@code deferred} (person ids) left
     * to the interval, and those of {@code atHalf} replaced at the change of ends (after every man hurt by then, no
     * draw).
     */
    static List<Substitution> decide(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries,
            Supplier<RandomSource> stream, Set<Long> deferred, Set<Long> atHalf, Quota quota) {
        Quota q = quota != null ? quota : Quota.NONE;
        if (rule == null || !rule.allows() || sheet == null || club == null || sheet.getBench().isEmpty()) {
            return List.of();
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        List<Player> bench = new ArrayList<>();
        for (Long id : sheet.getBench()) {
            Player p = squad.get(id);
            if (p != null && !sheet.isSelected(id)) {
                bench.add(p);
            }
        }
        if (bench.isEmpty()) {
            return List.of();
        }
        Lazy rng = new Lazy(stream);
        List<Substitution> out = new ArrayList<>();
        List<Long> off = new ArrayList<>();
        List<MatchInjury> hurt = new ArrayList<>(injuries != null ? injuries : List.of());
        // SUB-04: a man replaced at the interval sorts after every man hurt by the change of ends
        hurt.sort(Comparator.comparingInt((MatchInjury i) -> atHalf.contains(i.getPersonId()) ? 2 * HurtMen.HALF + 1
                : 2 * (i.getMinute() != null ? i.getMinute() : 0))
                .thenComparing(i -> i.getPersonId() != null ? i.getPersonId() : 0L));
        boolean keeperOnly = rule.reason() == SubstituteReason.GOALKEEPER_INJURY;
        // FIX-QUOTA: the foreigners on the field, counting every foreigner brought on and none taken off by another
        // change, so the eleven stays within the limit whatever the minutes' order
        int held = q.bites() ? foreignersOn(sheet, squad, q) : 0;
        for (MatchInjury i : hurt) {
            boolean half = atHalf.contains(i.getPersonId());
            if (!half && deferred.contains(i.getPersonId())) {
                continue; // SUB-04: the interval decides
            }
            if (out.size() >= rule.max() || bench.isEmpty() || !replaceable(i)) {
                continue;
            }
            int slot = slotOf(sheet, squad, i.getPersonId());
            if (slot < 0 || (keeperOnly && slot != 0)) {
                continue;
            }
            Long offId = sheet.getPlayerId(slot);
            if (off.contains(offId)) {
                continue;
            }
            Player on = pick(allowed(bench, squad.get(offId), held, q), slot == 0, keeperOnly);
            if (on == null) {
                continue; // FIX-QUOTA: only foreigners left, and one more would break the limit
            }
            int minute = half ? HurtMen.HALF : Math.min(InstantMatchEngine.FULL_TIME,
                    i.getMinute() + rng.get().nextInt(0, STOPPAGE_DELAY_MAX + 1));
            if (minute >= InstantMatchEngine.FULL_TIME) {
                continue;
            }
            bench.remove(on);
            off.add(offId);
            held += q.foreign(on) ? 1 : 0;
            out.add(new Substitution(club.getId(), minute, offId, on.getId(),
                    keeperOnly ? Substitution.Reason.KEEPER : Substitution.Reason.INJURY));
        }
        if (rule.reason() == SubstituteReason.ANY && out.size() < rule.max() && !bench.isEmpty()) {
            Player tired = tiredest(sheet, squad, off, hurt);
            Player on = tired != null ? pick(allowed(bench, tired, held, q), false, false) : null;
            if (on != null) {
                int minute = TACTICAL_FROM + rng.get().nextInt(TACTICAL_SPAN);
                out.add(new Substitution(club.getId(), minute, tired.getId(), on.getId(),
                        Substitution.Reason.TACTICAL));
            }
        }
        out.sort(Comparator.comparingInt(Substitution::getMinute));
        return out;
    }

    /** 6.2: a man carried off or a passenger (before {@link #PASSENGER_LATEST}); a knock does not count. */
    private static boolean replaceable(MatchInjury i) {
        InjuryKind k = i.getKindEnum();
        if (i.getMinute() == null || i.getPersonId() == null || i.getMinute() >= InstantMatchEngine.FULL_TIME) {
            return false;
        }
        return k == InjuryKind.CARRIED_OFF || (k == InjuryKind.PASSENGER && i.getMinute() < PASSENGER_LATEST);
    }

    /** The bench man for a slot: a keeper for the keeper's place (required under GOALKEEPER_INJURY when there is one), an outfield man for an outfield place, else the first named. */
    private static Player pick(List<Player> bench, boolean keeperSlot, boolean keeperOnly) {
        if (bench.isEmpty()) {
            return null;
        }
        for (Player p : bench) {
            boolean keeper = p.getPosition() == Position.GOALKEEPER;
            if (keeper == (keeperSlot || keeperOnly)) {
                return p;
            }
        }
        return bench.get(0);
    }

    /** FIX-QUOTA: the bench men who may replace {@code off} within the limit, in bench order (all with no limit). */
    private static List<Player> allowed(List<Player> bench, Player off, int held, Quota q) {
        if (!q.bites()) {
            return bench;
        }
        List<Player> out = new ArrayList<>();
        for (Player p : bench) {
            if (q.allows(p, off, held)) {
                out.add(p);
            }
        }
        return out;
    }

    /** FIX-QUOTA: true when an unused bench man (not in {@code cameOn}) may replace {@code off} within the limit. */
    private static boolean anyAllowed(TeamSheet sheet, Map<Long, Player> squad, Set<Long> cameOn, Player off,
            int held, Quota q) {
        for (Long id : sheet.getBench()) {
            Player p = squad.get(id);
            if (p != null && !sheet.isSelected(id) && !cameOn.contains(id) && q.allows(p, off, held)) {
                return true;
            }
        }
        return false;
    }

    /** FIX-QUOTA: the foreigners in {@code sheet}'s eleven. */
    private static int foreignersOn(TeamSheet sheet, Map<Long, Player> squad, Quota q) {
        int n = 0;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            if (id != null && q.foreign(squad.get(id))) {
                n++;
            }
        }
        return n;
    }

    /** ANY: the fit outfield man of the eleven with the lowest condition (slot order on a tie), not already off. */
    private static Player tiredest(TeamSheet sheet, Map<Long, Player> squad, List<Long> off, List<MatchInjury> hurt) {
        Player best = null;
        double low = Double.MAX_VALUE;
        for (int s = 1; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            Player p = id != null ? squad.get(id) : null;
            if (p == null || off.contains(id) || isHurt(p, hurt)) {
                continue;
            }
            double c = p.getCondition() != null ? p.getCondition() : 100.0;
            if (c < low) {
                low = c;
                best = p;
            }
        }
        return best;
    }

    private static boolean isHurt(Player p, List<MatchInjury> hurt) {
        Long person = p.getPerson() != null ? p.getPerson().getId() : null;
        for (MatchInjury i : hurt) {
            if (person != null && person.equals(i.getPersonId()) && i.getKindEnum() != InjuryKind.KNOCK) {
                return true;
            }
        }
        return false;
    }

    /** The slot of the man ({@code personId}) on the sheet, or -1. */
    static int slotOf(TeamSheet sheet, Map<Long, Player> squad, Long personId) {
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            Player p = id != null ? squad.get(id) : null;
            if (p != null && p.getPerson() != null && p.getPerson().getId().equals(personId)) {
                return s;
            }
        }
        return -1;
    }

    /** The sheets after each substitution in turn (the substitute in the slot of the man he replaced). */
    static List<TeamSheet> sheetsAfter(TeamSheet start, List<Substitution> subs) {
        List<TeamSheet> out = new ArrayList<>();
        TeamSheet current = start;
        for (Substitution s : subs) {
            TeamSheet next = current.copy();
            for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
                if (s.getOffId().equals(current.getPlayerId(slot))) {
                    next.setPlayerId(slot, s.getOnId());
                    break;
                }
            }
            out.add(next);
            current = next;
        }
        return out;
    }

    /** The stream, forked at its first use only. */
    private static final class Lazy {
        private final Supplier<RandomSource> source;
        private RandomSource rng;

        Lazy(Supplier<RandomSource> source) {
            this.source = source;
        }

        RandomSource get() {
            if (rng == null) {
                rng = source.get();
            }
            return rng;
        }
    }
}
