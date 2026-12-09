package com.rndmodgames.futtoboru.engine.career;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.CareerRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.Predecessor;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SUCC-09 (D83 Q-7): the line of men of one save, in order: the predecessors, then the man who holds the desk (or held it
 * when the career ended). Pure and draw-free; read from the save, nothing of it is stored but {@link Predecessor}'s
 * successor kind.
 */
public final class Dynasty {

    /**
     * One man of the line. {@code toYear} is 0 for the last man while his career runs; {@code how} is the succession
     * reason he left by (null for the last man); {@code kind} is how he came (an {@link Inheritance} kind, null for the
     * first man and for the committee's plain man) and {@code followed} names the man he followed (null for the first).
     */
    public record Man(Long personId, String name, int fromYear, int toYear, List<String> clubs, int honours, int fame,
            int seasons, int cups, int menSigned, int dismissals, String how, String kind, String followed,
            boolean last) {
    }

    private Dynasty() {
    }

    /** @return every man of the save's line, the first man first and the present (or last) man last */
    public static List<Man> line(SaveGame save) {
        List<Man> out = new ArrayList<>();
        if (save == null) {
            return out;
        }
        String followed = null;
        String kind = null;
        int from = 0;
        for (Predecessor p : save.getPredecessors()) {
            Person man = person(save, p.getPerson());
            int start = from > 0 ? from : firstYear(man, p.getYear());
            out.add(new Man(p.getPerson(), p.getName(), start, p.getYear(), clubs(save, man, p.getClub()), honours(man),
                    p.getFame(), p.getSeasons(), p.getCups(), p.getMenSigned(), p.getDismissals(), p.getReason(), kind,
                    followed, false));
            followed = p.getName();
            kind = p.getSuccessorKind();
            from = p.getYear();
        }
        Person owner = save.getOwner();
        if (owner != null) {
            CareerRecord rec = save.careerRecord();
            int fame = owner.getReputation() == null ? 50 : owner.getReputation();
            out.add(new Man(owner.getId(), name(owner), from > 0 ? from : firstYear(owner, 0), 0,
                    clubs(save, owner, owner.getCurrentClubId()), honours(owner), fame, rec.getSeasons(), rec.getCups(),
                    rec.getMenSigned(), rec.getDismissedBy().size(), null, kind, followed, true));
        }
        return out;
    }

    private static Person person(SaveGame save, Long id) {
        if (id == null) {
            return null;
        }
        for (Person p : save.getAllPersons()) {
            if (id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    private static List<String> clubs(SaveGame save, Person man, Long fallbackClub) {
        Set<String> names = new LinkedHashSet<>();
        List<Spells.Spell> rows = Spells.rows(man, man == null ? null : man.getCurrentClubId());
        for (int i = rows.size() - 1; i >= 0; i--) { // rows are newest first
            if (!rows.get(i).club().isEmpty()) {
                names.add(rows.get(i).club());
            }
        }
        if (names.isEmpty() && fallbackClub != null) {
            Club c = save.getClubById(fallbackClub);
            if (c != null && c.getName() != null) {
                names.add(c.getName());
            }
        }
        return new ArrayList<>(names);
    }

    private static int firstYear(Person man, int otherwise) {
        List<Spells.Spell> rows = Spells.rows(man, null);
        return rows.isEmpty() ? otherwise : rows.get(rows.size() - 1).from();
    }

    private static int honours(Person man) {
        return man == null ? 0 : Honours.rows(man).size();
    }

    private static String name(Person p) {
        return ((p.getName() != null ? p.getName() : "") + " " + (p.getLastname() != null ? p.getLastname() : "")).trim();
    }
}
