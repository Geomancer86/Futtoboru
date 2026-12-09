package com.rndmodgames.futtoboru.engine.training;

import java.util.List;

import com.rndmodgames.futtoboru.data.Player;

/**
 * G-09: how a day's training shifts a man's daily attribute drift ({@code PlayerAttributeGenerator}). With chance
 * {@code share} the day's physical (technical) change is a trained one: an attribute of {@code physical}
 * ({@code technical}), +1 with chance {@code up}, -1 with chance {@code down}, else none; otherwise the random drift
 * as before. An empty list leaves that half of the drift random.
 */
public record TrainingDrift(double share, double up, double down, List<String> physical, List<String> technical) {

    /** @return the attribute's value, or null when the man has none (or the name is unknown) */
    public static Float get(Player p, String attribute) {
        switch (attribute) {
        case "acceleration": return p.getAcceleration();
        case "speed": return p.getSpeed();
        case "stamina": return p.getStamina();
        case "strength": return p.getStrength();
        case "endurance": return p.getEndurance();
        case "jumping": return p.getJumping();
        case "dexterity": return p.getDexterity();
        case "passing": return p.getPassing();
        case "kicking": return p.getKicking();
        case "longShots": return p.getLongShots();
        case "trickShots": return p.getTrickShots();
        case "heading": return p.getHeading();
        case "oneTwos": return p.getOneTwos();
        case "freeKicks": return p.getFreeKicks();
        case "cornerKicks": return p.getCornerKicks();
        case "penaltyKicks": return p.getPenaltyKicks();
        case "throwIns": return p.getThrowIns();
        case "marking": return p.getMarking();
        case "tackling": return p.getTackling();
        case "dribbling": return p.getDribbling();
        case "footballIq": return p.getFootballIq();
        case "shotStopping": return p.getShotStopping(); // TR-IND: goalkeeping practice
        case "handToHand": return p.getHandToHand();
        case "punching": return p.getPunching();
        case "rushingOut": return p.getRushingOut();
        default: return null;
        }
    }

    /** Sets a trainable attribute (unknown names are ignored). */
    public static void set(Player p, String attribute, float v) {
        switch (attribute) {
        case "acceleration": p.setAcceleration(v); break;
        case "speed": p.setSpeed(v); break;
        case "stamina": p.setStamina(v); break;
        case "strength": p.setStrength(v); break;
        case "endurance": p.setEndurance(v); break;
        case "jumping": p.setJumping(v); break;
        case "dexterity": p.setDexterity(v); break;
        case "passing": p.setPassing(v); break;
        case "kicking": p.setKicking(v); break;
        case "longShots": p.setLongShots(v); break;
        case "trickShots": p.setTrickShots(v); break;
        case "heading": p.setHeading(v); break;
        case "oneTwos": p.setOneTwos(v); break;
        case "freeKicks": p.setFreeKicks(v); break;
        case "cornerKicks": p.setCornerKicks(v); break;
        case "penaltyKicks": p.setPenaltyKicks(v); break;
        case "throwIns": p.setThrowIns(v); break;
        case "marking": p.setMarking(v); break;
        case "tackling": p.setTackling(v); break;
        case "dribbling": p.setDribbling(v); break;
        case "footballIq": p.setFootballIq(v); break;
        case "shotStopping": p.setShotStopping(v); break;
        case "handToHand": p.setHandToHand(v); break;
        case "punching": p.setPunching(v); break;
        case "rushingOut": p.setRushingOut(v); break;
        default: break;
        }
    }
}
