package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL67-04 (D89, D31): the AI clubs write to a player who holds office. A member club of one of the executive's voting
 * blocs asks him to press for what its bloc needs most ({@link Needs#top}), with the why in words and stars. A letter
 * is drawn once a month at a placeholder rate (D30); no body, country, bloc or year is named here (D80). Information
 * only: it gives the secretary a reason to lobby the bloc, nothing is decided by it.
 */
public final class ClubAsks {

    public static final String MSG_ASK = "ASM_CLUBASK";
    /** the chance each month that a club writes to a player in office (placeholder, D30) */
    static final double RATE = 0.35;

    private ClubAsks() {
    }

    /** The day step for a body where the player sits on the executive or holds the chair; the letter sent, or none. */
    static List<Message> daily(SaveGame game, LivingHistoryData data, Body body, Office exec, LocalDate today,
            RandomSource rng, MessageManager messages) {
        List<Message> sent = new ArrayList<>();
        if (today.getDayOfMonth() != 10 || exec == null || game.getCurrentClub() == null) {
            return sent;
        }
        LivingHistoryData.Electorate e = exec.electorateOn(today);
        Country c = OfficeHolders.countryOf(data, body, today);
        String sentKey = "clubask/" + body.id() + "/" + today.getYear() + "-" + today.getMonthValue();
        if (e == null || c == null || PoliticsState.read(game).sent().containsKey(sentKey)) {
            return sent;
        }
        RandomSource r = rng.fork("clubask:" + body.id() + ":" + today.getYear() + "-" + today.getMonthValue());
        if (r.nextDouble() >= RATE) {
            return sent;
        }
        List<String> blocs = new ArrayList<>();
        for (LivingHistoryData.Voter v : e.voters()) {
            if ("bloc".equals(v.kind())) {
                blocs.add(v.of());
            }
        }
        if (blocs.isEmpty()) {
            return sent;
        }
        String bloc = blocs.get(r.nextInt(blocs.size()));
        List<Club> clubs = new ArrayList<>();
        for (Club club : Blocs.clubs(game, c.getDataId(), bloc, today)) {
            if (!club.getId().equals(game.getCurrentClub().getId())) {
                clubs.add(club);
            }
        }
        Map<String, Double> needs = Needs.of(game, c.getDataId(), bloc, today);
        String dim = Needs.top(needs);
        if (clubs.isEmpty() || dim == null) {
            return sent;
        }
        Club from = clubs.get(r.nextInt(clubs.size()));
        PoliticsState.of(game).sent().put(sentKey, today.toString());
        String what = OfficeHolders.needWord(dim, today);
        String why = LanguageModLoader.format("fixpol67_ask_why", OfficeHolders.word("asm_bloc_", bloc),
                Needs.words(dim, needs.get(dim), Needs.knowledge(game, bloc, today), today));
        Message m = Presidency.letter(MSG_ASK, body.id(),
                LanguageModLoader.format("fixpol67_ask_title", from.getName()),
                LanguageModLoader.format("fixpol67_ask_text", from.getName(), Bodies.nameOf(data, body, today), what)
                        + "\n\n" + why,
                from.getId() + "|" + bloc + "|" + dim, today);
        if (messages != null) {
            messages.deliverMessage(m);
        }
        sent.add(m);
        return sent;
    }
}
