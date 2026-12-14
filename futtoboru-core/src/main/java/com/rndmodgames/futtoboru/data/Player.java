package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * Player v1
 * 
 * Sources:
 *  
 *  - https://www.guidetofm.com/players/attributes/
 * 
 * @author Geomancer86
 */
public class Player implements Serializable {

    private static final long serialVersionUID = -9207330628639921895L;
    
    private Long id;
    private Person person;
    
    /**
     * Player Profession (Day Job) v1.0
     * 
     * For amateur/semi-professional players, their day job provides attribute bonuses.
     * Professional players typically don't have a day job (full-time football).
     */
    private PlayerProfession playerProfession;

    /**
     * E-01: this season's position (from the squad data; null for a generated player or a squad entry without
     * one) and dribbling (same 3-23 scale as the other attributes: the sourced squad value where there is one,
     * else derived from the other attributes by {@code PlayerAttributeGenerator.deriveDribbling}).
     */
    private Position position;
    private Float dribbling;

    /**
     * FUT-03 Football sense (MATCH_AI_HYBRID.md section 10): mental group, 3-23 scale; the sourced squad value where
     * there is one, else derived from perception, positioning, teamwork and concentration by
     * {@code PlayerAttributeGenerator.deriveFootballIq} (no dice). Not trainable.
     */
    private Float footballIq;

    /** RAT-E8 (D46): where his rating came from (hand tier, evidence, prior); null for a generated man or an old save */
    private RatingBasis ratingBasis;

    public RatingBasis getRatingBasis() {
        return ratingBasis;
    }

    public void setRatingBasis(RatingBasis ratingBasis) {
        this.ratingBasis = ratingBasis;
    }

    /**
     * Base Physical Attributes (before profession bonuses)
     * These are the player's natural attributes
     */
    private Float acceleration;
    private Float dexterity;
    private Float endurance;
    private Float jumping;
    private Float stamina;
    private Float strength;
    private Float speed;
    
    /**
     * Player Mental Attributes
     */
    private Float concentration;
    private Float courage;
    private Float determination;
    private Float leadership;
    private Float perception;
    private Float positioning;
    private Float teamwork;
    
    /**
     * Player Technical Attributes
     */
    private Float passing;
    private Float kicking;
    private Float longShots;
    private Float trickShots;
    private Float heading;
    private Float oneTwos;
    private Float freeKicks;
    private Float cornerKicks;
    private Float penaltyKicks;
    private Float throwIns;
    private Float marking;
    private Float tackling;
    
    /**
     * Goalkeeper Technical Attributes
     */
    private Float shotStopping;
    private Float areaControl;
    private Float punching;
    private Float handToHand;
    private Float rushingOut;
    private Float areaPositioning;
    
    /**
     * Hidden Attributes
     * 
     * TODO
     */

    /**
     * G-02: the injury that keeps him out, or null when fit (an older save has none). Read through
     * {@link com.rndmodgames.futtoboru.engine.injuries.Availability}; set after a match, cleared by the daily recovery.
     */
    private PlayerInjury injury;

    /** G-10: his club's fans' meter and tier (null until the first match after a new game or an older save). */
    private FanStanding fans;

    public FanStanding getFans() {
        return fans;
    }

    public void setFans(FanStanding fans) {
        this.fans = fans;
    }

    /**
     * R-07: the day his registration with his new club is approved, or null when he is registered (every man of a
     * squad before R-07). Read through {@link com.rndmodgames.futtoboru.engine.injuries.Availability}; cleared by
     * the daily registration round ({@code engine.recruitment.Registrations}).
     */
    private java.time.LocalDateTime registrationDue;
    
    //
    public Player() {
        
    }

    /**
     * G-09: his condition, 0..100 (training wins it, every day and every match costs some); null until training first
     * counts it ({@code engine.training.Training#conditionOf} reads the start value then). Optional in saves. A
     * Double, not a Float: the Float getters are the 3..23 attributes.
     */
    private Double condition;

    /**
     * MOR-01a: his spirits, 0..100 ({@code engine.morale.Spirits}); null reads as level. Optional in saves. Does not
     * enter the match result.
     */
    private Double spirits;

    /**
     * DIS-01: the club has left him out; he cannot play until the end of this day ({@code Availability}). Cleared the
     * day after by {@code DisciplineCases.daily}. Optional in saves.
     */
    private java.time.LocalDateTime suspendedUntil;

    public java.time.LocalDateTime getSuspendedUntil() {
        return suspendedUntil;
    }

    public void setSuspendedUntil(java.time.LocalDateTime suspendedUntil) {
        this.suspendedUntil = suspendedUntil;
    }

    /**
     * VH-5a: his hidden drink habit, 0..100 ({@code engine.discipline.DrinkHabits}); null reads as the habit his id
     * would give him (generated once, the same every run). Optional in saves. Never shown as a number.
     */
    private Double drinkHabit;

    /** VH-5a: the day he took the pledge or came out of a retreat; null when not pledged. Optional in saves. */
    private java.time.LocalDateTime pledgeOn;

    /** VH-5a: "pledge" or "retreat" (how strong the promise is). Optional in saves. */
    private String pledgeKind;

    /** VH-5a: in a retreat until the end of this day ({@code Availability}). Optional in saves. */
    private java.time.LocalDateTime retreatUntil;

    /**
     * VH-3a: his hidden constitution, 0..100 ({@code engine.injuries.Constitution}); null reads as the value his id would
     * give him. Optional in saves. Never shown as a number.
     */
    private Double constitution;

    /**
     * VH-3a: his hidden temperament, 0..100, steady to hot-headed ({@code engine.discipline.Temperament}); null reads as
     * the value his id would give him. Optional in saves. Never shown as a number.
     */
    private Double temperament;

    /**
     * RG-3a (D75): his hidden ceiling, the best he can become, on the 0-1 R scale ({@code engine.season.Ceiling}); set
     * by every generator, derived on load for an older save. Optional in saves. Never shown to the player.
     */
    private Double ceiling;

    /**
     * RG-10 (D75): what the public talk about him adds to his wage ask (0.12 = +12 %), set each Monday by
     * {@code engine.regen.HypeEffects} from the live paper and town claims; null = nothing. Optional in saves.
     */
    private Double hypeAsk;

    public Double getHypeAsk() {
        return hypeAsk;
    }

    public void setHypeAsk(Double hypeAsk) {
        this.hypeAsk = hypeAsk;
    }

    public Double getCeiling() {
        return ceiling;
    }

    public void setCeiling(Double ceiling) {
        this.ceiling = ceiling;
    }

    public Double getConstitution() {
        return constitution;
    }

    public void setConstitution(Double constitution) {
        this.constitution = constitution;
    }

    public Double getTemperament() {
        return temperament;
    }

    public void setTemperament(Double temperament) {
        this.temperament = temperament;
    }

    public Double getDrinkHabit() {
        return drinkHabit;
    }

    public void setDrinkHabit(Double drinkHabit) {
        this.drinkHabit = drinkHabit;
    }

    public java.time.LocalDateTime getPledgeOn() {
        return pledgeOn;
    }

    public void setPledgeOn(java.time.LocalDateTime pledgeOn) {
        this.pledgeOn = pledgeOn;
    }

    public String getPledgeKind() {
        return pledgeKind;
    }

    public void setPledgeKind(String pledgeKind) {
        this.pledgeKind = pledgeKind;
    }

    public java.time.LocalDateTime getRetreatUntil() {
        return retreatUntil;
    }

    public void setRetreatUntil(java.time.LocalDateTime retreatUntil) {
        this.retreatUntil = retreatUntil;
    }

    /** DIS-02: the FA commission has suspended him; he cannot play until the end of this day. Optional in saves. */
    private java.time.LocalDateTime faBanUntil;

    public java.time.LocalDateTime getFaBanUntil() {
        return faBanUntil;
    }

    public void setFaBanUntil(java.time.LocalDateTime faBanUntil) {
        this.faBanUntil = faBanUntil;
    }

    /**
     * TRF-15: a defector's bar (FIFA's, on a man who left a body without its leave); he cannot play until the end of
     * the day before this one. The bar itself, with its why line, is on his person ({@code PersonBar}). Optional in saves.
     */
    private java.time.LocalDateTime defectorBarUntil;

    public java.time.LocalDateTime getDefectorBarUntil() {
        return defectorBarUntil;
    }

    public void setDefectorBarUntil(java.time.LocalDateTime defectorBarUntil) {
        this.defectorBarUntil = defectorBarUntil;
    }

    /** MOR-02: the day his spirits first fell under the low line, still under it; null when not low. Optional in saves. */
    private java.time.LocalDateTime lowSince;

    /** MOR-02: he has gone home and cannot play until the end of this day. Optional in saves. */
    private java.time.LocalDateTime awayUntil;

    public java.time.LocalDateTime getLowSince() {
        return lowSince;
    }

    public void setLowSince(java.time.LocalDateTime lowSince) {
        this.lowSince = lowSince;
    }

    public java.time.LocalDateTime getAwayUntil() {
        return awayUntil;
    }

    public void setAwayUntil(java.time.LocalDateTime awayUntil) {
        this.awayUntil = awayUntil;
    }

    /**
     * CALL-UP (D44): the day of the international he is chosen for, and its data id; set when the letter goes out,
     * cleared the day after the match by {@code CallUps.daily}. Optional in saves.
     */
    private java.time.LocalDateTime callUpDate;
    private String callUpMatch;
    /** CALL-UP: true on the match day itself (he is away with his country and cannot play). Optional in saves. */
    private Boolean callUpActive;

    /** NAT-22 (D88): the club's ask to spare him for the call-up: asked, granted or refused; null = none. Optional in saves. */
    private String spareAsk;

    public String getSpareAsk() {
        return spareAsk;
    }

    public void setSpareAsk(String spareAsk) {
        this.spareAsk = spareAsk;
    }

    /** NAT-09 (D88): caps and international goals, one record per country. Optional in saves (null reads as none). */
    private java.util.List<CapRecord> capRecords;

    public java.util.List<CapRecord> getCapRecords() {
        if (capRecords == null) {
            capRecords = new java.util.ArrayList<>();
        }
        return capRecords;
    }

    /** NATARG-13: the later matches he is also called for while the first is pending (id to day); optional in saves. */
    private java.util.LinkedHashMap<String, java.time.LocalDateTime> callUpMore;

    /** NATARG-13: true when he is called for the match {@code id}, as its first or as a later one. */
    public boolean isCalledFor(String id) {
        return id != null && (id.equals(callUpMatch) || callUpMore != null && callUpMore.containsKey(id));
    }

    /** NATARG-13: calls him for one more match without losing the ones he already has; the first call sets the marker. */
    public void addCallUp(java.time.LocalDateTime date, String match) {
        if (callUpMatch == null || callUpDate == null) {
            setCallUp(date, match);
        } else if (!match.equals(callUpMatch)) {
            if (callUpMore == null) {
                callUpMore = new java.util.LinkedHashMap<>();
            }
            callUpMore.put(match, date);
        }
    }

    /** NATARG-13: every match he is called for, the first one first. */
    public java.util.List<String> callUpMatches() {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (callUpMatch != null) {
            out.add(callUpMatch);
        }
        if (callUpMore != null) {
            out.addAll(callUpMore.keySet());
        }
        return out;
    }

    /**
     * NATARG-13: drops his call for {@code match}; when it was the first marker the next one he holds takes its place
     * (his window is kept), and with none left the call-up is cleared.
     *
     * @return true when he is still called for another match
     */
    public boolean dropCallUp(String match) {
        if (callUpMore != null && callUpMore.remove(match) != null && callUpMore.isEmpty()) {
            callUpMore = null;
        }
        if (match != null && match.equals(callUpMatch)) {
            if (callUpMore == null) {
                setCallUp(null, null);
                setCallUpWindow(null, null);
                return false;
            }
            java.util.Map.Entry<String, java.time.LocalDateTime> next = callUpMore.entrySet().iterator().next();
            callUpMore.remove(next.getKey());
            if (callUpMore.isEmpty()) {
                callUpMore = null;
            }
            this.callUpDate = next.getValue();
            this.callUpMatch = next.getKey();
            this.spareAsk = null;
        }
        return callUpMatch != null;
    }

    public java.time.LocalDateTime getCallUpDate() {
        return callUpDate;
    }

    public String getCallUpMatch() {
        return callUpMatch;
    }

    /** Chooses him for the international {@code match} on {@code date} (both null clear the call-up). */
    public void setCallUp(java.time.LocalDateTime date, String match) {
        this.callUpDate = date;
        this.callUpMatch = match;
        this.spareAsk = null; // NAT-22: every call-up starts with no ask (a granted man keeps his answer, see ClubLevers)
        if (date == null) {
            this.callUpMore = null;
            this.callUpActive = null;
            this.callUpFrom = null;
            this.callUpUntil = null;
        }
    }

    /**
     * NAT-05 (D88): the away window of his call-up: he joins his country on {@code callUpFrom} (assemble) and is
     * back after {@code callUpUntil} (release); null = the match day alone. Optional in saves.
     */
    private java.time.LocalDateTime callUpFrom;
    private java.time.LocalDateTime callUpUntil;

    public java.time.LocalDateTime getCallUpFrom() {
        return callUpFrom;
    }

    public java.time.LocalDateTime getCallUpUntil() {
        return callUpUntil;
    }

    /** NAT-05: sets the away window (both null: the match day alone). */
    public void setCallUpWindow(java.time.LocalDateTime from, java.time.LocalDateTime until) {
        this.callUpFrom = from;
        this.callUpUntil = until;
    }

    /** NAT-05: the first day he is away with his country (assemble), or null when not called up. */
    public java.time.LocalDate callUpAwayFrom() {
        java.time.LocalDateTime d = callUpFrom != null ? callUpFrom : callUpDate;
        return d == null ? null : d.toLocalDate();
    }

    /** NAT-05: the last day he is away with his country (release), or null when not called up. */
    public java.time.LocalDate callUpAwayUntil() {
        java.time.LocalDateTime d = callUpUntil != null ? callUpUntil : callUpDate;
        return d == null ? null : d.toLocalDate();
    }

    public boolean isCallUpActive() {
        return Boolean.TRUE.equals(callUpActive);
    }

    public void setCallUpActive(boolean active) {
        this.callUpActive = active ? Boolean.TRUE : null;
    }

    /** H-14b: the country whose World Cup squad he is called into (null: not called); optional in saves. */
    private String worldCupSide;
    /** H-14b: true when he is one of his side's eleven who play the tournament; optional in saves. */
    private Boolean worldCupPlayed;

    public String getWorldCupSide() {
        return worldCupSide;
    }

    public boolean isWorldCupPlayed() {
        return Boolean.TRUE.equals(worldCupPlayed);
    }

    /** Calls him into {@code side}'s squad ({@code played}: a starter); null side clears it. */
    public void setWorldCup(String side, boolean played) {
        this.worldCupSide = side;
        this.worldCupPlayed = side != null && played ? Boolean.TRUE : null;
    }

    /** MOR-04: when the secretary last had a word with him (one a week); null when never. Optional in saves. */
    private java.time.LocalDateTime lastWordOn;

    /** RES-01: the day his last injury or illness ended (he needs minutes in the second eleven); optional in saves. */
    private java.time.LocalDateTime fitAgainOn;

    /** RES-02: the day of his last match, first or second eleven (match fitness, minutes); optional in saves. */
    private java.time.LocalDateTime lastGameOn;

    /**
     * TR-3a: his hidden fatigue, 0..100 (hard days, runs and matches build it, rest drains it; {@code engine.training.Fatigue});
     * null until a day counted him (the settled start value then). Optional in saves. A Double (the Float getters are attributes).
     */
    private Double fatigue;

    /**
     * VH-4b: the day he was last up from an illness (influenza); he plays below himself for a week or two after.
     * Optional in saves; null = never.
     */
    private java.time.LocalDateTime backFromIllnessOn;

    /** VH-6b: a knock or cold he has not reported ({@code knock} / {@code illness}) and since when; null when none. */
    private String hiddenComplaint;
    private java.time.LocalDateTime hiddenSince;

    public String getHiddenComplaint() {
        return hiddenComplaint;
    }

    public java.time.LocalDateTime getHiddenSince() {
        return hiddenSince;
    }

    public void setHiddenComplaint(String hiddenComplaint, java.time.LocalDateTime since) {
        this.hiddenComplaint = hiddenComplaint;
        this.hiddenSince = hiddenComplaint == null ? null : since;
    }

    public java.time.LocalDateTime getBackFromIllnessOn() {
        return backFromIllnessOn;
    }

    public void setBackFromIllnessOn(java.time.LocalDateTime backFromIllnessOn) {
        this.backFromIllnessOn = backFromIllnessOn;
    }

    public Double getFatigue() {
        return fatigue;
    }

    public void setFatigue(Double fatigue) {
        this.fatigue = fatigue;
    }

    public java.time.LocalDateTime getLastGameOn() {
        return lastGameOn;
    }

    public void setLastGameOn(java.time.LocalDateTime lastGameOn) {
        this.lastGameOn = lastGameOn;
    }

    public java.time.LocalDateTime getFitAgainOn() {
        return fitAgainOn;
    }

    public void setFitAgainOn(java.time.LocalDateTime fitAgainOn) {
        this.fitAgainOn = fitAgainOn;
    }

    public java.time.LocalDateTime getLastWordOn() {
        return lastWordOn;
    }

    public void setLastWordOn(java.time.LocalDateTime lastWordOn) {
        this.lastWordOn = lastWordOn;
    }

    public Double getSpirits() {
        return spirits;
    }

    public void setSpirits(Double spirits) {
        this.spirits = spirits;
    }

    public Double getCondition() {
        return condition;
    }

    public void setCondition(Double condition) {
        this.condition = condition;
    }

    public java.time.LocalDateTime getRegistrationDue() {
        return registrationDue;
    }

    public void setRegistrationDue(java.time.LocalDateTime registrationDue) {
        this.registrationDue = registrationDue;
    }

    public PlayerInjury getInjury() {
        return injury;
    }

    public void setInjury(PlayerInjury injury) {
        this.injury = injury;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Person getPerson() {
        return person;
    }

    public void setPerson(Person person) {
        this.person = person;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        this.position = position;
    }

    public Float getDribbling() {
        return dribbling;
    }

    public void setDribbling(Float dribbling) {
        this.dribbling = dribbling;
    }

    public Float getFootballIq() {
        return footballIq;
    }

    public void setFootballIq(Float footballIq) {
        this.footballIq = footballIq;
    }

    public Float getAcceleration() {
        return acceleration;
    }

    public void setAcceleration(Float acceleration) {
        this.acceleration = acceleration;
    }

    public Float getDexterity() {
        return dexterity;
    }

    public void setDexterity(Float dexterity) {
        this.dexterity = dexterity;
    }

    public Float getEndurance() {
        return endurance;
    }

    public void setEndurance(Float endurance) {
        this.endurance = endurance;
    }

    public Float getJumping() {
        return jumping;
    }

    public void setJumping(Float jumping) {
        this.jumping = jumping;
    }

    public Float getStamina() {
        return stamina;
    }

    public void setStamina(Float stamina) {
        this.stamina = stamina;
    }

    public Float getStrength() {
        return strength;
    }

    public void setStrength(Float strength) {
        this.strength = strength;
    }

    public Float getSpeed() {
        return speed;
    }

    public void setSpeed(Float speed) {
        this.speed = speed;
    }

    public Float getConcentration() {
        return concentration;
    }

    public void setConcentration(Float concentration) {
        this.concentration = concentration;
    }

    public Float getCourage() {
        return courage;
    }

    public void setCourage(Float courage) {
        this.courage = courage;
    }

    public Float getDetermination() {
        return determination;
    }

    public void setDetermination(Float determination) {
        this.determination = determination;
    }

    public Float getLeadership() {
        return leadership;
    }

    public void setLeadership(Float leadership) {
        this.leadership = leadership;
    }

    public Float getPerception() {
        return perception;
    }

    public void setPerception(Float perception) {
        this.perception = perception;
    }

    public Float getPositioning() {
        return positioning;
    }

    public void setPositioning(Float positioning) {
        this.positioning = positioning;
    }

    public Float getTeamwork() {
        return teamwork;
    }

    public void setTeamwork(Float teamwork) {
        this.teamwork = teamwork;
    }

    public Float getPassing() {
        return passing;
    }

    public void setPassing(Float passing) {
        this.passing = passing;
    }

    public Float getKicking() {
        return kicking;
    }

    public void setKicking(Float kicking) {
        this.kicking = kicking;
    }

    public Float getLongShots() {
        return longShots;
    }

    public void setLongShots(Float longShots) {
        this.longShots = longShots;
    }

    public Float getTrickShots() {
        return trickShots;
    }

    public void setTrickShots(Float trickShots) {
        this.trickShots = trickShots;
    }

    public Float getHeading() {
        return heading;
    }

    public void setHeading(Float heading) {
        this.heading = heading;
    }

    public Float getOneTwos() {
        return oneTwos;
    }

    public void setOneTwos(Float oneTwos) {
        this.oneTwos = oneTwos;
    }

    public Float getFreeKicks() {
        return freeKicks;
    }

    public void setFreeKicks(Float freeKicks) {
        this.freeKicks = freeKicks;
    }

    public Float getCornerKicks() {
        return cornerKicks;
    }

    public void setCornerKicks(Float cornerKicks) {
        this.cornerKicks = cornerKicks;
    }

    public Float getPenaltyKicks() {
        return penaltyKicks;
    }

    public void setPenaltyKicks(Float penaltyKicks) {
        this.penaltyKicks = penaltyKicks;
    }

    public Float getThrowIns() {
        return throwIns;
    }

    public void setThrowIns(Float throwIns) {
        this.throwIns = throwIns;
    }

    public Float getMarking() {
        return marking;
    }

    public void setMarking(Float marking) {
        this.marking = marking;
    }

    public Float getTackling() {
        return tackling;
    }

    public void setTackling(Float tackling) {
        this.tackling = tackling;
    }

    public Float getShotStopping() {
        return shotStopping;
    }

    public void setShotStopping(Float shotStopping) {
        this.shotStopping = shotStopping;
    }

    public Float getAreaControl() {
        return areaControl;
    }

    public void setAreaControl(Float areaControl) {
        this.areaControl = areaControl;
    }

    public Float getPunching() {
        return punching;
    }

    public void setPunching(Float punching) {
        this.punching = punching;
    }

    public Float getHandToHand() {
        return handToHand;
    }

    public void setHandToHand(Float handToHand) {
        this.handToHand = handToHand;
    }

    public Float getRushingOut() {
        return rushingOut;
    }

    public void setRushingOut(Float rushingOut) {
        this.rushingOut = rushingOut;
    }

    public Float getAreaPositioning() {
        return areaPositioning;
    }

    public void setAreaPositioning(Float areaPositioning) {
        this.areaPositioning = areaPositioning;
    }
    
    /**
     * Player Profession Getters and Setters (v1.0)
     */
    public PlayerProfession getPlayerProfession() {
        return playerProfession;
    }

    public void setPlayerProfession(PlayerProfession playerProfession) {
        this.playerProfession = playerProfession;
    }

    /** AMATEUR-PRO-2: an amateur at heart (came as a gentleman of the pools): refuses pay on principle. Optional in saves. */
    private Boolean gentlemanAmateur;

    public boolean isGentlemanAmateur() {
        return Boolean.TRUE.equals(gentlemanAmateur);
    }

    public void setGentlemanAmateur(boolean gentlemanAmateur) {
        this.gentlemanAmateur = gentlemanAmateur ? Boolean.TRUE : null;
    }

    /**
     * SCOT-PRO (legacy): the old single SFA flag, read only from saves written before TRF-03. Load turns it into one SFA
     * bar on his person ({@code Bars.migrate}) and clears it; nothing else reads it. Optional in saves.
     */
    private Boolean sfaBanned;

    /** @return the legacy flag as read from an old save (TRF-03 migration only) */
    public boolean legacySfaBanned() {
        return Boolean.TRUE.equals(sfaBanned);
    }

    /** Sets or clears the legacy flag (the migration clears it; tests set it to stand for an old save). */
    public void setLegacySfaBanned(boolean sfaBanned) {
        this.sfaBanned = sfaBanned ? Boolean.TRUE : null;
    }
}