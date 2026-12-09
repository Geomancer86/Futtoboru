package com.rndmodgames.futtoboru.tables.widgets;

import java.time.format.DateTimeFormatter;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * Current Date And Time Widget v1
 * 
 *  - Current Date Label
 *  - Current Time Label
 *  
 *  - TODO: needs to be localized
 * 
 * @author Geomancer86
 */
public class CurrentDateAndTimeWidget extends VisTable {

    // keep track
    SaveGame saveGame;
    
    // Dynamic Components
    VisLabel dateValueLabel = new WrapLabel();
    VisLabel timeValueLabel = new WrapLabel();
    
    /**
     * TODO: date formats should be set on user settings and persisted
     */
    DateTimeFormatter dateFormatter = GameFormat.formatter(GameFormat.LONG); // U-12: the game language (U-20h: the long date in the top bar)
    DateTimeFormatter timeFormatter = GameFormat.formatter(GameFormat.TIME);
    
    //
    public CurrentDateAndTimeWidget(Game game) {
        
        // layout
        super(false);
        
        //
        this.saveGame = ((Futtoboru)(game)).getSession().getGame();
                
        /**
         * TODO: format should come from Settings page
         */
        updateDynamicComponents();
        
        // Date Value Label
        // PT-FIX-SQUASH: the top bar never asks for more than the window; UX-SWEEP: the club name and the facts give
        // way ("..."), the date is shown whole (it lost its year at 1280x720)
        dateValueLabel.setEllipsis(true);
        this.add(dateValueLabel).right();

        // U-20 polish: no time line. The game advances a day at a time (FuttoboruGameEngine.continueGame), so the
        // clock always read the start hour ("4:00 AM"); add timeValueLabel back here when the game has times of day.
    }

    /** U-20h: the date in the theme's heading font, the time small and dim under it */
    public void dress(com.rndmodgames.futtoboru.ui.shell.ShellSkin skin) {
        if (skin.isStock()) {
            return;
        }
        dateValueLabel.setStyle(skin.headingTextStyle);
        timeValueLabel.setStyle(skin.smallDimStyle);
    }
    
    //
    public void updateDynamicComponents() {
        
        //
        if (saveGame.getGameDate() != null) {
            
            // DatabaseLoader.formatter.format(availableSeasonsSelectBox.getSelected().getStartDate())
            dateValueLabel.setText(formatter().format(saveGame.getGameDate()));
            timeValueLabel.setText(timeFormatter.format(saveGame.getGameDate()));
        }
    }

    /** QOL2 after-tour: below this stage width the top bar shows "Thu, Feb 28, 1889", so the club name keeps its room */
    static final float SHORT_DATE_BELOW = 1600f;
    private final DateTimeFormatter weekdayFormatter = GameFormat.formatter(GameFormat.WEEKDAY);

    /** FIX-TOPBAR: the short form ("Oct 18"), set by the top bar when it is short of room after the Find box gave way */
    private boolean shortForm;
    private final DateTimeFormatter shortFormatter = GameFormat.formatter(GameFormat.SHORT);

    /** FIX-TOPBAR: the short date form on or off; the text follows at once */
    public void setShortForm(boolean shortForm) {
        if (this.shortForm == shortForm) {
            return;
        }
        this.shortForm = shortForm;
        if (saveGame != null && saveGame.getGameDate() != null) {
            dateValueLabel.setText(formatter().format(saveGame.getGameDate()));
        }
    }

    public boolean isShortForm() {
        return shortForm;
    }

    /** the date as shown now */
    public String shownText() {
        return dateValueLabel.getText().toString();
    }

    /** FIX-TOPBAR: how much narrower the widget is in the short form than in the form it would have without it */
    public float shortSaving() {
        if (saveGame == null || saveGame.getGameDate() == null) {
            return 0f;
        }
        boolean was = shortForm;
        shortForm = false;
        String longer = formatter().format(saveGame.getGameDate());
        shortForm = was;
        String shorter = shortFormatter.format(saveGame.getGameDate());
        return Math.max(0f, textWidth(longer) - textWidth(shorter));
    }

    private float textWidth(String text) {
        com.badlogic.gdx.graphics.g2d.BitmapFont font = dateValueLabel.getStyle().font;
        if (font == null) {
            return 0f;
        }
        return new com.badlogic.gdx.graphics.g2d.GlyphLayout(font, text).width * dateValueLabel.getFontScaleX();
    }

    DateTimeFormatter formatter() {
        if (shortForm) {
            return shortFormatter;
        }
        return getStage() != null && getStage().getWidth() < SHORT_DATE_BELOW ? weekdayFormatter : dateFormatter;
    }

    /** a resize changes the stage width: pick the date form again */
    @Override
    public void act(float delta) {
        super.act(delta);
        if (saveGame != null && saveGame.getGameDate() != null) {
            String text = formatter().format(saveGame.getGameDate());
            if (!dateValueLabel.textEquals(text)) {
                dateValueLabel.setText(text);
            }
        }
    }
}
