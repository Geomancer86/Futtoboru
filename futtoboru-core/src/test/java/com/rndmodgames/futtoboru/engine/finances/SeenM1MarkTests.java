package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.RatingBasis;
import com.rndmodgames.futtoboru.engine.temporal.FixtureOffers;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.tables.player.RatingBasisLine;
import com.rndmodgames.localization.LanguageModLoader;

/** SEEN-M1 (D30/D46): the friendly guarantee, the board's wage bill and a band-made man's stars carry the estimate mark. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class SeenM1MarkTests extends BaseTest {

    private static ClubEconomy economy(String confidence, String... sources) {
        ClubEconomy e = new ClubEconomy();
        e.setConfidence(confidence);
        e.setSources(List.of(sources));
        return e;
    }

    private static ContractBand band(String confidence, String... sources) {
        ContractBand b = new ContractBand();
        b.setConfidence(confidence);
        b.setSources(List.of(sources));
        return b;
    }

    @Test
    void theFriendlyGuaranteeIsEstimatedWhereItsEconomyRowIsNotSourced() {
        assertTrue(FinanceEstimates.friendlyGuarantee(economy("placeholder")));
        assertTrue(FinanceEstimates.friendlyGuarantee((ClubEconomy) null), "no economy row counts as a guess");
        assertFalse(FinanceEstimates.friendlyGuarantee(economy("verified", "a-source")));
        assertFalse(FinanceEstimates.friendlyGuarantee(null, null, null), "no game, no mark");
    }

    @Test
    void theBoardsWageBillIsEstimatedWhenItsBandOrItsReceiptsAre() {
        ContractBand sourced = band("verified", "a-source");
        ClubEconomy sourcedEconomy = economy("verified", "a-source");
        assertFalse(FinanceEstimates.boardWages(sourced, sourcedEconomy));
        assertTrue(FinanceEstimates.boardWages(band("placeholder"), sourcedEconomy));
        assertTrue(FinanceEstimates.boardWages(sourced, economy("placeholder")));
        assertTrue(FinanceEstimates.boardWages((ContractBand) null, sourcedEconomy));
        assertFalse(FinanceEstimates.boardWages((com.rndmodgames.futtoboru.system.SaveGame) null, null), "no game, no mark");
    }

    @Test
    void aBandMadeManHasABandBasisAndAnEvidenceManDoesNot() {
        GameData.SquadRating banded = new GameData.SquadRating(null, 0.4, null, List.of());
        RatingBasis basis = DatabaseLoader.basisOf(banded);
        assertEquals(RatingBasis.Kind.BAND, basis.kind());
        assertTrue(basis.estimated());
        GameData.SquadRating scored = new GameData.SquadRating(null, 0.4, 0.8, List.of(),
                new GameData.Evidence(12, 1, 0, 0, false));
        assertEquals(RatingBasis.Kind.EVIDENCE, DatabaseLoader.basisOf(scored).kind());
        assertFalse(DatabaseLoader.basisOf(scored).estimated());
        assertEquals(RatingBasis.Kind.HAND, DatabaseLoader.basisOf(new GameData.SquadRating(3, null, null, List.of())).kind());
    }

    @Test
    void aBandMadeMansStarsAreWideAndOnlyHisOwnClubSeesThem() {
        RatingBasisLine.Line own = RatingBasisLine.of(RatingBasis.band(0.4), true);
        assertNotNull(own);
        assertEquals(LanguageModLoader.getValue("rat_basis_band"), own.text());
        assertFalse(own.stars().exact(), "an estimate reads as a range, not exact stars");
        assertNull(RatingBasisLine.of(RatingBasis.band(0.4), false));
    }

    @Test
    void theOfferLetterNotesAnEstimatedGuaranteeOnlyWithAGameAndTheSwitchOn() {
        assertEquals("", FixtureOffers.guaranteeNote(null, null, null));
    }

    @Test
    void theWhyLinesExist() {
        for (String key : new String[] { "record_estimated_guarantee_tip", "record_estimated_board_wages_tip",
                "record_estimated_stars_tip", "rat_basis_band", "fixture_offer_guarantee_estimated" }) {
            String text = LanguageModLoader.getValue(key);
            assertNotNull(text);
            assertFalse(text.equals(key), key);
        }
    }
}
