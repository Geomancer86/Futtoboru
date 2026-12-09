# RP-ARG65S3: identity evidence and birth dates for RP-ARG65S men, round 3 (research record only)

Producer D82 Q-6. Continues RP-ARG65S2 (49 men, folded). Output is only `proposed/identities_1965_RP-ARG65S3.json` (same shape as S2): no person ids, no pack edits, no Wikidata. 37 new men; none overlaps the S2 rows.

## Method
One request at a time. The man's own es.wikipedia article; URL taken from the club's es "Anexo:Futbolistas del Club ..." list where it had a link (Rosario Central, Lanús), otherwise guessed from the printed name (a 404 was never retried or varied), or from one WebSearch. Accepted only when the article states a club span covering 1965 at THAT club (career table/infobox) or prose saying so (flagged `evidence: weaker: prose`), and the name matches the printed line-up name (short forms noted). Where one page gives two birth dates (text vs infobox vs category year) `birth_date` is null and `birth_dates_seen` keeps both. Two men (Gatti, Solari) are already staged (overlap, not linked). Budget ~45 min: stopped there.

## Flags for the PM
- Weaker (prose only): Jorge Ginarte (Huracán, "llamado a Huracán en 1963", five seasons), Néstor Togneri (Platense "entre 1957 y 1967").
- Birth date left null for conflict: Aldo Poy, Domingo Aranda, Carlos Griguol, César Menotti.
- NOT confirmed, held out of the JSON: Ediberto Righi (Banfield). His article is "Edilberto Righi" and has Banfield rows 1960-1969 including 1965 (34 apps), but the printed name differs by one letter; not inferred. Article birth_date 4 July 1934 vs category 1936.
- Luis Carrizo (Racing): article says only "desembarcó en 1963" and 100 matches, title 1966; no 1965 span stated, so not confirmed.
- Hugo Gatti (hugo-gatti-1944) and Jorge Solari (jorge-solari-1941) are already staged with the same birth dates: overlap, not linked.
- Rogelio Domínguez: printed form in RP-ARG65S has U+FFFD; article spelling given in `name_from_article`.

## Per club (confirmed / men in the club list)
- rosario-central: 11 of 21. Confirmed: Aldo Poy, Edgardo Andrada, Carlos Bulla, Néstor Manfredi, Norberto Bautista, Domingo Aranda, José Casares, José Mesiano, Ricardo Giménez, Otto Sesana, Adolfo Bielli. Searched, not confirmed: Miguel Raimondo (guessed URL 404). Not on the Anexo page text read (first 100000 chars): Julio Cortés, Antonio Manillo, Néstor Borgogno, Ricardo Hipólito, Martín Canseco, Ernesto Juárez, Roque Palacios, Ricardo Palma (not searched). Dead URL: Ricardo_Giménez_(futbolista) 404.
- newells-old-boys: 0 of 26. Searched, not confirmed: Alfredo Gironacci, Salvador Scoppa, Roberto Carranza (guessed URLs 404, no search). The Anexo URL tried returned a page that did not list the men. Not searched: the other 23 men.
- club-atletico-huracan: 4 of 24. Confirmed: Eladio Zárate, Carlos Buttice, Héctor Facundo, Jorge Ginarte (weaker). Searched, not confirmed: Tito Gómez (futbolista), Roberto Brookes (guessed URLs 404). Not searched: the other 18.
- argentinos-juniors: 1 of 22. Confirmed: Roberto Puppo. One WebSearch found no article for Ricardo Ulrich, Osmar Miguelucci, Abel Vieitez, Oscar Storti (a search miss, not a proven absence). Not searched otherwise: the other 20.
- ferro-carril-oeste: 0 of 21. Not searched.
- club-atletico-lanus: 5 of 21. Confirmed: Bernardo Acosta, Juan De Mario, Angel Silva, Juan Guidi, Ramón Cabrero. Searched, not confirmed: Rolando Irusta (guessed URL 404; the Anexo shows no link). No Anexo link (so not searched): Francisco Bravo, Roberto Avalos, Rogelio Tedesco, Mario Degl'Innocenti, Roberto Paz, Fernando Parenti, Oscar Iglesias, Martín Pando, Abel Da Graca, Norberto Menutti, Carlos Cáceres, Eduardo Cueto, Melchor Sabella, Rodolfo Duarte. The last 10376 characters of the Anexo were not read.
- gimnasia-y-esgrima-la-plata: 3 of 24. Confirmed: Carlos Minoián (article Minoian), Héctor Antonio, Walter Davoine. Anexo URL guessed 404. Not searched: the other 21.
- banfield-athletic-club: 0 of 20 (Righi held out, see flags). Anexo URL 404. Not searched: the other 19.
- platense: 2 of 22. Confirmed: José Yudica, Néstor Togneri (weaker). Not searched: the other 20.
- club-atletico-atlanta: 1 of 21. Confirmed: Carlos Griguol. Not searched: the other 20.
- chacarita-juniors: 0 of 21. Not searched.
- Seven earlier clubs: river-plate-buenos-aires +3 (Hugo Gatti, Luis Artime, Jorge Solari; 2 overlaps); boca-juniors +2 (César Menotti, Oreste Corbatta); estudiantes-la-plata +1 (Carlos Pachamé; Hugo Spadaro guessed URL 404); velez-sarsfield +1 (Rogelio Domínguez); racing-club-avellaneda +1 (Angel Bargas; Luis Carrizo not confirmed; found no 1965 span); san-lorenzo-de-almagro +2 (Alberto Rendo, Victorio Casa); independiente +0 (Tomás Rolán guessed URL 404).

Total: 37 identity rows (2 flagged weaker, 2 overlaps, 4 with conflicting birth dates left null), 1 held out.

## Fold (RP-ARG65S3, 2026-12-08)
- `incoming/RP-ARG65S3/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/identities_1965_RP-ARG65S3.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
