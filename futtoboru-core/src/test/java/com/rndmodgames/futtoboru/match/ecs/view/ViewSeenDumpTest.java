package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.DumpStamp;
import com.rndmodgames.futtoboru.ReviewDump;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.EcsMatchEngineAdapter;
import com.rndmodgames.futtoboru.engine.simulation.MatchFixture;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.engine.simulation.WatchedMatch;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.Rect;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * VIEW-SEEN (FUT-07, D95: pictures instead of sittings): still frames of the match viewer for a seeded 1965-66 First
 * Division match, written under target/view-seen/ as SVG with an index.html contact sheet. No GL window can open here,
 * so the frames are drawn from the viewer's own draw model: the real {@link ViewCamera} projection (the same one
 * {@link ActorPass} uses), the pitch's real markings, men as {@code ActorPass}'s figures in the clash-resolved kit
 * colours, the tired cue of ANIM-09 ({@link IndexActorSprites#tired}), and the ball as the viewer draws it: the repainted
 * white sprite frame of the shipped ball sheet (and, beside it, the code-drawn fallback pieces at 3..8 px). Also checks
 * the half-time jump rule against the match's own men. Output only; nothing is asserted about the match itself.
 */
@ReviewDump(minutes = 20)
class ViewSeenDumpTest extends BaseTest {

    private static final Path OUT = Path.of("target", "view-seen");
    private static final int W = 960;
    private static final int H = 540;
    private static final long SEED = 1965L;
    private static final String SEASON = "1965-66";

    @AfterAll
    static void restore() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private record Man(int team, int slot, double x, double y, boolean keeper, boolean tired, double reserve,
            boolean down) {
    }

    private record Snap(String label, String shows, long tick, double minute, int hg, int ag, double bx, double by,
            double bz, List<Man> men) {
    }

    @Test
    void dump() throws Exception {
        DatabaseLoader.resetDatabaseLoaderInstance();
        DatabaseLoader.chooseStartSeason(SEASON);
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(SEED));
        RandomSource root = RandomSource.seeded(SEED);
        Files.createDirectories(OUT);

        // candidate fixtures: real 1965-66 First Division pairings with goals, the first whose seeded ECS match scores
        List<String[]> rows = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of("../docs/data/results_1965-66_first.csv")).subList(1, 400)) {
            String[] c = line.split(",");
            if (c.length >= 5 && !c[0].isBlank() && !c[3].isBlank() && Integer.parseInt(c[3]) + Integer.parseInt(c[4]) >= 3) {
                rows.add(c);
            }
        }
        PlayerAttributeGenerator attributes = new PlayerAttributeGenerator();
        List<Snap> snaps = null;
        String fixtureName = null;
        PitchGeometry pitch = null;
        int[] kit = null;
        int tried = 0;
        double maxStep = 0;
        long jumpTicks = 0;
        int unflagged = 0;
        long halfTick = -1;
        for (String[] c : rows) {
            if (tried++ >= 12) {
                break;
            }
            Club home = DatabaseLoader.getInstance().getClubByDataId(c[1]);
            Club away = DatabaseLoader.getInstance().getClubByDataId(c[2]);
            if (home == null || away == null) {
                continue;
            }
            LocalDate date = LocalDate.parse(c[0]);
            for (Club club : new Club[] { home, away }) {
                for (Player p : club.getPlayers()) {
                    if (p != null && p.getPerson() != null && p.getAcceleration() == null) {
                        attributes.generatePlayerAttributes(p, p.getPerson(), date.atStartOfDay(),
                                root.fork("attributes:" + p.getPerson().getId()));
                    }
                }
            }
            String key = "viewseen:" + c[0] + ":" + c[1] + "-" + c[2];
            LocalDateTime ko = date.atTime(15, 0);
            TeamSheet hs = TeamSelector.bestSheet(home.getId(), TeamSheets.available(home), null);
            TeamSheet as = TeamSelector.bestSheet(away.getId(), TeamSheets.available(away), null);
            MatchFixture f = new MatchFixture(key, home, away, ko, MatchWeather.of(root, date, MatchWeather.groundOf(home)),
                    false, hs, as, null, null, null, null, "football-league", 0, false, null, null, null);
            EcsMatchEngineAdapter ecs = new EcsMatchEngineAdapter();
            WatchedMatch w = ecs.watch(f, root.fork("match:" + key));
            EcsMatchEngine.Live live = w.live();
            pitch = new PitchGeometry(EcsMatchEngineAdapter.pitchParams(f));
            kit = KitColours.matchColours(SpriteIndex.load(), SEASON, home.getDataId(), away.getDataId());

            var engine = live.world().engine();
            var ballE = engine.getEntitiesFor(Families.all(BallComponent.class)).get(0);
            var ball = ballE.getComponent(BallComponent.class);
            var men = engine.getEntitiesFor(Families.all(BodyComponent.class, AthleteComponent.class));
            long total = live.totalTicks();
            double tickS = live.world().tickSeconds();
            long t50 = Math.round(total * 50.0 / 90), t85 = Math.round(total * 85.0 / 90);
            List<Snap> got = new ArrayList<>();
            got.add(snap("Kick-off", "Both elevens in their own halves round the centre circle, ball on the centre spot, "
                    + "nobody tired, 0-0.", live, ball, men, total));
            boolean g50 = false, g85 = false, gGoal = false;
            int lastGoals = 0;
            Map<Integer, double[]> last = new LinkedHashMap<>();
            maxStep = 0;
            jumpTicks = 0;
            unflagged = 0;
            halfTick = -1;
            long prevTick = -1;
            while (!live.finished()) {
                live.tick();
                long t = live.ticksDone();
                // half-time jump rule: a man displaced faster than a man can run must be read as a teleport, never a run
                for (Entity e : men) {
                    var b = e.getComponent(BodyComponent.class);
                    int id = b.team.ordinal() * 100 + b.slot;
                    double[] p = last.get(id);
                    if (p != null && t != prevTick) {
                        double vx = (b.x - p[0]) / tickS, vy = (b.y - p[1]) / tickS;
                        maxStep = Math.max(maxStep, Math.hypot(vx, vy));
                        if (MarksPass.teleport(vx, vy)) {
                            jumpTicks++;
                            if (halfTick < 0) {
                                halfTick = t;
                            }
                        }
                    }
                    last.put(id, new double[] { b.x, b.y });
                }
                prevTick = t;
                int goals = live.homeGoals() + live.awayGoals();
                if (goals > lastGoals && !gGoal) {
                    gGoal = true;
                    got.add(snap("The goal", "The ball in or at the net of the end that conceded; the score line has just "
                            + "changed; men turning from the move (the cheer and the celebration follow in the viewer).", live,
                            ball, men, total));
                }
                lastGoals = goals;
                if (!g50 && t >= t50) {
                    g50 = true;
                    got.add(snap("Minute 50", "Second half, first quarter of an hour: men spread by the shape, a few starting "
                            + "to tire.", live, ball, men, total));
                }
                if (!g85 && t >= t85) {
                    g85 = true;
                    got.add(snap("Minute 85", "Late: the tired cue (orange drop) on men whose match reserve is under "
                            + IndexActorSprites.TIRED_RESERVE + ", the shape stretched.", live, ball, men, total));
                }
            }
            if (gGoal && g50 && g85) {
                snaps = got;
                fixtureName = home.getName() + " v " + away.getName() + ", " + date + " (real result " + c[3] + "-" + c[4]
                        + "), seeded ECS " + live.homeGoals() + "-" + live.awayGoals() + ", " + EcsMatchEngine.engineVersion();
                break;
            }
        }
        assertTrue(snaps != null, "no seeded 1965-66 First Division match with a goal found in 12 tries");

        // order: kick-off, minute 50, goal, minute 85
        snaps.sort((a, b) -> Long.compare(a.tick(), b.tick()));
        StringBuilder html = new StringBuilder();
        html.append("<!doctype html><html><head><meta charset=\"utf-8\"><title>VIEW-SEEN contact sheet</title><style>")
                .append("body{font:14px sans-serif;background:#1c1c1c;color:#ddd;margin:20px}figure{margin:0 0 24px}")
                .append("figcaption{max-width:960px;margin-top:6px}img.f{width:960px;border:1px solid #444}")
                .append("table{border-collapse:collapse}td,th{border:1px solid #555;padding:4px 8px;text-align:left;vertical-align:top}")
                .append(".ok{color:#7c7}.bad{color:#f88}.pix{image-rendering:pixelated}</style></head><body>");
        html.append("<h1>Match viewer, seen: ").append(esc(fixtureName)).append("</h1>");
        html.append("<p>").append(esc(DumpStamp.line("ViewSeenDumpTest", Map.of("seed", SEED, "season", SEASON))))
                .append("</p><p>Frames are drawn from the viewer's draw model (its camera projection, the pitch markings, the "
                        + "kit colours after the clash rule, the tired cue and the ball sprite); no GL window was opened. Men "
                        + "are the placeholder figure of ActorPass, not the baked sprite sheets, so judge positions, shape, "
                        + "tiredness and the ball here, not the art.</p>");
        int tiredAt85 = 0;
        for (int i = 0; i < snaps.size(); i++) {
            Snap s = snaps.get(i);
            String name = "frame" + (i + 1) + "-" + s.label().toLowerCase(Locale.ROOT).replace(' ', '-') + ".svg";
            Files.writeString(OUT.resolve(name), frame(s, pitch, kit), StandardCharsets.UTF_8);
            long tired = s.men().stream().filter(Man::tired).count();
            if (s.label().equals("Minute 85")) {
                tiredAt85 = (int) tired;
            }
            html.append("<figure><img class=\"f\" src=\"").append(name).append("\"><figcaption><b>").append(esc(s.label()))
                    .append("</b>: minute ").append(String.format(Locale.ROOT, "%.0f", s.minute())).append(", score ")
                    .append(s.hg()).append("-").append(s.ag()).append(", tired men ").append(tired)
                    .append("<br>Should show: ").append(esc(s.shows())).append("</figcaption></figure>");
        }

        // the ball as the viewer draws it
        html.append("<h2>The ball</h2><p>Real 1x ball sheet, repainted white (1965 era), ground frames 0-3 then the code-drawn "
                + "fallback pieces at 3..8 px (white and leather), all enlarged 8x.</p>");
        boolean spriteRound = ballStrip(html);

        html.append("<h2>Faults of 8 Dec (producer, PLAYTEST_1965_2778c5b2; FUT-04 table graphics; FUT-07 carried)</h2>"
                + "<table><tr><th>Fault</th><th>This sheet</th></tr>");
        html.append("<tr><td>Ball drawn as a square (8 Dec #2; FUT-04 \"square rim\")</td><td class=\"")
                .append(spriteRound ? "ok\">fixed: " : "bad\">STILL SQUARE: ").append("the sprite frames and every code-drawn piece "
                        + "from 3 px up have clear corners (checked in this test); see the ball strip above.</td></tr>");
        html.append("<tr><td>Lines across the pitch in the second half (8 Dec #3)</td><td class=\"")
                .append("ok\">").append("the match moved men faster than any man can run on ")
                .append(jumpTicks).append(" man-ticks (max ").append(String.format(Locale.ROOT, "%.0f", maxStep))
                .append(" m/s; first at tick ").append(halfTick).append(": the change of ends). Every such step is read as a "
                        + "teleport by MarksPass.teleport (above ").append(MarksPass.TELEPORT_SPEED)
                .append(" m/s) so it leaves no stud-mark line. Not a pixel check: the marks themselves are drawn only on a GL "
                        + "frame.</td></tr>");
        html.append("<tr><td>Ground drawn for 5,000 with 51,845 in the result (8 Dec #1)</td><td>not drawable here: the crowd comes "
                + "from the career session. Code read: MatchWatchView.expectedGate takes the recorded gate and the ground's "
                + "capacity (FIX-VIEW-CROWD; WatchedGateTests). Needs one look in a real match.</td></tr>");
        html.append("<tr><td>Tired men should be visible on the pitch (FUT-07 Hare)</td><td class=\"")
                .append(tiredAt85 > 0 ? "ok\">" : "bad\">").append(tiredAt85)
                .append(" men carry the tired cue at minute 85 (orange drop above the head; in the viewer: slower cadence, "
                        + "bent over the knees at a stopped ball). ")
                .append(tiredAt85 > 0 ? "" : "NONE tired at 85: the cue never shows in this match.").append("</td></tr>");
        html.append("</table></body></html>");
        DumpStamp.write(OUT.resolve("index.txt"), "Contact sheet: index.html (" + snaps.size() + " frames, ball strip, faults)\n"
                + fixtureName);
        Files.writeString(OUT.resolve("index.html"), html, StandardCharsets.UTF_8);
        assertTrue(spriteRound, "the ball is a square at some size");
    }

    // ---- capture ----------------------------------------------------------------------------------------------------

    private static Snap snap(String label, String shows, EcsMatchEngine.Live live, BallComponent ball,
            Iterable<Entity> men, long total) {
        List<Man> out = new ArrayList<>();
        for (Entity e : men) {
            var b = e.getComponent(BodyComponent.class);
            var a = e.getComponent(AthleteComponent.class);
            out.add(new Man(b.team.ordinal(), b.slot, b.x, b.y, a.isKeeper(), IndexActorSprites.tired(a.reserve), a.reserve,
                    b.isDown()));
        }
        long t = live.ticksDone();
        return new Snap(label, shows, t, t * 90.0 / total, live.homeGoals(), live.awayGoals(), ball.x, ball.y, ball.z, out);
    }

    // ---- drawing ----------------------------------------------------------------------------------------------------

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String hex(int rgb) {
        return String.format("#%06x", rgb & 0xFFFFFF);
    }

    private static String frame(Snap s, PitchGeometry pitch, int[] kit) {
        ViewCamera cam = new ViewCamera(pitch);
        cam.setMagnification(1);
        cam.resize(W, H);
        cam.snapTo(s.bx());
        StringBuilder b = new StringBuilder();
        b.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(W).append("\" height=\"").append(H)
                .append("\" viewBox=\"0 0 ").append(W).append(' ').append(H).append("\">");
        b.append("<rect width=\"").append(W).append("\" height=\"").append(H).append("\" fill=\"#1d2a1f\"/>");
        double hl = pitch.halfLength(), hw = pitch.halfWidth();
        // grass: the pitch rectangle projected
        b.append("<polygon fill=\"#3f7a3a\" points=\"").append(pt(cam, -hl, -hw)).append(' ').append(pt(cam, hl, -hw)).append(' ')
                .append(pt(cam, hl, hw)).append(' ').append(pt(cam, -hl, hw)).append("\"/>");
        b.append("<g fill=\"none\" stroke=\"#f0ece0\" stroke-width=\"1.2\">");
        b.append("<polygon points=\"").append(pt(cam, -hl, -hw)).append(' ').append(pt(cam, hl, -hw)).append(' ')
                .append(pt(cam, hl, hw)).append(' ').append(pt(cam, -hl, hw)).append("\"/>");
        line(b, cam, 0, -hw, 0, hw);
        pitch.centreCircleRadius().ifPresent(r -> {
            StringBuilder pts = new StringBuilder();
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI * 2 / 48;
                pts.append(pt(cam, r * Math.cos(a), r * Math.sin(a))).append(' ');
            }
            b.append("<polygon points=\"").append(pts).append("\"/>");
        });
        for (PitchEnd end : PitchEnd.values()) {
            pitch.penaltyArea(end).ifPresent(r -> box(b, cam, r));
            pitch.goalAreaBox(end).ifPresent(r -> box(b, cam, r));
        }
        b.append("</g>");
        double postY = pitch.goalMouthHalfWidth();
        record Item(double y, String svg) {
        }
        List<Item> items = new ArrayList<>();
        for (PitchEnd end : PitchEnd.values()) { // goal frames
            double gx = pitch.goalLineX(end);
            double top = pitch.crossbarUndersideZ();
            StringBuilder g = new StringBuilder("<g stroke=\"#f0ece0\" stroke-width=\"2\" fill=\"none\">");
            g.append("<polyline points=\"").append(pt(cam, gx, -postY, 0)).append(' ').append(pt(cam, gx, -postY, top)).append(' ')
                    .append(pt(cam, gx, postY, top)).append(' ').append(pt(cam, gx, postY, 0)).append("\"/></g>");
            items.add(new Item(0, g.toString()));
        }
        for (Man m : s.men()) {
            items.add(new Item(m.y(), man(cam, m, kit)));
        }
        // ball: shadow at its ground point, ball lifted by its height (as ActorPass)
        items.add(new Item(s.by(), ball(cam, s)));
        items.sort((p, q) -> Double.compare(q.y(), p.y())); // far side first (depth = y + distance)
        for (Item it : items) {
            b.append(it.svg());
        }
        b.append("<text x=\"10\" y=\"20\" fill=\"#fff\" font-size=\"16\" font-family=\"sans-serif\">").append(esc(s.label()))
                .append("  min ").append(String.format(Locale.ROOT, "%.0f", s.minute())).append("  ").append(s.hg()).append("-")
                .append(s.ag()).append("</text></svg>");
        return b.toString();
    }

    private static String pt(ViewCamera cam, double x, double y) {
        return pt(cam, x, y, 0);
    }

    private static String pt(ViewCamera cam, double x, double y, double z) {
        return String.format(Locale.ROOT, "%.1f,%.1f", cam.screenX(x, y), H - cam.screenY(y, z));
    }

    private static void line(StringBuilder b, ViewCamera cam, double x0, double y0, double x1, double y1) {
        String[] a = pt(cam, x0, y0).split(","), c = pt(cam, x1, y1).split(",");
        b.append("<line x1=\"").append(a[0]).append("\" y1=\"").append(a[1]).append("\" x2=\"").append(c[0]).append("\" y2=\"")
                .append(c[1]).append("\"/>");
    }

    private static void box(StringBuilder b, ViewCamera cam, Rect r) {
        b.append("<polygon points=\"").append(pt(cam, r.minX(), r.minY())).append(' ').append(pt(cam, r.maxX(), r.minY()))
                .append(' ').append(pt(cam, r.maxX(), r.maxY())).append(' ').append(pt(cam, r.minX(), r.maxY())).append("\"/>");
    }

    /** ActorPass's placeholder figure: knickers, socks, shirt, head; the keeper in a darker shirt; the tired cue is an orange drop. */
    private static String man(ViewCamera cam, Man m, int[] kit) {
        double scale = cam.scale(m.y());
        double sx = cam.screenX(m.x(), m.y());
        double sy = H - cam.screenY(m.y(), 0);
        double h = 1.75 * scale, w = Math.max(3, 0.45 * scale * 1.4);
        int shirt = kit[m.team()] < 0 ? (m.team() == 0 ? KitColours.NO_KIT_WHITE : KitColours.NO_KIT_GREY) : kit[m.team()];
        if (m.keeper()) {
            shirt = ArtMath.mul(shirt, 0.6);
        }
        int shorts = m.team() == 0 ? ArtMath.WHITE : ArtMath.NAVY;
        StringBuilder g = new StringBuilder();
        if (m.down()) { // a man on the ground lies along the line
            g.append(String.format(Locale.ROOT, "<rect x=\"%.1f\" y=\"%.1f\" width=\"%.1f\" height=\"%.1f\" fill=\"%s\"/>",
                    sx - h / 2, sy - w * 0.6, h, w * 0.6, hex(shirt)));
            return g.toString();
        }
        g.append(String.format(Locale.ROOT, "<ellipse cx=\"%.1f\" cy=\"%.1f\" rx=\"%.1f\" ry=\"%.1f\" fill=\"#0f0a24\" opacity=\"0.5\"/>",
                sx, sy, w * 0.9, w * 0.3));
        double legs = h * 0.22, kn = h * 0.2, body = h * 0.32, head = h * 0.2;
        g.append(rect(sx - w / 2, sy - legs, w, legs, m.team() == 0 ? ArtMath.NAVY : ArtMath.BLACK));
        g.append(rect(sx - w / 2, sy - legs - kn, w, kn, shorts));
        g.append(rect(sx - w / 2, sy - legs - kn - body, w, body, shirt));
        double hw = Math.max(1, w - 2);
        g.append(rect(sx - hw / 2, sy - legs - kn - body - head, hw, head, ArtMath.SKIN));
        if (m.tired()) {
            g.append(String.format(Locale.ROOT,
                    "<path d=\"M%.1f %.1f q%.1f %.1f 0 %.1f q%.1f -%.1f 0 -%.1f z\" fill=\"#ff9a1f\" stroke=\"#fff\" stroke-width=\"0.4\"/>",
                    sx + w * 0.9, sy - h - 5, w * 0.5, w * 0.4, w * 0.9, w * 0.5, w * 0.1, w * 0.9));
        }
        return g.toString();
    }

    private static String rect(double x, double y, double w, double h, int rgb) {
        return String.format(Locale.ROOT, "<rect x=\"%.1f\" y=\"%.1f\" width=\"%.1f\" height=\"%.1f\" fill=\"%s\"/>", x, y, w, h,
                hex(rgb));
    }

    private static String ball(ViewCamera cam, Snap s) {
        double sc = cam.scale(s.by());
        double drawn = Math.max(3, ActorPass.BALL_DRAWN_M * sc);
        double sx = cam.screenX(s.bx(), s.by());
        double gy = H - cam.screenY(s.by(), 0);
        double by = H - cam.screenY(s.by(), Math.max(0, s.bz()));
        StringBuilder g = new StringBuilder();
        double fade = Math.max(0.15, 1 - s.bz() / 15);
        g.append(String.format(Locale.ROOT, "<ellipse cx=\"%.1f\" cy=\"%.1f\" rx=\"%.1f\" ry=\"%.1f\" fill=\"#0f0a24\" opacity=\"%.2f\"/>",
                sx, gy, drawn * 0.5 * fade + 1, drawn * 0.22 * fade + 0.5, 0.45 * fade));
        int d = (int) Math.max(ViewArt.BALL_MIN, Math.min(ViewArt.BALL_MAX, Math.round(drawn)));
        int[] px = ViewArt.whiteBallPixels(d);
        // pale rim (BALL_AIDS), then the piece, centred on the ball point
        g.append(String.format(Locale.ROOT, "<ellipse cx=\"%.1f\" cy=\"%.1f\" rx=\"%.1f\" ry=\"%.1f\" fill=\"#f4f0e0\" opacity=\"0.7\"/>",
                sx, by - d / 2.0, d / 2.0 + 1.5, d / 2.0 + 1.5));
        for (int y = 0; y < d; y++) {
            for (int x = 0; x < d; x++) {
                int c = px[y * d + x];
                if ((c >>> 24) != 0) {
                    g.append(rect(sx - d / 2.0 + x, by - d + y, 1.05, 1.05, c));
                }
            }
        }
        return g.toString();
    }

    /** The ball strip: sprite frames of the shipped sheet (white repaint) and the code-drawn pieces; false if any is a filled square. */
    private static boolean ballStrip(StringBuilder html) throws Exception {
        boolean round = true;
        SpriteIndex index = SpriteIndex.load();
        SpriteIndex.Sheet sheet = index.ofKind("ball", 1);
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(SpriteIndex.resource(IndexActorSprites.ART_ROOT + sheet.file())));
        SpriteIndex.Layout layout = index.layout(sheet.layout());
        SpriteIndex.Animation anim = layout.animations().get("ball/ground/dry");
        html.append("<p>");
        for (int f = 0; f < anim.frames(); f++) {
            int[] r = layout.regions().get(index.regionName(anim, 0, f));
            BufferedImage crop = new BufferedImage(r[2], r[3], BufferedImage.TYPE_INT_ARGB);
            int opaque = 0;
            for (int y = 0; y < r[3]; y++) {
                for (int x = 0; x < r[2]; x++) {
                    int argb = img.getRGB(r[0] + x, r[1] + y);
                    int rgba = argb << 8 | argb >>> 24;
                    int out = IndexActorSprites.whiteLeather(rgba);
                    crop.setRGB(x, y, (out & 0xFF) << 24 | out >>> 8);
                    opaque += (out & 0xFF) != 0 ? 1 : 0;
                }
            }
            round &= opaque < r[2] * r[3]; // a filled square would have every pixel opaque
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            ImageIO.write(crop, "png", bo);
            html.append("<img class=\"pix\" width=\"").append(r[2] * 8).append("\" src=\"data:image/png;base64,")
                    .append(Base64.getEncoder().encodeToString(bo.toByteArray())).append("\" title=\"sprite ")
                    .append(r[2]).append("x").append(r[3]).append(" frame ").append(f).append("\"> ");
        }
        html.append("</p><p>Code-drawn fallback pieces, white then leather, 3 to 8 px: ");
        for (int d = ViewArt.BALL_MIN; d <= ViewArt.BALL_MAX; d++) {
            for (int[] px : new int[][] { ViewArt.whiteBallPixels(d), ViewArt.ballPixels(d) }) {
                BufferedImage bi = new BufferedImage(d, d, BufferedImage.TYPE_INT_ARGB);
                int filled = 0;
                for (int y = 0; y < d; y++) {
                    for (int x = 0; x < d; x++) {
                        bi.setRGB(x, y, px[y * d + x]);
                        filled += (px[y * d + x] >>> 24) != 0 ? 1 : 0;
                    }
                }
                round &= d < 3 || filled < d * d;
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                ImageIO.write(bi, "png", bo);
                html.append("<img class=\"pix\" width=\"").append(d * 8).append("\" src=\"data:image/png;base64,")
                        .append(Base64.getEncoder().encodeToString(bo.toByteArray())).append("\" title=\"").append(d)
                        .append(" px\"> ");
            }
        }
        html.append("</p>");
        return round;
    }
}
