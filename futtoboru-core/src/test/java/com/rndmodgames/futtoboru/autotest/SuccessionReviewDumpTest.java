package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.DumpStamp;
import com.rndmodgames.futtoboru.ReviewDump;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.career.CraftLearning;
import com.rndmodgames.futtoboru.engine.career.Inheritance;
import com.rndmodgames.futtoboru.engine.jobs.Succession;
import com.rndmodgames.futtoboru.engine.jobs.SuccessionChoices;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.inbox.ReviewLetters;

/**
 * REV-SUCC (FUT-07 card 34): succession v2 has never been seen firing in a played season (it needs an old manager).
 * TEST-ONLY seam: {@link #ageOwner} moves the 1965-66 England manager's birth date after the career starts, so the
 * forced hand-over fires on the first of the next month; nothing in main code or settings changes. The dump plays the
 * career to the offer, writes what the player sees (the offer, the cards, what would pass), then for each option
 * (heir, protege, a pools man, the committee's man) reloads the save taken at the offer, takes it and plays a week.
 * Writes target/succession-review/succession.txt plus the letters page. Checks: offered, nothing decided alone, the
 * new man is the owner with the old man's record kept, the game goes on. Not for fast tiers; run by name.
 */
@ReviewDump(minutes = 20)
class SuccessionReviewDumpTest {

    private static final int OWNER_AGE = 73;
    private static final Path DIR = Path.of("target", "succession-review");

    private final StringBuilder out = new StringBuilder();
    private final List<String> fails = new ArrayList<>();

    @AfterAll
    static void tearDown() {
        Career1965.finish();
    }

    /** the test seam: the player's manager is {@code age} years old on the game day */
    static void ageOwner(SaveGame game, int age) {
        Person o = game.getOwner();
        o.setBirthDate(game.getGameDate().minusYears(age).minusDays(30));
        // the career began with a young man's family (no grown heir): a man of this age has a son and a brother
        com.rndmodgames.futtoboru.data.Family f = o.getFamily() != null ? o.getFamily() : new com.rndmodgames.futtoboru.data.Family();
        LocalDate day = game.getGameDate().toLocalDate();
        f.getChildren().add(new com.rndmodgames.futtoboru.data.Kin(com.rndmodgames.futtoboru.data.Kin.CHILD, "Peter",
                o.getLastname(), day.minusYears(30), com.rndmodgames.futtoboru.system.generators.NameSex.MALE));
        f.getSiblings().add(new com.rndmodgames.futtoboru.data.Kin(com.rndmodgames.futtoboru.data.Kin.SIBLING, "Arthur",
                o.getLastname(), day.minusYears(age + 3), com.rndmodgames.futtoboru.system.generators.NameSex.MALE));
        o.setFamily(f);
    }

    private void check(String name, boolean ok, String detail) {
        out.append(ok ? "CHECK ok   " : "CHECK FAIL ").append(name).append(detail.isEmpty() ? "" : ": " + detail).append('\n');
        if (!ok) {
            fails.add(name);
        }
    }

    @Test
    void forcedSuccessionOfAnEnglandManager() throws Exception {
        Files.createDirectories(DIR);
        Career1965 run = Career1965.start();
        SaveGame game = run.game;
        ageOwner(game, OWNER_AGE);
        out.append("Start ").append(game.getGameDate().toLocalDate()).append(", ").append(game.getCurrentClub().getName())
                .append(", manager ").append(Succession.fullName(game.getOwner())).append(" made ").append(OWNER_AGE).append(" by the test seam\n");
        int guard = 0;
        while (game.getSuccession() == null && guard++ < 120) {
            run.playTo(run.today());
            if (game.getSuccession() != null) {
                run.problems.clear();
            }
        }
        check("the choice is offered in season one", game.getSuccession() != null,
                "on " + game.getGameDate().toLocalDate() + (game.getSuccession() == null ? "" : ", reason " + game.getSuccession().getReason()));
        if (game.getSuccession() == null) {
            finish(game);
            return;
        }
        check("the career had no problem before the offer", run.problems.isEmpty(), String.valueOf(run.problems));
        Person old = game.getOwner();
        Long oldId = old.getId();
        LocalDateTime offerDay = game.getGameDate();
        out.append("\n== THE OFFER ==\nReason ").append(game.getSuccession().getReason()).append(", forced ")
                .append(game.getSuccession().isForced()).append(", club ").append(game.getCurrentClub().getName())
                .append(", old man ").append(Succession.fullName(old)).append(", age ").append(Succession.age(old, offerDay))
                .append(", fame ").append(old.getReputation()).append(", next action ")
                .append(run.app.getGameEngine().getNextGameAction()).append(" (5 = succession)\n");
        check("the day waits on the player (action SUCCESSION)", run.app.getGameEngine().getNextGameAction() == FuttoboruGameEngine.SUCCESSION_ACTION, "");

        // nothing is decided automatically: press Continue many times
        for (int i = 0; i < 40; i++) {
            run.app.getGameEngine().continueGame();
        }
        check("nothing decided alone after 40 presses", game.getOwner() == old && game.getSuccession() != null
                && game.getGameDate().equals(offerDay), "owner " + Succession.fullName(game.getOwner()) + ", date " + game.getGameDate().toLocalDate());

        RandomSource root = Futtoboru.randomOf(run.app);
        List<SuccessionChoices.Choice> cards = SuccessionChoices.all(game, root);
        out.append("\n== THE CARDS (").append(cards.size()).append(") ==\n");
        for (SuccessionChoices.Choice c : cards) {
            out.append(describe(game, c));
        }
        ReviewLetters.write(game, "Succession-offer", DIR);
        String saved = SaveCodec.encode(game, "REV-SUCC at the offer", LocalDateTime.of(2000, 1, 1, 0, 0));

        // one reload per option
        Map<String, String> picks = new LinkedHashMap<>();
        picks.put("heir", Inheritance.HEIR);
        picks.put("protege", Inheritance.PROTEGE);
        picks.put("pool (local)", Inheritance.LOCAL);
        picks.put("committee man", null);
        for (Map.Entry<String, String> pick : picks.entrySet()) {
            LoadResult back = SaveCodec.decode(saved);
            check("reload for " + pick.getKey(), back.isLoaded(), String.valueOf(back));
            if (!back.isLoaded()) {
                continue;
            }
            SaveGame g = back.getGame();
            run.app.startLoadedGame(g);
            RandomSource r = Futtoboru.randomOf(run.app);
            Person was = g.getOwner();
            check(pick.getKey() + ": the reload is still at the choice", g.getSuccession() != null && Succession.awaitsPlayer(g), "");
            SuccessionChoices.Choice card = null;
            for (SuccessionChoices.Choice c : SuccessionChoices.all(g, r)) {
                if (pick.getValue() == null ? c.kind() == null : pick.getValue().equals(c.kind())) {
                    card = c;
                    break;
                }
            }
            out.append("\n== OPTION: ").append(pick.getKey()).append(" ==\n");
            if (card == null) {
                check(pick.getKey() + ": a card is offered", false, "none of that kind in the cards");
                continue;
            }
            out.append(describe(g, card));
            int predecessors = g.getPredecessors().size();
            Inheritance.Preview pv = card.kind() == null ? null : Succession.preview(g, card.man(), card.kind());
            Person man = card.take(g, r, null);
            check(pick.getKey() + ": taking the card returns the new man", man != null, "");
            if (man == null) {
                continue;
            }
            out.append("TAKEN: new owner ").append(Succession.fullName(man)).append(", age ").append(Succession.age(man, g.getGameDate()))
                    .append(", fame ").append(man.getReputation()).append(", kind ").append(card.kind()).append('\n');
            check(pick.getKey() + ": he is the owner and no offer is left", g.getOwner() == man && g.getSuccession() == null, "");
            check(pick.getKey() + ": he holds the club", g.getCurrentClub() != null && man.getCurrentClubId() != null
                    && man.getCurrentClubId().equals(g.getCurrentClub().getId()), "");
            check(pick.getKey() + ": the old man is kept as a predecessor, linked both ways", g.getPredecessors().size() == predecessors + 1
                    && oldId.equals(man.getPredecessorId()) && man.getId().equals(was.getSuccessorId()) && was.getCurrentClubId() == null, "");
            if (card.kind() != null) {
                StringBuilder sk = new StringBuilder();
                for (String s : CraftLearning.SKILLS) {
                    sk.append(s).append(" old ").append(CraftLearning.level(was, s)).append(" -> new ").append(CraftLearning.level(man, s)).append("; ");
                }
                out.append("Skills after: ").append(sk).append('\n');
                check(pick.getKey() + ": the card's preview exists", pv != null, "");
                StringBuilder bad = new StringBuilder();
                for (String s : CraftLearning.SKILLS) {
                    Inheritance.SkillPass sp = pv == null ? null : pv.skill(s);
                    if (sp != null && CraftLearning.level(man, s) != (int) Math.floor(sp.kept() + 1e-9)) {
                        bad.append(s).append(" shown ").append(sp.kept()).append(" got ").append(CraftLearning.level(man, s)).append("; ");
                    }
                }
                check(pick.getKey() + ": what the card promised is what he got", bad.length() == 0, bad.toString());
            }
            LocalDate before = g.getGameDate().toLocalDate();
            String problem = playWeek(run.app, g);
            check(pick.getKey() + ": the game goes on a week", problem == null && g.getGameDate().toLocalDate().isAfter(before.plusDays(5)),
                    problem == null ? "to " + g.getGameDate().toLocalDate() : problem);
            out.append("Letters after: ");
            for (Message m : g.getAllMessages()) {
                if (m != null && Succession.MSG_TYPE.equals(String.valueOf(m.getMessageType()))) {
                    out.append('[').append(m.getTitle()).append("] ");
                }
            }
            out.append('\n');
            ReviewLetters.write(g, "Succession-" + pick.getKey(), DIR);
        }
        finish(game);
    }

    private String describe(SaveGame g, SuccessionChoices.Choice c) {
        StringBuilder b = new StringBuilder("- ").append(c.id()).append(" kind=").append(c.kind()).append(" | ").append(c.title(g))
                .append("\n    why: ").append(c.why(g)).append('\n');
        for (String d : c.details(g)) {
            b.append("    ").append(d).append('\n');
        }
        return b.toString();
    }

    private static String playWeek(Futtoboru app, SaveGame g) {
        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDateTime start = g.getGameDate();
        try {
            for (int d = 0; d < 7; d++) {
                LocalDateTime before = g.getGameDate();
                for (int press = 0; press < 8 && !g.getGameDate().isAfter(before); press++) {
                    for (Message m : g.getAllMessages()) {
                        if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                            m.setIsRead(true);
                            m.setIsMandatory(false);
                        }
                    }
                    if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                        engine.playMatchAndContinue();
                    } else {
                        engine.continueGame();
                    }
                }
                if (!g.getGameDate().isAfter(before)) {
                    return "the day did not move on " + before.toLocalDate() + " (action " + engine.getNextGameAction() + ")";
                }
            }
        } catch (RuntimeException e) {
            return "crash " + e;
        }
        return g.getGameDate().isAfter(start) ? null : "no progress";
    }

    private void finish(SaveGame game) throws Exception {
        out.append("\nFAILED CHECKS: ").append(fails.isEmpty() ? "none" : fails.toString()).append('\n');
        DumpStamp.write(DIR.resolve("succession.txt"), out);
        System.out.println(out);
        assertTrue(fails.isEmpty(), "failed: " + fails);
    }
}
