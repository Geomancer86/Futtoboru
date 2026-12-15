package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * G-11: the authorities and the press announce era changes (EraProfile events) in the inbox. Each game day the
 * engine calls {@link #announce}; every event announced after the previous day up to today becomes one inbox message
 * (category AUTHORITY, sender = the event's authority, text from the {@code <key>.title/.body} language keys with
 * {0}.. filled from the event's args). The ids already announced are kept in the save, so an event is never sent
 * twice (a season jump sends each once, a reload sends none again). Announcements never block time: the data's
 * {@code mandatory} flag only raises the priority to URGENT (the proposal's decision 3 is still open).
 */
public final class EraEventScheduler {

    public static final String MESSAGE_TYPE = "ERA_EVENT";

    /** The era-event authority of a rule whose owner is not researched yet (data enum value {@code unknown}). */
    public static final String UNKNOWN_AUTHORITY = "unknown";

    private final EraProfile era;
    private final MessageManager messages;

    public EraEventScheduler(EraProfile era, MessageManager messages) {
        this.era = era;
        this.messages = messages;
    }

    /**
     * Delivers the events announced in ({@code previousDay}, {@code today}].
     *
     * @return the messages delivered, in announcement order
     */
    public List<Message> announce(SaveGame game, LocalDate previousDay, LocalDate today) {
        List<Message> out = new ArrayList<>();
        LocalDate start = game.getGameStartDate() == null ? null : game.getGameStartDate().toLocalDate();
        for (EraProfile.Event e : era.announcedBetween(previousDay, today)) {
            if (game.getAnnouncedEraEvents().contains(e.id()) || !e.clubOps().isEmpty()) {
                continue; // ER66-08: a club op tells its own news ({@link ClubDissolution})
            }
            game.getAnnouncedEraEvents().add(e.id());
            if (!reaches(game, e)) {
                continue; // ARG67R-05 (D80): an event of another country's competitions is not this career's news
            }
            if (start != null && e.announced().isBefore(start)) {
                continue; // history before the game began: folded into the baseline, not sent
            }
            if (e.silent()) {
                continue; // DC-06w2: an engine-only row (a placeholder era boundary) is never news
            }
            if (!reachesClub(game, e)) {
                continue; // REV-SCO65: another country's league rule is no news for this club
            }
            Message m = build(e, today);
            messages.deliverMessage(m);
            out.add(m);
            for (Message extra : followUps(game, e, today)) { // GP-13: a tactics hint and one club's answer
                messages.deliverMessage(extra);
                out.add(extra);
            }
        }
        return out;
    }

    /**
     * ARG67R-05: an era event reaches the career when its scope names the player's country (or none), and, scoped to
     * competitions, when one of them belongs to that country (a continental or unplaced competition reaches everyone).
     */
    public static boolean reaches(SaveGame game, EraProfile.Event e) {
        com.rndmodgames.futtoboru.data.Club mine = game.getCurrentClub();
        String country = mine == null || mine.getCountry() == null ? null : mine.getCountry().getDataId();
        if (country == null) {
            return true;
        }
        if (!e.countries().isEmpty() && !e.countries().contains(country)) {
            return false;
        }
        if (e.competitions().isEmpty()) {
            return true;
        }
        for (String c : e.competitions()) {
            String of = EraRules.competitionScope(c)[0];
            if (of == null || of.equals(country)) {
                return true;
            }
        }
        return false;
    }

    /**
     * REV-SCO65: an event scoped to competitions only (the Football League's one substitute) is for the clubs of those
     * competitions' country; the club's own country or its league's counts. A club-less desk, an event scoped to
     * countries (news of abroad) or a competition of no known country reaches everyone, as before.
     */
    static boolean reachesClub(SaveGame game, EraProfile.Event e) {
        com.rndmodgames.futtoboru.data.Club club = game.getCurrentClub();
        if (club == null || !e.countries().isEmpty() || e.competitions().isEmpty()) {
            return true;
        }
        java.util.Set<String> mine = new java.util.HashSet<>();
        if (club.getCountry() != null && club.getCountry().getDataId() != null) {
            mine.add(club.getCountry().getDataId());
        }
        com.rndmodgames.futtoboru.data.League league = com.rndmodgames.futtoboru.engine.season.Leagues.of(game, club);
        if (league != null && league.getCountryDataId() != null) {
            mine.add(league.getCountryDataId());
        }
        for (String c : e.competitions()) {
            String country = EraRules.competitionScope(c)[0];
            if (country == null || mine.isEmpty() || mine.contains(country)) {
                return true;
            }
        }
        return false;
    }

    /** GP-13: the hint's key suffix and the answer's, both optional language keys of an event ({@code <key>.hint.title}) */
    public static final String HINT = ".hint";
    public static final String RESPONSE = ".response";
    public static final String HINT_TYPE = "ERA_HINT";

    /**
     * GP-13: on the day a law changes, a letter of what it means for the team sheet ({@code <key>.hint.title/.body}) and
     * a news line of how one AI club answered ({@code <key>.response.title/.body}, {0} = the club): both only when the
     * bundle words them, so an event with no hint sends nothing more. The AI reads the same rule through the era
     * parameters; the club named is the first other club of the player's league in a day-stable order.
     */
    static List<Message> followUps(SaveGame game, EraProfile.Event e, LocalDate today) {
        List<Message> out = new ArrayList<>();
        if (e.messageKey() == null) {
            return out;
        }
        if (LanguageModLoader.hasValue(e.messageKey() + HINT + TITLE)) {
            Message m = build(e, today);
            m.setCategory(MessageCategory.LEAGUE);
            m.setMessageType(HINT_TYPE);
            m.setSender(null);
            m.setTitle(LanguageModLoader.getValue(e.messageKey() + HINT + TITLE));
            m.setPlainTextMessage(LanguageModLoader.getValue(e.messageKey() + HINT + BODY));
            out.add(m);
        }
        String club = LanguageModLoader.hasValue(e.messageKey() + RESPONSE + TITLE) ? respondingClub(game, e) : null;
        if (club != null) {
            Message m = build(e, today);
            m.setCategory(MessageCategory.LEAGUE);
            m.setMessageType(HINT_TYPE);
            m.setSender(null);
            m.setTitle(LanguageModLoader.format(e.messageKey() + RESPONSE + TITLE, club));
            m.setPlainTextMessage(LanguageModLoader.format(e.messageKey() + RESPONSE + BODY, club));
            out.add(m);
        }
        return out;
    }

    /** the AI club that answers a rule change: a stable pick (by the event's id) among the other clubs of the player's league */
    static String respondingClub(SaveGame game, EraProfile.Event e) {
        com.rndmodgames.futtoboru.data.Club mine = game.getCurrentClub();
        com.rndmodgames.futtoboru.data.League league = mine == null ? null
                : com.rndmodgames.futtoboru.engine.season.Leagues.of(game, mine);
        if (league == null || league.getLeagueClubs() == null) {
            return null;
        }
        List<String> names = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.Club c : league.getLeagueClubs()) {
            if (c != null && c != mine && c.getName() != null) {
                names.add(c.getName());
            }
        }
        if (names.isEmpty()) {
            return null;
        }
        java.util.Collections.sort(names);
        return names.get(Math.floorMod(e.id().hashCode(), names.size()));
    }

    private static final String TITLE = ".title";
    private static final String BODY = ".body";

    private static String text(EraProfile.Event e, String part, Object[] args) {
        return LanguageModLoader.format(e.messageKey() + part, args);
    }

    static Message build(EraProfile.Event e, LocalDate today) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MESSAGE_TYPE);
        // DC-AUTH-UNKNOWN: an event whose owner is unresearched names no body (no "the FA announces"); the secretary relays it
        m.setSender(UNKNOWN_AUTHORITY.equals(e.authority()) ? null : e.authority());
        m.setActionData(e.id());
        m.setPriority(e.mandatory() ? MessagePriority.URGENT
                : "LOW".equals(e.priority()) ? MessagePriority.LOW : MessagePriority.NORMAL);
        Object[] args = e.messageArgs().toArray();
        m.setTitle(text(e, TITLE, args));
        m.setPlainTextMessage(text(e, BODY, args));
        m.setMessageTime(today.atStartOfDay());
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setIsMandatory(false);
        return m;
    }
}
