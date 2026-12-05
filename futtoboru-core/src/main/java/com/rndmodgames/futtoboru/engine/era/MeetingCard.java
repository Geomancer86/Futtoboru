package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * W-06: the data of the Authorities page's "Meeting" card: the next meeting the club has a seat at, the motions before
 * it with their pressure in words + stars (D46), and the last result. Null in Sandbox (it never meets) and when there
 * is neither a seat nor a result to show.
 */
public record MeetingCard(String bodyId, String bodyName, LocalDate next, boolean ceremonial,
        List<Delegate.Item> motions, LocalDate lastDate, String lastBody, List<Minutes.Entry> lastResult) {

    /** The card of {@code game}, or null when there is nothing to show. */
    public static MeetingCard of(SaveGame game) {
        return of(game, Meetings.data(), EraRules.loadedProfile());
    }

    static MeetingCard of(SaveGame game, LivingHistoryData data, EraProfile era) {
        if (game == null || game.getGameDate() == null || game.getCurrentClub() == null
                || WorldOptions.worldMode(game) == WorldMode.SANDBOX) {
            return null;
        }
        LocalDate today = game.getGameDate().toLocalDate();
        Body nextBody = null;
        LocalDate nextDate = null;
        for (Body b : data.meetingBodies()) {
            LocalDate d = b.meeting(today.getYear());
            if (d.isBefore(today)) {
                d = b.meeting(today.getYear() + 1);
            }
            if (d.isBefore(b.from())) {
                continue; // not founded yet
            }
            if (Delegate.seatClub(game, b, d) != null && (nextDate == null || d.isBefore(nextDate))) {
                nextBody = b;
                nextDate = d;
            }
        }
        // the last result: Living reads the meeting log ("date body"), Historical the delegate's book ("minutes date body")
        boolean living = Meetings.living(game);
        Map<String, String> source = living ? game.getMeetingLog() : game.getDelegateBook();
        LocalDate lastDate = null;
        String lastBody = null;
        List<Minutes.Entry> last = List.of();
        for (Map.Entry<String, String> kv : source.entrySet()) {
            String[] k = kv.getKey().split(" ");
            int at = living ? 0 : 1;
            if (k.length != at + 2 || (!living && !"minutes".equals(k[0]))) {
                continue;
            }
            LocalDate d;
            try {
                d = LocalDate.parse(k[at]);
            } catch (DateTimeParseException ex) {
                continue;
            }
            if (!d.isAfter(today) && (lastDate == null || !d.isBefore(lastDate))) {
                lastDate = d;
                lastBody = k[at + 1];
                last = Minutes.parse(kv.getValue());
            }
        }
        if (nextBody == null && lastDate == null) {
            return null;
        }
        List<Delegate.Item> motions = List.of();
        if (nextBody != null) {
            Delegate.Brief b = Delegate.brief(game, data, era, nextBody.id(), nextDate.getYear());
            if (b != null) {
                motions = b.motions();
            }
        }
        return new MeetingCard(nextBody == null ? null : nextBody.id(), nextBody == null ? null : nextBody.name(),
                nextDate, Delegate.ceremonial(game), motions, lastDate, lastBody, last);
    }
}
