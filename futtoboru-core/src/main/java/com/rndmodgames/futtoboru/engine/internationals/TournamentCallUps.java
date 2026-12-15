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
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * H-14b (D82 Q-10), generalised by H-14d (D80): the squads of an international tournament ({@link Tournament}, the 1966
 * World Cup or any other by data). The notice, squad size, quota and reputation gain are the competition's
 * {@link NationalData.Rules} ({@link #NOTICE_DAYS} is the placeholder default). Days of notice before
 * the first day each finalist's selectors name {@code squad} men from the best of its nationality in every club of the game (the
 * player's and the AI's alike, D31), by position; the player's secretary gets one letter naming his men. From the
 * first day to the day their side goes out the men are away (not for matches, friendlies or tours); on return a man
 * who played gains reputation, more for the winners and the finalists, with a news line for the player's men. A
 * country with too few men in the game simply takes none from the clubs (its side is made up of generated men).
 */
public final class TournamentCallUps {

    public static final String MSG = "WORLD_CUP";

    /** The match kind whose squad size, cap and quota a selection row may name for a tournament. */
    static final String KIND = "finals";

    /** Placeholder (D30) default, overridden by the competition record: days between the selectors' letter and the first day. */
    static final int NOTICE_DAYS = NationalData.Rules.DEFAULT.noticeDays();

    /**
     * Placeholder (D30): an edition longer than this many days (home and away over months) is not one long hold: its
     * men are away from {@link #ASSEMBLE_DAYS} before each of their side's matches to the match day, and play for
     * their clubs in between.
     */
    static final int SPREAD_DAYS = 31;
    /** Placeholder (D30): days the men join their side before a match of a spread edition. */
    static final int ASSEMBLE_DAYS = 2;

    private TournamentCallUps() {
    }

    /** NAT-FMT-COPA: true when the edition runs over more than {@link #SPREAD_DAYS} days. */
    static boolean spread(Tournament.Result cup) {
        return java.time.temporal.ChronoUnit.DAYS.between(cup.opens(), cup.closes()) > SPREAD_DAYS;
    }

    public static void daily(SaveGame game, LocalDateTime today, MessageManager messages) {
        if (game == null || today == null || game.getSeed() == null) {
            return;
        }
        for (Tournament.Result cup : Tournament.all(game)) {
            if (cup.roundRobin()) {
                continue; // NAT-10: a round-robin (the Home Championship) is no finals squad
            }
            daily(game, today, messages, cup, CallUps::countryName);
        }
    }

    /** One day's step on a given tournament (every club). */
    public static void daily(SaveGame game, LocalDateTime today, MessageManager messages, Tournament.Result cup,
            Function<String, String> countryName) {
        LocalDate day = today.toLocalDate();
        LocalDate opens = cup.opens();
        List<Club> clubs = NationalCapped.uniqueClubs(game, day);
        boolean any = false;
        for (Club club : clubs) {
            for (Player p : men(club)) {
                String side = p.getWorldCupSide();
                if (side == null || !cup.finalist(side)) {
                    continue; // a man called up to another tournament is that tournament's
                }
                any = true;
                LocalDate out = exit(cup, side);
                if (out == null || day.isAfter(out)) {
                    returned(game, club, p, cup, side, messages, countryName);
                } else if (spread(cup)) {
                    // NAT-FMT-COPA: an edition spread over months holds its men only around each match day
                    LocalDate next = cup.nextMatch(side, day);
                    if (next != null && !day.isBefore(next.minusDays(ASSEMBLE_DAYS))) {
                        p.setAwayUntil(next.atTime(23, 59, 59));
                    }
                } else if (!day.isBefore(opens)) {
                    p.setAwayUntil(out.atTime(23, 59, 59));
                }
            }
        }
        if (!any && !day.isBefore(opens.minusDays(cup.rules().noticeDays())) && day.isBefore(opens)) {
            choose(game, clubs, cup, messages, countryName);
        }
    }

    /**
     * The day {@code country}'s side goes out: its last match (the final for the finalists); NAT-08: on a saved
     * edition, while the side is still in, the tournament's last day.
     */
    static LocalDate exit(Tournament.Result cup, String country) {
        return cup.exit(country);
    }

    private static void choose(SaveGame game, List<Club> clubs, Tournament.Result cup, MessageManager messages,
            Function<String, String> countryName) {
        LocalDateTime when = cup.opens().atStartOfDay();
        List<Club> pool = CallUps.withMen(game, clubs);
        for (String country : cup.sides()) {
            List<Player> side = squad(pool, country, when, cup.rules());
            for (int i = 0; i < side.size(); i++) {
                side.get(i).setWorldCup(country, i < cup.rules().players());
            }
            if (messages != null && country.equals(NationalJob.country(game))) {
                messages.deliverMessage(squadLetter(game, cup, country, pool, side, countryName)); // NAT66B-07
            }
        }
        Club mineClub = game.getCurrentClub();
        if (mineClub == null || messages == null) {
            return;
        }
        List<Player> mine = new ArrayList<>();
        for (Player p : men(mineClub)) {
            if (p.getWorldCupSide() != null) {
                mine.add(p);
            }
        }
        if (!mine.isEmpty()) {
            StringBuilder names = new StringBuilder();
            for (Player p : mine) {
                names.append("\n").append(LanguageModLoader.format("msg_wc_callup_line", full(p),
                        countryName.apply(p.getWorldCupSide())));
            }
            messages.deliverMessage(letter(LanguageModLoader.format("msg_wc_callup_title", mine.size()),
                    LanguageModLoader.format("msg_wc_callup_text", cup.opens().toString()) + names));
        }
    }

    /** NAT66B-07: the manager's own letter naming the squad the selectors chose for the finals (as for a match of the calendar). */
    static Message squadLetter(SaveGame game, Tournament.Result cup, String country, List<Club> pool, List<Player> side,
            Function<String, String> countryName) {
        StringBuilder men = new StringBuilder();
        for (Player p : side) {
            Club club = null;
            for (Club c : pool) {
                if (c.getPlayers() != null && c.getPlayers().contains(p)) {
                    club = c;
                    break;
                }
            }
            men.append(LanguageModLoader.format("nat_squad_letter_man", LetterTokens.player(p, full(p)),
                    club == null || club.getName() == null ? "" : LetterTokens.club(club))).append('\n');
        }
        if (men.length() == 0) {
            men.append(LanguageModLoader.getValue("nat_squad_letter_none")).append('\n');
        }
        String name = cup.name(cup.opens());
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(NationalJob.MSG_SQUAD);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("nat66fb_wc_squad_title", countryName.apply(country), name));
        LetterTokens.set(m, LanguageModLoader.format("nat66fb_wc_squad_text", CallUps.linked(country, countryName), name,
                GameFormat.mediumDate(cup.opens())) + "\n\n" + men.toString().stripTrailing());
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** The squad of {@code country} by {@link NationalSelection}: the row's size, cap and quota, else the competition's. */
    static List<Player> squad(List<Club> clubs, String country, LocalDateTime when, NationalData.Rules rules) {
        NationalData.Selection row = CallUps.rule(CallUps.national(), country, when.toLocalDate());
        NationalSelection.Params params = NationalSelection.Params.of(row == null ? null : row.rules(), KIND,
                rules.squad(), 0, rules.quota(), 0);
        List<Player> out = new ArrayList<>();
        for (NationalSelection.Chosen c : NationalSelection.choose(clubs, country, when.toLocalDate(), params,
                p -> false).men()) {
            out.add(c.player());
        }
        return out;
    }

    private static void returned(SaveGame game, Club club, Player p, Tournament.Result cup, String side,
            MessageManager messages, Function<String, String> countryName) {
        Person person = p.getPerson();
        int gain = 0;
        if (p.isWorldCupPlayed() && person != null) {
            int[] g = cup.rules().gain();
            gain = side.equals(cup.winner()) ? g[0] : side.equals(cup.runnerUp()) ? g[1]
                    : reached(cup, side, "semi-final") || reached(cup, side, "third-place") ? g[2]
                            : reached(cup, side, "quarter-final") || reached(cup, side, "group2")
                                    || reached(cup, side, "round-of-16") ? g[3] : g[4];
            int rep = person.getReputation() != null ? person.getReputation() : 50;
            person.setReputation(Math.min(100, rep + gain));
        }
        p.setAwayUntil(null);
        p.setWorldCup(null, false);
        if (messages != null && club == game.getCurrentClub() && gain > 0) {
            String country = countryName.apply(side);
            messages.deliverMessage(letter(LanguageModLoader.format("msg_wc_return_title", full(p), country),
                    LanguageModLoader.format("msg_wc_return_text", full(p), country, gain)));
        }
    }

    private static boolean reached(Tournament.Result cup, String side, String stage) {
        for (Tournament.Played m : cup.stage(stage)) {
            if (side.equals(m.home()) || side.equals(m.away())) {
                return true;
            }
        }
        return false;
    }

    private static Message letter(String title, String text) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    public static String full(Player p) {
        Person person = p.getPerson();
        if (person == null) {
            return String.valueOf(p.getId());
        }
        return ((person.getName() == null ? "" : person.getName()) + " "
                + (person.getLastname() == null ? "" : person.getLastname())).trim();
    }

    private static List<Player> men(Club club) {
        List<Player> out = new ArrayList<>();
        if (club != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null) {
                    out.add(p);
                }
            }
        }
        return out;
    }
}
