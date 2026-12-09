package com.rndmodgames.futtoboru.match.ecs.scene;

import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;

/**
 * R-06a: one man in a scene: who he is (the game's player runtime id, 0 for a stand-in), his name for the viewer's
 * label (never simulated), his ratings, his side and what the scene asks of him.
 */
public record SceneParticipant(long participantId, String name, AthleteInputs athlete, Side side, Role role) {

    /** Which side he stands with: A = our men (home kit), B = the trialists' side (away kit), NONE = no side. */
    public enum Side {
        A, B, NONE
    }

    /** What the scene asks of him. */
    public enum Role {
        /** the man on trial: the one the scene is about */
        TRIALIST,
        /** our keeper in goal (or the trialist keeper in a keeper trial) */
        KEEPER,
        /** our back who tries to win the ball */
        DEFENDER,
        /** our man who serves the ball (crosses, shots on a trialist keeper) */
        SERVER,
        /** one of our men making up the numbers (a sprint partner, a side in the trial match) */
        MATE
    }

    public SceneParticipant {
        if (athlete == null || side == null || role == null) {
            throw new IllegalArgumentException("athlete, side and role are required");
        }
        name = name == null ? "" : name;
    }
}
