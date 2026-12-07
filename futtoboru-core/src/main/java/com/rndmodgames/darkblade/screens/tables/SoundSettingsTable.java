package com.rndmodgames.darkblade.screens.tables;

import com.badlogic.gdx.Game;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSlider;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * SoundSettingsTable v1
 * 
 * @author Geomancer86
 */
public class SoundSettingsTable extends VisTable {

	public static final float DEFAULT_MASTER_SOUND = com.rndmodgames.futtoboru.audio.AudioSettings.DEFAULT_MASTER; // SND-02: 70
		
	public SoundSettingsTable(Game game) {

		VisLabel soundSettingsLabel = new WrapLabel(LanguageModLoader.getValue("sound_settings"));
		VisLabel masterSoundLabel = new WrapLabel(LanguageModLoader.getValue("master_sound"));
		VisLabel masterSoundValueLabel = new WrapLabel(DEFAULT_MASTER_SOUND + "%");
		masterSoundValueLabel.setAlignment(Align.right);
		
		VisLabel musicSoundLabel = new WrapLabel(LanguageModLoader.getValue("music_sound"));
		VisLabel effectsSoundLabel = new WrapLabel(LanguageModLoader.getValue("effects_sound"));
		VisLabel uiSoundLabel = new WrapLabel(LanguageModLoader.getValue("ui_sound"));

		/**
		 * Master Sound Slider
		 * 
		 * float min, float max, float stepSize, boolean vertical
		 */
		VisSlider masterSoundSlider = new VisSlider(0, 100, 1, false);
		
		masterSoundSlider.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				
				masterSoundValueLabel.setText(masterSoundSlider.getValue() + "%");
				
				/**
				 * SAVE MASTER SOUND SETTING
				 */
//				((DarkBlade) game).updateMasterSoundLevel(masterSoundSlider.getValue());
			}
		});
		
		// SET DEFAULT MASTER SOUND VALUE
//		masterSoundSlider.setValue(DarkBlade.MASTER_VOLUME);
		masterSoundValueLabel.setText(masterSoundSlider.getValue() + "%");
		
		row();
		
		add(soundSettingsLabel).pad(UiTheme.space("xs")).colspan(2).expandX().align(Align.center);
		
		row();
		add(masterSoundLabel).pad(UiTheme.space("xs")).fill().align(Align.center);
		add(masterSoundValueLabel).pad(UiTheme.space("xs")).fill().align(Align.center);
		
		row();
		add(masterSoundSlider).pad(UiTheme.space("xs")).colspan(2).fill();
		
		row();
		add(musicSoundLabel);
		
		row();
		add(effectsSoundLabel);
		
		row();
		add(uiSoundLabel);
	}
}