package com.rndmodgames.futtoboru.match.ecs.scene;

import java.util.List;

import com.rndmodgames.futtoboru.match.ecs.PitchConditions;

/**
 * R-06a (RECRUITMENT_AND_TRIALS.md §5.5): everything a scene is made of. Same input and same root stream = the same
 * scene, headless or watched.
 *
 * @param forkName     the scene's stream under the game's root: {@code "scene:" + sessionId + ":" + index}
 * @param pitch        our ground or a plain training field, and the day's weather
 * @param participants the men, in order (the order is part of the scene: it fixes who spawns first)
 * @param spectators   0 = none; the crowd of a trial match
 */
public record SceneInput(SceneType type, String forkName, PitchConditions pitch, List<SceneParticipant> participants,
        SceneParams params, int spectators) {

    public SceneInput {
        if (type == null || forkName == null || pitch == null || participants == null || params == null) {
            throw new IllegalArgumentException("type, fork, pitch, participants and params are required");
        }
        participants = List.copyOf(participants);
        if (spectators < 0) {
            throw new IllegalArgumentException("spectators " + spectators);
        }
    }

    /** The men the scene is about (the trialists; in a keeper trial, the keeper of side B). */
    public List<SceneParticipant> trialists() {
        return participants.stream().filter(p -> p.role() == SceneParticipant.Role.TRIALIST
                || (type == SceneType.KEEPER_TRIAL && p.role() == SceneParticipant.Role.KEEPER
                        && p.side() == SceneParticipant.Side.B))
                .toList();
    }
}
