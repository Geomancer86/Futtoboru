package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.BidTalk;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.recruitment.BidTalks;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-04: what is open on the Transfers screen, in words, without a screen: every bid, pending terms, offer to a man
 * and rival approach that waits on someone, each as "Waiting on you" or "Waiting on him". Changes nothing.
 */
public final class TransfersBusiness {

    /** where "Open" goes: the man's page (his Signing view) or the Registrations screen (the approach letter) */
    public enum Where {
        MAN, REGISTRATIONS
    }

    /** one open matter: the man (may be null for an approach to a man no longer ours), the rival club of an approach, the words, where it is answered */
    public record Line(Player man, Club other, String text, Where where) {
    }

    private TransfersBusiness() {
    }

    /** @return the club's open matters, the ones waiting on the secretary first */
    public static List<Line> lines(SaveGame game, Club club) {
        List<Line> onYou = new ArrayList<>();
        List<Line> onHim = new ArrayList<>();
        if (game == null || club == null || club.getId() == null) {
            return onYou;
        }
        for (BidTalk t : game.getBidTalks()) {
            if (!club.getId().equals(t.getBuyer()) || t.isDone() || t.isWalked()) {
                continue;
            }
            Player man = Shortlists.manOrClub(game, t.getMan());
            if (man == null) {
                continue;
            }
            String pending = BidTalks.pendingLine(game, club, man);
            if (pending != null) {
                onYou.add(new Line(man, null, pending, Where.MAN));
            } else if (t.getCounter() != null && !t.awaitsTerms()) {
                onYou.add(new Line(man, null, LanguageModLoader.getValue("uxp_tr_open_counter"), Where.MAN));
            }
        }
        for (Offer o : game.getOffers()) {
            if (!club.getId().equals(o.getClub()) || !Offer.SENT.equals(o.getStatus()) || o.getPlayer() == null) {
                continue;
            }
            Player man = Shortlists.manOrClub(game, o.getPlayer());
            String pending = man != null ? BidTalks.pendingLine(game, club, man) : null;
            if (pending != null && !seen(onYou, man) && !seen(onHim, man)) {
                onHim.add(new Line(man, null, pending, Where.MAN));
            }
        }
        for (Approach a : game.getApproaches()) {
            if (!club.getId().equals(a.getOwnClub()) || !a.isOpen()) {
                continue;
            }
            Club rival = game.getClubById(a.getClub());
            Player man = null;
            for (Player p : club.getPlayers()) {
                if (p != null && p.getId() != null && p.getId().equals(a.getPlayer())) {
                    man = p;
                }
            }
            LocalDate due = a.getDue() != null ? a.getDue().toLocalDate() : null;
            onYou.add(new Line(man, rival, LanguageModLoader.format("uxp_tr_open_approach",
                    due != null ? GameFormat.mediumDate(due) : "-"), Where.REGISTRATIONS));
        }
        onYou.addAll(onHim);
        return onYou;
    }

    private static boolean seen(List<Line> lines, Player man) {
        for (Line l : lines) {
            if (l.man() == man) {
                return true;
            }
        }
        return false;
    }
}
