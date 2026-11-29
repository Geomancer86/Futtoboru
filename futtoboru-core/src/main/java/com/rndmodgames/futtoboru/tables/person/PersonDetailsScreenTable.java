package com.rndmodgames.futtoboru.tables.person;

import java.time.format.DateTimeFormatter;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Person Details Screen Table v1
 * 
 * @author Geomancer86
 */
public class PersonDetailsScreenTable extends VisTable {

    //
    Game game;
//    Stage stage;
    
    // Static Components
    VisLabel nameLabel = new VisLabel(LanguageModLoader.getValue("name"));
    VisLabel lastNameLabel = new VisLabel(LanguageModLoader.getValue("last_name"));
    VisLabel nationalityLabel = new VisLabel(LanguageModLoader.getValue("nationality"));
    VisLabel ageLabel = new VisLabel(LanguageModLoader.getValue("player_birth_date")); // U-20: the value is the date
    VisLabel currentCountryLabel = new VisLabel(LanguageModLoader.getValue("current_country"));
    VisLabel currentJobLabel = new VisLabel(LanguageModLoader.getValue("current_job"));
    VisLabel currentClubLabel = new VisLabel(LanguageModLoader.getValue("current_club"));
    
    // Dynamic Components
    VisLabel nameValueLabel = new VisLabel();
    VisLabel lastNameValueLabel = new VisLabel();
    VisLabel nationalityValueLabel = new VisLabel();
    VisLabel ageValueLabel = new VisLabel();
    VisLabel currentCountryValueLabel = new VisLabel();
    VisLabel currentJobValueLabel = new VisLabel();
    VisLabel currentClubValueLabel = new VisLabel();
    
    //
    DateTimeFormatter dateFormatter = GameFormat.formatter(GameFormat.NUMERIC); // U-12: the game language
    
    public PersonDetailsScreenTable(Game parent) {
        
        // auto margins
        super (true);
        
        //
        this.game = parent;
     
        // U-20: a card of label: value rows at the top left (it was a centred two-column block)
        top().left();
        VisTable card = Cards.card("personal_details");
        VisTable rows = new VisTable(true);
        row(rows, nameLabel, nameValueLabel);
        row(rows, lastNameLabel, lastNameValueLabel);
        row(rows, nationalityLabel, nationalityValueLabel);
        row(rows, ageLabel, ageValueLabel);
        row(rows, currentCountryLabel, currentCountryValueLabel);
        row(rows, currentJobLabel, currentJobValueLabel);
        row(rows, currentClubLabel, currentClubValueLabel);
        card.add(rows).left();
        this.add(card).left().top().minWidth(UiTheme.size("col.xwide"));
        this.row();
        this.add().grow();
    }

    /** a dim label and its value */
    private static void row(VisTable rows, VisLabel label, VisLabel value) {
        label.setColor(UiTheme.color("text.secondary"));
        rows.add(label).left().width(UiTheme.size("col.label"));
        rows.add(value).left();
        rows.row();
    }

    //
    public void updateDynamicPersonComponents(Person person) {
        
        // 
        if (person != null) {
            
            //
            nameValueLabel.setText(person.getName());
            lastNameValueLabel.setText(person.getLastname());
            nationalityValueLabel.setText(PersonDisplay.country(person.getCountry())); // PT-E01
            
            //
            ageValueLabel.setText(PersonDisplay.date(person.getBirthDate(), dateFormatter)); // V-01 / PT-E01
            
            //
            currentCountryValueLabel.setText(PersonDisplay.country(person.getCurrentCountry()));
            currentJobValueLabel.setText(PersonDisplay.orUnknown(person.getPrimaryProfession() == null ? null : person.getPrimaryProfession().getName()));
            
            //
            if (person.getCurrentClubId() == null) {
                
                currentClubValueLabel.setText(LanguageModLoader.getValue("person_no_club"));
                
            } else {
                
                Club currentClub = ((Futtoboru)game).getSession().getGame().getCurrentClub();
                
                currentClubValueLabel.setText(PersonDisplay.orUnknown(currentClub == null ? null : currentClub.getName()));
            }
        }
    }
}