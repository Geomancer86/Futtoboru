package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * H-04: every club of the 1965-66 English (92) and Scottish (37) Leagues shows its 1965-66 printed name on 21 Aug
 * 1965, read through {@link ClubNames} from the dated {@code nameHistory} rows of the packs (no game boot).
 */
class Club1965NamesTests {

    /** club id, then the name printed in the 1965-66 tables */
    private static final String[] PRINTED = {
        "liverpool", "Liverpool", "leeds-united", "Leeds United", "burnley", "Burnley",
        "newton-heath", "Manchester United", "chelsea", "Chelsea", "west-bromwich-albion", "West Bromwich Albion",
        "leicester-fosse", "Leicester City", "tottenham-hotspur", "Tottenham Hotspur",
        "sheffield-united", "Sheffield United", "stoke", "Stoke City", "everton", "Everton",
        "west-ham-united", "West Ham United", "blackpool", "Blackpool", "royal-arsenal", "Arsenal",
        "newcastle-united", "Newcastle United", "aston-villa", "Aston Villa",
        "sheffield-wednesday", "Sheffield Wednesday", "nottingham-forest", "Nottingham Forest",
        "sunderland", "Sunderland", "fulham", "Fulham", "northampton-town", "Northampton Town",
        "blackburn-rovers", "Blackburn Rovers", "ardwick", "Manchester City", "southampton", "Southampton",
        "coventry-city", "Coventry City", "huddersfield-town", "Huddersfield Town", "bristol-city", "Bristol City",
        "wolverhampton-wanderers", "Wolverhampton Wanderers", "rotherham-united", "Rotherham United",
        "derby-county", "Derby County", "bolton-wanderers", "Bolton Wanderers", "small-heath", "Birmingham City",
        "crystal-palace", "Crystal Palace", "portsmouth", "Portsmouth", "norwich-city", "Norwich City",
        "carlisle-united", "Carlisle United", "ipswich-town", "Ipswich Town", "charlton-athletic", "Charlton Athletic",
        "preston-north-end", "Preston North End", "plymouth-argyle", "Plymouth Argyle", "bury", "Bury",
        "cardiff-city", "Cardiff City", "middlesbrough", "Middlesbrough", "clapton-orient", "Leyton Orient",
        "hull-city", "Hull City", "millwall-athletic", "Millwall", "queens-park-rangers", "Queens Park Rangers",
        "scunthorpe-united", "Scunthorpe United", "workington", "Workington", "new-brompton", "Gillingham",
        "swindon-town", "Swindon Town", "reading", "Reading", "walsall", "Walsall", "shrewsbury-town", "Shrewsbury Town",
        "grimsby-town", "Grimsby Town", "watford", "Watford", "peterborough-united", "Peterborough United",
        "oxford-united", "Oxford United", "brighton-and-hove-albion", "Brighton & Hove Albion",
        "bristol-rovers", "Bristol Rovers", "swansea-town", "Swansea Town",
        "afc-bournemouth", "Bournemouth & Boscombe Athletic", "mansfield-town", "Mansfield Town",
        "oldham-athletic", "Oldham Athletic", "southend-united", "Southend United", "exeter-city", "Exeter City",
        "brentford", "Brentford", "york-city", "York City", "doncaster-rovers", "Doncaster Rovers",
        "darlington", "Darlington", "torquay-united", "Torquay United", "colchester-united", "Colchester United",
        "tranmere-rovers", "Tranmere Rovers", "luton-town", "Luton Town", "chester", "Chester",
        "notts-county", "Notts County", "newport-county", "Newport County", "southport-central", "Southport",
        "bradford-park-avenue", "Bradford Park Avenue", "barrow", "Barrow", "stockport-county", "Stockport County",
        "crewe-alexandra", "Crewe Alexandra", "halifax-town", "Halifax Town", "barnsley", "Barnsley",
        "aldershot", "Aldershot", "hartlepools-united", "Hartlepools United", "burslem-port-vale", "Port Vale",
        "chesterfield-fc", "Chesterfield", "rochdale", "Rochdale", "lincoln-city", "Lincoln City",
        "bradford-city", "Bradford City", "wrexham", "Wrexham",
        // Scotland
        "aberdeen", "Aberdeen", "celtic", "Celtic", "clyde", "Clyde", "dundee", "Dundee",
        "dundee-united", "Dundee United", "dunfermline-athletic", "Dunfermline Athletic", "falkirk", "Falkirk",
        "hamilton-academical", "Hamilton Academical", "heart-of-midlothian", "Heart of Midlothian",
        "hibernian", "Hibernian", "kilmarnock", "Kilmarnock", "greenock-morton", "Morton",
        "motherwell", "Motherwell", "partick-thistle", "Partick Thistle", "rangers", "Rangers",
        "st-johnstone", "St Johnstone", "st-mirren", "St Mirren", "stirling-albion-fc", "Stirling Albion",
        "ayr-united", "Ayr United", "airdrieonians", "Airdrieonians", "queen-of-the-south", "Queen of the South",
        "east-fife", "East Fife", "raith-rovers", "Raith Rovers", "arbroath", "Arbroath",
        "albion-rovers", "Albion Rovers", "alloa-athletic", "Alloa Athletic", "montrose", "Montrose",
        "cowdenbeath", "Cowdenbeath", "berwick-rangers", "Berwick Rangers", "dumbarton", "Dumbarton",
        "queens-park", "Queen's Park", "third-lanark", "Third Lanark", "stranraer-fc", "Stranraer",
        "brechin-city", "Brechin City", "east-stirlingshire", "East Stirlingshire", "stenhousemuir", "Stenhousemuir",
        "forfar-athletic", "Forfar Athletic" };

    private static final String[] PACKS = { "core", "season-1889-90", "season-1890-91", "season-1891-92",
            "season-1892-93", "season-1893", "season-1893-94", "season-1894-95", "season-1895-96", "season-1896-97",
            "season-1897-98", "season-1898-99", "season-1899-1900", "season-1900-01", "season-1901-02", "season-1905-06", "season-1919-20",
            "season-1925-26", "season-1965-66" }; // PACK-99 (64a43cc73): Portsmouth and QPR live in season-1899-1900; PACK-00R: Bristol Rovers and Northampton in 1900-02

    private static JsonValue read(String path) throws Exception {
        try (InputStream in = Club1965NamesTests.class.getResourceAsStream("/gamedata/" + path)) {
            if (in == null) {
                return null;
            }
            return new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    @Test
    void the129ClubsOf196566ShowTheirPrintedNameIn1965() throws Exception {
        Map<String, String> base = new HashMap<>();
        Map<String, List<HistoryName>> history = new HashMap<>();
        for (String pack : PACKS) {
            JsonValue clubs = read(pack + "/clubs.json");
            for (JsonValue c = clubs == null ? null : clubs.child; c != null; c = c.next) {
                String id = c.getString("id");
                base.putIfAbsent(id, c.getString("name"));
                for (JsonValue n = c.has("nameHistory") ? c.get("nameHistory").child : null; n != null; n = n.next) {
                    history.computeIfAbsent(id, k -> new ArrayList<>()).add(new HistoryName(n.getString("name"),
                            n.getInt("from", 0), n.getInt("to", 0), false, n.getBoolean("rename", false), List.of()));
                }
            }
        }
        assertEquals(129, PRINTED.length / 2);
        List<String> missing = new ArrayList<>();
        for (int i = 0; i < PRINTED.length; i += 2) {
            String id = PRINTED[i];
            if (!base.containsKey(id)) {
                missing.add(id);
                continue;
            }
            assertEquals(PRINTED[i + 1], ClubNames.nameIn(base.get(id), history.get(id), 1965), id);
        }
        assertEquals(List.of(), missing, "clubs not found in the packs");
    }
}
