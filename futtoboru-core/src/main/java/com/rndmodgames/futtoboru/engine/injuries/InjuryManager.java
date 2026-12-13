package com.rndmodgames.futtoboru.engine.injuries;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.Treatment;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * G-02: injuries outlast the match. After a recorded match the hurt men get their days out ({@link PlayerInjury});
 * every day the recovery clears the ones that are over. Every club alike (D31); only the player's club gets letters.
 *
 * <p>Trainer: 1888 clubs had a trainer (fitness and rubbing down, RECRUITMENT_1888-1900.md 6.3); G-09: his skill takes
 * a little off a man's days out ({@code engine.training.Training#recoveryDays}).
 */
public final class InjuryManager {

    public static final String MSG_INJURY = "INJURY";
    public static final String MSG_FIT_AGAIN = "INJURY_FIT";
    /** MED-01: a treatment's news (the committee chose, a man played through it broke down). */
    public static final String MSG_TREATMENT = "INJURY_TREATMENT";

    private InjuryManager() {
    }

    /** The day a match counts from: its own date, else the game's. */
    static LocalDateTime dayOf(Match match, SaveGame game) {
        return match.getMatchDateTime() != null ? match.getMatchDateTime() : game.getGameDate();
    }

    /**
     * Gives the men hurt in the match their days out (a knock of 0 days: none) and writes the player's club its
     * injury letter. Called once per match by the recorder.
     */
    public static void applyAfterMatch(SaveGame game, Match match, MessageManager messages) {
        applyAfterMatch(game, match, messages, DatabaseLoader.getRandom());
    }

    /**
     * MED-01: as above; each man out for days gets a treatment ({@link Treatments}): the player's club chooses in the
     * letter, an AI club at once. {@code root} gives the draw of whether a treatment goes wrong.
     */
    public static void applyAfterMatch(SaveGame game, Match match, MessageManager messages, RandomSource root) {
        if (game == null || match == null) {
            return;
        }
        LocalDateTime day = dayOf(match, game);
        side(game, match, game.getClubById(match.getHomeClubId()), match.getHomeInjuries(), day, messages, root);
        side(game, match, game.getClubById(match.getAwayClubId()), match.getAwayInjuries(), day, messages, root);
    }

    private static void side(SaveGame game, Match match, Club club, List<MatchInjury> injuries, LocalDateTime day,
            MessageManager messages, RandomSource root) {
        if (club == null || injuries == null || injuries.isEmpty()) {
            return;
        }
        boolean human = club == game.getCurrentClub();
        LocalDateTime today = game.getGameDate() != null ? game.getGameDate() : day;
        List<Treatment> open = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        for (MatchInjury i : injuries) {
            Player p = playerOf(club, i.getPersonId());
            InjuryKind kind = i.lastingKind(); // MATCH-03: a man whose injury got worse is out as carried off
            if (p == null || kind == null) {
                continue;
            }
            int days = i.getDaysOut() != null ? i.getDaysOut() : 0;
            // G-09: the club's trainer takes a little off (rubbing down and care; nothing off at the lowest skill)
            days = com.rndmodgames.futtoboru.engine.training.Training.recoveryDays(game, club, days,
                    com.rndmodgames.futtoboru.engine.training.TrainingRules.of(DatabaseLoader.getInstance()));
            // MGR-09: a physio takes more off (no physio: nothing moves)
            days = com.rndmodgames.futtoboru.engine.jobs.StaffPosts.physioDays(game, club, days);
            days = com.rndmodgames.futtoboru.engine.internationals.NationalStaff.sideDays(game, p, days); // NAT-16
            days = Constitution.scaleDays(p, days); // VH-3a: a delicate man takes longer, a hardy one less
            i.setDaysOut(days); // S-02: the match's record says the days he is really out (as the letter does)
            if (days > 0) {
                p.setInjury(new PlayerInjury(kind, day.toLocalDate().atStartOfDay(), days, match.getId()));
                // MED-01: his treatment; an AI club chooses now and the record says the days it gave
                Treatment t = Treatments.open(game, club, p, kind, day, days, match.getId(), root, human, today,
                        messages);
                if (t.isOpen()) {
                    open.add(t);
                } else {
                    i.setDaysOut(Treatments.recordDays(t));
                }
            }
            lines.add(line(p, i, days, day, replaced(match, club, p, kind)));
        }
        if (messages != null && human && !lines.isEmpty()) {
            Message letter = injuryLetter(game, match, club, lines, day);
            if (!open.isEmpty()) {
                LetterTokens.append(letter, "\n\n" + LanguageModLoader.format(
                        "treat_letter_ask", GameFormat.mediumDate(open.get(0).getDecideBy().toLocalDate())));
                ReplyMarks.mark(letter, open.get(0).getDecideBy().toLocalDate());
            }
            messages.deliverMessage(letter);
            for (Treatment t : open) {
                t.setLetterId(letter.getId());
            }
        }
    }

    /** FIX-MATCHREV: true when a substitute came on for this passenger (he did not play on to the whistle) */
    static boolean replaced(Match match, Club club, Player p, InjuryKind kind) {
        if (kind != InjuryKind.PASSENGER || match == null || club == null || p == null || p.getId() == null) {
            return false;
        }
        for (com.rndmodgames.futtoboru.data.Substitution s : match.getSubstitutions()) {
            if (s != null && club.getId().equals(s.getClubId()) && p.getId().equals(s.getOffId())) {
                return true;
            }
        }
        return false;
    }

    private static String line(Player p, MatchInjury i, int days, LocalDateTime day, boolean replaced) {
        String name = nameOf(p);
        String kind = LanguageModLoader.getValue(replaced ? "injury_kind_passenger_replaced"
                : i.getKindEnum().labelKey());
        if (days <= 0) {
            return LanguageModLoader.format("msg_injury_line_fit", LetterTokens.player(p, name), kind, i.getMinute());
        }
        return LanguageModLoader.format("msg_injury_line", LetterTokens.player(p, name), kind, i.getMinute(), days,
                GameFormat.mediumDate(day.toLocalDate().plusDays(days)));
    }

    private static Message injuryLetter(SaveGame game, Match match, Club club, List<String> lines,
            LocalDateTime day) {
        Long opponentId = club.getId().equals(match.getHomeClubId()) ? match.getAwayClubId() : match.getHomeClubId();
        Club opponent = game.getClubById(opponentId);
        String against = opponent != null ? opponent.getName() : "";
        StringBuilder text = new StringBuilder(
                LanguageModLoader.format("msg_injury_text", LetterTokens.club(opponent), GameFormat.mediumDate(day.toLocalDate())));
        text.append("\n\n");
        for (String l : lines) {
            text.append(l).append("\n");
        }
        String subs = substituteLine(game, match, club, day);
        if (subs != null) {
            text.append("\n").append(subs);
        }
        Message m = letter(MSG_INJURY, LanguageModLoader.format("msg_injury_title", against,
                GameFormat.mediumDate(day.toLocalDate())), text.toString());
        m.setPriority(MessagePriority.NORMAL);
        return m;
    }

    /**
     * The day's recovery for every club: an injury whose last day is over is cleared (the player's club gets a
     * "fit again" letter). A man who is no longer at any club keeps his record until he joins one; it is over by date.
     */
    public static void recoverDaily(SaveGame game, LocalDateTime today, MessageManager messages) {
        if (game == null || today == null || game.getAllClubs() == null) {
            return;
        }
        // MED-01: unanswered treatments take the committee's choice, a man played through it may break down
        Treatments.daily(game, today, messages);
        for (Club club : game.getAllClubs()) {
            if (club == null || club.getPlayers() == null) {
                continue;
            }
            for (Player p : club.getPlayers()) {
                PlayerInjury injury = p != null ? p.getInjury() : null;
                if (injury == null || injury.getUntil() != null && injury.getUntil().toLocalDate().isAfter(today.toLocalDate())) {
                    // the injury alone decides (a man gone home or left out by the club still heals)
                    continue;
                }
                p.setInjury(null);
                if (injury.getKindEnum() != null && injury.getKindEnum().isIllness()) {
                    p.setBackFromIllnessOn(today); // VH-4b: he plays below himself for a week or two
                }
                p.setFitAgainOn(today); // RES-01: back from injury, he needs minutes in the second eleven
                if (messages != null && club == game.getCurrentClub()) {
                    // FLU-01: a man up from influenza is told apart from one over an injury
                    boolean ill = injury.getKindEnum() != null && injury.getKindEnum().isIllness();
                    messages.deliverMessage(letter(MSG_FIT_AGAIN,
                            LanguageModLoader.format("msg_injury_fit_title", nameOf(p),
                                    GameFormat.mediumDate(today.toLocalDate())),
                            LanguageModLoader.format(ill ? "msg_flu_fit_text" : "msg_injury_fit_text",
                                    LetterTokens.player(p, nameOf(p)),
                                    injury.getDaysOut() != null ? injury.getDaysOut() : 0)));
                }
            }
        }
    }

    /**
     * FIX-AIMONEY: a man joining a club from no club ends an injury whose last day is over: {@link #recoverDaily} only
     * sees men at clubs, and a man engaged after the day's recovery carried an injury long healed (out until February,
     * engaged in September) into his new club's squad.
     *
     * @return true when an injury was ended
     */
    public static boolean overOnJoining(Player p, LocalDateTime now) {
        PlayerInjury injury = p != null ? p.getInjury() : null;
        if (injury == null || now == null
                || injury.getUntil() != null && injury.getUntil().toLocalDate().isAfter(now.toLocalDate())) {
            return false;
        }
        p.setInjury(null);
        return true;
    }

    private static Message letter(String type, String title, String text) {
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        LetterTokens.set(m, text); // LINK-ALL-03: the builders mark the names
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /**
     * SUB-04 (D73, ERA_RULES_1946_1966 6.3): the letter's substitutes line: who came on for whom when the club's
     * substitute was used; "there are no substitutes" when the rules of the day (the match's competition) allow none;
     * else (allowed, none came on) the line that says so. Null when there is nothing to say.
     */
    static String substituteLine(SaveGame game, Match match, Club club, LocalDateTime day) {
        StringBuilder on = new StringBuilder();
        for (com.rndmodgames.futtoboru.data.Substitution s : match.getSubstitutions()) {
            if (s == null || !club.getId().equals(s.getClubId())) {
                continue;
            }
            Player in = byId(club, s.getOnId());
            Player out = byId(club, s.getOffId());
            if (on.length() > 0) {
                on.append("\n");
            }
            on.append(LanguageModLoader.format("msg_injury_sub_on", in != null ? nameOf(in) : "?",
                    out != null ? nameOf(out) : "?", s.getMinute()));
        }
        if (on.length() > 0) {
            return on.toString();
        }
        java.time.LocalDate date = day != null ? day.toLocalDate() : null;
        boolean allowed = com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes
                .rule(date, com.rndmodgames.futtoboru.engine.era.EraRules.competitionOf(game, match),
                        com.rndmodgames.futtoboru.engine.era.EraRules.homeCountryOf(game, match)).allows();
        return LanguageModLoader.getValue(allowed ? "msg_injury_sub_none" : "msg_injury_no_substitutes");
    }

    private static Player byId(Club club, Long playerId) {
        if (playerId != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && playerId.equals(p.getId())) {
                    return p;
                }
            }
        }
        return null;
    }

    static Player playerOf(Club club, Long personId) {
        if (personId == null) {
            return null;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && p.getPerson() != null && personId.equals(p.getPerson().getId())) {
                return p;
            }
        }
        return null;
    }

    static String nameOf(Player p) {
        if (p.getPerson() == null) {
            return "?";
        }
        String first = p.getPerson().getName() != null ? p.getPerson().getName() : "";
        String last = p.getPerson().getLastname() != null ? p.getPerson().getLastname() : "";
        return (first + " " + last).trim();
    }
}
