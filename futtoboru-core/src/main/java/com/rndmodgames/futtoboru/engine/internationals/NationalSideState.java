package com.rndmodgames.futtoboru.engine.internationals;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NAT-15 (D88): what the player keeps for his national side between matches: the men on his watch list, the squad he
 * has named and the XI among them (player ids). Kept in the save as the optional field {@code nationalSides} (absent
 * in older saves: no bump). The AI sides keep none and are picked by the selectors ({@link NationalSelection}).
 */
public final class NationalSideState implements Serializable {

    private static final long serialVersionUID = 1L;

    private String country;
    private List<Long> watch = new ArrayList<>();
    private List<Long> squad = new ArrayList<>();
    private List<Long> xi = new ArrayList<>();
    /** NAT-19: the side's own tactic (null: the manager's style and the era's shape); optional in the save */
    private com.rndmodgames.futtoboru.data.Tactic tactic;
    /** NAT-19: the fixtures whose unnamed XI already stopped a run (once each); optional in the save */
    private List<String> stopped = new ArrayList<>();
    private List<NationalBudget.Entry> ledger = new ArrayList<>();

    /** For the save codec. */
    public NationalSideState() {
    }

    public NationalSideState(String country) {
        this.country = country;
    }

    /** @return the state of {@code country}'s side, made on first use */
    public static NationalSideState of(SaveGame game, String country) {
        NationalSideState s = peek(game, country);
        if (s == null) {
            s = new NationalSideState(country);
            game.getNationalSides().add(s);
        }
        return s;
    }

    /** @return the state of {@code country}'s side, or null when the player never kept any */
    public static NationalSideState peek(SaveGame game, String country) {
        if (game == null || country == null) {
            return null;
        }
        for (NationalSideState s : game.getNationalSides()) {
            if (country.equals(s.country)) {
                return s;
            }
        }
        return null;
    }

    public String country() {
        return country;
    }

    /** @return the watch list, live (never null) */
    public List<Long> watch() {
        if (watch == null) {
            watch = new ArrayList<>();
        }
        return watch;
    }

    /** @return the named squad, live (never null) */
    public List<Long> squad() {
        if (squad == null) {
            squad = new ArrayList<>();
        }
        return squad;
    }

    /** @return the XI among the squad, live, in the order named (never null) */
    public List<Long> xi() {
        if (xi == null) {
            xi = new ArrayList<>();
        }
        return xi;
    }

    private String askDay;
    private double askUnits;
    private int askYear;
    private String answer;
    private double answerUnits;
    private String answerDay;

    /** NAT-17: the request for more money: the day asked ({@code null} = none pending) and the sum in the row's money */
    public String askDay() {
        return askDay;
    }

    public double askUnits() {
        return askUnits;
    }

    /** @return the year the side last asked in (0 = never) */
    public int askYear() {
        return askYear;
    }

    /** @return the last answer ({@code granted|part|refused}) or null */
    public String answer() {
        return answer;
    }

    public double answerUnits() {
        return answerUnits;
    }

    public String answerDay() {
        return answerDay;
    }

    void ask(String day, double units, int year) {
        askDay = day;
        askUnits = units;
        askYear = year;
    }

    void answered(String how, double units, String day) {
        answer = how;
        answerUnits = units;
        answerDay = day;
        askDay = null;
        askUnits = 0;
    }

    /** NAT-17: the Association's yearly ledger for the side, live (never null) */
    public List<NationalBudget.Entry> ledger() {
        if (ledger == null) {
            ledger = new ArrayList<>();
        }
        return ledger;
    }

    /** @return true when the player has named a squad */
    public boolean named() {
        return !squad().isEmpty();
    }

    /** @return the side's own tactic, or null when the player never set one */
    public com.rndmodgames.futtoboru.data.Tactic tactic() {
        return tactic;
    }

    public void setTactic(com.rndmodgames.futtoboru.data.Tactic tactic) {
        this.tactic = tactic;
    }

    /** @return the fixtures whose unnamed XI already stopped a run, live (never null) */
    public List<String> stopped() {
        if (stopped == null) {
            stopped = new ArrayList<>();
        }
        return stopped;
    }
}
