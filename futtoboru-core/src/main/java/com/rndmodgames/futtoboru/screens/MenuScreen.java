package com.rndmodgames.futtoboru.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.components.QuitGameButton;
import com.rndmodgames.components.SettingsButton;
import com.rndmodgames.components.SocialNetworkLinksComponent;
import com.rndmodgames.futtoboru.dialogs.LoadGameDialog;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.match.engine.MatchEngineVersion;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.system.CrashReport;
import com.rndmodgames.futtoboru.system.LogFile;
import com.rndmodgames.futtoboru.system.Log;

public class MenuScreen implements Screen {

	Game game;
	Stage stage;
	SpriteBatch batch;
	Texture img;
	
	/**
	 * Load Game Dialog
	 */
	LoadGameDialog loadGameDialog = null;
	
	/**
	 * Main Menu Screen
	 * 
	 * 		- This will be the first Screen Loaded
	 * 
	 * @param parent
	 */
	public MenuScreen(Game parent) {
		
		this.game = parent;
		
		stage = new Stage(UiScale.newViewport());

		final VisTable mainTable = new VisTable(true);
        // root of UiScale.addOverflowScroll below: scrolls when it does not fit (200%)
		
		final VisTable table = new VisTable();
		
		/**
		 * New Game: 
		 * 	- New Game Screen
		 */
		final VisTextButton newGameButton = new VisTextButton(LanguageModLoader.getValue("new_game"));
		
		newGameButton.addCaptureListener(new InputListener() {
			
		    @Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				return true;
			}

			@Override
			public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
				
			    if (newGameButton.isPressed()) {

					// P2-10: fresh database objects, not the ones a game played or loaded before changed
					((Futtoboru)game).prepareNewGame();
					((Futtoboru)game).changeScreen(Futtoboru.NEW_GAME_SCREEN);
				}
			}
		});
		
		/**
		 * Load Game:
		 * 	- Load Game Screen
		 */
		final VisTextButton loadGameButton = new VisTextButton(LanguageModLoader.getValue("load_game"));
		
		loadGameButton.addCaptureListener(new InputListener() {
			
		    @Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				return true;
			}

			@Override
			public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
				
			    if (loadGameButton.isPressed()) {
					
			        if (loadGameDialog == null) {
			            
			            loadGameDialog = new LoadGameDialog(game);
			            
			        }
			        
			        loadGameDialog.show(stage);
				}
			}
		});
		
		/**
		 * Settings Button
		 */
		final VisTextButton settingsButton = new SettingsButton(game);
		
		/**
		 * Match Engine Debug Button
		 * Development/Testing screen for match engine
		 */
		final VisTextButton matchEngineDebugButton = new VisTextButton(LanguageModLoader.getValue("menu_match_engine_debug"));
		
		matchEngineDebugButton.addCaptureListener(new InputListener() {
			
		    @Override
			public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
				return true;
			}

			@Override
			public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
				
			    if (matchEngineDebugButton.isPressed()) {
					((Futtoboru)game).changeScreen(Futtoboru.MATCH_ENGINE_DEBUG_SCREEN);
				}
			}
		});

		/**
		 * Exit Button
		 */
		final VisTextButton exitButton = new QuitGameButton(game);
		
		// 
		table.row();
		table.add(newGameButton).fill();
		
		//
		table.row();
		table.add(loadGameButton).fill();
		
		//
		table.row();
		table.add(settingsButton).fill();
		
		// dev tool only (U-04a): -Dfuttoboru.dev=true, set by the run-game-debug scripts
		if (Futtoboru.isDevMode()) {
			table.row();
			table.add(matchEngineDebugButton).fill();
		}
		
		//
		table.row();
		table.add(exitButton).fill();
		
		/**
         * Patreon Link / Clickable Label
         * 
         * TODO: i18n
         */
//        
		
        // L-01: a crash file from an earlier session is announced once
        java.io.File crashFolder = LogFile.folder();
        java.io.File crash = CrashReport.pending(crashFolder);
        if (crash != null) {
            VisLabel crashLabel = new VisLabel(LanguageModLoader.getValue("last_session_crashed").replace("{0}", crash.getAbsolutePath()));
            crashLabel.setColor(UiTheme.color("text.secondary"));
            mainTable.add(crashLabel).padTop(UiTheme.space("sm"));
            mainTable.row();
            CrashReport.markSeen(crashFolder, crash);
        }

        mainTable.add(table).grow();
        
        // Bottom row: Match Engine Build Info on left, Social links (Patreon) on right
        mainTable.row();
        VisTable bottomRow = new VisTable();
        bottomRow.setFillParent(false);
        
        // Match Engine Build Info (bottom left) - aligned to bottom of cell
        VisLabel buildInfoLabel = new VisLabel(MatchEngineVersion.getBuildInfoString());
        buildInfoLabel.setColor(UiTheme.color("text.secondary")); // Gray color for less prominence
        bottomRow.add(buildInfoLabel).left().bottom().padLeft(UiTheme.space("sm")).padBottom(UiTheme.space("sm"));
        
        bottomRow.add().expandX(); // Spacer to push social links to the right
        
        // Social links (Patreon, etc.) - bottom right
        bottomRow.add(new SocialNetworkLinksComponent()).right().top().pad(UiTheme.space("sm"));
        
        mainTable.add(bottomRow).growX().fillX().padBottom(UiTheme.space("sm"));
        
        //
        UiScale.addOverflowScroll(stage, mainTable);
	}
	
	@Override
	public void show() {
		
		// Add input capabilities
		Gdx.input.setInputProcessor(stage);
	}

	@Override
	public void render(float delta) {
		
		// Clear blit
		UiTheme.clearScreen();
        
        // Draw
        stage.act();
        stage.draw();   
	}

	@Override
	public void resize(int width, int height) {
	    
		// Update viewport on resize to keep event coordinate for buttons/widgets
		UiScale.updateStageViewport(stage, width, height);
	}

	@Override
	public void pause() {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void resume() {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void hide() {
        
	    Log.info(Log.UI_MENU, "HIDE WAS CALLED ON MENU SCREEN - DISPOSE");
	    
        // Hide will be called after switching to a separate screen
        dispose();
	}

	@Override
	public void dispose() {

		stage.dispose();
	}
}