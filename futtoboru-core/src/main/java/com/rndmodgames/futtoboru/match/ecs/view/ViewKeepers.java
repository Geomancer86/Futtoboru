package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * VIEW-NOKEEPER: who keeps goal for each side, as the view sees it (read only). ENG-NVN sides play 1 to 11 a side,
 * with or without a keeper: the keeper is the man holding his side's keeper slot
 * ({@link TeamTacticsComponent#keeperPlayer()}), nobody when the side plays without one. A world with no tactics for a
 * side (a bare view world, stand-ins) keeps the old rule: slot 0 keeps goal.
 */
public final class ViewKeepers {

    /** No keeper on that side. */
    public static final int NONE = -1;

    private static final Family TACTICS = Families.all(TeamTacticsComponent.class);
    private static final ComponentMapper<TeamTacticsComponent> TC = ComponentMapper.getFor(TeamTacticsComponent.class);

    private ViewKeepers() {
    }

    /** The side's tactics in {@code engine}, or null (no engine, or a world without them). */
    public static TeamTacticsComponent tactics(Engine engine, Team team) {
        if (engine == null || team == null) {
            return null;
        }
        ImmutableArray<Entity> sides = engine.getEntitiesFor(TACTICS);
        for (int i = 0; i < sides.size(); i++) {
            TeamTacticsComponent tc = TC.get(sides.get(i));
            if (tc != null && tc.team == team) {
                return tc;
            }
        }
        return null;
    }

    /** Original slot of the man keeping goal for {@code team} now, {@link #NONE} when nobody does; 0 without tactics. */
    public static int keeperSlot(Engine engine, Team team) {
        TeamTacticsComponent tc = tactics(engine, team);
        return tc == null ? 0 : tc.keeperPlayer();
    }

    /** Whether {@code body} is his side's keeper now. */
    public static boolean keeper(Engine engine, BodyComponent body) {
        if (body == null) {
            return false;
        }
        int k = keeperSlot(engine, body.team);
        return k != NONE && body.slot == k;
    }

    /** The sign of x on {@code team}'s own half (-attackSign), 0 when the world does not say. */
    public static int ownHalfSign(Engine engine, Team team) {
        TeamTacticsComponent tc = tactics(engine, team);
        return tc == null ? 0 : -Integer.signum(tc.attackSign);
    }
}
