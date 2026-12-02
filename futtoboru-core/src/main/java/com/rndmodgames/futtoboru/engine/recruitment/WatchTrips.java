package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.data.recruitment.WatchTrip;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.ObserverView;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SCT-01: "send a man to watch him". The trainer or a committee man (never a "scout": no such post before 1900) goes
 * to see a candidate play, the fare is booked at once (by distance, placeholder D30), and on the next Monday he is
 * back: ninety minutes are added to what he has seen ({@link Perception#watch}), so his range narrows, and the
 * player's club gets his report by letter. The AI clubs send their trainer to watch their first choice before an
 * offer, through {@link #send} and the same fare (D31). No random draw is made here: the narrowing comes from
 * {@link Perception}'s own named draws.
 */
public final class WatchTrips {

    public static final String MSG_WATCH = "RECRUIT_WATCH_REPORT";
    private static final String LEVEL_KEY = "opinion_level_";
    /** the minutes one trip adds: a whole match (rule) */
    public static final float MINUTES = Perception.MATCH_MINUTES;
    /** fare in pence by distance: a man of the club's own region (placeholder, D30) */
    public static final int FARE_NEAR = 24;
    /** same country, another region (placeholder) */
    public static final int FARE_COUNTRY = 72;
    /** another country (placeholder) */
    public static final int FARE_FAR = 180;

    private WatchTrips() {
    }

    /** @return who may go: the trainer, then the committee men (the secretary is the player; the captain plays) */
    public static List<Observers.Observer> watchers(SaveGame game, Club club, RandomSource root) {
        List<Observers.Observer> out = new ArrayList<>();
        for (Observers.Observer o : Observers.of(game, club, root)) {
            if (Observers.TRAINER.equals(o.role()) || Observers.COMMITTEE.equals(o.role())) {
                out.add(o);
            }
        }
        return out;
    }

    /** @return the fare in pence from the club to where the man plays */
    public static int farePence(SaveGame game, Club club, Player man) {
        PoolRegion own = CandidatePools.regionOf(club);
        String id = man != null ? Perception.regionOfPlayer(game, man) : null;
        PoolRegion there = id == null || DatabaseLoader.getInstance().getRecruitmentData() == null ? null
                : DatabaseLoader.getInstance().getRecruitmentData().getPools().get(id);
        if (own == null || there == null) {
            return FARE_COUNTRY;
        }
        if (own.dataId().equals(there.dataId())) {
            return FARE_NEAR;
        }
        return own.country() != null && own.country().equals(there.country()) ? FARE_COUNTRY : FARE_FAR;
    }

    /** @return the trip on its way for this club and man, or null */
    public static WatchTrip pending(SaveGame game, Long club, Long player) {
        for (WatchTrip t : game.getWatchTrips()) {
            if (!t.isDone() && club != null && club.equals(t.getClub()) && player != null
                    && player.equals(t.getPlayer())) {
                return t;
            }
        }
        return null;
    }

    /** @return true when this observer has seen the man for a whole match or more */
    public static boolean hasSeen(SaveGame game, Observers.Observer o, Player man) {
        return Perception.minutes(game, o, man, Perception.candidateOf(game, man)) >= MINUTES;
    }

    /** the Monday after {@code now} (a trip sent on a Monday is back the next one) */
    static LocalDateTime backOn(LocalDateTime now) {
        return now.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    /**
     * Sends {@code observerKey} to watch the man: the fare is booked now, once.
     *
     * @return the trip, or null when the man or watcher is not allowed, a trip is already on its way, or the club
     *         cannot pay ({@link CandidateSources#canAfford})
     */
    public static WatchTrip send(SaveGame game, Club club, Player man, String observerKey, LocalDateTime now,
            RandomSource root) {
        if (game == null || club == null || club.getId() == null || man == null || man.getId() == null
                || observerKey == null || now == null || Perception.isOwn(game, man)
                || pending(game, club.getId(), man.getId()) != null) {
            return null;
        }
        Observers.Observer who = null;
        for (Observers.Observer o : watchers(game, club, root)) {
            if (o.key().equals(observerKey)) {
                who = o;
            }
        }
        int fare = farePence(game, club, man);
        if (who == null || !CandidateSources.canAfford(club, fare)) {
            return null;
        }
        Shortlists.book(club, fare, now);
        WatchTrip trip = new WatchTrip(club.getId(), man.getId(), who.key(), who.role(), who.name(), now, backOn(now),
                fare);
        game.getWatchTrips().add(trip);
        return trip;
    }

    /**
     * The AI side (D31): the club's trainer is sent to see its first choice before an offer, when he has not seen him
     * (in the stored exposure or the club's own matches, {@link ClubJudges}) and the club can pay the fare.
     *
     * @return true when a trip is on its way (the offer waits for his report)
     */
    static boolean trainerWatches(SaveGame game, Club club, Player man, LocalDateTime now, RandomSource root,
            ClubJudges judges) {
        if (pending(game, club.getId(), man.getId()) != null) {
            return true;
        }
        for (Observers.Observer o : watchers(game, club, root)) {
            if (Observers.TRAINER.equals(o.role())) {
                // SCT-03: what he has seen includes the club's own matches against the man
                return !judges.hasSeen(o, man) && send(game, club, man, o.key(), now, root) != null;
            }
        }
        return false;
    }

    /** Monday: every trip due is over; the watcher's ninety minutes count and the player's club reads his report. */
    public static void daily(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null || game.getWatchTrips().isEmpty()) {
            return;
        }
        for (WatchTrip t : new ArrayList<>(game.getWatchTrips())) {
            if (t.isDone() || t.getDue() == null || t.getDue().isAfter(now)) {
                continue;
            }
            t.setDone(true);
            Player man = Shortlists.man(game, t.getPlayer());
            if (man == null) {
                continue;
            }
            Perception.watch(game, t.getObserver(), man, MINUTES);
            Club club = game.getClubById(t.getClub());
            if (club != null && Shortlists.isHuman(game, club)) {
                report(game, club, t, man, now, root);
            }
        }
    }

    private static void report(SaveGame game, Club club, WatchTrip t, Player man, LocalDateTime now,
            RandomSource root) {
        Person person = man.getPerson();
        String who = person != null ? ((person.getName() == null ? "" : person.getName()) + " "
                + (person.getLastname() == null ? "" : person.getLastname())).trim() : "?";
        String role = LanguageModLoader.getValue(CandidateSources.ROLE_KEY + t.getRole());
        Perception.Report report = Perception.report(game, man, root);
        boolean keeper = Perception.isKeeper(man);
        Map<Attr, Range> ranges = null;
        for (ObserverView v : report.observers()) {
            if (v.observer().key().equals(t.getObserver())) {
                ranges = v.ranges();
            }
        }
        String title = LanguageModLoader.format("watch_trip_letter_title", role, t.getName(), who);
        String body;
        if (ranges == null) { // he has left the club's service since
            body = LanguageModLoader.format("watch_trip_letter_lapsed", role, t.getName(), who);
        } else {
            Float ability = CandidateOpinions.ability(ranges, keeper);
            StringBuilder words = new StringBuilder();
            for (String key : Perception.phraseKeys(ranges, keeper)) {
                words.append(words.length() == 0 ? "" : LanguageModLoader.getValue("perceive_join"))
                        .append(LanguageModLoader.getValue(key));
            }
            String conf = Perception.confidenceKey(ranges, keeper);
            body = LanguageModLoader.format("watch_trip_letter_body", role, t.getName(), who,
                    com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.withText(
                            LanguageModLoader.getValue(LEVEL_KEY + CandidateOpinions.level(ability)),
                            com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.onScale(
                                    CandidateOpinions.abilityRange(ranges, keeper), CandidateOpinions.LEVEL_CUTS)),
                    conf != null ? LanguageModLoader.getValue(conf) : "?", words.toString());
        }
        Message m = new Message();
        m.setId(game.getIdAllocator().nextId());
        m.setCategory(MessageCategory.RECRUITMENT);
        m.setMessageType(MSG_WATCH);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setMessageTime(now);
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.SHORTLIST);
        m.setIsRead(false);
        m.setIsDeleted(false);
        game.getAllMessages().add(m);
    }
}
