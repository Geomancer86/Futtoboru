package com.rndmodgames.futtoboru.engine.career;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.person.ManagerDetailsData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-10: a secretary's legacy, kept for every secretary (the player and the AI men alike, D31). His honours are one
 * string each on {@link Person#getHonours()}: {@code "year;kind;clubId;club"} (the football year; kind {@link #TITLE},
 * {@link #CUP}, {@link #PROMOTION} or {@link #TESTIMONIAL}), each once per year, kind and club. "Longest serving" is
 * worked out from the spells ({@link Spells}) of every man, a running spell reaching back to the committee's own date
 * of his engagement when that is earlier. After {@link #TESTIMONIAL_SEASONS} seasons at one club the committee writes
 * him a testimonial letter, once per club: a read-only honour, no lever (D57). Draw-free; the number is a placeholder (D30).
 */
public final class Honours {

    public static final String TITLE = "title";
    public static final String CUP = "cup";
    public static final String PROMOTION = "promotion";
    public static final String TESTIMONIAL = "testimonial";
    public static final String MSG_TESTIMONIAL = "COMMITTEE_TESTIMONIAL";
    /** seasons at one club before the committee writes the testimonial (placeholder, D30) */
    public static final int TESTIMONIAL_SEASONS = 5;
    /** honours kept per man */
    public static final int MAX = 60;

    /** one honour */
    public record Honour(int year, String kind, Long clubId, String club) {
    }

    /** one tenure: a man's spell at a club, in seasons served (the running one counts this season) */
    public record Tenure(Person man, Long clubId, String club, int from, int seasons, boolean running) {
    }

    private Honours() {
    }

    /** @return true when the honour was new (the same year, kind and club is kept once) */
    public static boolean add(Person man, int year, String kind, Long clubId, String club) {
        if (man == null || kind == null || clubId == null) {
            return false;
        }
        for (Honour h : rows(man)) {
            if (h.year() == year && h.kind().equals(kind) && clubId.equals(h.clubId())) {
                return false;
            }
        }
        List<String> log = man.getHonours();
        log.add(year + ";" + kind + ";" + clubId + ";" + (club == null ? "" : club.replace(";", ",")));
        while (log.size() > MAX) {
            log.remove(0);
        }
        return true;
    }

    /** @return his honours, newest first (unreadable lines skipped) */
    public static List<Honour> rows(Person man) {
        List<Honour> out = new ArrayList<>();
        if (man == null) {
            return out;
        }
        List<String> log = man.getHonours();
        for (int i = log.size() - 1; i >= 0; i--) {
            String[] p = log.get(i) == null ? new String[0] : log.get(i).split(";", 4);
            if (p.length < 4) {
                continue;
            }
            try {
                out.add(new Honour(Integer.parseInt(p[0]), p[1], Long.valueOf(p[2]), p[3]));
            } catch (NumberFormatException e) {
                // skipped
            }
        }
        return out;
    }

    public static int count(Person man, String kind) {
        int n = 0;
        for (Honour h : rows(man)) {
            if (h.kind().equals(kind)) {
                n++;
            }
        }
        return n;
    }

    /** the secretary of a club, or null */
    private static Person topPostOf(SaveGame game, Club club) {
        ClubCommittee c = club == null ? null : club.getCommittee();
        return c == null ? null : CommitteeManager.person(game, c.getSecretaryId());
    }

    private static int yearNow(SaveGame game) {
        return game == null || game.getGameDate() == null ? 0 : CommitteeManager.seasonOf(game, game.getGameDate());
    }

    /** the club's secretary won its league (the fame log's title) */
    public static void titleWon(Person man, int year, Long clubId, String club) {
        add(man, year, TITLE, clubId, club);
    }

    /** ER66-06b: the club won a title of a split year (the Metropolitano, the Nacional): its secretary's honour */
    public static void titleWon(SaveGame game, Club club) {
        add(topPostOf(game, club), yearNow(game), TITLE, club == null ? null : club.getId(),
                club == null ? null : club.getName());
    }

    /** the club won a cup: its secretary's honour */
    public static void cupWon(SaveGame game, Club club) {
        add(topPostOf(game, club), yearNow(game), CUP, club == null ? null : club.getId(),
                club == null ? null : club.getName());
    }

    /** the club went up a division: its secretary's honour */
    public static void promoted(SaveGame game, Club club) {
        add(topPostOf(game, club), yearNow(game), PROMOTION, club == null ? null : club.getId(),
                club == null ? null : club.getName());
    }

    // ------------------------------------------------------------------------------------------ tenures

    /** @return his spells as tenures, newest first */
    public static List<Tenure> tenures(SaveGame game, Person man) {
        List<Tenure> out = new ArrayList<>();
        int now = yearNow(game);
        for (Spells.Spell s : Spells.rows(man, man == null ? null : man.getCurrentClubId())) {
            int from = s.from();
            int seasons;
            if (s.running()) {
                Club club = game == null ? null : game.getClubById(s.clubId());
                ClubCommittee c = club == null ? null : club.getCommittee();
                if (c != null && man.getId() != null && man.getId().equals(c.getSecretaryId())
                        && c.getSecretarySince() != null) {
                    // REV3-10: count from the first season actually served: a close-season hire starts in the season
                    // being prepared, not the football year before (the spell's August turn)
                    LocalDateTime since = c.getSecretarySince();
                    LocalDateTime start = game.getGameStartDate();
                    from = start != null && since.isBefore(start) ? Math.min(from, CommitteeManager.footballYear(since))
                            : CommitteeManager.seasonOf(game, since);
                }
                seasons = Math.max(1, now - from + 1);
            } else {
                seasons = Math.max(1, s.to() - from);
            }
            out.add(new Tenure(man, s.clubId(), s.club(), from, seasons, s.running()));
        }
        return out;
    }

    private static final Comparator<Tenure> LONGEST = Comparator.comparingInt(Tenure::seasons).reversed()
            .thenComparingInt(Tenure::from)
            .thenComparing(t -> t.man() == null || t.man().getId() == null ? 0L : t.man().getId());

    /** @return the longest tenures at a club (every man's spells there), longest first, at most {@code n} */
    public static List<Tenure> longestAt(SaveGame game, Club club, int n) {
        List<Tenure> all = new ArrayList<>();
        if (game != null && club != null && club.getId() != null && game.getAllPersons() != null) {
            for (Person p : game.getAllPersons()) {
                for (Tenure t : tenures(game, p)) {
                    if (club.getId().equals(t.clubId())) {
                        all.add(t);
                    }
                }
            }
        }
        all.sort(LONGEST);
        return new ArrayList<>(all.subList(0, Math.min(n, all.size())));
    }

    /** @return the longest tenures anywhere, longest first, at most {@code n} */
    public static List<Tenure> longestWorld(SaveGame game, int n) {
        List<Tenure> all = new ArrayList<>();
        if (game != null && game.getAllPersons() != null) {
            for (Person p : game.getAllPersons()) {
                all.addAll(tenures(game, p));
            }
        }
        all.sort(LONGEST);
        return new ArrayList<>(all.subList(0, Math.min(n, all.size())));
    }

    // ------------------------------------------------------------------------------------------ the testimonial

    /**
     * After a season's review: a man in his {@link #TESTIMONIAL_SEASONS}th season at the club, or later, gets the
     * testimonial once for that club. The player's committee writes the letter; an AI man gets the honour alone.
     *
     * @return true when the testimonial was given now
     */
    public static boolean testimonial(SaveGame game, Club club, ClubCommittee c, Person man, int year, boolean ours,
            LocalDateTime today, MessageManager messages) {
        if (man == null || club == null || club.getId() == null || c == null) {
            return false;
        }
        Tenure running = null;
        for (Tenure t : tenures(game, man)) {
            if (t.running() && club.getId().equals(t.clubId())) {
                running = t;
                break;
            }
        }
        if (running == null || running.seasons() < TESTIMONIAL_SEASONS) {
            return false;
        }
        for (Honour h : rows(man)) {
            if (TESTIMONIAL.equals(h.kind()) && club.getId().equals(h.clubId())) {
                return false;
            }
        }
        if (!add(man, year, TESTIMONIAL, club.getId(), club.getName())) {
            return false;
        }
        if (ours && messages != null && today != null) {
            int confidence = c.getConfidence();
            String view = PerceptionStars.withText(LanguageModLoader.getValue(Committee.confidenceKey(confidence)),
                    ManagerDetailsData.confidenceStars(confidence));
            Message m = CommitteeManager.letter(game, club, c, MSG_TESTIMONIAL, today, "msg_testimonial_title",
                    "msg_testimonial_text", running.seasons(), view);
            messages.deliverMessage(m);
        }
        return true;
    }
}
