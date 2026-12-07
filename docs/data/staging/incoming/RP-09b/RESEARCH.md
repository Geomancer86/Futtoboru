# RP-09b: Argentina Primera 1965, the stars (internationals of 1960-66)

Method. Candidates: 1966 World Cup squad and 1962 World Cup squad of Argentina (en Wikipedia squads pages, used only to pick names). A man is staged only if his OWN en.wikipedia article prints a full birth date and a club span covering 1965. All 23 staged men reuse an existing staged person id on exact name + the same full birth date (no new people). StatsCrew is dead for Argentina; no Wikidata. Outputs: `seasons/1965/squads.json` (only the clubs touched, only these men, a partial list), `proposed/evidence_honours_RP-09b.json` {person, season "1965", capsTo, capsAsOf, honours, source, confidence, note}, `proposed/positions_RP-09b.json`.

Caps rule (as RP-41): capsTo only where the article proves it: caps span starting 1966 or later gives 0; a total whose printed span ended before 1965 gives that total (Navarro 32, Pando 11, Dominguez 58); a total running past 1965 with no by-year table gives null. capsAsOf 1965-12-31. Honours are those the article prints up to 1965 in the kinds champion / cup-winner / cup-finalist / international-trophy; runner-up league finishes, regional titles and unclear lines are not recorded.

## Now sourced, per club
- boca-juniors (6): Rattin, Roma, Marzolini, Simeone, Alfredo Rojas, Alberto Gonzalez.
- river-plate-buenos-aires (7): Onega, Solari, Sarnari, Hugo Gatti, Oscar Mas, Varacka (River 1960-65), Sainz.
- racing-club-avellaneda (2): Perfumo, Pastoriza (Racing 1964-65).
- club-atletico-independiente (2): Ferreiro, Navarro.
- banfield-athletic-club (2): Calics (Banfield 1958-65), Chaldu (1961-65).
- club-atletico-lanus (2): Irusta, Pando (Lanus 1965-67).
- velez-sarsfield (1): Rogelio Dominguez (Velez 1964-65).
- club-atletico-temperley (1): Tarabini (Temperley 1962-65; may not be a Primera club in 1965).

## Not staged (and why)
- Rafael Albrecht: own article prints 23 Aug 1941, staged `rafael-albrecht-1941` has 28 Aug 1941 (the 1962 squads page also says 28 Aug): differing birth, no merge, no new id possible under the convention. A correction decides. San Lorenzo 1963-70 covers 1965.
- Luis Artime: article contradicts itself (River 1961-65 vs Independiente 1965-67; text says he moved in 1966), so no single 1965 club.
- Nelson Lopez (Banfield): article prints birth but no club years.
- Jose Sanfilippo (Nacional URU 1964-65), Marcelo Pagani (Mantova 1964-65): abroad in 1965. Ramon Abeledo: no club listed for 1965 (and birth printed 19 vs 29 April).
- Not reached (time): 1962 squad men Ramos Delgado, Sacchi, Paez, Facundo, Belen, Rossi, Mariotti, Cap, R. Sosa, Oleniak; Copa America 1963 squad, other 1960-66 internationals (e.g. Rosendo Hernandez ... any not in the two World Cup squads).
- Mismatch to note: the 1966 squads page and the staged id for Navarro differ (`ruben-navarro-1933` born 11 Mar 1933 vs `ruben-marino-navarro-1933` 30 Mar 1933 printed on his own article); the latter was used. `ruben-navarro-club-atletico-independiente-1865` (30 Mar 1933) is a placeholder duplicate of the same man: run `placeholder_born_dupes.py` at fold. The Independiente 1965 squad on develop lists `ruben-navarro-1933`.
- Gatti is outside "full international 1960-66" (debut 1967); staged anyway with capsTo 0 as he was in the 1966 squad.
