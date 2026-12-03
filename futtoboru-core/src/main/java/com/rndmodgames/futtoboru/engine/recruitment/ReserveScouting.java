package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.data.recruitment.Trial;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RES-01b: what the second eleven teaches the club about men outside it. Every club's second eleven runs the same
 * rule (D31):
 * <ul>
 *   <li><b>A trialist plays there.</b> A man on trial whose friendly is still to come plays in the next second-eleven
 *       match instead: the judges who were there (secretary, trainer, the committee at home) have seen ninety minutes
 *       of him ({@link Perception#watch}, which narrows the spread of what they know), he gets his mark on a stream of
 *       its own, and the trial is done. The player's club reads it in a letter with a why: "played for the reserves v
 *       Bolton: the trainer liked his tackling".</li>
 *   <li><b>A local man stands out.</b> Against a local side a few of its men are weighed; the best one, if he plays
 *       above {@link #STANDOUT_TENTHS}, is put to the club as a man found in local football: the judges have seen him,
 *       the player's club gets a letter to add or ignore, an AI club lists him.</li>
 * </ul>
 * All numbers are <b>placeholder</b> (D30).
 */
public final class ReserveScouting {

    /** placeholder (D30): a local man's showing (tenths) that makes the club take notice */
    public static final int STANDOUT_TENTHS = 66;
    /** placeholder (D30): how many of a local side's men are weighed in a match */
    static final int LOOKS = 3;
    /** placeholder (D30): the trainer liked something in him from this mark (tenths) */
    static final int LIKED_TENTHS = 55;
    /** the attributes the trainer can say he liked; each has a bundle word {@code reserve_attr_<id>} */
    static final String[] WHY_OUTFIELD = { "tackling", "passing", "dribbling", "heading", "speed", "stamina", "courage",
            "positioning", "kicking", "marking", "determination", "teamwork" };
    static final String[] WHY_KEEPER = { "shot_stopping", "area_control", "hand_to_hand", "punching" };
    /** the bundle words of the ids above, outfield then keeper (spelled out so the key guard sees them) */
    private static final String[] WHY_WORDS = { "reserve_attr_tackling", "reserve_attr_passing",
            "reserve_attr_dribbling", "reserve_attr_heading", "reserve_attr_speed", "reserve_attr_stamina",
            "reserve_attr_courage", "reserve_attr_positioning", "reserve_attr_kicking", "reserve_attr_marking",
            "reserve_attr_determination", "reserve_attr_teamwork", "reserve_attr_shot_stopping",
            "reserve_attr_area_control", "reserve_attr_hand_to_hand", "reserve_attr_punching" };

    private ReserveScouting() {
    }

    // ------------------------------------------------------------------------------------------- trialists

    /** @return the club's trial (open, its friendly still to come after {@code day}) that can be played now, or null */
    public static Trial trialistOf(SaveGame game, Club club, LocalDate day) {
        if (game == null || club == null || club.getId() == null || day == null) {
            return null;
        }
        for (Trial t : game.getTrials()) {
            if (t.isOpen() && club.getId().equals(t.getClub()) && t.getMatchDate() != null
                    && t.getMatchDate().toLocalDate().isAfter(day) && Shortlists.man(game, t.getPlayer()) != null) {
                return t;
            }
        }
        return null;
    }

    /**
     * The club's second eleven played {@code side}: its trialist (if any) played in it. The judges there have seen him
     * for ninety minutes, he has his mark and the trial is done.
     *
     * @return the trial played, or null when there was no trialist
     */
    public static Trial playTrialist(SaveGame game, Club club, boolean home, String side, LocalDate day,
            RandomSource root) {
        Trial t = trialistOf(game, club, day);
        if (t == null || root == null) {
            return null;
        }
        Player man = Shortlists.man(game, t.getPlayer());
        for (String key : Perception.present(game, club, home, null)) {
            Perception.watch(game, key, man, Perception.MATCH_MINUTES);
        }
        int mark = Trials.markOn(man, "trial:reserve:" + day + ":" + club.getId() + ":" + man.getId(), root);
        t.playInReserves(mark, side, mark >= LIKED_TENTHS ? liked(man) : null);
        if (Shortlists.isHuman(game, club)) {
            letter(game, club, man, t, day);
        }
        return t;
    }

    /** @return the attribute id the trainer liked best in the man (his true best of the few he watches for) */
    static String liked(Player man) {
        String[] ids = Perception.isKeeper(man) ? WHY_KEEPER : WHY_OUTFIELD;
        String best = ids[0];
        float top = -1;
        for (String id : ids) {
            Float v = valueOf(man, id);
            if (v != null && v > top) {
                top = v;
                best = id;
            }
        }
        return best;
    }

    /** @return the bundle key of the word of an attribute id the trainer can like */
    static String wordKey(String id) {
        for (int i = 0; i < WHY_WORDS.length; i++) {
            String known = i < WHY_OUTFIELD.length ? WHY_OUTFIELD[i] : WHY_KEEPER[i - WHY_OUTFIELD.length];
            if (known.equals(id)) {
                return WHY_WORDS[i];
            }
        }
        return WHY_WORDS[0];
    }

    private static Float valueOf(Player p, String id) {
        for (Perception.Attr a : Perception.ATTRIBUTES) {
            if (a.id().equals(id)) {
                return a.of(p);
            }
        }
        return null;
    }

    /** "played for the reserves v Bolton: the trainer liked his tackling" (empty when his trial was not in the reserves) */
    public static String whyLine(Trial t) {
        if (t == null || t.getReserveSide() == null) {
            return "";
        }
        if (t.getReserveAttr() == null) {
            return LanguageModLoader.format("reserve_trial_why_flat", t.getReserveSide());
        }
        return LanguageModLoader.format("reserve_trial_why", t.getReserveSide(),
                LanguageModLoader.getValue(wordKey(t.getReserveAttr())));
    }

    private static void letter(SaveGame game, Club club, Player man, Trial t, LocalDate day) {
        String who = CandidateSources.name(man.getPerson());
        List<String> judges = new ArrayList<>();
        if (StaffRoles.secretaryOf(game, club) != null) {
            judges.add(LanguageModLoader.getValue("trial_judge_secretary"));
        }
        if (StaffRoles.trainerOf(game, club) != null) {
            judges.add(LanguageModLoader.getValue("trial_judge_trainer"));
        }
        Message m = new Message();
        m.setId(game.getIdAllocator().nextId());
        m.setCategory(MessageCategory.RECRUITMENT);
        m.setMessageType(Trials.MSG_TRIAL);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("reserve_trial_title", who));
        m.setPlainTextMessage(LanguageModLoader.format("reserve_trial_body", who,
                PerceptionStars.withText(LanguageModLoader.getValue(Trials.wordsKey(t.getMarkTenths())),
                        Trials.markStars(t.getMarkTenths())),
                whyLine(t), String.join(", ", judges)));
        m.setMessageTime(day.atTime(17, 0));
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.SHORTLIST);
        m.setIsRead(false);
        m.setIsDeleted(false);
        game.getAllMessages().add(m);
    }

    // ------------------------------------------------------------------------------------------- local men

    /**
     * The club's second eleven met a local side: a few of the side's men (men of the club's pool region the club has no
     * entry for) are weighed and the best one, if he played above {@link #STANDOUT_TENTHS}, is put to the club.
     *
     * @return the entry made (offered in a letter at the player's club, listed at an AI club), or null
     */
    public static ShortlistEntry localStandout(SaveGame game, Club club, boolean home, String side, LocalDate day,
            RandomSource root) {
        PoolRegion region = CandidatePools.regionOf(club);
        if (game == null || club == null || region == null || root == null) {
            return null;
        }
        RandomSource rng = root.fork("reserve:local:" + day + ":" + club.getId());
        Candidate best = null;
        int bestMark = 0;
        for (int i = 0; i < LOOKS; i++) {
            Candidate c = CandidateSources.pick(game, club, region.dataId(), null, rng.fork("look:" + i));
            if (c == null || c == best) {
                continue;
            }
            int mark = Trials.markOn(c.getPlayer(), "reserve:local:" + day + ":" + club.getId() + ":"
                    + c.getPlayer().getId(), root);
            if (mark > bestMark) {
                best = c;
                bestMark = mark;
            }
        }
        if (best == null || bestMark < STANDOUT_TENTHS) {
            return null;
        }
        Player p = best.getPlayer();
        LocalDateTime now = day.atTime(17, 0);
        ShortlistEntry e = Shortlists.arrive(game, club, p, ShortlistEntry.LOCAL,
                Shortlists.isHuman(game, club) ? ShortlistEntry.OFFERED : ShortlistEntry.LISTED, now);
        if (e == null) {
            return null;
        }
        e.setDetail(side);
        Observers.Observer trainer = null;
        for (Observers.Observer o : WatchTrips.watchers(game, club, root)) {
            if (Observers.TRAINER.equals(o.role())) {
                trainer = o;
                e.setSuggestedRole(o.role());
                e.setSuggestedBy(o.name());
            }
        }
        for (String key : Perception.present(game, club, home, null)) {
            Perception.watch(game, key, p, Perception.MATCH_MINUTES);
        }
        if (Shortlists.isHuman(game, club)) {
            String words = trainer != null ? CandidateSources.words(CandidateSources.view(game, root, trainer, p, best))
                    : "";
            String who = CandidateSources.name(p.getPerson());
            CandidateSources.post(game, club, now, CandidateSources.MSG_TIP,
                    LanguageModLoader.format("recruit_local_title", who),
                    LanguageModLoader.format("recruit_local_body", side, who, CandidateSources.position(p),
                            CandidateSources.age(p.getPerson(), now),
                            PerceptionStars.withText(LanguageModLoader.getValue(Trials.wordsKey(bestMark)),
                                    Trials.markStars(bestMark)),
                            words),
                    List.of(e));
        }
        return e;
    }
}
