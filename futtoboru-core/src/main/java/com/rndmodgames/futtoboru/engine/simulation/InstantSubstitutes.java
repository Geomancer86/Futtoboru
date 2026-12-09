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
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteWindow;
import com.rndmodgames.futtoboru.engine.injuries.HurtMen;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;

/**
 * SUB-03 (D73, docs/design/ERA_RULES_1946_1966.md 6.2-6.4): the substitutions of one side in an instant result. The
 * referee's check of 6.2 ({@code rules.substituteReason} of the fixture's scoped era read): {@code GOALKEEPER_INJURY}
 * replaces only the hurt keeper (slot 0), {@code INJURY} any man carried off or a passenger (a knock does not count),
 * {@code ANY} a hurt man and, with the bench still unused, a tactical change decided at the interval (SUB-07,
 * {@link #tactical}: the secretary's order or the trainer's {@link Plan} from the half-time score); at most
 * {@code rules.maxSubstitutes}, the man replaced never returns, the substitute takes his slot so the side never
 * exceeds eleven. The substitute comes on at the next stoppage, a few minutes after the injury.
 *
 * <p>Identity (6.3): a side with an empty bench (every shipped era names none) or an era that allows none returns no
 * substitution without reading anything random; the side's stream ({@code "subs:home"} / {@code "subs:away"}, forked
 * only when a substitution is made) never touches the match's other draws.
 *
 * <p>Simplifications (placeholders, D30): every substitution is decided at kick-off from the injuries rolled before
 * it, so a passenger is replaced only when hurt before {@link #PASSENGER_LATEST} (6.4's "later if leading or level"
 * needs the score of the minute). SUB-05c: a keeper replaced by an outfield man sends the best-handling fit outfield man
 * of the eleven in goal ({@link #bestHandler}, shared with the ECS engine) and the substitute plays his place
 * ({@link Substitution#getKeeperId}); with nobody fit, the substitute keeps goal.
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
    public static final int PASSENGER_LATEST = 70;
    /** placeholder (D30): under ANY, the first minute of a tactical change for a tired man (6.4: after 60'). */
    public static final int TACTICAL_FROM = 60;
    /** placeholder (D30): the tactical change falls in {@code [TACTICAL_FROM, TACTICAL_FROM + TACTICAL_SPAN)}. */
    public static final int TACTICAL_SPAN = 21;

    /** The rule of a fixture: who may be replaced and how many men may come on. */
    public record Rule(SubstituteReason reason, int max, SubstituteWindow window) {
        public static final Rule NONE = new Rule(SubstituteReason.NONE, 0);

        /** As before ERA-SUBWIN: a change in any minute. */
        public Rule(SubstituteReason reason, int max) {
            this(reason, max, SubstituteWindow.ANY);
        }

        public Rule {
            window = window != null ? window : SubstituteWindow.ANY;
        }

        /** ERA-SUBWIN: true when a change at {@code minute} (the interval is minute 45) is inside the window. */
        public boolean openAt(int minute) {
            return window != SubstituteWindow.INTERVAL || minute <= HurtMen.HALF;
        }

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
        return rule(fixture.kickOff() != null ? fixture.kickOff().toLocalDate() : null, fixture.competition(),
                EraRules.countryOf(fixture.home())); // POL-01: a friendly reads the home club's era default
    }

    /** SUB-04: the rule of a day for a competition data id (null: a friendly), the scoped era read (ER65-01). */
    public static Rule rule(java.time.LocalDate date, String competition) {
        return rule(date, competition, null);
    }

    /** POL-01: as {@link #rule(java.time.LocalDate, String)}; a friendly takes the era default of {@code homeCountry}. */
    public static Rule rule(java.time.LocalDate date, String competition, String homeCountry) {
        com.rndmodgames.futtoboru.system.data.EraProfile.Resolved r = EraRules.matchAt(date, competition, homeCountry);
        return new Rule(PostwarRules.substituteReason(r), PostwarRules.maxSubstitutes(r),
                PostwarRules.substituteWindow(r));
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
     * the order they were hurt, then (ANY) a tactical change ({@link #tactical}, the trainer's plan at a level score). {@code stream} is called once, at the first substitution
     * made. Substitutions are in minute order; the ids are player ids.
     */
    public static List<Substitution> decide(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries,
            Supplier<RandomSource> stream) {
        return decide(rule, sheet, club, injuries, stream, Quota.NONE);
    }

    /**
     * FIX-QUOTA: as {@link #decide(Rule, TeamSheet, Club, List, Supplier)} under the side's foreigners-per-sheet limit:
     * a foreign substitute who would take the eleven past it is passed over for a home man on the bench, and with none
     * the substitution is not made (every club alike, D31).
     */
    public static List<Substitution> decide(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries,
            Supplier<RandomSource> stream, Quota quota) {
        // SUB-07: the whole match as the trainer sees it from a level score (the instant result adds the tactical
        // change at the interval instead, from the half-time score)
        Lazy rng = new Lazy(stream);
        List<Substitution> hurt = decide(rule, sheet, club, injuries, rng::get, Set.of(), Set.of(), quota);
        return tactical(rule, sheet, club, injuries, hurt, 0, null, quota, rng::get);
    }

    /**
     * SUB-04: the injury substitutions (no tactical change: SUB-07 adds it at the interval, {@link #tactical}), the men
     * of {@code deferred} (person ids) left to the interval, and those of {@code atHalf} replaced at the change of ends
     * (after every man hurt by then, no draw).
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
            if (!rule.openAt(minute)) {
                // ERA-SUBWIN: hurt in the first half, the change waits no later than the interval; hurt in the
                // second half, the rule gives no change at all
                if (i.getMinute() != null && i.getMinute() > HurtMen.HALF) {
                    continue;
                }
                minute = HurtMen.HALF;
            }
            // SUB-05c (6.4): an outfield man for the keeper: the best handler of the eleven takes the gloves
            Long gloves = slot == 0 && on.getPosition() != Position.GOALKEEPER
                    ? gloves(sheet, squad, out, off, hurt, i.getMinute(), offId)
                    : null;
            bench.remove(on);
            off.add(offId);
            held += q.foreign(on) ? 1 : 0;
            out.add(new Substitution(club.getId(), minute, offId, on.getId(),
                    keeperOnly ? Substitution.Reason.KEEPER : Substitution.Reason.INJURY, gloves));
        }
        out.sort(Comparator.comparingInt(Substitution::getMinute));
        return out;
    }

    /**
     * SUB-05c (6.4): the player id of the best-handling fit outfield man of the eleven in place at {@code minute}
     * ({@code made} so far applied): not the keeper ({@code keeperId}), not already off, not hurt (carried off or a
     * passenger) by then; slot order on a tie ({@link #bestHandler}); null when there is none.
     */
    private static Long gloves(TeamSheet sheet, Map<Long, Player> squad, List<Substitution> made, List<Long> off,
            List<MatchInjury> hurt, int minute, Long keeperId) {
        TeamSheet now = sheet;
        if (!made.isEmpty()) {
            List<TeamSheet> after = sheetsAfter(sheet, made);
            now = after.get(after.size() - 1);
        }
        List<Double> handling = new ArrayList<>();
        List<Long> ids = new ArrayList<>();
        for (int s = 1; s < TeamShape.SLOTS; s++) {
            Long id = now.getPlayerId(s);
            Player p = id != null ? squad.get(id) : null;
            boolean fit = p != null && !id.equals(keeperId) && !off.contains(id) && !hurtBy(p, hurt, minute);
            handling.add(fit ? handling(p) : null);
            ids.add(id);
        }
        int best = bestHandler(handling);
        return best >= 0 ? ids.get(best) : null;
    }

    /** SUB-05c: true when the man is carried off or a passenger at or before {@code minute}. */
    private static boolean hurtBy(Player p, List<MatchInjury> hurt, int minute) {
        Long person = p.getPerson() != null ? p.getPerson().getId() : null;
        for (MatchInjury i : hurt) {
            InjuryKind k = i.getKindEnum();
            if (person != null && person.equals(i.getPersonId()) && k != InjuryKind.KNOCK && i.getMinute() != null
                    && i.getMinute() <= minute) {
                return true;
            }
        }
        return false;
    }

    /**
     * SUB-05c (6.4), shared with the ECS engine: the index of the best handler among {@code handling} (one entry per
     * place in slot order, null for a man who may not go in goal); the first on a tie; -1 when nobody may.
     */
    public static int bestHandler(List<Double> handling) {
        int best = -1;
        double top = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < handling.size(); i++) {
            Double h = handling.get(i);
            if (h != null && h > top) {
                top = h;
                best = i;
            }
        }
        return best;
    }

    /**
     * SUB-05c: a man's handling as the ECS engine reads it (the mean of shot stopping and hand to hand, average where
     * he has none).
     */
    public static double handling(Player p) {
        return (rating(p.getShotStopping()) + rating(p.getHandToHand())) / 2;
    }

    private static double rating(Float r) {
        return r == null || r.isNaN() ? com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs.AVERAGE : r;
    }

    // ------------------------------------------------------------------ SUB-07: tactical substitutes (ANY)

    /** SUB-07 placeholder (D30): an outfield man below this condition is "tired" (6.4: a tired man after 60'). */
    public static final double TIRED_BELOW = 70.0;
    /** SUB-07 placeholder (D30): behind, the extra forward comes on in {@code [BEHIND_FROM, BEHIND_FROM + 10)}. */
    public static final int BEHIND_FROM = 65;
    /** SUB-07 placeholder (D30): one goal up, the extra defender comes on in {@code [PROTECT_FROM, PROTECT_FROM + 5)}. */
    public static final int PROTECT_FROM = 80;
    public static final int BEHIND_SPAN = 10;
    public static final int PROTECT_SPAN = 5;

    /**
     * TAC65-10 placeholder (D30, ERA_RULES 6.4 "a booked-in-the-notebook man after 60'"): the chance the referee took a
     * man's name in a side's first half, read by the instant result under ANY only (on the side's
     * {@code "booked:home"} / {@code "booked:away"} stream, forked only then).
     */
    public static final double BOOKED_CHANCE = 0.3;
    /** TAC65-10 placeholder (D30): the booked man is taken off in {@code [BOOKED_FROM, BOOKED_FROM + BOOKED_SPAN)}. */
    public static final int BOOKED_FROM = 60;
    public static final int BOOKED_SPAN = 21;
    /**
     * TAC65-10 placeholder (D30): in the ECS match the referee takes a man's name at this many fouls given against him
     * (read from the match's event log; no draw).
     */
    public static final int NAME_TAKEN_FOULS = 3;

    /** SUB-07 (6.4 ANY): what a side's trainer means to do with the substitute, from the score at the change of ends. */
    public enum Plan {
        /** behind: an extra forward for a back or half-back after 65' */
        FORWARD,
        /** one goal up: a defender for a forward after 80' */
        DEFENDER,
        /** otherwise: the tiredest man after 60', when one is tired */
        TIRED;

        /** The plan for a side {@code lead} goals up at half time (negative: behind). */
        public static Plan of(int lead) {
            return lead < 0 ? FORWARD : lead == 1 ? DEFENDER : TIRED;
        }
    }

    /**
     * SUB-07: the secretary's tactical substitution at a stoppage (the interval of the instant result): {@code onId}
     * (a bench man) for {@code offId} (a man on the field), both player ids. {@link #KEEP} keeps the eleven; a null
     * order leaves it to the trainer ({@link Plan}). Accepted only where the rule of the day is {@code ANY}.
     */
    public record Order(Long offId, Long onId) {
        public static final Order KEEP = new Order(null, null);

        public boolean keep() {
            return offId == null || onId == null;
        }
    }

    /**
     * FIX-SUBORDER: the secretary's tactical {@code order} for club {@code clubId} as a substitution at the change of
     * ends when it was not carried out ({@code made}: the match's substitutions, both sides), null when there was no
     * order (none, {@link Order#KEEP}) or it was made. With one substitute allowed and him gone on for a hurt man, the
     * order is dropped; the report says so.
     */
    public static Substitution dropped(Long clubId, List<Substitution> made, Order order) {
        if (clubId == null || order == null || order.keep()) {
            return null;
        }
        for (Substitution s : made != null ? made : List.<Substitution>of()) {
            if (s != null && clubId.equals(s.getClubId()) && s.getReason() == Substitution.Reason.TACTICAL
                    && order.offId().equals(s.getOffId()) && order.onId().equals(s.getOnId())) {
                return null;
            }
        }
        return new Substitution(clubId, HurtMen.HALF, order.offId(), order.onId(), Substitution.Reason.TACTICAL);
    }

    /**
     * SUB-07: one side's substitutions with its tactical change added at the change of ends ({@code subs}, those
     * decided so far): the secretary's {@code order} when given, else the trainer's {@link Plan} from {@code lead}
     * (goals up at half time). Nothing is read (era or stream) when the side names no bench; nothing changes unless
     * the rule of the day is {@code ANY} (so every match before 1966-67 is the same draw for draw). The tactical minute
     * is drawn on the side's own stream {@code "tactic-sub:home"} / {@code "tactic-sub:away"}, forked only when one
     * comes on.
     */
    static List<Substitution> tactical(MatchFixture fixture, boolean home, List<Substitution> subs, int lead,
            Order order, RandomSource random) {
        return tactical(fixture, home, subs, lead, order, random, HurtMen.HALF);
    }

    /** SUB-INSTANT-STOP: the stoppages of the second half the instant result may pause at (60' and 75'). */
    public static final int[] STOPS = {60, 75};

    /**
     * SUB-INSTANT-STOP: as {@link #tactical(MatchFixture, boolean, List, int, Order, RandomSource)} with the order
     * carried out at {@code minute} (45: the change of ends; 60 or 75: a stop the secretary asked for).
     */
    static List<Substitution> tactical(MatchFixture fixture, boolean home, List<Substitution> subs, int lead,
            Order order, RandomSource random, int minute) {
        TeamSheet sheet = home ? fixture.homeSheet() : fixture.awaySheet();
        if (sheet == null || sheet.getBench().isEmpty()) {
            return subs;
        }
        Rule rule = rule(fixture);
        if (rule.reason() != SubstituteReason.ANY || !rule.openAt(minute)) {
            return subs;
        }
        String stream = "tactic-sub:" + (home ? "home" : "away");
        // TAC65-10: under ANY, the man whose name was taken in the first half (the AI's change, not an order's)
        RandomSource booked = order == null ? random.fork("booked:" + (home ? "home" : "away")) : null;
        return tactical(rule, sheet, home ? fixture.home() : fixture.away(),
                home ? fixture.homeInjuries() : fixture.awayInjuries(), subs, lead, order, quota(fixture, home),
                () -> random.fork(stream), booked, minute);
    }

    /** SUB-07: {@link #tactical(MatchFixture, boolean, List, int, Order, RandomSource)} for a rule, sheet and club. */
    public static List<Substitution> tactical(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries,
            List<Substitution> subs, int lead, Order order, Quota quota, Supplier<RandomSource> stream) {
        return tactical(rule, sheet, club, injuries, subs, lead, order, quota, stream, null);
    }

    /**
     * TAC65-10: as {@link #tactical(Rule, TeamSheet, Club, List, List, int, Order, Quota, Supplier)}; with no order,
     * {@code booked} (null: none, the advice's reading) says whether the referee took a man's name in the first half
     * ({@link #nameTaken}): that man comes off before the trainer's own plan, in
     * {@code [BOOKED_FROM, BOOKED_FROM + BOOKED_SPAN)}, for a bench man of his line.
     */
    public static List<Substitution> tactical(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries,
            List<Substitution> subs, int lead, Order order, Quota quota, Supplier<RandomSource> stream,
            RandomSource booked) {
        return tactical(rule, sheet, club, injuries, subs, lead, order, quota, stream, booked, HurtMen.HALF);
    }

    /** SUB-INSTANT-STOP: as above with an order's {@code minute} (the plan draws its own minute). */
    public static List<Substitution> tactical(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries,
            List<Substitution> subs, int lead, Order order, Quota quota, Supplier<RandomSource> stream,
            RandomSource booked, int minute) {
        List<Substitution> made = subs != null ? subs : List.of();
        if (rule == null || rule.reason() != SubstituteReason.ANY || sheet == null || club == null
                || made.size() >= rule.max() || (order != null && order.keep()) || !rule.openAt(minute)) {
            return made;
        }
        Quota q = quota != null ? quota : Quota.NONE;
        Map<Long, Player> squad = TeamSheets.squadById(club);
        Set<Long> cameOn = new LinkedHashSet<>();
        List<Long> off = new ArrayList<>();
        for (Substitution s : made) {
            cameOn.add(s.getOnId());
            off.add(s.getOffId());
        }
        List<Player> bench = new ArrayList<>();
        for (Long id : sheet.getBench()) {
            Player p = squad.get(id);
            if (p != null && !sheet.isSelected(id) && !cameOn.contains(id)) {
                bench.add(p);
            }
        }
        if (bench.isEmpty()) {
            return made;
        }
        int held = 0;
        if (q.bites()) {
            held = foreignersOn(sheet, squad, q);
            for (Long id : cameOn) {
                held += q.foreign(squad.get(id)) ? 1 : 0;
            }
        }
        List<MatchInjury> hurt = injuries != null ? injuries : List.of();
        Substitution change;
        if (order != null) {
            change = ordered(sheet, squad, bench, off, made, order, held, q, club, minute);
        } else {
            change = booked != null ? booked(sheet, squad, bench, off, made, hurt, held, q, club, booked) : null;
            if (change == null) {
                change = planned(sheet, squad, bench, off, hurt, Plan.of(lead), held, q, club, stream);
            }
        }
        if (change == null) {
            return made;
        }
        List<Substitution> out = new ArrayList<>(made);
        out.add(change);
        out.sort(Comparator.comparingInt(Substitution::getMinute));
        return out;
    }

    /**
     * SUB-07: the secretary's order checked by the referee (6.2 ANY: any man, at a stoppage): {@code off} on the field
     * at the change of ends, {@code on} an unused bench man the foreigners-per-sheet limit lets on; null when refused.
     * He comes on at the change of ends.
     */
    private static Substitution ordered(TeamSheet sheet, Map<Long, Player> squad, List<Player> bench, List<Long> off,
            List<Substitution> made, Order order, int held, Quota q, Club club, int minute) {
        Player on = squad.get(order.onId());
        Player man = squad.get(order.offId());
        if (on == null || man == null || !bench.contains(on) || !onFieldAt(sheet, made, order.offId(), minute)
                || off.contains(order.offId()) || !q.allows(on, man, held)) {
            return null;
        }
        return new Substitution(club.getId(), minute, man.getId(), on.getId(), Substitution.Reason.TACTICAL);
    }

    /** SUB-07: true when the man (player id) is in the eleven at the change of ends ({@code made} by then applied). */
    private static boolean onFieldAtHalf(TeamSheet sheet, List<Substitution> made, Long playerId) {
        return onFieldAt(sheet, made, playerId, HurtMen.HALF);
    }

    /** SUB-INSTANT-STOP: true when the man is in the eleven at {@code minute} (the substitutions up to it applied). */
    private static boolean onFieldAt(TeamSheet sheet, List<Substitution> made, Long playerId, int minute) {
        TeamSheet now = sheet;
        for (Substitution s : made) {
            if (s.getMinute() <= minute) {
                List<TeamSheet> after = sheetsAfter(now, List.of(s));
                now = after.get(after.size() - 1);
            }
        }
        return now.isSelected(playerId);
    }

    /** SUB-07: the trainer's change for {@code plan} (6.4 ANY, placeholders D30), null when he makes none. */
    private static Substitution planned(TeamSheet sheet, Map<Long, Player> squad, List<Player> bench, List<Long> off,
            List<MatchInjury> hurt, Plan plan, int held, Quota q, Club club, Supplier<RandomSource> stream) {
        Player man;
        Player on;
        int from;
        int span;
        switch (plan) {
            case FORWARD -> {
                man = tiredest(sheet, squad, off, hurt, l -> l == Position.Line.BACK || l == Position.Line.HALF, 101);
                on = man != null ? pickLine(allowed(bench, man, held, q), Position.Line.FORWARD) : null;
                from = BEHIND_FROM;
                span = BEHIND_SPAN;
            }
            case DEFENDER -> {
                man = tiredest(sheet, squad, off, hurt, l -> l == Position.Line.FORWARD, 101);
                on = man != null ? pickBack(allowed(bench, man, held, q)) : null;
                from = PROTECT_FROM;
                span = PROTECT_SPAN;
            }
            default -> {
                man = tiredest(sheet, squad, off, hurt, l -> l != Position.Line.GOAL, TIRED_BELOW);
                on = man != null ? pick(allowed(bench, man, held, q), false, false) : null;
                from = TACTICAL_FROM;
                span = TACTICAL_SPAN;
            }
        }
        if (man == null || on == null) {
            return null;
        }
        int minute = from + stream.get().nextInt(span);
        return new Substitution(club.getId(), minute, man.getId(), on.getId(), Substitution.Reason.TACTICAL);
    }

    /**
     * TAC65-10 (6.4 ANY, placeholders D30): the player id of the outfield man on the field at the change of ends whose
     * name the referee took in the first half, null when he took nobody's: one draw against {@link #BOOKED_CHANCE},
     * then one among the fit outfield men of the sheet still on (not off, not hurt). Draws only on {@code rng}.
     */
    public static Long nameTaken(TeamSheet sheet, Map<Long, Player> squad, List<Long> off, List<Substitution> made,
            List<MatchInjury> hurt, RandomSource rng) {
        if (rng.nextDouble() >= BOOKED_CHANCE) {
            return null;
        }
        List<Long> men = new ArrayList<>();
        for (int s = 1; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            Player p = id != null ? squad.get(id) : null;
            if (p != null && !off.contains(id) && !isHurt(p, hurt) && onFieldAtHalf(sheet, made, id)) {
                men.add(id);
            }
        }
        return men.isEmpty() ? null : men.get(rng.nextInt(men.size()));
    }

    /** TAC65-10: the booked man's change ({@link #nameTaken}), a bench man of his line, else null. */
    private static Substitution booked(TeamSheet sheet, Map<Long, Player> squad, List<Player> bench, List<Long> off,
            List<Substitution> made, List<MatchInjury> hurt, int held, Quota q, Club club, RandomSource rng) {
        Long id = nameTaken(sheet, squad, off, made, hurt, rng);
        if (id == null) {
            return null;
        }
        Player man = squad.get(id);
        Position at = sheet.position(sheet.slotOf(id));
        Position.Line line = at != null ? at.getLine() : Position.Line.HALF;
        Player on = pickLine(allowed(bench, man, held, q), line);
        if (on == null) {
            return null;
        }
        int minute = BOOKED_FROM + rng.nextInt(BOOKED_SPAN);
        return new Substitution(club.getId(), minute, man.getId(), on.getId(), Substitution.Reason.TACTICAL);
    }

    /** SUB-07: the first bench man of {@code line}, else the first outfield man, else nobody. */
    private static Player pickLine(List<Player> bench, Position.Line line) {
        return at(bench, pickLineIndex(positions(bench), line));
    }

    /** SUB-07: the first bench back or half-back, else the first outfield man. */
    private static Player pickBack(List<Player> bench) {
        return at(bench, pickBackIndex(positions(bench)));
    }

    /**
     * SUB-05b: {@link #pickLine} on bench positions (the ECS bench has positions, not players): the index of the first
     * man of {@code line}, else the first outfield man, else -1.
     */
    public static int pickLineIndex(List<Position> bench, Position.Line line) {
        for (int i = 0; i < bench.size(); i++) {
            Position p = bench.get(i);
            if (p != null && p.getLine() == line) {
                return i;
            }
        }
        return outfieldIndex(bench);
    }

    /** SUB-05b: {@link #pickBack} on bench positions: the first back or half-back, else the first outfield man, else -1. */
    public static int pickBackIndex(List<Position> bench) {
        for (int i = 0; i < bench.size(); i++) {
            Position.Line l = bench.get(i) != null ? bench.get(i).getLine() : null;
            if (l == Position.Line.BACK || l == Position.Line.HALF) {
                return i;
            }
        }
        return outfieldIndex(bench);
    }

    private static int outfieldIndex(List<Position> bench) {
        for (int i = 0; i < bench.size(); i++) {
            if (bench.get(i) != Position.GOALKEEPER) {
                return i;
            }
        }
        return -1;
    }

    private static List<Position> positions(List<Player> bench) {
        List<Position> out = new ArrayList<>(bench.size());
        for (Player p : bench) {
            out.add(p.getPosition());
        }
        return out;
    }

    private static Player at(List<Player> bench, int i) {
        return i < 0 ? null : bench.get(i);
    }

    /**
     * SUB-07: the trainer's plan in words for a side at the change of ends (the interval panel's advice): the plan's
     * key and the man he would take off (player id, null when he would make no change).
     */
    public record Advice(Plan plan, Long offId, Long onId) {
        public static final Advice NONE = new Advice(null, null, null);
    }

    /**
     * SUB-07: one side's tactical choice at the change of ends (the interval panel): the rule, how many men may still
     * come on, the men on the field and the unused bench men (player ids, sheet order) and the trainer's advice.
     */
    public record TacticalAt(Rule rule, int left, List<Long> field, List<Long> bench, Advice advice) {
        public static final TacticalAt NONE = new TacticalAt(Rule.NONE, 0, List.of(), List.of(), Advice.NONE);

        /** @return true when the secretary may order a tactical substitution now */
        public boolean open() {
            return rule.reason() == SubstituteReason.ANY && left > 0 && !field.isEmpty() && !bench.isEmpty();
        }
    }

    /**
     * SUB-07: {@link TacticalAt} for one side of {@code fixture} {@code lead} goals up at half time; {@link
     * TacticalAt#NONE} (nothing read) without a bench, and when the rule of the day is not {@code ANY}. Reads nothing
     * random (the first half's substitutions on a throwaway stream, as {@link #atInterval}).
     */
    public static TacticalAt tacticalAt(MatchFixture fixture, boolean home, int lead) {
        TeamSheet sheet = fixture == null ? null : home ? fixture.homeSheet() : fixture.awaySheet();
        if (sheet == null || sheet.getBench().isEmpty()) {
            return TacticalAt.NONE;
        }
        Rule rule = rule(fixture);
        if (rule.reason() != SubstituteReason.ANY) {
            return TacticalAt.NONE;
        }
        Club club = home ? fixture.home() : fixture.away();
        List<MatchInjury> injuries = home ? fixture.homeInjuries() : fixture.awayInjuries();
        return tacticalAt(rule, sheet, club, injuries, lead, quota(fixture, home));
    }

    /** SUB-07: {@link #tacticalAt(MatchFixture, boolean, int)} for a rule, sheet, club and injuries. */
    public static TacticalAt tacticalAt(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries, int lead,
            Quota quota) {
        if (rule == null || rule.reason() != SubstituteReason.ANY || sheet == null || club == null) {
            return TacticalAt.NONE;
        }
        List<MatchInjury> firstHalf = new ArrayList<>();
        for (MatchInjury i : injuries != null ? injuries : List.<MatchInjury>of()) {
            if (i != null && i.getMinute() != null && i.getMinute() <= HurtMen.HALF) {
                firstHalf.add(i);
            }
        }
        List<Substitution> made = decide(rule, sheet, club, firstHalf, () -> RandomSource.seeded(0),
                deferred(injuries), Set.of(), quota);
        Map<Long, Player> squad = TeamSheets.squadById(club);
        Set<Long> cameOn = new LinkedHashSet<>();
        for (Substitution s : made) {
            cameOn.add(s.getOnId());
        }
        List<Long> bench = new ArrayList<>();
        for (Long id : sheet.getBench()) {
            if (squad.get(id) != null && !sheet.isSelected(id) && !cameOn.contains(id)) {
                bench.add(id);
            }
        }
        List<Long> field = new ArrayList<>();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            if (id != null && squad.get(id) != null && onFieldAtHalf(sheet, made, id)) {
                field.add(id);
            }
        }
        for (Substitution s : made) {
            if (s.getMinute() <= HurtMen.HALF && !field.contains(s.getOnId())) {
                field.add(s.getOnId());
            }
        }
        int left = Math.max(0, Math.min(rule.max() - made.size(), bench.size()));
        Advice advice = left > 0 ? advice(rule, sheet, club, firstHalf, made, lead, quota) : Advice.NONE;
        return new TacticalAt(rule, left, List.copyOf(field), List.copyOf(bench), advice);
    }

    /**
     * SUB-INSTANT-STOP: one side's tactical choice at a stop of the second half ({@code minute} 60 or 75): {@code
     * made} are the side's substitutions (the hurt men's, the orders given at earlier stops, the trainer's plan);
     * those before {@code minute} stand, the rest is the trainer's plan, which an order replaces. {@link
     * TacticalAt#NONE} without a bench or before the rule; {@code left} counts the substitutes still allowed.
     * The trainer's advice is not read.
     */
    public static TacticalAt tacticalAtStop(MatchFixture fixture, boolean home, List<Substitution> made, int minute) {
        TeamSheet sheet = fixture == null ? null : home ? fixture.homeSheet() : fixture.awaySheet();
        if (sheet == null || sheet.getBench().isEmpty()) {
            return TacticalAt.NONE;
        }
        Rule rule = rule(fixture);
        if (rule.reason() != SubstituteReason.ANY || !rule.openAt(minute)) {
            return TacticalAt.NONE;
        }
        Club club = home ? fixture.home() : fixture.away();
        List<Substitution> before = new ArrayList<>();
        for (Substitution s : made != null ? made : List.<Substitution>of()) {
            if (s.getMinute() < minute) {
                before.add(s);
            }
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        Set<Long> cameOn = new LinkedHashSet<>();
        for (Substitution s : before) {
            cameOn.add(s.getOnId());
        }
        List<Long> bench = new ArrayList<>();
        for (Long id : sheet.getBench()) {
            if (squad.get(id) != null && !sheet.isSelected(id) && !cameOn.contains(id)) {
                bench.add(id);
            }
        }
        List<Long> field = new ArrayList<>();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            if (id != null && squad.get(id) != null && onFieldAt(sheet, before, id, minute - 1)) {
                field.add(id);
            }
        }
        for (Substitution s : before) {
            if (!field.contains(s.getOnId()) && !wentOff(before, s.getOnId())) {
                field.add(s.getOnId());
            }
        }
        int left = Math.max(0, Math.min(rule.max() - before.size(), bench.size()));
        return new TacticalAt(rule, left, List.copyOf(field), List.copyOf(bench), Advice.NONE);
    }

    private static boolean wentOff(List<Substitution> made, Long id) {
        for (Substitution s : made) {
            if (id.equals(s.getOffId())) {
                return true;
            }
        }
        return false;
    }

    /** SUB-07: what the trainer would do (no draw); {@link Advice#NONE} when the rule is not ANY or nobody is left. */
    public static Advice advice(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries,
            List<Substitution> made, int lead, Quota quota) {
        List<Substitution> out = tactical(rule, sheet, club, injuries, made, lead, null, quota,
                () -> RandomSource.seeded(0));
        for (Substitution s : out) {
            if (!made.contains(s)) {
                return new Advice(Plan.of(lead), s.getOffId(), s.getOnId());
            }
        }
        return rule != null && rule.reason() == SubstituteReason.ANY ? new Advice(Plan.of(lead), null, null)
                : Advice.NONE;
    }

    /** 6.2: a man carried off or a passenger (before {@link #PASSENGER_LATEST}); a knock does not count. */
    private static boolean replaceable(MatchInjury i) {
        InjuryKind k = i.getKindEnum();
        if (i.getMinute() == null || i.getPersonId() == null || i.getMinute() >= InstantMatchEngine.FULL_TIME) {
            return false;
        }
        return replaceable(k == InjuryKind.CARRIED_OFF, k == InjuryKind.PASSENGER, i.getMinute());
    }

    /**
     * SUB-05b: the referee's check of 6.2 shared by the instant result and the ECS engine: a man carried off, or a
     * passenger hurt before {@link #PASSENGER_LATEST} ({@code minute} of the 90); a knock does not count.
     */
    public static boolean replaceable(boolean carriedOff, boolean passenger, int minute) {
        if (minute >= InstantMatchEngine.FULL_TIME) {
            return false;
        }
        return carriedOff || (passenger && minute < PASSENGER_LATEST);
    }

    /** The bench man for a slot: a keeper for the keeper's place (required under GOALKEEPER_INJURY when there is one), an outfield man for an outfield place, else the first named. */
    private static Player pick(List<Player> bench, boolean keeperSlot, boolean keeperOnly) {
        return at(bench, pickIndex(positions(bench), keeperSlot, keeperOnly));
    }

    /**
     * SUB-05b: {@link #pick} on bench positions, shared with the ECS engine: the index of the first keeper for the
     * keeper's place (or under GOALKEEPER_INJURY), of the first outfield man for an outfield place, else 0; -1 for an
     * empty bench.
     */
    public static int pickIndex(List<Position> bench, boolean keeperSlot, boolean keeperOnly) {
        if (bench.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < bench.size(); i++) {
            boolean keeper = bench.get(i) == Position.GOALKEEPER;
            if (keeper == (keeperSlot || keeperOnly)) {
                return i;
            }
        }
        return 0;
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

    /**
     * ANY: the fit man of the eleven in a slot whose line {@code lines} takes, with the lowest condition below
     * {@code below} (slot order on a tie), not already off; null when none.
     */
    private static Player tiredest(TeamSheet sheet, Map<Long, Player> squad, List<Long> off, List<MatchInjury> hurt,
            Predicate<Position.Line> lines, double below) {
        Player best = null;
        double low = below;
        for (int s = 1; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            Player p = id != null ? squad.get(id) : null;
            Position at = sheet.position(s);
            if (p == null || off.contains(id) || isHurt(p, hurt) || at == null || !lines.test(at.getLine())) {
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
            int keeperAt = -1;
            if (s.getKeeperId() != null) {
                for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
                    if (s.getKeeperId().equals(current.getPlayerId(slot))) {
                        keeperAt = slot;
                        break;
                    }
                }
            }
            for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
                if (s.getOffId().equals(current.getPlayerId(slot))) {
                    if (keeperAt >= 0 && keeperAt != slot) {
                        // SUB-05c: the outfield man takes the gloves, the substitute plays his place
                        next.setPlayerId(slot, s.getKeeperId());
                        next.setPlayerId(keeperAt, s.getOnId());
                    } else {
                        next.setPlayerId(slot, s.getOnId());
                    }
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
