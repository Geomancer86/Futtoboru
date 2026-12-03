package com.rndmodgames.futtoboru.match.ecs;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.ashley.core.Component;
import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.signals.Listener;
import com.badlogic.ashley.signals.Signal;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.PerceptionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.KitComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;

/**
 * A-09 + A-03 (FUT-03, ENG-PERF2, seed-neutral): the one per-match roster the simulation systems read instead of each
 * rebuilding the same component arrays in a private cache.
 *
 * <ul>
 * <li>{@link #slice(Family)} gives one {@link Slice} per family, shared by every system that asks for it: the members
 * in Ashley's family order (exactly the order the systems iterated before) and their components as plain arrays,
 * filled once when the membership changes (in play: once, before the first tick).</li>
 * <li>{@link #hashed()} is the flat list of {@link HashedComponent}s that {@link MatchWorld#stateHash()} folds into the
 * running hash: entity creation order, then {@link MatchSystems#HASHED_COMPONENTS} order, the same values in the same
 * order as the per-entity lookup it replaces. It is rebuilt only when an entity or a component is added or removed.</li>
 * </ul>
 * Mappers are per roster (built with the world, under the world-building lock), never static: Ashley's component-type
 * registry is not thread-safe.
 */
public final class MatchRoster {

    private final ComponentMapper<BodyComponent> bodyMap = ComponentMapper.getFor(BodyComponent.class);
    private final ComponentMapper<AthleteComponent> athleteMap = ComponentMapper.getFor(AthleteComponent.class);
    private final ComponentMapper<KitComponent> kitMap = ComponentMapper.getFor(KitComponent.class);
    private final ComponentMapper<InjuryComponent> injuryMap = ComponentMapper.getFor(InjuryComponent.class);
    private final ComponentMapper<MoveCommand> moveMap = ComponentMapper.getFor(MoveCommand.class);
    private final ComponentMapper<ActionCommand> actionMap = ComponentMapper.getFor(ActionCommand.class);
    private final ComponentMapper<SkillComponent> skillMap = ComponentMapper.getFor(SkillComponent.class);
    private final ComponentMapper<PerceptionComponent> perceptionMap =
            ComponentMapper.getFor(PerceptionComponent.class);
    private final ComponentMapper<BrainComponent> brainMap = ComponentMapper.getFor(BrainComponent.class);
    private final ComponentMapper<IdentityComponent> idMap = ComponentMapper.getFor(IdentityComponent.class);

    private final Engine engine;
    private final ComponentMapper<? extends Component>[] hashedMappers;
    private final Map<Family, Slice> slices = new IdentityHashMap<>();

    private HashedComponent[] hashed = new HashedComponent[0];
    private boolean hashedDirty = true;
    private int hashedEntities = -1;
    private int listened;
    private final Listener<Entity> componentsChanged = new Listener<>() {
        @Override
        public void receive(Signal<Entity> signal, Entity object) {
            hashedDirty = true;
        }
    };

    MatchRoster(Engine engine, ComponentMapper<? extends Component>[] hashedMappers) {
        this.engine = engine;
        this.hashedMappers = hashedMappers;
    }

    /** The shared slice of {@code family}'s members; ask once (in {@code addedToEngine}), keep the reference. */
    public Slice slice(Family family) {
        Slice s = slices.get(family);
        if (s == null) {
            s = new Slice(engine.getEntitiesFor(family));
            slices.put(family, s);
        }
        return s;
    }

    /** Every hashed component in hash order; allocation-free unless an entity or component came or went. */
    HashedComponent[] hashed() {
        ImmutableArray<Entity> entities = engine.getEntities();
        if (hashedDirty || entities.size() != hashedEntities) {
            rebuildHashed(entities);
        }
        return hashed;
    }

    private void rebuildHashed(ImmutableArray<Entity> entities) {
        for (int i = listened; i < entities.size(); i++) {
            Entity e = entities.get(i);
            e.componentAdded.add(componentsChanged);
            e.componentRemoved.add(componentsChanged);
        }
        listened = Math.max(listened, entities.size());
        List<HashedComponent> out = new ArrayList<>();
        for (int i = 0; i < entities.size(); i++) {
            Entity e = entities.get(i);
            for (int c = 0; c < hashedMappers.length; c++) {
                Component component = hashedMappers[c].get(e);
                if (component != null) {
                    out.add((HashedComponent) component);
                }
            }
        }
        hashed = out.toArray(new HashedComponent[0]);
        hashedEntities = entities.size();
        hashedDirty = false;
    }

    /**
     * The members of one family and their components, index for index; a component the member lacks is null, except
     * {@link #skill} ({@link SkillComponent#AVERAGE}). {@link #refresh()} returns the member count and rebuilds the
     * arrays (new arrays, a new {@link #version()}) only when it changed; between rebuilds the arrays are stable, so a
     * system may keep them.
     */
    public final class Slice {
        private final ImmutableArray<Entity> members;
        private int size = -1;
        private int version;

        public BodyComponent[] body = new BodyComponent[0];
        public AthleteComponent[] athlete = new AthleteComponent[0];
        public KitComponent[] kit = new KitComponent[0];
        public InjuryComponent[] injury = new InjuryComponent[0];
        public MoveCommand[] move = new MoveCommand[0];
        public ActionCommand[] action = new ActionCommand[0];
        public SkillComponent[] skill = new SkillComponent[0];
        public PerceptionComponent[] perception = new PerceptionComponent[0];
        /** Raw: null when the member has none. */
        public BrainComponent[] brain = new BrainComponent[0];
        /** Creation index of each member (its slot in the slice when it has no identity). */
        public int[] index = new int[0];

        private Slice(ImmutableArray<Entity> members) {
            this.members = members;
        }

        /** Rebuilds when the membership size changed; returns the member count. */
        public int refresh() {
            if (members.size() != size) {
                rebuild();
            }
            return size;
        }

        /** Bumped on every rebuild. */
        public int version() {
            return version;
        }

        /** Member {@code i} (after {@link #refresh()}). */
        public Entity entity(int i) {
            return members.get(i);
        }

        private void rebuild() {
            int n = members.size();
            body = new BodyComponent[n];
            athlete = new AthleteComponent[n];
            kit = new KitComponent[n];
            injury = new InjuryComponent[n];
            move = new MoveCommand[n];
            action = new ActionCommand[n];
            skill = new SkillComponent[n];
            perception = new PerceptionComponent[n];
            brain = new BrainComponent[n];
            index = new int[n];
            for (int i = 0; i < n; i++) {
                Entity e = members.get(i);
                body[i] = bodyMap.get(e);
                athlete[i] = athleteMap.get(e);
                kit[i] = kitMap.get(e);
                injury[i] = injuryMap.get(e);
                move[i] = moveMap.get(e);
                action[i] = actionMap.get(e);
                SkillComponent s = skillMap.get(e);
                skill[i] = s != null ? s : SkillComponent.AVERAGE;
                perception[i] = perceptionMap.get(e);
                brain[i] = brainMap.get(e);
                IdentityComponent id = idMap.get(e);
                index[i] = id == null ? i : id.index;
            }
            size = n;
            version++;
        }
    }
}
