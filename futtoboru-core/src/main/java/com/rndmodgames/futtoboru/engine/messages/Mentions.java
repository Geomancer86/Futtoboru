package com.rndmodgames.futtoboru.engine.messages;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * POL-25: who a letter names, as structured references on the {@link Message} (never parsed from its text). A letter
 * that is about a man or a club records them when it is written ({@link #player}, {@link #club}); the inbox turns
 * them into links to the pages ({@link #resolve}). References are {@code P:<player id>} and {@code C:<club id>}; a
 * reference that no longer resolves is dropped.
 */
public final class Mentions {

    private static final String PLAYER = "P:";
    private static final String CLUB = "C:";

    private Mentions() {
    }

    /** what a reference points at: exactly one of the two is set */
    public record Target(Player player, Club club) {
    }

    /** records the man the letter is about (no-op for null); returns the letter for chaining */
    public static Message player(Message m, Player p) {
        return add(m, p != null && p.getId() != null ? PLAYER + p.getId() : null);
    }

    /** records a club the letter names (no-op for null) */
    public static Message club(Message m, Club c) {
        return add(m, c != null && c.getId() != null ? CLUB + c.getId() : null);
    }

    private static Message add(Message m, String ref) {
        if (m == null || ref == null) {
            return m;
        }
        List<String> all = m.getMentions() == null ? new ArrayList<>() : new ArrayList<>(m.getMentions());
        if (!all.contains(ref)) {
            all.add(ref);
        }
        m.setMentions(all);
        return m;
    }

    /** @return the targets the letter's references resolve to in {@code game}, in the order recorded */
    public static List<Target> resolve(SaveGame game, Message m) {
        List<Target> out = new ArrayList<>();
        if (game == null || m == null || m.getMentions() == null) {
            return out;
        }
        for (String ref : m.getMentions()) {
            Long id = idOf(ref);
            if (id == null) {
                continue;
            }
            if (ref.startsWith(PLAYER)) {
                Player p = Registrations.findMan(game, id);
                if (p != null) {
                    out.add(new Target(p, null));
                }
            } else if (ref.startsWith(CLUB)) {
                Club c = game.getClubById(id);
                if (c != null) {
                    out.add(new Target(null, c));
                }
            }
        }
        return out;
    }

    /** @return the governing body whose id in the data is {@code sender} (case ignored), or null: a club or a paper */
    public static Authority authorityOf(SaveGame game, String sender) {
        if (game == null || sender == null || game.getBodies() == null) {
            return null;
        }
        for (Authority a : game.getBodies()) {
            if (a != null && a.getDataId() != null && a.getDataId().equalsIgnoreCase(sender)) {
                return a;
            }
        }
        return null;
    }

    private static Long idOf(String ref) {
        if (ref == null || ref.length() < 3) {
            return null;
        }
        try {
            return Long.valueOf(ref.substring(2));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
