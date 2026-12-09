package com.rndmodgames.futtoboru.match.ecs;

import java.util.List;

import com.badlogic.ashley.core.Component;
import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.AiSetup;
import com.rndmodgames.futtoboru.match.ecs.ai.DecisionSystem;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.PerceptionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.PerceptionSystem;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;
import com.rndmodgames.futtoboru.match.ecs.view.ActorPass;
import com.rndmodgames.futtoboru.match.ecs.view.BallPose;
import com.rndmodgames.futtoboru.match.ecs.view.BodyPose;
import com.rndmodgames.futtoboru.match.ecs.view.CameraPass;
import com.rndmodgames.futtoboru.match.ecs.view.CrowdPass;
import com.rndmodgames.futtoboru.match.ecs.view.FogPass;
import com.rndmodgames.futtoboru.match.ecs.view.WeatherPass;
import com.rndmodgames.futtoboru.match.ecs.view.InterpolationPass;
import com.rndmodgames.futtoboru.match.ecs.view.CloudPass;
import com.rndmodgames.futtoboru.match.ecs.view.MarksPass;
import com.rndmodgames.futtoboru.match.ecs.view.OverheadPass;
import com.rndmodgames.futtoboru.match.ecs.view.FlashPass;
import com.rndmodgames.futtoboru.match.ecs.view.LabelPass;
import com.rndmodgames.futtoboru.match.ecs.view.MatchViewer;
import com.rndmodgames.futtoboru.match.ecs.view.ParticlePass;
import com.rndmodgames.futtoboru.match.ecs.view.PitchPass;
import com.rndmodgames.futtoboru.match.ecs.view.PoseSource;
import com.rndmodgames.futtoboru.match.ecs.view.ShadowPass;
import com.rndmodgames.futtoboru.match.ecs.view.LightPass;
import com.rndmodgames.futtoboru.match.ecs.view.PostPass;
import com.rndmodgames.futtoboru.match.ecs.view.PylonPass;
import com.rndmodgames.futtoboru.match.ecs.view.SkylinePass;
import com.rndmodgames.futtoboru.match.ecs.view.PitchBoards;
import com.rndmodgames.futtoboru.match.ecs.view.StandsPass;
import com.rndmodgames.futtoboru.match.ecs.view.TouchlinePass;
import com.rndmodgames.futtoboru.match.ecs.view.SoundCuePass;
import com.rndmodgames.futtoboru.match.ecs.view.VfxEventPass;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.ContactSystem;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.KitComponent;
import com.rndmodgames.futtoboru.match.ecs.body.LocomotionSystem;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.laws.OfficialComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.OfficialSystem;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;

/**
 * The one registration point of the match simulation (§1.1). Each lane adds its system here (with a priority from
 * {@link SystemPriority}) and its hashed components to {@link #HASHED_COMPONENTS}; screens never register systems.
 * Draw passes are registered here too ({@link #installDrawPasses(MatchWorld, ViewFrame)}, one line per viewer module,
 * E-21); {@link MatchViewer} calls it.
 */
public final class MatchSystems {

    /**
     * Components covered by the state hash, in hash order. Appending changes every golden hash: do it in the PR that
     * adds the component, and update the goldens there.
     */
    public static final List<Class<? extends Component>> HASHED_COMPONENTS = List.of(
            IdentityComponent.class,
            BallComponent.class,
            // E-13 player bodies
            BodyComponent.class,
            AthleteComponent.class,
            KitComponent.class,
            InjuryComponent.class,
            MoveCommand.class,
            // E-14 ball actions
            ActionCommand.class,
            SkillComponent.class,
            PossessionComponent.class,
            // E-16 laws and officials
            PlayStateComponent.class,
            OfficialComponent.class,
            // E-15 player AI
            TeamTacticsComponent.class,
            PerceptionComponent.class,
            // E-18 crowd sections
            CrowdComponent.class,
            // B-06H stage 1: player behaviour records and team phases
            BrainComponent.class,
            TeamPhaseComponent.class,
            // B-19 voices on the pitch
            com.rndmodgames.futtoboru.match.ecs.voice.VoiceComponent.class,
            // SUB-05a named substitutes (only BENCH entities carry it: no hash moves without a bench)
            com.rndmodgames.futtoboru.match.ecs.body.BenchComponent.class);

    private MatchSystems() {
    }

    /** Adds every simulation system to {@code world}, on the default 1888 ground (110 x 70 yd). */
    public static void installSimulation(MatchWorld world) {
        installSimulation(world, new PitchGeometry(PitchParams.defaults1888()));
    }

    /**
     * Adds every simulation system to {@code world}. The AI systems act only once {@link AiSetup#install} has given
     * the world its team entities; worlds without them (drills, tests) are driven by hand as before.
     */
    public static void installSimulation(MatchWorld world, PitchGeometry pitch) {
        world.addSimulation(new PerceptionSystem(world));
        com.rndmodgames.futtoboru.match.ecs.voice.VoiceSystem voice =
                world.addSimulation(new com.rndmodgames.futtoboru.match.ecs.voice.VoiceSystem(world));
        voice.setPitch(pitch);
        world.addSimulation(new DecisionSystem(world, pitch));
        world.addSimulation(new OfficialSystem(world));
        world.addSimulation(new LocomotionSystem(world)).setPitch(pitch);
        world.addSimulation(new ActionSystem(world));
        world.addSimulation(new BallSystem(world)).setPitch(pitch);
        world.addSimulation(new ContactSystem(world));
        LawsSystem laws = world.addSimulation(new LawsSystem(world));
        laws.setPitch(pitch);
        com.rndmodgames.futtoboru.match.ecs.voice.VoiceParams vp = world.params().voice;
        if (vp.enabled) {
            laws.setVoice(voice, vp.pressureGain, vp.refereePressureGain, vp.maxLeanFactor); // B-19 appeals
        }
        world.addSimulation(new com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem(world)).setPitch(pitch); // SUB-05b
        CrowdSystem crowd = world.addSimulation(new CrowdSystem(world));
        world.engine().getSystem(ActionSystem.class).setPitch(pitch);
        world.engine().getSystem(ActionSystem.class).setCrowd(crowd);
    }

    /**
     * Adds every draw pass to {@code world} (viewer only; headless runs never call this). Each module checks
     * {@code frame.quality().on(module)} every frame, so a switched-off module stays installed.
     */
    public static void installDrawPasses(MatchWorld world, ViewFrame frame) {
        installDrawPasses(world, frame, new PoseSource[0]);
    }

    /**
     * As {@link #installDrawPasses(MatchWorld, ViewFrame)}, with extra pose sources for bodies that have no simulation
     * pose source (the debug viewer's stand-ins). Officials with an {@link OfficialComponent} (E-16) are read last, so
     * they win over a stand-in for the same entity.
     */
    public static void installDrawPasses(MatchWorld world, ViewFrame frame, PoseSource... extraPoses) {
        PoseSource[] poses = new PoseSource[3 + extraPoses.length];
        poses[0] = new BallPose();
        poses[1] = new BodyPose();
        System.arraycopy(extraPoses, 0, poses, 2, extraPoses.length);
        poses[2 + extraPoses.length] = new OfficialPose();
        InterpolationPass interpolation = world.addDrawPass(new InterpolationPass(world, poses).mapInto(frame));
        world.addDrawPass(new CameraPass(frame, interpolation));
        world.addDrawPass(new VfxEventPass(frame, interpolation));
        world.addDrawPass(new SoundCuePass(frame)); // SND-04a: output only
        world.addDrawPass(new SkylinePass(frame));
        world.addDrawPass(new PitchPass(frame));
        world.addDrawPass(new MarksPass(frame, interpolation));
        com.rndmodgames.futtoboru.match.ecs.view.Papelitos papelitos = com.rndmodgames.futtoboru.match.ecs.view.Papelitos.create();
        world.addDrawPass(new com.rndmodgames.futtoboru.match.ecs.view.PapelitosPass.Ground(frame, papelitos)); // VIEW-PAPELITOS
        world.addDrawPass(new com.rndmodgames.futtoboru.match.ecs.view.PapelitosPass.Air(frame, papelitos));
        world.addDrawPass(new CloudPass(frame));
        world.addDrawPass(new ShadowPass(frame, interpolation));
        world.addDrawPass(new TouchlinePass.Buildings(frame));
        world.addDrawPass(new StandsPass(frame));
        frame.setCrowd(world.engine().getSystem(CrowdSystem.class));
        frame.setVoices(world.engine().getSystem(com.rndmodgames.futtoboru.match.ecs.voice.VoiceSystem.class)); // B-19
        world.addDrawPass(new CrowdPass(frame));
        world.addDrawPass(new PitchBoards(frame)); // VIEW-ADVERTS-2: far side and ends
        world.addDrawPass(new TouchlinePass(frame));
        world.addDrawPass(new StandsPass.Front(frame));
        ActorPass actors = world.addDrawPass(new ActorPass(frame, interpolation));
        world.addDrawPass(new OverheadPass(frame, actors));
        world.addDrawPass(new PitchBoards.Near(frame)); // VIEW-ADVERTS-2: near side
        world.addDrawPass(new PylonPass(frame)); // VIEW-NIGHT: the pylons of a ground with the floodlight flag
        world.addDrawPass(new LabelPass(frame, interpolation));
        world.addDrawPass(new StandsPass.Near(frame));
        world.addDrawPass(new CrowdPass.Near(frame));
        world.addDrawPass(new WeatherPass(frame));
        ParticlePass particles = world.addDrawPass(new ParticlePass(frame));
        world.addDrawPass(new FogPass(frame, interpolation));
        world.addDrawPass(new PostPass.Grade(frame));
        world.addDrawPass(new LightPass(frame, particles));
        world.addDrawPass(new FlashPass(frame));
        world.addDrawPass(new ParticlePass.Emissive(frame, particles));
        world.addDrawPass(new PostPass.Plate(frame));
    }

    /**
     * An official's ground position (E-16) for the interpolation pass. Lives here because simulation packages may not
     * import the viewer. TODO(viewer): officials near the near touchline are drawn with true perspective and can look
     * larger than the capped near crowd row; a near-actor scale cap may be needed in ActorPass.
     */
    public static final class OfficialPose implements PoseSource {
        private static final Family FAMILY = Families.all(OfficialComponent.class);
        private final ComponentMapper<OfficialComponent> officials = ComponentMapper.getFor(OfficialComponent.class);

        @Override
        public Family family() {
            return FAMILY;
        }

        @Override
        public void read(Entity entity, double[] xyz) {
            OfficialComponent o = officials.get(entity);
            xyz[0] = o.x;
            xyz[1] = o.y;
            xyz[2] = 0.0;
        }
    }
}
