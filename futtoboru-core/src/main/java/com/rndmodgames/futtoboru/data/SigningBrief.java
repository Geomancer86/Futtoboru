package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * BRIEF-01 (docs/design/QOL_SIGNINGS_1210.md section 3): "sign me an X for up to Y". The secretary files it with the
 * holder of the club's transfer-fees power; the club's recruitment desk works it (BRIEF-02). Owned by a club (the AI
 * clubs' own briefs would use the same record, D31). Optional on the save ({@code game.signingBriefs}, save v20): an
 * older save has none. Dates are ISO text; money is in the club's own book money, whole units.
 */
public class SigningBrief implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String OPEN = "open";
    public static final String FILLED = "filled";
    public static final String LAPSED = "lapsed";
    public static final String WITHDRAWN = "withdrawn";

    public static final String ROLE_FIRST = "first";
    public static final String ROLE_SQUAD = "squad";
    public static final String ROLE_PROSPECT = "prospect";

    /** nationality filter: no filter, the club's own country, any other, a continent ({@code continent:<id>}) or a country ({@code country:<id>}) */
    public static final String NATION_ANY = "any";
    public static final String NATION_HOME = "home";
    public static final String NATION_ABROAD = "abroad";

    private long id;
    private Long clubId;
    /** {@link Position} names, empty = any place */
    private List<String> positions = new ArrayList<>();
    private String role = ROLE_FIRST;
    private int minAge;
    private int maxAge;
    private String nation = NATION_ANY;
    /** the attribute floors, {@code "<attribute>:<whole stars>"} (the attribute scale's five bands) */
    private List<String> minStars = new ArrayList<>();
    private long feeCap;
    private long wageCap;
    /** the last day the desk may sign him (ISO date) */
    private String deadline;
    private boolean autoSign;
    /** the holder of the club's fee power the brief was filed with ({@code Ladder.HOLDERS}) */
    private String holder;
    private String filedOn;
    private String status = OPEN;
    /** BRIEF-02: the men the desk put to the secretary (player ids as text; optional on the save, none = not yet) */
    private List<String> shortlist = new ArrayList<>();
    /** BRIEF-02: men who refused, were lost or were passed over, never put again (player ids as text) */
    private List<String> passed = new ArrayList<>();
    /** BRIEF-02: the why line (marked text) of each shortlisted man, in the shortlist's order */
    private List<String> shortlistWhy = new ArrayList<>();
    /** BRIEF-02: the man the desk is signing now (player id as text), null when none */
    private String chosen;
    /** BRIEF-02: the day of the desk's last search (ISO date) */
    private String lastSearch;
    /** BRIEF-02: the desk has said once that it found nobody */
    private boolean noneTold;

    public SigningBrief() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    /** @return the places wanted (never null) */
    public List<String> getPositions() {
        if (positions == null) {
            positions = new ArrayList<>();
        }
        return positions;
    }

    public void setPositions(List<String> positions) {
        this.positions = positions;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public int getMinAge() {
        return minAge;
    }

    public void setMinAge(int minAge) {
        this.minAge = minAge;
    }

    public int getMaxAge() {
        return maxAge;
    }

    public void setMaxAge(int maxAge) {
        this.maxAge = maxAge;
    }

    public String getNation() {
        return nation;
    }

    public void setNation(String nation) {
        this.nation = nation;
    }

    /** @return the attribute floors, {@code "<attribute>:<stars>"} (never null) */
    public List<String> getMinStars() {
        if (minStars == null) {
            minStars = new ArrayList<>();
        }
        return minStars;
    }

    public void setMinStars(List<String> minStars) {
        this.minStars = minStars;
    }

    /** @return the whole stars asked of the attribute, 0 when none */
    public int starsOf(String attribute) {
        for (String s : getMinStars()) {
            int at = s.indexOf(':');
            if (at > 0 && s.substring(0, at).equals(attribute)) {
                return Integer.parseInt(s.substring(at + 1));
            }
        }
        return 0;
    }

    /** sets (or, at 0, clears) the stars asked of an attribute */
    public void setStars(String attribute, int stars) {
        getMinStars().removeIf(s -> s.startsWith(attribute + ":"));
        if (stars > 0) {
            getMinStars().add(attribute + ":" + stars);
        }
    }

    public long getFeeCap() {
        return feeCap;
    }

    public void setFeeCap(long feeCap) {
        this.feeCap = feeCap;
    }

    public long getWageCap() {
        return wageCap;
    }

    public void setWageCap(long wageCap) {
        this.wageCap = wageCap;
    }

    public String getDeadline() {
        return deadline;
    }

    public void setDeadline(String deadline) {
        this.deadline = deadline;
    }

    public boolean isAutoSign() {
        return autoSign;
    }

    public void setAutoSign(boolean autoSign) {
        this.autoSign = autoSign;
    }

    public String getHolder() {
        return holder;
    }

    public void setHolder(String holder) {
        this.holder = holder;
    }

    public String getFiledOn() {
        return filedOn;
    }

    public void setFiledOn(String filedOn) {
        this.filedOn = filedOn;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    /** @return the shortlisted men's ids, best first (never null) */
    public List<Long> shortlistIds() {
        return ids(shortlist);
    }

    public List<Long> passedIds() {
        return ids(passed);
    }

    private static List<Long> ids(List<String> texts) {
        List<Long> out = new ArrayList<>();
        if (texts != null) {
            for (String t : texts) {
                out.add(Long.valueOf(t));
            }
        }
        return out;
    }

    public void setShortlistIds(List<Long> men) {
        shortlist = new ArrayList<>();
        for (Long m : men) {
            shortlist.add(String.valueOf(m));
        }
    }

    /** the desk gives a man up: off the shortlist, never put again, no longer the one it is signing */
    public void pass(Long man) {
        if (passed == null) {
            passed = new ArrayList<>();
        }
        if (!passed.contains(String.valueOf(man))) {
            passed.add(String.valueOf(man));
        }
        if (shortlist != null) {
            shortlist.remove(String.valueOf(man));
        }
        if (String.valueOf(man).equals(chosen)) {
            chosen = null;
        }
    }

    public List<String> getShortlistWhy() {
        if (shortlistWhy == null) {
            shortlistWhy = new ArrayList<>();
        }
        return shortlistWhy;
    }

    public void setShortlistWhy(List<String> whys) {
        this.shortlistWhy = whys == null ? new ArrayList<>() : new ArrayList<>(whys);
    }

    public Long getChosen() {
        return chosen == null ? null : Long.valueOf(chosen);
    }

    public void setChosen(Long man) {
        this.chosen = man == null ? null : String.valueOf(man);
    }

    public String getLastSearch() {
        return lastSearch;
    }

    public void setLastSearch(String lastSearch) {
        this.lastSearch = lastSearch;
    }

    public boolean isNoneTold() {
        return noneTold;
    }

    public void setNoneTold(boolean noneTold) {
        this.noneTold = noneTold;
    }

    public boolean isOpen() {
        return OPEN.equals(status);
    }
}
