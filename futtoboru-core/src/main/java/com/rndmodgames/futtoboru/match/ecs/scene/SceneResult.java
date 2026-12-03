package com.rndmodgames.futtoboru.match.ecs.scene;

import java.util.List;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;

/**
 * R-06a: what a scene gave: the match events (a trial match), the drill marks, the measures, and the final state hash
 * that proves a watched scene equals the headless one.
 */
public record SceneResult(SceneType type, List<MatchEvent> events, List<SceneMark> marks, List<DrillMeasure> measures,
        long ticks, long finalStateHash, String engineVersion) {

    public SceneResult {
        events = List.copyOf(events);
        marks = List.copyOf(marks);
        measures = List.copyOf(measures);
    }

    /** The measures of one kind for one man, in order. */
    public List<Double> measures(long participantId, String kind) {
        return measures.stream().filter(m -> m.participantId() == participantId && m.kind().equals(kind))
                .map(DrillMeasure::value).toList();
    }

    /** Sum of one man's measures of a kind. */
    public double sum(long participantId, String kind) {
        double s = 0;
        for (double v : measures(participantId, kind)) {
            s += v;
        }
        return s;
    }
}
