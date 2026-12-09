package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.OfficialComponent;

/**
 * LABELS band, after the actors and the dusk grade (C-14): the ball carrier's surname as a small pixel label above him, and, for the man under
 * the pointer ({@link ViewFrame#setPointer}), his name and position. Names come from {@link ViewFrame#names()}; with
 * none set (headless, the debug viewer) the pass does nothing. Reads interpolated positions and the body's team and
 * slot, writes nothing in the simulation. {@link #carrierLabel()} and {@link #hoverLabel()} expose the choice.
 * ECS-REF-NAMES: the officials are named the same way (every man in {@link Mode#ALL}, the one under the pointer in
 * every mode), an umpire's label edged in his club's colour, the referee's in a neutral grey
 * ({@link #officialLabel(int)}).
 */
public final class LabelPass extends EntitySystem implements DrawPass {

    /**
     * MD-02b: which surnames show, switched with a key on the watch screen and remembered in the game options: the
     * ball carrier (default), every man, or none (the man under the pointer is named in every mode).
     */
    public enum Mode {
        BALL, ALL, OFF;

        /** the next mode in the key's cycle */
        public Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        /** a saved mode ("BALL", "ALL", "OFF"), BALL when null or unknown */
        public static Mode parse(String saved) {
            if (saved != null) {
                for (Mode m : values()) {
                    if (m.name().equalsIgnoreCase(saved.trim())) {
                        return m;
                    }
                }
            }
            return BALL;
        }
    }

    private static final double PERSON_HEIGHT_M = 1.75;
    private static final double HIT_HALF_WIDTH_M = 0.7;
    private static final int INK = 0x1A1612;
    private static final int PAPER = 0xF2ECDC;
    private static final int GAP = 3;
    /** the ball's drawn size, metres (as {@code ActorPass}) */
    private static final double BALL_DRAWN_M = 0.6;
    /** ECS-REF-NAMES: the referee's label edge, neutral */
    private static final int REFEREE_EDGE = 0x5A5048;

    private final ViewFrame view;
    private final InterpolationPass interpolation;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<BodyComponent> bodies = ComponentMapper.getFor(BodyComponent.class);
    private double[] wx = new double[32];
    private double[] wy = new double[32];
    private double[] sx = new double[32];
    private double[] sy = new double[32];
    private double[] halfW = new double[32];
    private double[] high = new double[32];
    private int[] teams = new int[32];
    private int[] slots = new int[32];
    /** ECS-REF-NAMES: -1 for a player, else the official order (0 referee, 1 home umpire, 2 away umpire) */
    private int[] officialOf = new int[32];
    private final ComponentMapper<OfficialComponent> officials = ComponentMapper.getFor(OfficialComponent.class);
    private final String[] officialLabels = new String[3];
    private int players;
    private int count;
    private String carrierLabel;
    private String hoverLabel;
    private int carrier = -1;
    private int hover = -1;
    /** B-19 V5: the speech lines of the last frame. */
    private final int[] speechAges = new int[SpeechLines.MAX];
    private final String[] speechText = new String[SpeechLines.MAX];
    private int speechCount;
    private String darkCaption;

    public LabelPass(ViewFrame view, InterpolationPass interpolation) {
        super(SystemPriority.DRAW_LABELS);
        this.view = view;
        this.interpolation = interpolation;
    }

    @Override
    public void draw(FrameContext frame) {
        carrierLabel = null;
        hoverLabel = null;
        carrier = -1;
        hover = -1;
        ballOutline();
        drawCaption();
        drawDarknessCaption();
        Arrays.fill(officialLabels, null);
        ActorLabels.Names names = view.names();
        if (names == null) {
            return;
        }
        collect();
        ViewTransform ball = ball();
        if (ball != null) {
            carrier = ActorLabels.carrier(wx, wy, players, ball.x, ball.y, ball.z);
        }
        speech(frame, ball); // B-19 V5
        hover = ActorLabels.hover(sx, sy, halfW, high, count, view.pointerX(), view.pointerY());
        if (carrier >= 0 && view.labelMode() != Mode.OFF) {
            carrierLabel = ActorLabels.text(names, teams[carrier], slots[carrier], false);
        }
        if (hover >= 0) {
            hoverLabel = text(names, hover, true);
        }
        for (int i = players; i < count; i++) {
            officialLabels[officialOf[i]] = ActorLabels.officialText(names, officialOf[i], false);
        }
        Mode mode = view.labelMode();
        boolean all = mode == Mode.ALL && count > 0;
        if (!view.draws() || (carrierLabel == null && hoverLabel == null && !all)) {
            return;
        }
        Batch batch = view.batch();
        TextureRegion white = view.art().white();
        batch.begin();
        if (all) {
            for (int i = 0; i < count; i++) {
                if (i != hover && i != carrier) {
                    String text = text(names, i, false);
                    if (text != null) {
                        label(batch, white, i, text);
                    }
                }
            }
        }
        if (carrierLabel != null && carrier != hover) {
            label(batch, white, carrier, carrierLabel);
        }
        if (hoverLabel != null) {
            label(batch, white, hover, hoverLabel);
        }
        ViewColors.white(batch);
        batch.end();
    }

    /**
     * B-19 V5: the speech lines: what was said in the last moment, beside the speaker in ink with a paper edge, no
     * bubble; at most {@link SpeechLines#MAX}, nearest the ball (the camera follows it) first; broken when heard
     * confused, faint when nobody heard. Words from {@link ViewFrame#voiceWords()}; none when it is not set.
     */
    private void speech(FrameContext frame, ViewTransform ball) {
        speechCount = 0;
        com.rndmodgames.futtoboru.match.ecs.voice.VoiceSystem voices = view.voices();
        java.util.function.UnaryOperator<String> words = view.voiceWords();
        if (voices == null || words == null || ball == null) {
            return;
        }
        com.rndmodgames.futtoboru.match.ecs.voice.MatchVoiceLog log = voices.log();
        double hz = 1.0 / Math.max(1e-9, view.tickSeconds());
        double now = frame.tick() + frame.alpha();
        int n = SpeechLines.visible(log, now, hz, ball.x, ball.y, speechAges);
        if (n == 0) {
            return;
        }
        Batch batch = view.batch();
        TextureRegion white = view.draws() ? view.art().white() : null;
        ViewCamera cam = view.viewCamera();
        if (view.draws()) {
            batch.begin();
        }
        for (int k = 0; k < n; k++) {
            int age = speechAges[k];
            String text = SpeechLines.words(words, log.kind(age), log.tick(age), log.team(age), log.slot(age),
                    log.band(age));
            if (text == null) {
                continue;
            }
            speechText[speechCount++] = text;
            if (!view.draws()) {
                continue;
            }
            int who = speaker(log.team(age), log.slot(age));
            double x = who >= 0 ? sx[who] + halfW[who] + GAP : cam.screenX(log.x(age), log.y(age));
            double y = who >= 0 ? sy[who] + high[who] * 0.7 : cam.screenY(log.y(age), 1.5);
            float a = SpeechLines.alpha(now - log.tick(age), hz, log.band(age));
            float px = Math.round(x);
            float py = Math.round(y);
            ViewColors.set(batch, PAPER, 0.7f * a);
            PixelFont.draw(batch, white, "\"" + text + "\"", px + 1, py - 1);
            ViewColors.set(batch, INK, a);
            PixelFont.draw(batch, white, "\"" + text + "\"", px, py);
        }
        if (view.draws()) {
            ViewColors.white(batch);
            batch.end();
        }
    }

    /**
     * VIEW-DARKCUE: the one-time "The light is going" line, centred high on the view, words from the bundle through
     * {@link ViewFrame#voiceWords()} (none set: nothing).
     */
    private void drawDarknessCaption() {
        darkCaption = null;
        java.util.function.UnaryOperator<String> words = view.voiceWords();
        DarknessCue cue = view.darknessCue();
        if (words == null || cue == null) {
            return;
        }
        boolean stop = view.darkStop() && view.fullTime();
        float a = stop ? DarknessCue.stopAlpha(view.sinceWhistle()) : cue.captionAlpha(view.viewSeconds());
        if (a <= 0f) {
            return;
        }
        String text = words.apply(stop ? view.stopCaptionKey() : DarknessCue.CAPTION_KEY); // ENG-FOGSTOP: or fog
        if (text == null) {
            return;
        }
        darkCaption = text;
        if (!view.draws()) {
            return;
        }
        Batch batch = view.batch();
        TextureRegion white = view.art().white();
        float w = PixelFont.width(text);
        float x = Math.round((view.viewCamera().viewWidth() - w) / 2.0);
        float y = Math.round(view.viewCamera().viewHeight() * 0.86);
        batch.begin();
        ViewColors.set(batch, INK, 0.6f * a);
        batch.draw(white, x - 3, y - 3, w + 6, PixelFont.GLYPH_H + 6);
        ViewColors.set(batch, PAPER, a);
        PixelFont.draw(batch, white, text, x, y);
        ViewColors.white(batch);
        batch.end();
    }

    /** VIEW-DARKCUE: the caption shown in the last frame, or null (headless tests). */
    public String darknessCaption() {
        return darkCaption;
    }

    /** The collected entry of side {@code team}'s man of original slot {@code slot}, -1 when not on screen. */
    private int speaker(int team, int slot) {
        for (int i = 0; i < players; i++) {
            if (teams[i] == team && slots[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    /** B-19 V5: the speech lines of the last frame (headless tests), newest-nearest first. */
    public String speechLine(int k) {
        return k < 0 || k >= speechCount ? null : speechText[k];
    }

    /** B-19 V5: how many speech lines the last frame showed. */
    public int speechCount() {
        return speechCount;
    }

    private String captionText;

    /** VIEW-SUBS: the caption of the substitution on screen in the last frame ("Substitution: Smith on for Jones"), or null. */
    public String substitutionCaption() {
        return captionText;
    }

    /** VIEW-SUBS: writes the caption of a change at a dead ball, in ink on a paper strip, near the foot of the view. */
    private void drawCaption() {
        captionText = null;
        if (view.replaying()) {
            return;
        }
        double now = view.viewSeconds();
        String text = view.subs().caption(now, view.voiceWords());
        if (text == null) {
            return;
        }
        captionText = text;
        if (!view.draws()) {
            return;
        }
        float a = view.subs().captionAlpha(now);
        ViewCamera cam = view.viewCamera();
        Batch batch = view.batch();
        TextureRegion white = view.art().white();
        String shown = PixelFont.normalise(text);
        int w = PixelFont.width(shown);
        float x = Math.round(cam.orthoWidth() / 2 - w / 2.0);
        float y = Math.round(cam.orthoHeight() * CAPTION_AT);
        batch.begin();
        ViewColors.set(batch, PAPER, 0.85f * a);
        batch.draw(white, x - 4, y - 3, w + 8, 12);
        ViewColors.set(batch, INK, a);
        PixelFont.draw(batch, white, shown, x, y);
        ViewColors.white(batch);
        batch.end();
    }

    /** Share of the view's height the substitution caption stands at. placeholder (D30) */
    static final double CAPTION_AT = 0.16;

    /**
     * C-14: a 1 px dark outline round the ball, drawn after the dusk grade with the labels, so the ball keeps its edge
     * in the evening light.
     */
    private void ballOutline() {
        if (!view.draws()) {
            return;
        }
        ViewTransform ball = ball();
        if (ball == null) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        int size = Math.max(3, (int) Math.round(BALL_DRAWN_M * cam.scale(ball.y)));
        float x = Math.round(cam.screenX(ball.x, ball.y) - size / 2.0) - 1;
        float y = Math.round(cam.screenY(ball.y, Math.max(0, ball.z))) - 1;
        float w = size + 2;
        Batch batch = view.batch();
        TextureRegion white = view.art().white();
        batch.begin();
        ViewColors.set(batch, INK, 0.6f);
        batch.draw(white, x, y, w, 1);
        batch.draw(white, x, y + w - 1, w, 1);
        batch.draw(white, x, y + 1, 1, w - 2);
        batch.draw(white, x + w - 1, y + 1, 1, w - 2);
        ViewColors.white(batch);
        batch.end();
    }

    /** the words over entry {@code i}: a player's, or an official's */
    private String text(ActorLabels.Names names, int i, boolean hovered) {
        return officialOf[i] >= 0 ? ActorLabels.officialText(names, officialOf[i], hovered)
                : ActorLabels.text(names, teams[i], slots[i], hovered);
    }

    private void label(Batch batch, TextureRegion white, int i, String text) {
        double w = PixelFont.width(text);
        float x = Math.round(sx[i] - w / 2);
        float y = Math.round(sy[i] + high[i]) + GAP;
        // MD-02b: the side's colour as an edge round the ink box, so the label tells the side too (ECS-REF-NAMES: an
        // umpire's edge is his club's colour, the referee's neutral)
        ViewColors.set(batch, officialOf[i] == 0 ? REFEREE_EDGE : view.sideColour(teams[i]), 1f);
        batch.draw(white, x - 3, y - 3, (float) w + 6, PixelFont.GLYPH_H + 6);
        ViewColors.set(batch, INK, 0.85f);
        batch.draw(white, x - 2, y - 2, (float) w + 4, PixelFont.GLYPH_H + 4);
        ViewColors.set(batch, PAPER, 1f);
        PixelFont.draw(batch, white, text, x, y);
    }

    /** the players first ({@link #players} of them, the only ones who carry the ball), then the officials */
    private void collect() {
        count = 0;
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            BodyComponent body = bodies.get(t.entity);
            if (id == null || body == null || id.role == SpawnRole.OFFICIAL || id.role == SpawnRole.BALL
                    || id.role == SpawnRole.CROWD_SECTION) {
                continue;
            }
            add(t, body.team.ordinal(), body.slot, -1);
        }
        players = count;
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            OfficialComponent o = officials.get(t.entity);
            if (o != null) {
                add(t, Math.max(0, o.club), -1, ActorLabels.officialIndex(o.isReferee(), o.club));
            }
        }
    }

    private void add(ViewTransform t, int team, int slot, int official) {
        if (count == wx.length) {
            int n = count * 2;
            wx = Arrays.copyOf(wx, n);
            wy = Arrays.copyOf(wy, n);
            sx = Arrays.copyOf(sx, n);
            sy = Arrays.copyOf(sy, n);
            halfW = Arrays.copyOf(halfW, n);
            high = Arrays.copyOf(high, n);
            teams = Arrays.copyOf(teams, n);
            slots = Arrays.copyOf(slots, n);
            officialOf = Arrays.copyOf(officialOf, n);
        }
        ViewCamera cam = view.viewCamera();
        double scale = cam.scale(t.y);
        wx[count] = t.x;
        wy[count] = t.y;
        sx[count] = cam.screenX(t.x, t.y);
        sy[count] = cam.screenY(t.y, 0);
        halfW[count] = HIT_HALF_WIDTH_M * scale;
        high[count] = PERSON_HEIGHT_M * scale;
        teams[count] = team;
        slots[count] = slot;
        officialOf[count] = official;
        count++;
    }

    private ViewTransform ball() {
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id != null && id.role == SpawnRole.BALL) {
                return t;
            }
        }
        return null;
    }

    /** The carrier's label in the last frame, or null. */
    public String carrierLabel() {
        return carrierLabel;
    }

    /** The label of the man under the pointer in the last frame, or null. */
    public String hoverLabel() {
        return hoverLabel;
    }

    /**
     * ECS-REF-NAMES: the label of an official (0 referee, 1 home umpire, 2 away umpire) in the last frame, the words
     * {@link Mode#ALL} writes over him; null when he is not on the pitch or has no name.
     */
    public String officialLabel(int official) {
        return official < 0 || official >= officialLabels.length ? null : officialLabels[official];
    }
}
