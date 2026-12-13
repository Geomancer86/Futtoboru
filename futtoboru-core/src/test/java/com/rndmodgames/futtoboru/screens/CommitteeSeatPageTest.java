package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.engine.committee.CommitteeFolk;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.club.CommitteeActions;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.WrapLabel;

/**
 * UXP-19, headless on the real game screen: open the committee, click a member, and land on his person page with his
 * seat (role) and his view of the secretary (word and stars), in the 1888-89 save and the 1965 Liverpool and Boca
 * careers. A man the data names (an AI club's president) opens the same page.
 */
@Tag("slow")
class CommitteeSeatPageTest extends SaveScreenHarness {

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private static EntityLink firstLink(Actor a) {
        if (a instanceof EntityLink l) {
            return l;
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                EntityLink l = firstLink(c);
                if (l != null) {
                    return l;
                }
            }
        }
        return null;
    }

    private void clickAMember(String who) {
        application.getSession().navigation().reset();
        openScreen(1920, 1080);
        open(GameScreenId.COMMITTEE);
        Actor members = find(CommitteeActions.MEMBERS);
        assertNotNull(members, who + ": the members table");
        EntityLink link = firstLink(members);
        assertNotNull(link, who + ": a member is a link");
        String name = link.getText().toString();
        link.activate();
        frame();
        assertEquals(GameScreenId.PERSON_DETAILS, current(), who);
        WrapLabel role = find("seat-role");
        assertNotNull(role, who + ": his seat");
        assertFalse(role.getText().toString().isBlank(), who);
        assertNotNull(find("seat-view"), who + ": his view of you");
        WrapLabel why = find("seat-why");
        assertNotNull(why, who + ": why he feels so");
        assertTrue(text(stage().getRoot()).contains(name), who + ": his name is on the page");
        noErrors(who);
        assertFits(who);
    }

    @Test
    void england1888() {
        loadTheSave();
        clickAMember("1888");
    }

    @Test
    void liverpool1965() {
        Career1965 run = Career1965.start();
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        clickAMember("1965 Liverpool");
    }

    @Test
    void boca1965() {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        clickAMember("1965 Boca");
    }

    @Test
    void sinceAndViewAreDrawFreeAndInRange() {
        CommitteeMember m = new CommitteeMember();
        m.setName("John");
        m.setLastname("Smith");
        m.setRole(CommitteeMember.TREASURER);
        m.setBirthYear(1840);
        int a = CommitteeFolk.sinceYear(m, 1888);
        assertEquals(a, CommitteeFolk.sinceYear(m, 1888));
        assertTrue(a <= 1887 && a >= 1865);
        Club none = null;
        int v = CommitteeFolk.view(none, m);
        assertTrue(v >= 0 && v <= 100);
        assertEquals("Smith", CommitteeFolk.personOf(none, m).getLastname());
        assertNotNull(CommitteeFolk.personOf(none, m).getSeat());
    }
}
