package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.recruitment.Trial;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SCT-02 (R-FUT-D27 A): a trial in a practice match on the instant result. A club asks a candidate to play in its
 * next friendly (within {@link #WINDOW_DAYS}); he plays as an amateur trialist, so no registration is needed. The
 * match result is decided without him (the result engines are not touched); when the match is recorded
 * ({@link #afterMatch}) every judge of the host club who was there ({@link Perception#present}: secretary, trainer,
 * the committee at home) has seen ninety minutes of him ({@link Perception#watch}), and he gets a mark from his true
 * ability plus noise on the stream {@code trial:<match>:<man>}, told in words. The player's club reads it in a letter.
 * AI clubs offer a trial to their first choice by the same {@link #offer} (D31).
 */
public final class Trials {

    public static final String MSG_TRIAL = "RECRUIT_TRIAL_MARK";
    /** a trial must be in a friendly within this many days (placeholder, D30) */
    public static final int WINDOW_DAYS = 28; // PT-FIX-RECRUIT: 14 left the button grey almost always (friendlies are arranged later)
    /** mark = BASE + SPAN * ability, then +-NOISE, in marks out of ten (placeholder, D30) */
    static final double BASE = 3.5;
    static final double SPAN = 5.0;
    static final double NOISE = 1.0;
    static final String[] WORDS = { "trial_mark_1", "trial_mark_2", "trial_mark_3", "trial_mark_4", "trial_mark_5" };
    /** the band edges in tenths for the words above */
    static final int[] EDGES = { 45, 55, 65, 75 };
    /** D46: the same edges as the cuts of the mark's stars (a star and its word never disagree) */
    public static final double[] STAR_CUTS = { 45, 55, 65, 75 };

    /** D46: a mark in tenths as exact stars: the paper's mark, the same to every judge */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating markStars(int tenths) {
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.onScale(tenths, STAR_CUTS);
    }

    private Trials() {
    }

    /** @return the trial of this club for this man that is still to be played, or null */
    public static Trial open(SaveGame game, Long club, Long player) {
        for (Trial t : game.getTrials()) {
            if (t.isOpen() && club != null && club.equals(t.getClub()) && player != null
                    && player.equals(t.getPlayer())) {
                return t;
            }
        }
        return null;
    }

    /** @return the latest trial of the man for the club (played, open or lapsed), or null */
    public static Trial latest(SaveGame game, Long club, Long player) {
        Trial out = null;
        for (Trial t : game.getTrials()) {
            if (club != null && club.equals(t.getClub()) && player != null && player.equals(t.getPlayer())) {
                out = t;
            }
        }
        return out;
    }

    /** @return the club's next unplayed friendly in the window with no trialist yet, or null */
    public static Match nextFriendly(SaveGame game, Club club, LocalDateTime now) {
        if (game == null || club == null || club.getScheduledMatches() == null || now == null) {
            return null;
        }
        Match best = null;
        for (Match m : club.getScheduledMatches()) {
            if (m == null || m.getMatchType() == null || m.getMatchType() != Match.FRIENDLY_MATCH
                    || Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null || m.getId() == null
                    || !m.getMatchDateTime().isAfter(now)
                    || m.getMatchDateTime().isAfter(now.plusDays(WINDOW_DAYS)) || taken(game, club, m)) {
                continue;
            }
            if (best == null || m.getMatchDateTime().isBefore(best.getMatchDateTime())) {
                best = m;
            }
        }
        return best;
    }

    /**
     * PT-FIX-RECRUIT: why the "Offer a trial" button is off for this man, as a bundle key, or null when it is on:
     * {@code trial_own_man}, {@code trial_taken} (a friendly is near but already has a trialist) or {@code trial_none}.
     */
    public static String whyNot(SaveGame game, Club club, Player man, LocalDateTime now) {
        if (man == null || club == null || owns(club, man)) {
            return "trial_own_man";
        }
        if (nextFriendly(game, club, now) != null) {
            return null;
        }
        if (club.getScheduledMatches() != null) {
            for (Match m : club.getScheduledMatches()) {
                if (m != null && m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH
                        && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null && m.getId() != null
                        && m.getMatchDateTime().isAfter(now) && !m.getMatchDateTime().isAfter(now.plusDays(WINDOW_DAYS))
                        && taken(game, club, m)) {
                    return "trial_taken";
                }
            }
        }
        return "trial_none";
    }

    private static boolean taken(SaveGame game, Club club, Match m) {
        for (Trial t : game.getTrials()) {
            if (t.isOpen() && club.getId().equals(t.getClub()) && m.getId().equals(t.getMatchId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Asks the man to the club's next friendly. No money changes hands (he comes as a guest).
     *
     * @return the trial, or null when the man is not allowed (own man, no id), a trial is on already, or the club has
     *         no friendly in the next {@link #WINDOW_DAYS} days with a place free of another trialist
     */
    public static Trial offer(SaveGame game, Club club, Player man, LocalDateTime now) {
        if (game == null || club == null || club.getId() == null || man == null || man.getId() == null || now == null
                || owns(club, man) || open(game, club.getId(), man.getId()) != null) {
            return null;
        }
        Match match = nextFriendly(game, club, now);
        if (match == null) {
            return null;
        }
        Trial t = new Trial(club.getId(), man.getId(), match.getId(), match.getMatchDateTime(), now);
        game.getTrials().add(t);
        return t;
    }

    private static boolean owns(Club club, Player man) {
        for (Player q : club.getPlayers()) {
            if (q == man || (q != null && q.getId() != null && q.getId().equals(man.getId()))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The AI side (D31): the club's first choice is asked to a trial when its trainer has not seen him and a friendly
     * is near; the offer waits for the match.
     *
     * @return true when a trial is on its way
     */
    static boolean aiTrial(SaveGame game, Club club, Player man, LocalDateTime now, RandomSource root,
            ClubJudges judges) {
        if (open(game, club.getId(), man.getId()) != null) {
            return true;
        }
        for (Observers.Observer o : WatchTrips.watchers(game, club, root)) {
            if (Observers.TRAINER.equals(o.role())) {
                return !judges.hasSeen(o, man) && offer(game, club, man, now) != null;
            }
        }
        return false;
    }

    /** Lapses the trials whose friendly is gone (called off) or already past without them. */
    public static void daily(SaveGame game, LocalDateTime now) {
        if (game == null || now == null || game.getTrials().isEmpty()) {
            return;
        }
        for (Trial t : game.getTrials()) {
            if (t.isOpen() && t.getMatchDate() != null && t.getMatchDate().isBefore(now.minusDays(1))) {
                t.lapse();
            }
        }
    }

    /** @return his mark in tenths for this match: his true ability plus noise, on its own named stream */
    static int mark(Player man, Match match, RandomSource root) {
        return markOn(man, "trial:" + match.getId() + ":" + man.getId(), root);
    }

    /** RES-01b: a mark on any named stream (the second eleven's trial, a local man's showing; RES-02: every man) */
    public static int markOn(Player man, String stream, RandomSource root) {
        RandomSource rng = root.fork(stream);
        double v = BASE + SPAN * ContractTerms.ability(man) + (rng.nextDouble() * 2 - 1) * NOISE;
        return (int) Math.max(10, Math.min(100, Math.round(v * 10)));
    }

    /** @return the bundle key of the words for a mark in tenths */
    public static String wordsKey(int tenths) {
        for (int i = 0; i < EDGES.length; i++) {
            if (tenths < EDGES[i]) {
                return WORDS[i];
            }
        }
        return WORDS[WORDS.length - 1];
    }

    /**
     * After a friendly was recorded: its trialists have played. Every judge of the host club who was there saw him
     * ninety minutes; the player's club gets a letter with the mark.
     */
    public static void afterMatch(SaveGame game, Match match, RandomSource root) {
        if (game == null || match == null || match.getId() == null || root == null || game.getTrials().isEmpty()) {
            return;
        }
        for (Trial t : new ArrayList<>(game.getTrials())) {
            if (!t.isOpen() || !match.getId().equals(t.getMatchId())) {
                continue;
            }
            Club club = game.getClubById(t.getClub());
            Player man = Shortlists.man(game, t.getPlayer());
            if (club == null || man == null) {
                t.lapse();
                continue;
            }
            boolean home = club.getId().equals(match.getHomeClubId());
            TeamSheet own = home ? match.getHomeSheet() : match.getAwaySheet();
            for (String key : Perception.present(game, club, home, own)) {
                Perception.watch(game, key, man, Perception.MATCH_MINUTES);
            }
            t.play(mark(man, match, root));
            if (Shortlists.isHuman(game, club)) {
                letter(game, club, man, t, match);
            }
        }
    }

    private static void letter(SaveGame game, Club club, Player man, Trial t, Match match) {
        Person person = man.getPerson();
        String who = person != null ? ((person.getName() == null ? "" : person.getName()) + " "
                + (person.getLastname() == null ? "" : person.getLastname())).trim() : "?";
        List<String> judges = new ArrayList<>();
        if (StaffRoles.secretaryOf(game, club) != null) {
            judges.add(LanguageModLoader.getValue("trial_judge_secretary"));
        }
        if (StaffRoles.trainerOf(game, club) != null) {
            judges.add(LanguageModLoader.getValue("trial_judge_trainer"));
        }
        if (club.getId().equals(match.getHomeClubId())) {
            judges.add(LanguageModLoader.getValue("trial_judge_committee"));
        }
        Message m = new Message();
        m.setId(game.getIdAllocator().nextId());
        m.setCategory(MessageCategory.RECRUITMENT);
        m.setMessageType(MSG_TRIAL);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("trial_letter_title", who));
        m.setPlainTextMessage(LanguageModLoader.format("trial_letter_body", who,
                com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.withText(
                        LanguageModLoader.getValue(wordsKey(t.getMarkTenths())), markStars(t.getMarkTenths())),
                String.join(", ", judges)));
        m.setMessageTime(match.getMatchDateTime() != null ? match.getMatchDateTime() : game.getGameDate());
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.SHORTLIST);
        m.setIsRead(false);
        m.setIsDeleted(false);
        game.getAllMessages().add(m);
    }
}
