package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Continent;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.game.Futtoboru;

@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class DatabaseLoaderTests {

    private static Futtoboru application;
    
    @BeforeAll
    static void preloadCharacterClasses() {
        
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        application = new Futtoboru();
        
        new HeadlessApplication(application , config);
        com.rndmodgames.futtoboru.BaseTest.awaitHeadlessCreate(); // create() must finish: DatabaseLoader publishes its instance before loading
    }
    
    /** PROMO-PEOPLE: a save that holds a core id dropped by the R-726 dedupe maps to the kept man. */
    @Test
    void droppedCorePersonIdsFollowTheirAliasToTheKeptMan() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        String[][] pairs = { { "edward-may-1865", "teddy-may-1865" }, { "robert-holmes-1867", "bob-holmes-1867" },
                { "robert-buchanan-1865", "robert-buchanan-1867" }, { "jimmy-turner-1865", "jimmy-turner-1865-2" },
                { "bob-ramsay-1863", "bob-ramsay-1865" }, { "bob-kelso-1863", "bob-kelso-1865" } };
        for (String[] p : pairs) {
            assertNotNull(db.getPersonByDataId(p[1]), p[1]);
            org.junit.jupiter.api.Assertions.assertSame(db.getPersonByDataId(p[1]), db.getPersonByDataId(p[0]), p[0]);
        }
    }

    @Test
    void loadContinentsTest() {
        
        DatabaseLoader dbLoader = DatabaseLoader.getInstance();
        
        assertNotNull(dbLoader);
        
        List<Continent> allContinents = dbLoader.getContinents();
        
        assertNotNull(allContinents);
        
        assertNotEquals(true, allContinents.isEmpty());
        
        System.out.println("FOUND " + allContinents.size() + " CONTINENTS");
    }
    
    @Test
    void loadCountriesTest() {
        
        DatabaseLoader dbLoader = DatabaseLoader.getInstance();
        
        assertNotNull(dbLoader);
        
        List<Country> allCountries = dbLoader.getCountriesByContinent(dbLoader.getContinents().get(0));
        
        assertNotNull(allCountries);
        
        assertNotEquals(true, allCountries.isEmpty());
        
        System.out.println("FOUND " + allCountries.size() + " COUNTRIES");
    }
    
    @Test
    void loadSeasonsTest() {
        
        DatabaseLoader dbLoader = DatabaseLoader.getInstance();
        
        List<Season> allSeasons = dbLoader.getSeasons();
        
        assertNotNull(allSeasons);
        
        assertNotEquals(true, allSeasons.isEmpty());
        
        System.out.println("FOUND " + allSeasons.size() + " SEASONS");
    }
    
    @Test
    void loadSeasonCountriesTest() {
        
        DatabaseLoader dbLoader = DatabaseLoader.getInstance();
        
        List<Season> allSeasons = dbLoader.getSeasons();
        
        // 1st season
        Season season = allSeasons.get(0);
        
        assertNotNull(season);
        
        assertNotNull(season.getCountries());
        
        assertNotEquals(true, season.getCountries().isEmpty());
    }
    
    @Test
    void loadCompetitionsTest() {
        
        DatabaseLoader dbLoader = DatabaseLoader.getInstance();
        
        // 
        List<Competition> allCompetitions = DatabaseLoader.getInstance().getCompetitions();
        
        // England
        Country england = DatabaseLoader.getInstance().getCountryByDataId("england");
        
        // FA Cup
        Competition faCup = allCompetitions.get(0);
        
        //
        assertNotNull(faCup);
    }

    /** MC-01 (D58): the authorities come from authorities.json; the IFAB stays the main authority, England as before. */
    @Test
    void authoritiesLoadFromDataTest() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        com.rndmodgames.futtoboru.data.Authority ifab = db.getMainAuthority();
        org.junit.jupiter.api.Assertions.assertEquals("ifab", ifab.getDataId());
        org.junit.jupiter.api.Assertions.assertEquals("IFAB", ifab.getShortName());
        org.junit.jupiter.api.Assertions.assertEquals(db.getCountryByDataId("england"), ifab.getCountry());
        org.junit.jupiter.api.Assertions.assertEquals(1, ifab.getLevel());
        org.junit.jupiter.api.Assertions.assertNull(ifab.getParent());
        org.junit.jupiter.api.Assertions.assertEquals(java.time.LocalDateTime.of(1886, 6, 2, 19, 30),
                ifab.getFoundingDate());
        org.junit.jupiter.api.Assertions.assertEquals(63, db.getAuthorities().size()); // NAT-D-CSUR: + ffch, fpf-peru; NAT-FMT-COPA: + 5 CONMEBOL bodies (apf, fbf, fef, fcf, fvf; develop held 56); ARG-PLAY-3: + AAFL 1893 and the 1891 Argentine league; W65-03: + 6 confederations; FIX-ARG-BODIES-PTS + NAT-D-ROI: + 15
        java.util.Set<Long> ids = new java.util.HashSet<>();
        for (com.rndmodgames.futtoboru.data.Authority a : db.getAuthorities()) {
            assertNotNull(a.getId());
            org.junit.jupiter.api.Assertions.assertTrue(ids.add(a.getId()), "unique id " + a.getDataId());
        }
        org.junit.jupiter.api.Assertions.assertEquals(ifab, db.getAuthorityByDataId("scottish-fa").getParent());
        org.junit.jupiter.api.Assertions.assertEquals(java.time.LocalDateTime.of(1863, 10, 26, 0, 0),
                db.getAuthorityByDataId("football-association").getFoundingDate());
        org.junit.jupiter.api.Assertions.assertEquals(db.getCountryByDataId("wales"),
                db.getAuthorityByDataId("fa-wales").getCountry());
        org.junit.jupiter.api.Assertions.assertEquals(db.getCountryByDataId("ireland"),
                db.getAuthorityByDataId("irish-fa").getCountry());
    }

    @Test
    void competitionsKnowCountryAndAuthorityTest() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Competition faCup = db.getCompetitionByDataId("fa-cup");
        Competition league = db.getCompetitionByDataId("football-league");
        Long england = db.getCountryByDataId("england").getId();
        org.junit.jupiter.api.Assertions.assertEquals(england, faCup.getCountryId());
        org.junit.jupiter.api.Assertions.assertEquals(england, league.getCountryId());
        org.junit.jupiter.api.Assertions.assertEquals(db.getAuthorityByDataId("football-association").getId(),
                faCup.getAuthorityId());
        org.junit.jupiter.api.Assertions.assertEquals(db.getAuthorityByDataId("football-league").getId(),
                league.getAuthorityId());
    }
}
