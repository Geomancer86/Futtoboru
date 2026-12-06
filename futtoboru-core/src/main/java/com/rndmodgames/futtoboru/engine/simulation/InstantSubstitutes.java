package com.rndmodgames.futtoboru.engine.simulation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.rndmodgames.futtoboru.data.Club;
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
import com.rndmodgames.futtoboru.engine.random.RandomSource;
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

    private InstantSubstitutes() {
    }

    /** The fixture's scoped era read (its date and competition, ER65-01). */
    static Rule rule(MatchFixture fixture) {
        com.rndmodgames.futtoboru.system.data.EraProfile.Resolved r = EraRules.at(
                fixture.kickOff() != null ? fixture.kickOff().toLocalDate() : null, null, fixture.competition());
        return new Rule(PostwarRules.substituteReason(r), PostwarRules.maxSubstitutes(r));
    }

    /**
     * The substitutions of one side of {@code fixture} ({@code home} or not), on the stream {@code random.fork("subs:"
     * + side)} taken only when one is made. Nothing is read (era or stream) when the side's bench is empty.
     */
    static List<Substitution> of(MatchFixture fixture, boolean home, RandomSource random) {
        TeamSheet sheet = home ? fixture.homeSheet() : fixture.awaySheet();
        if (sheet.getBench().isEmpty()) {
            return List.of();
        }
        Rule rule = rule(fixture);
        if (!rule.allows()) {
            return List.of();
        }
        String stream = "subs:" + (home ? "home" : "away");
        return decide(rule, sheet, home ? fixture.home() : fixture.away(),
                home ? fixture.homeInjuries() : fixture.awayInjuries(), () -> random.fork(stream));
    }

    /**
     * The referee's check and the side's choices (6.2, 6.4) for {@code sheet} of {@code club}: the hurt men first, in
     * the order they were hurt, then (ANY) a tactical change. {@code stream} is called once, at the first substitution
     * made. Substitutions are in minute order; the ids are player ids.
     */
    public static List<Substitution> decide(Rule rule, TeamSheet sheet, Club club, List<MatchInjury> injuries,
            Supplier<RandomSource> stream) {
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
        hurt.sort(Comparator.comparingInt((MatchInjury i) -> i.getMinute() != null ? i.getMinute() : 0)
                .thenComparing(i -> i.getPersonId() != null ? i.getPersonId() : 0L));
        boolean keeperOnly = rule.reason() == SubstituteReason.GOALKEEPER_INJURY;
        for (MatchInjury i : hurt) {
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
            Player on = pick(bench, slot == 0, keeperOnly);
            int minute = Math.min(InstantMatchEngine.FULL_TIME,
                    i.getMinute() + rng.get().nextInt(0, STOPPAGE_DELAY_MAX + 1));
            if (minute >= InstantMatchEngine.FULL_TIME) {
                continue;
            }
            bench.remove(on);
            off.add(offId);
            out.add(new Substitution(club.getId(), minute, offId, on.getId(),
                    keeperOnly ? Substitution.Reason.KEEPER : Substitution.Reason.INJURY));
        }
        if (rule.reason() == SubstituteReason.ANY && out.size() < rule.max() && !bench.isEmpty()) {
            Player tired = tiredest(sheet, squad, off, hurt);
            if (tired != null) {
                Player on = pick(bench, false, false);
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
        for (Player p : bench) {
            boolean keeper = p.getPosition() == Position.GOALKEEPER;
            if (keeper == (keeperSlot || keeperOnly)) {
                return p;
            }
        }
        return bench.get(0);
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
