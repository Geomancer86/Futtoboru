package com.rndmodgames.futtoboru.engine.simulation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ECS-INJ: the men hurt in a match the ECS engine played, as one list per side that the stats, the days out, the
 * trainer's lines, the result screen, the treatments (MED-01) and the injury letters all read.
 * <p>
 * ECS-INJ2 (FUT-03): on an ECS match men are hurt only in play. The instant result's per-match roll
 * ({@code MatchInjuries.roll}) is not played (no man starts weakened by it) and none of its men is listed; men hurt in
 * earlier matches are kept out or weakened by the availability rules as ever. Every man of the side the engine's
 * INJURY events name (its own contact injuries) is on the list once, at his worst severity (knock, passenger, carried
 * off: the injury kinds of the same names) and the minute he first got it; his days out are drawn from that kind's
 * range in {@code injuries.json} on the match's own stream ({@code fork(STREAM).fork("home"|"away")}, one draw per man
 * in the order he was first hurt), so a match always gives the same days. A stand-in for an empty place hurt is on the
 * list too, unnamed (no person id): he was a man on the field the stats count, though nobody's days out follow. So the
 * list is exactly the men the stats count ({@code MatchStats.fromEvents}: each man once), live and stored.
 * <p>
 * The instant result never comes here: its list is as it was.
 */
final class EcsInjuries {

    /** The fork of the match stream the in-play days are drawn on. */
    static final String STREAM = "ecs-injuries";

    private EcsInjuries() {
    }

    /** The side's men hurt in play ({@code personIds}: its slots' men), days drawn on the match stream. */
    static List<MatchInjury> of(MatchEventLog log, Team side, List<Long> personIds, InjuryRules rules,
            RandomSource matchRng) {
        return inPlay(log, side, personIds, rules, matchRng.fork(STREAM).fork(side == Team.HOME ? "home" : "away"));
    }

    /** "[id:kind, ..]" by person id and kind, for the match log. */
    static String describe(List<MatchInjury> list) {
        StringBuilder sb = new StringBuilder("[");
        for (MatchInjury i : list) {
            sb.append(sb.length() > 1 ? ", " : "").append(i.getPersonId()).append(':').append(i.getKind());
        }
        return sb.append(']').toString();
    }

    /** The side's men the engine hurt in play, once each at his worst, with his days out. */
    static List<MatchInjury> inPlay(MatchEventLog log, Team side, List<Long> personIds, InjuryRules rules,
            RandomSource rng) {
        Map<Integer, int[]> worst = new LinkedHashMap<>(); // player ref -> {severity, minute}
        if (log != null) {
            for (MatchEvent e : log.of(MatchEventType.INJURY)) {
                if (e.side() != side) {
                    continue;
                }
                int ref = e.actor() >= 0 ? e.actor() : -1 - worst.size(); // nobody named: a man of his own
                int severity = Math.max(MatchEvent.KNOCK, Math.min(MatchEvent.CARRIED_OFF, e.severity()));
                int[] w = worst.get(ref);
                if (w == null) {
                    worst.put(ref, new int[] { severity, e.minute() });
                } else if (severity > w[0]) {
                    w[0] = severity;
                    w[1] = e.minute();
                }
            }
        }
        List<MatchInjury> out = new ArrayList<>();
        for (Map.Entry<Integer, int[]> m : worst.entrySet()) {
            int slot = m.getKey() < 0 ? -1 : MatchEvent.refSlot(m.getKey());
            Long id = personIds != null && slot >= 0 && slot < personIds.size() ? personIds.get(slot) : null;
            InjuryKind kind = kindOf(m.getValue()[0]);
            InjuryRules.Rule rule = rules.get(kind);
            int span = Math.max(0, rule.maxDays - rule.minDays);
            int days = rule.minDays + rng.nextInt(span + 1);
            int minute = Math.max(1, Math.min(MatchInjuries.MINUTES, m.getValue()[1]));
            MatchInjury i = new MatchInjury(id, kind, minute, null, days); // id null: a stand-in, unnamed
            i.setInPlay(Boolean.TRUE);
            out.add(i);
        }
        return out;
    }

    /** The injury kind of an INJURY event's severity. */
    static InjuryKind kindOf(int severity) {
        return severity >= MatchEvent.CARRIED_OFF ? InjuryKind.CARRIED_OFF
                : severity == MatchEvent.PASSENGER ? InjuryKind.PASSENGER : InjuryKind.KNOCK;
    }
}
