package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import com.badlogic.ashley.core.Component;
import com.rndmodgames.futtoboru.match.ecs.HashedComponent;
import com.rndmodgames.futtoboru.match.ecs.StateHash;

/**
 * One player's behaviour record (B-06H stage 1, MATCH_AI_HYBRID 2): his role and since when, the man he marks, and
 * (from S1-06) his current on-ball choice. Primitives only, fixed size. Later stages append the plan and tree cursor.
 */
public final class BrainComponent implements Component, HashedComponent {

    /** {@link Role} ordinal, {@link Role#NONE} for none. */
    public int role = Role.NONE;
    public long roleSince;
    /** The marked man (AI player order), -1 none. */
    public int roleTarget = -1;
    /** Current on-ball choice (S1-06): intent code, -1 none; the mate for a pass; since when. */
    public int choiceIntent = -1;
    public int choiceMate = -1;
    public long choiceSince;

    /** Drops the role (dead ball, a holder, off the field): the next think picks freely. */
    public void clear() {
        role = Role.NONE;
        roleTarget = -1;
        choiceIntent = -1;
        choiceMate = -1;
    }

    @Override
    public void hashInto(StateHash h) {
        h.mix("brain.role", role);
        h.mix("brain.since", roleSince);
        h.mix("brain.target", roleTarget);
        h.mix("brain.choice", choiceIntent);
        h.mix("brain.choiceMate", choiceMate);
        h.mix("brain.choiceSince", choiceSince);
    }
}
