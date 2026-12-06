package com.rndmodgames.futtoboru.match.ecs.body;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * Creates the player bodies (22 at eleven a side; ENG-NVN: n v m) at their kick-off spots (E-13): home slots then away slots ({@link SpawnRole} order),
 * each with body, athlete, kit, injury, an idle {@link MoveCommand}, ball skills and an idle {@link ActionCommand}
 * (E-14).
 *
 * <p>Kick-off (Laws 1888-89, V2 §1): every player in his own half; the side kicking off has its kicker at the ball
 * on the centre spot and its forwards just behind halfway; the other side stays at least 10 yards from the ball.
 * Shin pads: the {@link AthleteInputs#shinPads} value, else a draw on {@code kit:shinpads:<team>:<slot>} against the
 * season's share (spawn time only).
 */
public final class BodySpawner {

    /** Gap kept behind the halfway line by the kicking side's forwards, m (D). */
    public static final double FRONT_GAP_M = 1.0;
    /** The receiving side stands this far beyond the 10-yard limit, m (D). */
    public static final double TEN_YARD_MARGIN_M = 0.5;

    private BodySpawner() {
    }

    /**
     * Spawns both teams. Call before spawning the ball and officials.
     *
     * @return the entities, home slots 0..n-1 then away slots 0..m-1 (22 at eleven a side)
     */
    public static Entity[] spawnTeams(MatchWorld world, PitchGeometry pitch, TeamSheet home, TeamSheet away,
            KitParams kit, MatchEnds ends, Team kickingOff) {
        kit.validate();
        int nh = home.size();
        Entity[] out = new Entity[nh + away.size()];
        for (int k = 0; k < nh; k++) {
            out[k] = spawnOne(world, pitch, home, k, Team.HOME, kit, ends, kickingOff);
        }
        for (int k = 0; k < away.size(); k++) {
            out[nh + k] = spawnOne(world, pitch, away, k, Team.AWAY, kit, ends, kickingOff);
        }
        return out;
    }

    /**
     * SUB-05a: the named substitutes of both sides, home bench then away, as inactive {@link SpawnRole#BENCH} entities
     * (identity and {@link BenchComponent} only: off the field, never simulated). Call after every other entity; a
     * side with an empty bench spawns nothing, so a match without substitutes is unchanged.
     *
     * @return the entities, home bench then away bench
     */
    public static Entity[] spawnBench(MatchWorld world, TeamSheet home, TeamSheet away) {
        Entity[] out = new Entity[home.bench().size() + away.bench().size()];
        int k = 0;
        for (int i = 0; i < home.bench().size(); i++) {
            out[k++] = world.spawn(SpawnRole.BENCH).add(new BenchComponent(Team.HOME, i, home.bench().get(i)));
        }
        for (int i = 0; i < away.bench().size(); i++) {
            out[k++] = world.spawn(SpawnRole.BENCH).add(new BenchComponent(Team.AWAY, i, away.bench().get(i)));
        }
        return out;
    }

    /** Both teams as stubs in 2-3-5, home defending the west goal and kicking off, 1888-89 kit. */
    public static Entity[] spawnDefault(MatchWorld world, PitchGeometry pitch) {
        return spawnTeams(world, pitch, TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamSheet.stub(Shape.TWO_THREE_FIVE),
                KitParams.season1888(), new MatchEnds(Team.HOME), Team.HOME);
    }

    /**
     * The kick-off spot of shape slot {@code slotIndex} (Laws 1888-89, see the class comment): writes x, y to
     * {@code out}. {@code ownSign} is the sign of the side's own goal line (-1 west).
     */
    public static void kickOffSpot(PitchGeometry pitch, Shape shape, int slotIndex, double radius, double ballRadius,
            int ownSign, boolean kicking, double[] out) {
        kickOffSpot(pitch, Lineup.of(shape), slotIndex, radius, ballRadius, ownSign, kicking, out);
    }

    /** ENG-NVN: {@link #kickOffSpot(PitchGeometry, Shape, int, double, double, int, boolean, double[])} for a lineup. */
    public static void kickOffSpot(PitchGeometry pitch, Lineup lineup, int slotIndex, double radius, double ballRadius,
            int ownSign, boolean kicking, double[] out) {
        Shape.Slot slot = lineup.slot(slotIndex);
        int s = ownSign;
        double attack = -s;
        double x;
        double y = attack * slot.lateral() * pitch.halfWidth();
        if (slot.depth() < 1) {
            x = s * (pitch.halfLength() - slot.depth() * pitch.halfLength());
        } else if (kicking) {
            if (slotIndex == lineup.kickerSlot()) {
                x = s * (radius + ballRadius + 0.05);
                y = 0;
            } else {
                x = s * (FRONT_GAP_M + radius);
            }
        } else {
            double tenYards = 10 * PitchParams.YARD + radius + TEN_YARD_MARGIN_M;
            double across = Math.min(Math.abs(y), tenYards);
            x = s * Math.sqrt(tenYards * tenYards - across * across);
            x = s * Math.max(Math.abs(x), FRONT_GAP_M + radius);
        }
        out[0] = x;
        out[1] = y;
    }

    private static Entity spawnOne(MatchWorld world, PitchGeometry pitch, TeamSheet sheet, int slotIndex, Team team,
            KitParams kit, MatchEnds ends, Team kickingOff) {
        BodyParams p = world.params().body;
        AthleteInputs in = sheet.players().get(slotIndex);
        int pos = in.position().ordinal();
        double radius = p.radiusByPosition[pos];
        double mass = p.massByPosition[pos];

        PitchEnd own = ends.endDefendedBy(team);
        int s = own.sign(); // -1: own goal at west, attacks +x
        double attack = -s;
        double[] spot = new double[2];
        kickOffSpot(pitch, sheet.lineup(), slotIndex, radius, world.params().ballRadiusM, s, team == kickingOff, spot);
        double x = spot[0];
        double y = spot[1];
        double facing = attack > 0 ? 0 : StrictMath.PI;

        boolean pads = in.shinPads() != null ? in.shinPads()
                : world.random().fork("kit:shinpads:" + team + ":" + slotIndex).nextDouble() < kit.shinPadShare;
        Entity e = world.spawn(team == Team.HOME ? SpawnRole.HOME_PLAYER : SpawnRole.AWAY_PLAYER);
        BodyComponent body = new BodyComponent(team, slotIndex, radius, mass, x, y, facing);
        KitComponent kitComponent = KitComponent.of(kit, pads);
        body.massKg = mass + kitComponent.carriedMassKg();
        e.add(body);
        e.add(AthleteComponent.from(in, p));
        e.add(kitComponent);
        e.add(new InjuryComponent());
        e.add(new MoveCommand());
        e.add(SkillComponent.from(in, p));
        e.add(new ActionCommand());
        return e;
    }
}
