package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.WatchTrip;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * UI-REG: what the "Registrations and approaches" screen lists, read-only and without a screen: the club's pending
 * registrations (R-07), the rivals' approaches to its men (Poaching), its offers (Signings, R-07w) and the watch trips
 * out (WatchTrips, SCT-01). Each row says where the player acts ({@link Target}); this class changes nothing.
 */
public final class RegistrationsData {

    /** how long a settled approach or an answered offer stays listed */
    static final int RECENT_DAYS = 120;

    public enum Section {
        REGISTRATIONS, APPROACHES, OFFERS, TRIPS
    }

    /** where the row's link goes: the man's card, the letter of the approach, or the Shortlist */
    public enum Target {
        PLAYER, LETTER, SHORTLIST
    }

    /**
     * One row.
     *
     * @param section  the block it belongs to
     * @param playerId the man
     * @param man      his name
     * @param other    the rival club, or the watcher; "" for registrations and offers
     * @param pence    the money in question (offered, asked, wage, fare); 0 when none
     * @param date     the day that matters (may play from, he answers by, back on), or null
     * @param stateKey language bundle key of the state; its {0} is the money, {1} the date
     * @param target   where the link goes
     * @param letter   the letter to open for {@link Target#LETTER}, or null
     * @param player   the man when he is in the club's squad (for {@link Target#PLAYER}), or null
     */
    public record Row(Section section, Long playerId, String man, String other, int pence, LocalDate date,
            String stateKey, Target target, Message letter, Player player, String whyKey) {

        public Row(Section section, Long playerId, String man, String other, int pence, LocalDate date,
                String stateKey, Target target, Message letter, Player player) {
            this(section, playerId, man, other, pence, date, stateKey, target, letter, player, null);
        }
    }

    private RegistrationsData() {
    }

    /** @return the rows of one block, most urgent first; empty for no club or a block with nothing in it */
    public static List<Row> rows(SaveGame game, Club club, Section section, LocalDateTime today) {
        List<Row> out = new ArrayList<>();
        if (game == null || club == null || club.getId() == null) {
            return out;
        }
        switch (section) {
            case REGISTRATIONS:
                registrations(game, club, out);
                break;
            case APPROACHES:
                approaches(game, club, today, out);
                break;
            case OFFERS:
                offers(game, club, today, out);
                break;
            default:
                trips(game, club, out);
                break;
        }
        return out;
    }

    private static void registrations(SaveGame game, Club club, List<Row> out) {
        for (Registration r : Registrations.pending(game, club)) {
            Player p = inSquad(club, r.getPlayer());
            if (p == null || p.getPerson() == null || r.getApproval() == null) {
                continue;
            }
            String key = r.isConsent() ? "regs_state_council" : r.isResidence() ? "regs_state_residence" : "regs_state_fa";
            out.add(new Row(Section.REGISTRATIONS, r.getPlayer(), CandidateSourcesText.name(p.getPerson()), "", 0,
                    r.getApproval().toLocalDate(), key, Target.PLAYER, null, p));
        }
        // DIS-02: the club's men before the FA commission or under its suspension
        for (com.rndmodgames.futtoboru.data.FaCase c : game.getFaCases()) {
            Player p = c.isHeard() || c.getHearingDate() == null ? null : inSquad(club, c.getPlayerId());
            if (p != null && p.getPerson() != null) {
                out.add(new Row(Section.REGISTRATIONS, p.getId(), CandidateSourcesText.name(p.getPerson()), "", 0,
                        c.getHearingDate().toLocalDate(), "regs_state_fa_hearing", Target.PLAYER, null, p));
            }
        }
        for (Player p : club.getPlayers()) {
            if (p != null && p.getFaBanUntil() != null && p.getPerson() != null) {
                out.add(new Row(Section.REGISTRATIONS, p.getId(), CandidateSourcesText.name(p.getPerson()), "", 0,
                        p.getFaBanUntil().toLocalDate().plusDays(1), "regs_state_fa_ban", Target.PLAYER, null, p));
            }
        }
    }

    private static void approaches(SaveGame game, Club club, LocalDateTime today, List<Row> out) {
        List<Row> open = new ArrayList<>();
        List<Row> settled = new ArrayList<>();
        for (Approach a : game.getApproaches()) {
            if (!club.getId().equals(a.getOwnClub())) {
                continue;
            }
            if (!a.isOpen() && !recent(a.getMade(), today)) {
                continue;
            }
            Player p = inSquad(club, a.getPlayer());
            Club rival = game.getClubById(a.getClub());
            String man = p != null && p.getPerson() != null ? CandidateSourcesText.name(p.getPerson()) : "?";
            String key;
            int pence = com.rndmodgames.futtoboru.engine.recruitment.TransferMoney.pence(rival, club, a.getOfferedPence()); // TRF-09
            if (!a.isOpen()) {
                key = Approach.STAYED.equals(a.getStatus()) ? "regs_ap_stayed" : "regs_ap_left";
            } else if (a.isReleased()) {
                key = "regs_ap_released";
            } else if (a.getCounterPence() != null) {
                key = "regs_ap_countered";
                pence = a.getCounterPence();
            } else {
                key = "regs_ap_open";
            }
            Message letter = letter(game, a.getLetter());
            Row row = new Row(Section.APPROACHES, a.getPlayer(), man, rival != null ? rival.getName() : "?", pence,
                    a.getDue() != null ? a.getDue().toLocalDate() : null, key,
                    letter != null ? Target.LETTER : Target.PLAYER, letter, p);
            (a.isOpen() ? open : settled).add(row);
        }
        out.addAll(open);
        out.addAll(settled);
    }

    private static void offers(SaveGame game, Club club, LocalDateTime today, List<Row> out) {
        // the club's last offer to each man, as the Shortlist shows it
        Map<Long, Offer> last = new LinkedHashMap<>();
        for (Offer o : game.getOffers()) {
            if (club.getId().equals(o.getClub()) && o.getPlayer() != null) {
                last.remove(o.getPlayer());
                last.put(o.getPlayer(), o);
            }
        }
        List<Row> open = new ArrayList<>();
        List<Row> rest = new ArrayList<>();
        for (Offer o : last.values()) {
            if (!o.isOpen() && !recent(o.getMade(), today)) {
                continue;
            }
            Player man = Shortlists.man(game, o.getPlayer());
            if (man == null || man.getPerson() == null) {
                continue;
            }
            int pence = o.isPaid() ? o.getWeeklyPence() : o.getExpensesPence();
            String key;
            switch (o.getStatus()) {
                case Offer.SENT:
                    key = "regs_of_sent";
                    break;
                case Offer.ASKED:
                    key = "regs_of_asked";
                    pence = o.getAskedPence() != null ? o.getAskedPence() : pence;
                    break;
                case Offer.WITHDRAWN:
                    key = "regs_of_withdrawn";
                    break;
                case Offer.VOTED_DOWN:
                    key = "regs_of_voted_down";
                    break;
                case Offer.REFUSED:
                    key = "regs_of_refused";
                    break;
                default:
                    key = "regs_of_accepted";
                    break;
            }
            // WHY-AUDIT: a refusal or a vote lost shows its reason on the row
            String why = Offer.REFUSED.equals(o.getStatus()) ? Signings.reasonKey(o.getReason())
                    : Offer.VOTED_DOWN.equals(o.getStatus()) ? "regs_of_voted_down_why" : null;
            Row row = new Row(Section.OFFERS, o.getPlayer(), CandidateSourcesText.name(man.getPerson()), "", pence,
                    o.getDue() != null ? o.getDue().toLocalDate() : null, key, Target.SHORTLIST, null, null, why);
            (o.isOpen() || Offer.ASKED.equals(o.getStatus()) ? open : rest).add(row);
        }
        out.addAll(open);
        out.addAll(rest);
    }

    private static void trips(SaveGame game, Club club, List<Row> out) {
        for (WatchTrip t : game.getWatchTrips()) {
            if (t.isDone() || !club.getId().equals(t.getClub())) {
                continue;
            }
            Player man = Shortlists.man(game, t.getPlayer());
            if (man == null || man.getPerson() == null) {
                continue;
            }
            String who = t.getRole() != null && t.getName() != null ? t.getRole() + " " + t.getName()
                    : t.getName() != null ? t.getName() : "";
            out.add(new Row(Section.TRIPS, t.getPlayer(), CandidateSourcesText.name(man.getPerson()), who,
                    t.getFarePence(), t.getDue() != null ? t.getDue().toLocalDate() : null, "regs_trip_out",
                    Target.SHORTLIST, null, null));
        }
    }

    private static boolean recent(LocalDateTime made, LocalDateTime today) {
        return made == null || today == null || !made.isBefore(today.minusDays(RECENT_DAYS));
    }

    private static Player inSquad(Club club, Long id) {
        if (id != null) {
            for (Player x : club.getPlayers()) {
                if (x != null && id.equals(x.getId())) {
                    return x;
                }
            }
        }
        return null;
    }

    private static Message letter(SaveGame game, Long id) {
        if (id != null) {
            for (Message m : game.getAllMessages()) {
                if (m != null && id.equals(m.getId())) {
                    return m;
                }
            }
        }
        return null;
    }
}
