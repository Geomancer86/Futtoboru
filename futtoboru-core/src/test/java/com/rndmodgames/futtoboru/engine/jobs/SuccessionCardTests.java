package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.career.CareerLevels;
import com.rndmodgames.futtoboru.engine.career.CraftLearning;
import com.rndmodgames.futtoboru.engine.career.Inheritance;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.tables.person.SuccessionCandidateCard;

/**
 * SUCC-04: the candidate cards show exactly {@link Inheritance#preview}; an early hand-over (SUCC-07) lowers the
 * legacy of a kinded successor, not only of the committee's men.
 */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class SuccessionCardTests extends JobGameTestBase {

    private RandomSource root;

    @BeforeEach
    void setUp() {
        root = Futtoboru.randomOf(application);
        game.setGameDate(game.getGameDate().withDayOfMonth(1));
        owner.setReputation(90);
    }

    private void age(int years) {
        owner.setBirthDate(game.getGameDate().minusYears(years).minusDays(10));
    }

    private SuccessionChoices.Choice kinded() {
        for (SuccessionChoices.Choice c : SuccessionChoices.all(game, root)) {
            if (c.kind() != null) {
                return c;
            }
        }
        throw new AssertionError("no kinded card");
    }

    @Test
    void aCardsFiguresAreThePreviewsAndTakingHimDoesThem() {
        age(70);
        Succession.offer(game, SuccessionOffer.RETIRED, false);
        SuccessionChoices.Choice card = kinded();
        Person man = card.man();
        Inheritance.Preview shown = Succession.preview(game, man, card.kind());
        assertNotNull(shown);
        Inheritance.Preview direct = Inheritance.preview(owner, man, card.kind(), Succession.previewRules(game, man));
        assertEquals(direct.fame(), shown.fame());
        assertEquals(direct.committeeTrust(), shown.committeeTrust());
        assertEquals(direct.fans(), shown.fans());
        for (String skill : CraftLearning.SKILLS) {
            CareerLevels.LevelPass l = shown.level(skill);
            assertEquals(direct.level(skill), l);
            assertTrue(SuccessionCandidateCard.skillLine(l).contains(String.valueOf(l.keptXp())), skill);
        }
        Person taken = card.take(game, root, null);
        assertEquals(shown.committeeTrust(), taken.getLegacyTrust(), "the card said what he got");
        assertEquals(shown.fans(), taken.getLegacyFans());
        for (String skill : CraftLearning.SKILLS) { // FIX-SUCC: the promised levels are the levels he has
            assertEquals((int) Math.floor(shown.skill(skill).kept() + 1e-9), CraftLearning.level(taken, skill), skill);
        }
    }

    @Test
    void aHandoverAtFiftyFiveLowersAHeirsLegacy() {
        age(65);
        Succession.handOver(game);
        Person man = kinded().man();
        Inheritance.Preview free = Succession.preview(game, man, Inheritance.HEIR);
        assertEquals(100, Succession.legacyPercent(game));
        game.setSuccession(null);
        age(55);
        Succession.handOver(game);
        assertEquals(100 - Succession.EARLY_HANDOVER_COST_PERCENT, Succession.legacyPercent(game));
        Inheritance.Preview early = Succession.preview(game, man, Inheritance.HEIR);
        assertTrue(free.fame() > 0 || free.committeeTrust() > 0 || free.fans() > 0, "the old man leaves a legacy");
        assertTrue(early.fame() <= free.fame() && early.committeeTrust() <= free.committeeTrust()
                && early.fans() <= free.fans(), "no part grows");
        assertTrue(early.fame() < free.fame() || early.committeeTrust() < free.committeeTrust()
                || early.fans() < free.fans(), "the early hand-over costs the heir a share");
        assertEquals(free.fame() * Succession.legacyPercent(game) / 100, early.fame());
    }

    /** FIX-SUCC-FAME: a captain protege shows and takes his fame as a secretary, his playing name apart */
    @Test
    void aCaptainProtegeCardShowsHisManagerialFameNotHisPlayingFame() {
        age(70);
        owner.setReputation(50);
        com.rndmodgames.futtoboru.data.Club club = game.getCurrentClub();
        com.rndmodgames.futtoboru.data.Player star = club.getPlayers().get(0);
        star.getPerson().setReputation(96);
        Person man = star.getPerson();
        int shown = Succession.managerialFame(game, man);
        assertTrue(shown < 70, "a captain's card reads low: " + shown);
        assertTrue(Succession.knownAsPlayer(game, man));
        Succession.offer(game, SuccessionOffer.RETIRED, false);
        int legacy = Succession.preview(game, man, Inheritance.PROTEGE).fame();
        Person taken = Succession.choose(game, root, man, Inheritance.PROTEGE, null);
        assertNotNull(taken);
        assertEquals(96, taken.getPlayingFame());
        assertEquals(shown + legacy, taken.getReputation(), "the take carries the card's fame plus the legacy it shows");
    }
}
