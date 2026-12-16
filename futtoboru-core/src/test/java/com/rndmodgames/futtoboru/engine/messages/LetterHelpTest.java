package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.cup.CharityCups;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/** GP-16: the one-time help line of a letter kind: the data, the first and second showing, and every key's words. */
@Tag("slow") // D111: 16 s, over the 2 s of a per-merge test
class LetterHelpTest {

    private static Message letter(String type) {
        Message m = new Message();
        m.setId(1L);
        m.setMessageType(type);
        return m;
    }

    @Test
    void theDataLoadsOneLinePerKindAndEachKeyResolvesToTwoSentencesAtMost() {
        GameData data = GameData.loadDefault();
        List<DataRecord> rows = data.records("letter_help", null);
        assertFalse(rows.isEmpty(), "the help file loads");
        Set<String> kinds = new HashSet<>();
        for (DataRecord r : rows) {
            String kind = r.str("letter") != null ? r.str("letter") : r.str("kindPrefix") + "*" + r.str("kindSuffix");
            assertTrue(kinds.add(kind), "one line per kind: " + kind);
            String key = r.str("text");
            String words = LanguageModLoader.getValue(key);
            assertNotEquals(key, words, key + " resolves");
            assertTrue(words.contains("If you do nothing:"), key + ": " + words);
            assertTrue(words.split("[.!?](\\s|$)").length <= 2, key + " runs past two sentences: " + words);
        }
        assertTrue(kinds.contains(FriendlyArranger.MESSAGE_INVITATION));
        assertTrue(kinds.contains(CharityCups.MSG_INVITATION));
        assertNotEquals("letter_help_label", LanguageModLoader.getValue("letter_help_label"));
    }

    @Test
    void theFirstLetterOfAKindTakesTheLineAndTheSecondDoesNot() {
        GameData data = GameData.loadDefault();
        SaveGame game = new SaveGame();
        String first = LetterHelp.take(data, game, letter(FriendlyArranger.MESSAGE_INVITATION));
        assertNotNull(first);
        assertEquals(LetterHelp.textKey(data, FriendlyArranger.MESSAGE_INVITATION), first);
        assertNull(LetterHelp.take(data, game, letter(FriendlyArranger.MESSAGE_INVITATION)), "the kind is seen");
        assertNotNull(LetterHelp.take(data, game, letter(CharityCups.MSG_INVITATION)), "another kind has its own first");
        assertEquals(List.of(FriendlyArranger.MESSAGE_INVITATION, CharityCups.MSG_INVITATION),
                game.getSeenLetterKinds());
    }

    /** GP-16b: the reply-expecting kinds GP-16 skipped, each with its own truthful line. */
    @Test
    void theSkippedReplyKindsEachShowTheirLineOnceAndSayWhatLapses() {
        GameData data = GameData.loadDefault();
        SaveGame game = new SaveGame();
        String[][] sample = {
            {com.rndmodgames.futtoboru.engine.cup.CupOptIn.MSG_LETTER, "in the draw if history put it there"},
            {com.rndmodgames.futtoboru.engine.recruitment.CandidateSources.MSG_LETTER, "not put on your list"},
            {com.rndmodgames.futtoboru.engine.recruitment.CandidateSources.MSG_ADVERT, "not put on your list"},
            {com.rndmodgames.futtoboru.engine.recruitment.CandidateSources.MSG_TIP, "not put on your list"},
            {com.rndmodgames.futtoboru.engine.recruitment.CandidateSources.MSG_AGENT, "no fee is paid"},
            {com.rndmodgames.futtoboru.engine.contracts.ContractManager.MESSAGE_SIGNING_PROPOSAL, "signs every man"},
            {com.rndmodgames.futtoboru.engine.injuries.InjuryManager.MSG_INJURY, "after three days"},
            {com.rndmodgames.futtoboru.engine.contracts.ContractManager.MESSAGE_RETAINED_LIST, "left undecided"},
            {com.rndmodgames.futtoboru.engine.committee.TabledMotions.MSG_TABLED, "without you"},
            {com.rndmodgames.futtoboru.engine.messages.PressLetters.MSG_REPORTER, "declined to comment"},
            {com.rndmodgames.futtoboru.engine.era.Delegate.MSG_BRIEF, "abstains on every motion"},
            {com.rndmodgames.futtoboru.engine.club.Handover.MSG_LETTER, "taken as accepted"},
            {com.rndmodgames.futtoboru.engine.season.AnnualMeeting.MSG_MEETING, "silence"},
        };
        for (String[] s : sample) {
            String key = LetterHelp.take(data, game, letter(s[0]));
            assertNotNull(key, s[0] + " has a line");
            String words = LanguageModLoader.getValue(key);
            assertNotEquals(key, words, key + " resolves");
            assertTrue(words.contains("If you do nothing:") && words.contains(s[1]), s[0] + ": " + words);
            assertNull(LetterHelp.take(data, game, letter(s[0])), s[0] + " shows once");
        }
        assertEquals(sample.length, game.getSeenLetterKinds().size());
    }

    @Test
    void aKindWithoutAHelpLineShowsNoneAndIsNotMarked() {
        GameData data = GameData.loadDefault();
        SaveGame game = new SaveGame();
        assertNull(LetterHelp.take(data, game, letter("LEAGUE_COMPLETE")));
        assertNull(LetterHelp.take(data, game, letter(null)));
        assertNull(LetterHelp.take(data, null, letter(FriendlyArranger.MESSAGE_INVITATION)));
        assertTrue(game.getSeenLetterKinds().isEmpty());
    }

    @Test
    void anOldSaveWithNoSeenKindsStartsEmpty() {
        assertTrue(new SaveGame().getSeenLetterKinds().isEmpty());
    }

    /** QOL-B3a: the prefix rows cover the families built at runtime, each with a truthful lapse line. */
    @Test
    void theRuntimeBuiltFamiliesTakeTheirPrefixRowAndAnExactRowWins() {
        GameData data = GameData.loadDefault();
        String council = LetterHelp.textKey(data, com.rndmodgames.futtoboru.engine.era.Council.FA.msgInvite());
        assertEquals("letter_help_council_invite", council);
        assertEquals("letter_help_council_question",
                LetterHelp.textKey(data, com.rndmodgames.futtoboru.engine.era.Council.FA.msgQuestion()));
        assertNull(LetterHelp.textKey(data, com.rndmodgames.futtoboru.engine.era.Council.FA.msgResult()),
                "the result letter asks nothing");
        assertEquals("letter_help_committee_invite", LetterHelp.textKey(data, "COMMITTEE_INVITE"), "exact wins");
        assertEquals("letter_help_preseason", LetterHelp.textKey(data, "PRESEASON_TRAINING"));
        assertEquals("letter_help_preseason", LetterHelp.textKey(data, "PRESEASON_REMINDER"));
        assertEquals("letter_help_trainer_applicants",
                LetterHelp.textKey(data, com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.MSG_APPLICANTS));
        assertNull(LetterHelp.textKey(data, "STAFF_POST_APPLICANTS"));
        SaveGame game = new SaveGame();
        assertNotNull(LetterHelp.take(data, game, letter("PRESEASON_REGISTER")));
        assertNull(LetterHelp.take(data, game, letter("PRESEASON_REGISTER")), "shows once");
    }
}
