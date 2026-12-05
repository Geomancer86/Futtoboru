package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.jobs.JobOfferScreenTable;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * CAREER-03 (D46 headless): the approach letter on the offers screen. The why line, Accept, Decline and Ask for time
 * build and fit at 1280x720; Ask for time moves the deadline once and the button goes; Decline closes the offer;
 * Accept moves the secretary to the club.
 */
@Tag("slow")
class ApproachOfferLayoutTest {

    private static Futtoboru application;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() {
        application = new Futtoboru(1888L);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        GdxNativesLoader.load();
        previousGl = Gdx.gl;
        previousGraphics = Gdx.graphics;
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void tearDown() {
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    /** a new game whose secretary has an approach from Derby County waiting */
    private static JobOffer approachFromDerby(SaveGame game) {
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        Club derby = DatabaseLoader.getInstance().getClubByDataId("derby-county");
        application.getClubStaffManager().leavePost(derby, secretary);
        JobManager jobs = application.getJobManager();
        JobOpening opening = jobs.createJobOpening(derby, secretary);
        assertNotNull(opening, "Derby's post is vacant and advertised");
        JobOffer offer = jobs.makeOffer(opening, game.getOwner());
        offer.setApproach(true);
        offer.setWhyKey("approach_why_serving");
        offer.setWhyArg(game.getCurrentClub().getName());
        return offer;
    }

    @Test
    void theApproachLetterFitsAndItsAnswersWork() {
        SaveGame game = NewGameFixture.newGame(application);
        JobOffer offer = approachFromDerby(game);
        Stage stage = stageOf(1280, 720);
        try {
            JobOfferScreenTable table = new JobOfferScreenTable(application);
            table.setFillParent(true);
            stage.addActor(table);
            stage.act(0f);
            table.layout();
            assertNotNull(table.findActor(JobOfferScreenTable.NAME_WHY), "why they want him");
            assertNotNull(table.findActor(JobOfferScreenTable.NAME_ACCEPT), "Accept");
            assertNotNull(table.findActor(JobOfferScreenTable.NAME_DECLINE), "Decline");
            Actor time = table.findActor(JobOfferScreenTable.NAME_TIME);
            assertNotNull(time, "Ask for time");
            assertTrue(table.getPrefWidth() <= stage.getWidth() + 1, "the letter fits 1280");

            java.time.LocalDateTime first = offer.getExpirationDate();
            time.fire(new ChangeListener.ChangeEvent());
            assertEquals(first.plusDays(7), offer.getExpirationDate(), "a week more");
            stage.act(0f);
            assertNull(table.findActor(JobOfferScreenTable.NAME_TIME), "once only");

            table.findActor(JobOfferScreenTable.NAME_DECLINE).fire(new ChangeListener.ChangeEvent());
            assertTrue(application.getJobManager().getPlayerOffers(game.getOwner()).isEmpty(), "declined");
            assertNull(table.findActor(JobOfferScreenTable.NAME_ACCEPT));
        } finally {
            stage.dispose();
        }
    }

    /** CAREER-06: the Show the committee button, and the committee's reaction line with its why */
    @Test
    void showTheCommitteeAnswersWithAReactionLine() {
        SaveGame game = NewGameFixture.newGame(application);
        JobOffer offer = approachFromDerby(game);
        offer.setSalary(new java.math.BigDecimal("5.00"));
        game.getCurrentClub().getCommittee().setConfidence(70);
        game.getOwner().setReputation(80);
        Stage stage = stageOf(1280, 720);
        try {
            JobOfferScreenTable table = new JobOfferScreenTable(application);
            table.setFillParent(true);
            stage.addActor(table);
            stage.act(0f);
            table.layout();
            assertNull(table.findActor(JobOfferScreenTable.NAME_REACTION), "no reaction until he shows it");
            Actor show = table.findActor(JobOfferScreenTable.NAME_SHOW);
            assertNotNull(show, "Show the committee");
            assertTrue(table.getPrefWidth() <= stage.getWidth() + 1, "the letter fits 1280 with the button");

            show.fire(new ChangeListener.ChangeEvent());
            stage.act(0f);
            table.layout();
            assertTrue(offer.isShown());
            assertNotNull(table.findActor(JobOfferScreenTable.NAME_REACTION), "the committee's answer and why");
            assertNull(table.findActor(JobOfferScreenTable.NAME_SHOW), "once only");
            assertTrue(table.getPrefWidth() <= stage.getWidth() + 1);
        } finally {
            stage.dispose();
        }
    }

    @Test
    void acceptingTheApproachMovesTheSecretary() {
        SaveGame game = NewGameFixture.newGame(application);
        approachFromDerby(game);
        Stage stage = stageOf(1280, 720);
        try {
            JobOfferScreenTable table = new JobOfferScreenTable(application);
            stage.addActor(table);
            stage.act(0f);
            table.findActor(JobOfferScreenTable.NAME_ACCEPT).fire(new ChangeListener.ChangeEvent());
            assertEquals("Derby County", game.getCurrentClub().getName());
        } finally {
            stage.dispose();
        }
    }

    private static Stage stageOf(int width, int height) {
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        graphics.set(width, height);
        Stage stage = new Stage(UiScale.newViewport());
        stage.getViewport().update(width, height, true);
        return stage;
    }
}
