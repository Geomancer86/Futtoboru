package com.rndmodgames.futtoboru.screens;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.match.ecs.view.ArtMath;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CRAM-AUDIO-TEST: the Sound test in Settings, Match tab. Auditioning only: one button per candidate sample plays it and
 * runs the matching mini animation in a small pitch-green window drawn like the match viewer (same palette). Nothing
 * here switches match audio on. A sample is {@code audio/candidates/<id>.ogg} or {@code .wav}; without the file the
 * button is disabled with a "no sample" hint. Without {@code Gdx.audio} (headless, tests) pressing only runs the animation.
 */
public final class SoundTestPanel extends Table {

    /** the candidate ids with the animation each one drives; the README in the folder lists the same ids */
    public enum Cue {
        WHISTLE("whistle", "sound_cue_whistle", Anim.KICKOFF), FINAL_WHISTLE("final_whistle", "sound_cue_final_whistle", Anim.KICKOFF),
        CROWD_MURMUR("crowd_murmur", "sound_cue_crowd_murmur", Anim.MURMUR), GOAL_ROAR("goal_roar", "sound_cue_goal_roar", Anim.GOAL),
        CROWD_GROAN("crowd_groan", "sound_cue_crowd_groan", Anim.GROAN), BALL_KICK("ball_kick", "sound_cue_ball_kick", Anim.KICK);

        public final String id;
        final String labelKey;
        final Anim anim;

        Cue(String id, String labelKey, Anim anim) {
            this.id = id;
            this.labelKey = labelKey;
            this.anim = anim;
        }
    }

    enum Anim {
        KICKOFF, MURMUR, GOAL, GROAN, KICK
    }

    static final String DIR = "audio/candidates/";
    private static final String[] EXTENSIONS = { ".ogg", ".wav" };

    private static final int COLUMNS = 3;
    private final Preview preview = new Preview();
    private final List<Sound> loaded = new ArrayList<>();
    private final List<VisTextButton> buttons = new ArrayList<>();
    private final Label status;

    public SoundTestPanel(ShellSkin skin) {
        Label title = new WrapLabel(text("settings_sound_test"), skin.textStyle);
        add(title).left().colspan(COLUMNS).row();
        Label help = new WrapLabel(text("settings_sound_test_help"), skin.smallDimStyle);
        help.setWrap(true);
        add(help).width(UiTheme.size("settings.help.w")).left().colspan(COLUMNS)
                .padBottom(UiTheme.space("sm")).row();
        add(preview).size(UiTheme.size("soundtest.w"), UiTheme.size("soundtest.h")).left()
                .colspan(COLUMNS).padBottom(UiTheme.space("sm")).row();
        for (Cue cue : Cue.values()) {
            boolean has = sampleFile(cue) != null;
            VisTextButton button = new VisTextButton(
                    text(cue.labelKey) + (has ? "" : "\n" + text("settings_sound_no_sample")));
            button.setDisabled(!has);
            button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (!button.isDisabled()) {
                        play(cue);
                    }
                }
            });
            buttons.add(button);
            add(button).padRight(UiTheme.space("sm")).padBottom(UiTheme.space("sm")).left().fillX();
            if (buttons.size() % COLUMNS == 0) {
                row();
            }
        }
        status = new WrapLabel("", skin.smallDimStyle);
        add(status).left().colspan(COLUMNS).padTop(UiTheme.space("sm"));
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** the sample's classpath resource path, null when no .ogg / .wav of that id exists */
    static String sampleFile(Cue cue) {
        for (String ext : EXTENSIONS) {
            String path = DIR + cue.id + ext;
            if (SoundTestPanel.class.getClassLoader().getResource(path) != null) {
                return path;
            }
        }
        return null;
    }

    /** the buttons in {@link Cue} order (for tests) */
    public List<VisTextButton> buttons() {
        return buttons;
    }

    /** the animation of the cue that plays now, null when idle (for tests) */
    Anim running() {
        return preview.anim;
    }

    /** runs the cue's animation, and its sample when a sound device exists */
    void play(Cue cue) {
        preview.start(cue.anim);
        String path = sampleFile(cue);
        if (path == null || Gdx.audio == null || Gdx.files == null) {
            status.setText(text("settings_sound_silent"));
            return;
        }
        try {
            Sound sound = Gdx.audio.newSound(Gdx.files.internal(path));
            loaded.add(sound);
            sound.play(1f);
            status.setText(text(cue.labelKey));
        } catch (RuntimeException e) {
            status.setText(text("settings_sound_failed"));
        }
    }

    /** frees the loaded samples (the screen calls it when it goes) */
    public void disposeSounds() {
        for (Sound sound : loaded) {
            sound.dispose();
        }
        loaded.clear();
    }

    /** the little viewer: grass stripes, goal, a referee, four players, a ball, a crowd strip; 96 x 54 art pixels */
    private static final class Preview extends Actor {
        private static final int W = 96;
        private static final int H = 54;
        private static final float LENGTH = 2.4f;
        private Anim anim;
        private float time;
        private float clock;

        void start(Anim next) {
            anim = next;
            time = 0f;
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            clock += delta;
            if (anim != null) {
                time += delta;
                if (time > LENGTH) {
                    anim = null;
                }
            }
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            Drawable white = VisUI.getSkin().getDrawable("white");
            Color old = batch.getColor();
            float p = Math.min(getWidth() / W, getHeight() / H);
            float ox = getX();
            float oy = getY();
            // pitch stripes
            for (int i = 0; i < 6; i++) {
                rect(batch, white, ox, oy, p, 0, i * 16, 16, 40, i % 2 == 0 ? ArtMath.GRASS : ArtMath.GRASS_DK);
            }
            rect(batch, white, ox, oy, p, 0, 40, W, 1, ArtMath.LINE);
            // crowd strip on top, bobbing
            for (int i = 0; i < 24; i++) {
                float bob = 0f;
                int col = (i % 3 == 0) ? ArtMath.RED : (i % 3 == 1) ? ArtMath.CREAM : ArtMath.NAVY;
                if (anim == Anim.GOAL) {
                    bob = Math.abs((float) Math.sin(time * 9 + i)) * 3f;
                } else if (anim == Anim.MURMUR) {
                    bob = (float) Math.sin(time * 4 + i * 0.7f) * 1f + 1f;
                } else if (anim == Anim.GROAN) {
                    bob = -Math.min(time * 3f, 2f);
                }
                rect(batch, white, ox, oy, p, i * 4, 46 + bob, 3, 5, col);
                rect(batch, white, ox, oy, p, i * 4, 51 + bob, 3, 2, ArtMath.SKIN);
            }
            // goal at the right
            rect(batch, white, ox, oy, p, 88, 14, 1, 14, ArtMath.WHITE);
            rect(batch, white, ox, oy, p, 88, 28, 8, 1, ArtMath.WHITE);
            rect(batch, white, ox, oy, p, 88, 14, 8, 1, ArtMath.WHITE);
            // referee with the whistle arm
            float arm = anim == Anim.KICKOFF ? 6f : 2f;
            figure(batch, white, ox, oy, p, 46, 22, 0, ArtMath.BLACK);
            rect(batch, white, ox, oy, p, 49, 24 + (arm > 4 ? 3 : 0), 1, arm, ArtMath.SKIN);
            // players: celebrate on a goal, stand otherwise
            for (int i = 0; i < 4; i++) {
                float jump = anim == Anim.GOAL ? Math.abs((float) Math.sin(time * 8 + i)) * 5f : 0f;
                float slump = anim == Anim.GROAN ? -1f : 0f;
                figure(batch, white, ox, oy, p, 20 + i * 12, 10 + (i % 2) * 8, jump + slump,
                        i % 2 == 0 ? ArtMath.RED : ArtMath.BLUE);
            }
            // the ball: rolls into the goal on a goal / kick, rests on the centre spot otherwise
            float bx = 47;
            float by = 18;
            if (anim == Anim.GOAL || anim == Anim.KICK) {
                float t = Math.min(time / 0.8f, 1f);
                bx = 47 + t * 41;
                by = 18 + t * 4 + (float) Math.sin(t * Math.PI) * (anim == Anim.KICK ? 8 : 3);
            } else if (anim == null) {
                by = 18 + (float) Math.abs(Math.sin(clock * 2)) * 0.5f;
            }
            rect(batch, white, ox, oy, p, bx, by, 2, 2, ArtMath.CREAM);
            batch.setColor(old);
        }

        private static void figure(Batch batch, Drawable white, float ox, float oy, float p, float x, float y, float lift,
                int kit) {
            rect(batch, white, ox, oy, p, x, y + lift, 3, 4, kit);
            rect(batch, white, ox, oy, p, x, y + 4 + lift, 3, 2, ArtMath.SKIN);
            rect(batch, white, ox, oy, p, x, y + lift - 1, 1, 1, ArtMath.INK);
            rect(batch, white, ox, oy, p, x + 2, y + lift - 1, 1, 1, ArtMath.INK);
        }

        private static void rect(Batch batch, Drawable white, float ox, float oy, float p, float x, float y, float w,
                float h, int rgb) {
            batch.setColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1f);
            white.draw(batch, ox + x * p, oy + y * p, w * p, h * p);
        }
    }
}
