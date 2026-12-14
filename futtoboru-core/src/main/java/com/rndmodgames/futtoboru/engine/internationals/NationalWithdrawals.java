package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT66C-02 (D88, D31): a man called up and then hurt before he joins the side withdraws, and the selectors call up the
 * next man in his place (the named squad first, for the player's side). The player's side gets a short letter naming
 * who withdrew and who replaces him; no man leaves the squad silently. Every side alike (AI sides replace without a letter).
 */
public final class NationalWithdrawals {

    public static final String MSG_WITHDRAWN = "NAT_WITHDRAWN";

    private NationalWithdrawals() {
    }

    /** One withdrawal: the man, his club, the fixture, and the man called in his place (null: none could be found). */
    public record Withdrawal(Player man, Club club, CallUps.Fixture fixture, String country, Player replacement,
            Club replacementClub) {
    }

    /**
     * The day's step: withdraws the called-up men of {@code fixtures} who are hurt past the match day and have not joined,
     * calls a replacement for each, and sends the player's side a letter.
     *
     * @return the withdrawals of the day
     */
    static List<Withdrawal> daily(SaveGame game, LocalDateTime today, MessageManager messages, List<CallUps.Fixture> fixtures,
            List<Club> clubs, AwayWindows windows, Function<String, String> countryName) {
        List<Withdrawal> out = new ArrayList<>();
        if (game == null || today == null || fixtures == null || fixtures.isEmpty() || clubs == null) {
            return out;
        }
        LocalDate day = today.toLocalDate();
        List<Club> pool = null;
        String mine = NationalJob.country(game);
        for (Club club : clubs) {
            if (club == null || club.getPlayers() == null) {
                continue;
            }
            for (Player p : new ArrayList<>(club.getPlayers())) {
                if (p == null || p.getCallUpMatch() == null || p.isCallUpActive() || p.getInjury() == null) {
                    continue;
                }
                CallUps.Fixture f = find(fixtures, p.getCallUpMatch());
                if (f == null || f.date().isBefore(day) || NationalRecord.has(game, f.id()) || !hurtOn(p, f.date())) {
                    continue;
                }
                String country = NationalSelection.nationality(p);
                p.setCallUp(null, null);
                p.setCallUpWindow(null, null);
                pool = pool != null ? pool : CallUps.withMen(game, clubs);
                CallUps.Pick in = replacement(game, pool, f, country);
                if (in != null) {
                    AwayWindows.Span span = windows.span(f, country);
                    boolean matchDayOnly = span.assemble().equals(f.date()) && span.release().equals(f.date());
                    in.player().setCallUp(f.date().atStartOfDay(), f.id());
                    in.player().setCallUpWindow(matchDayOnly ? null : span.assemble().atStartOfDay(),
                            matchDayOnly ? null : span.release().atStartOfDay());
                }
                Withdrawal w = new Withdrawal(p, club, f, country, in == null ? null : in.player(),
                        in == null ? null : in.club());
                out.add(w);
                if (messages != null && country != null && country.equals(mine)) {
                    messages.deliverMessage(letter(w, countryName));
                }
            }
        }
        return out;
    }

    /** True when his injury keeps him out on {@code match day} (no end date: hurt for good). */
    static boolean hurtOn(Player p, LocalDate matchDay) {
        return p.getInjury() != null && (p.getInjury().getUntil() == null
                || p.getInjury().getUntil().toLocalDate().isAfter(matchDay));
    }

    private static CallUps.Fixture find(List<CallUps.Fixture> fixtures, String id) {
        for (CallUps.Fixture f : fixtures) {
            if (id.equals(f.id())) {
                return f;
            }
        }
        return null;
    }

    private static CallUps.Pick replacement(SaveGame game, List<Club> pool, CallUps.Fixture f, String country) {
        if (country == null) {
            return null;
        }
        NationalData nat = CallUps.national();
        for (CallUps.Pick pick : NationalPool.picks(game, pool, f, country, nat,
                CallUps.managerNudge(game, nat, f, country))) {
            if (pick.player().getInjury() == null) {
                return pick;
            }
        }
        return null;
    }

    /** The letter to the national manager: who withdrew and who takes his place. */
    static Message letter(Withdrawal w, Function<String, String> countryName) {
        CallUps.Fixture f = w.fixture();
        String opponent = w.country().equals(f.home()) ? f.away() : f.home();
        String date = GameFormat.mediumDate(f.date());
        String man = CallUps.fullName(w.man());
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_WITHDRAWN);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("nat66c_withdrawn_title", countryName.apply(opponent) + ", " + date, man));
        String out = LetterTokens.player(w.man(), man);
        String why = LanguageModLoader.getValue("nat66c_withdrawn_hurt");
        String text = w.replacement() == null
                ? LanguageModLoader.format("nat66c_withdrawn_text_none", out, CallUps.linked(opponent, countryName), date, why)
                : LanguageModLoader.format("nat66c_withdrawn_text", out, CallUps.linked(opponent, countryName), date, why,
                        LetterTokens.player(w.replacement(), CallUps.fullName(w.replacement())));
        LetterTokens.set(m, text);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
