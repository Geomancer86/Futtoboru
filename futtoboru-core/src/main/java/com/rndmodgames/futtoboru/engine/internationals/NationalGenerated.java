package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;

/**
 * NAT-21 (D88, Q-NAT-4 A): a side short of men gets generated men, labelled as such, so the player's own international
 * is always played on match day. The men are never in a club or the save: they are made again on each call from the
 * save's seed and the side's id (the same men every time, so an edition sees one team), named from the country's name
 * data when it has any, with placeholder abilities from the side's strength (D30). Their ids are negative, below
 * {@link #ID_BASE}.
 */
public final class NationalGenerated {

    /** Generated men's ids (person and player) lie below this; real ones are positive. */
    public static final long ID_BASE = -2_000_000_000_000L;

    /** The shape of a side made from nothing: a goalkeeper, two backs, three halves, five forwards, then a bench. */
    private static final Position[] ELEVEN = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };
    private static final Position[] BENCH = { Position.GOALKEEPER, Position.HALF_BACK, Position.FULL_BACK };

    /** Placeholder (D30): an unknown side's strength, and how a strength (0 to 1) becomes a man's attributes (3 to 18). */
    static final double DEFAULT_STRENGTH = 0.4;
    static final double LEVEL_BASE = 6.0;
    static final double LEVEL_SPAN = 8.0;

    private NationalGenerated() {
    }

    /** True for a man made here. */
    public static boolean isGenerated(Player p) {
        return p != null && p.getId() != null && p.getId() <= ID_BASE;
    }

    /**
     * @return {@code squad} when it holds a team's eleven; else its men with an eleven made up (the men of the squad
     *         where they fit a slot, generated men for the rest) and a short bench
     */
    static NationalSelection.Squad topUp(SaveGame game, String country, LocalDate day, NationalSelection.Squad squad) {
        if (squad.men().size() >= CallUps.SIDE) {
            return squad;
        }
        long seed = game == null || game.getSeed() == null ? 0L : game.getSeed();
        RandomSource rng = RandomSource.seeded(seed).fork("natgen:" + country);
        double level = LEVEL_BASE + LEVEL_SPAN * strength(country);
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        Country c = db == null ? null : db.getCountryByDataId(country);
        List<NationalSelection.Chosen> real = new ArrayList<>(squad.men());
        List<NationalSelection.Chosen> out = new ArrayList<>();
        int made = 0;
        List<Position> slots = new ArrayList<>(List.of(ELEVEN));
        for (Position slot : slots) {
            NationalSelection.Chosen own = take(real, slot);
            out.add(own != null ? own : man(country, c, day, slot, level, made++, rng));
        }
        out.addAll(real);
        for (Position slot : BENCH) {
            if (out.size() < CallUps.SIDE + BENCH.length) {
                out.add(man(country, c, day, slot, level, made++, rng));
            }
        }
        return new NationalSelection.Squad(out);
    }

    private static NationalSelection.Chosen take(List<NationalSelection.Chosen> men, Position slot) {
        for (int i = 0; i < men.size(); i++) {
            if (men.get(i).player().getPosition() == slot) {
                return men.remove(i);
            }
        }
        return null;
    }

    private static double strength(String country) {
        for (NationalData.Side s : CallUps.national().sides()) {
            if (country.equals(s.country())) {
                return s.strength();
            }
        }
        return DEFAULT_STRENGTH;
    }

    private static NationalSelection.Chosen man(String country, Country c, LocalDate day, Position pos, double level,
            int n, RandomSource rng) {
        long id = ID_BASE - Math.floorMod(country.hashCode(), 1_000_000_000) * 100L - n;
        Person person = new Person();
        person.setId(id);
        String[] name = c == null ? null : name(c, day, rng);
        person.setName(name != null ? name[0] : "Player"); // a man always has a given name and a surname
        person.setLastname(name != null ? name[1] : "No. " + (n + 1));
        person.setCountry(c);
        int age = 22 + rng.nextInt(10);
        person.setBirthDate(day.minusYears(age).atStartOfDay());
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(pos);
        Float r = (float) Math.max(3, Math.min(18, level + rng.nextGaussian()));
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setConcentration(r); p.setCourage(r); p.setAcceleration(r); p.setSpeed(r);
        p.setStamina(r); p.setStrength(r); p.setPassing(r); p.setKicking(r); p.setDribbling(r); p.setTackling(r);
        p.setHeading(r); p.setPositioning(r); p.setTeamwork(r); p.setDetermination(r); p.setMarking(r);
        p.setEndurance(r);
        return new NationalSelection.Chosen(p, null);
    }

    private static String[] name(Country c, LocalDate day, RandomSource rng) {
        try {
            String[] n = NameGenerator.generateName(c, day.getYear() - 26, rng);
            return n != null && n.length >= 2 && n[0] != null && !n[0].isBlank() && n[1] != null && !n[1].isBlank() ? n : null; // full names only
        } catch (RuntimeException e) {
            return null; // no name data for the country: a numbered man
        }
    }
}
