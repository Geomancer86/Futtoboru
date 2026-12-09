package com.rndmodgames.futtoboru.engine.discipline;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.FaCase;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DIS-02: discipline as 1888-89 ran it (docs/data/history/DISCIPLINE_1888-89.md). There was no ordering off: after a
 * League or Cup match a club might complain to the Association; a commission heard both sides some weeks later and
 * suspended the man by letter, for a month or two. After a match is recorded ({@link #afterMatch}, called by
 * {@code MatchResultRecorder}; the result is never touched) one draw on the stream {@code fa-discipline:<match>} says
 * whether a man of the two sheets offended; if so a {@link FaCase} is opened, the man's club (the player's, by letter)
 * hears of the complaint, and on the hearing day {@link #daily} hands down the ban ({@code Player.faBanUntil},
 * "suspended by the FA" in {@code Availability}). Every club alike (D31); no club is fined (none was in 1888-89). Numbers:
 * {@code gamedata/core/discipline/rules.json} ({@code fa-*} rows).
 */
public final class FaCommissions {

    public static final String MSG_COMPLAINT = "FA_COMPLAINT";
    public static final String MSG_FINDING = "FA_FINDING";
    public static final String SENDER = "fa";

    public static final String VIOLENT = "violent";
    public static final String ABUSIVE = "abusive";
    public static final String ROUGH = "rough";
    public static final String[] KINDS = { VIOLENT, ABUSIVE, ROUGH };

    private FaCommissions() {
    }

    /** After a recorded League or Cup match: maybe a complaint. Returns the new case or null. */
    public static FaCase afterMatch(SaveGame game, Match match, RandomSource root, MessageManager messages) {
        return afterMatch(game, match, DisciplineCases.rules(), root, messages);
    }

    static FaCase afterMatch(SaveGame game, Match match, Map<String, Double> rules, RandomSource root,
            MessageManager messages) {
        if (game == null || match == null || root == null || match.getMatchType() == null
                || match.getMatchType() == Match.FRIENDLY_MATCH || match.getMatchDateTime() == null) {
            return null;
        }
        String key = match.getId() != null ? String.valueOf(match.getId())
                : match.getHomeClubId() + "-" + match.getAwayClubId() + "@" + match.getMatchDateTime().toLocalDate();
        RandomSource r = root.fork("fa-discipline:" + key);
        if (r.nextDouble() >= rules.get("fa-rate-per-match")) {
            return null;
        }
        List<Long[]> men = new ArrayList<>(); // {club id, player id} for both sheets in order
        collect(match.getHomeSheet(), match.getHomeClubId(), men);
        collect(match.getAwaySheet(), match.getAwayClubId(), men);
        if (men.isEmpty()) {
            return null;
        }
        Long[] pick = men.get(r.nextInt(0, men.size()));
        String kind = drawKind(r, rules);
        int wait = r.nextInt(rules.get("fa-wait-min-days").intValue(), rules.get("fa-wait-max-days").intValue() + 1);
        int matches = r.nextInt(rules.get("fa-ban-min-matches").intValue(), rules.get("fa-ban-max-matches").intValue() + 1);
        for (FaCase open : game.getFaCases()) {
            if (!open.isHeard() && pick[1].equals(open.getPlayerId())) {
                return null; // one commission at a time for a man
            }
        }
        FaCase c = new FaCase();
        c.setId(nextId(game));
        c.setMatchId(match.getId());
        c.setClubId(pick[0]);
        c.setOtherClubId(pick[0].equals(match.getHomeClubId()) ? match.getAwayClubId() : match.getHomeClubId());
        c.setPlayerId(pick[1]);
        c.setKind(kind);
        c.setOffenceDate(match.getMatchDateTime().toLocalDate().atStartOfDay());
        c.setHearingDate(c.getOffenceDate().plusDays(wait));
        c.setMatches(matches);
        c.setBanUntil(c.getHearingDate().plusDays(7L * matches));
        c.setHeard(false);
        game.getFaCases().add(c);
        Club club = game.getClubById(c.getClubId());
        Player p = playerOf(game, c);
        if (messages != null && p != null && TeamSheets.isManaged(club, game)) {
            messages.deliverMessage(complaintLetter(game, c, p, match.getMatchDateTime(),
                    DisciplineBodies.forCountry(CountryContext.of(club))));
        }
        return c;
    }

    private static void collect(TeamSheet sheet, Long clubId, List<Long[]> out) {
        if (sheet != null && clubId != null) {
            for (Long id : sheet.selectedIds()) {
                out.add(new Long[] { clubId, id });
            }
        }
    }

    private static String drawKind(RandomSource r, Map<String, Double> rules) {
        double total = 0;
        for (String k : KINDS) {
            total += rules.get("fa-kind-" + k);
        }
        double x = r.nextDouble() * total;
        for (String k : KINDS) {
            x -= rules.get("fa-kind-" + k);
            if (x < 0) {
                return k;
            }
        }
        return KINDS[0];
    }

    private static long nextId(SaveGame game) {
        long max = 0;
        for (FaCase c : game.getFaCases()) {
            if (c.getId() != null) {
                max = Math.max(max, c.getId());
            }
        }
        return max + 1;
    }

    /** Once a day, after the date moved: ends bans, and on the hearing day the commission gives its finding. */
    public static void daily(SaveGame game, LocalDateTime today, MessageManager messages) {
        if (game == null || today == null || game.getAllClubs() == null) {
            return;
        }
        for (FaCase c : game.getFaCases()) {
            if (c.isHeard() || c.getHearingDate() == null || today.toLocalDate().isBefore(c.getHearingDate().toLocalDate())) {
                continue;
            }
            c.setHeard(true);
            Player p = playerOf(game, c);
            if (p == null) {
                continue;
            }
            if (c.getBanUntil() != null && !c.getBanUntil().toLocalDate().isBefore(today.toLocalDate())) {
                p.setFaBanUntil(c.getBanUntil());
            }
            Club holder = clubOf(game, p);
            if (messages != null && holder != null && TeamSheets.isManaged(holder, game)) {
                messages.deliverMessage(findingLetter(c, p, today, DisciplineBodies.forCountry(CountryContext.of(holder))));
            }
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getPlayers() == null) {
                continue;
            }
            for (Player p : club.getPlayers()) {
                if (p != null && p.getFaBanUntil() != null
                        && today.toLocalDate().isAfter(p.getFaBanUntil().toLocalDate())) {
                    p.setFaBanUntil(null);
                }
                com.rndmodgames.futtoboru.engine.recruitment.StateFootball.expire(p, today); // TRF-15: bar run out
            }
        }
    }

    /** The man of a case, found in his club or, when he has moved, in any club. */
    public static Player playerOf(SaveGame game, FaCase c) {
        if (c.getPlayerId() == null) {
            return null;
        }
        Player p = find(game.getClubById(c.getClubId()), c.getPlayerId());
        if (p != null) {
            return p;
        }
        for (Club other : ContractManager.uniqueClubs(game)) {
            p = find(other, c.getPlayerId());
            if (p != null) {
                return p;
            }
        }
        return null;
    }

    private static Player find(Club club, Long id) {
        if (club != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && id.equals(p.getId())) {
                    return p;
                }
            }
        }
        return null;
    }

    private static Club clubOf(SaveGame game, Player p) {
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getPlayers() != null && club.getPlayers().contains(p)) {
                return club;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ letters

    private static String offence(FaCase c) {
        return LanguageModLoader.getValue(switch (c.getKind() == null ? VIOLENT : c.getKind()) {
            case ABUSIVE -> "fa_offence_abusive";
            case ROUGH -> "fa_offence_rough";
            default -> "fa_offence_violent";
        });
    }

    private static String clubName(SaveGame game, Long id) {
        Club club = id != null ? game.getClubById(id) : null;
        return club != null && club.getName() != null ? club.getName() : "?";
    }

    static Message complaintLetter(SaveGame game, FaCase c, Player p, LocalDateTime when, DisciplineBodies body) {
        String name = TeamSheets.nameOf(p);
        if (body.appliesIn(c.getHearingDate().getYear())) { // ARGD-11: no FA wording in a country with its own body
            return base(MSG_COMPLAINT, LanguageModLoader.format("argd_complaint_title", name, body.name()),
                    LanguageModLoader.format("argd_complaint_body", name, offence(c), clubName(game, c.getOtherClubId()),
                            GameFormat.mediumDate(c.getOffenceDate().toLocalDate()),
                            GameFormat.mediumDate(c.getHearingDate().toLocalDate()), body.name()), when);
        }
        return base(MSG_COMPLAINT, LanguageModLoader.format("fa_complaint_title", name),
                LanguageModLoader.format("fa_complaint_body", name, offence(c), clubName(game, c.getOtherClubId()),
                        GameFormat.mediumDate(c.getOffenceDate().toLocalDate()),
                        GameFormat.mediumDate(c.getHearingDate().toLocalDate())), when);
    }

    static Message findingLetter(FaCase c, Player p, LocalDateTime today, DisciplineBodies body) {
        String name = TeamSheets.nameOf(p);
        if (body.appliesIn(c.getHearingDate().getYear())) { // ARGD-11: a country with its own body (data)
            return base(MSG_FINDING, LanguageModLoader.format("argd_finding_title", name, body.name()),
                    LanguageModLoader.format("argd_finding_body", name, offence(c), body.name(),
                            GameFormat.mediumDate(c.getHearingDate().toLocalDate()),
                            GameFormat.mediumDate(c.getBanUntil().toLocalDate()), c.getMatches(),
                            body.formula("player-suspension", "n", String.valueOf(c.getMatches()), "player", name))
                            + "\n" + LanguageModLoader.getValue("argd_finding_no_fine"), today);
        }
        return base(MSG_FINDING, LanguageModLoader.format("fa_finding_title", name),
                LanguageModLoader.format("fa_finding_body", name, offence(c),
                        GameFormat.mediumDate(c.getHearingDate().toLocalDate()),
                        GameFormat.mediumDate(c.getBanUntil().toLocalDate()), c.getMatches())
                        + "\n" + LanguageModLoader.getValue("fa_finding_no_fine"), today);
    }

    private static Message base(String type, String title, String text, LocalDateTime when) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setSender(SENDER);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setMessageTime(when);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
