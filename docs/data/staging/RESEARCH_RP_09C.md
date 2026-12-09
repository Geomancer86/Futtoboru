# RP-09c: Argentina Primera 1965, more stars (1962 World Cup, Copa America 1963, 1964 Nations Cup)

Method and rules as RP-09b (own en.wikipedia article prints a full birth date and club years covering 1965; reuse a staged person only on exact name + same full birth date; no Wikidata). Candidates picked from the en squads pages of the 1962 World Cup and the 1963 South American Championship, plus the 1964 Taca das Nacoes line-ups. Caps: capsTo only where the printed span ended by 1965 (total as printed, capsAsOf 1965-12-31); span running on, undated or conflicting totals give null.

## Staged (16 men, all reuse an existing staged id)
- river-plate-buenos-aires (4): Ramos Delgado (caps 25), Cap (11), Lallana (5), Carrizo (20).
- boca-juniors (2): Sacchi (15; id federico-jorge-sacchi-1936), Menotti (null).
- racing-club-avellaneda (2): Ruben Sosa (18; page table partly garbled), Oscar Raimundo Martin (8).
- club-atletico-independiente (2): Mario Rodriguez (10), Raul Savoy (null; duplicate placeholder raul-savoy-club-atletico-independiente-1865, same birth: run placeholder_born_dupes.py at fold).
- san-lorenzo-de-almagro (2): Raul Paez (3), Telch (null).
- club-atletico-huracan (1): Facundo (7). newells-old-boys (1): Belen (null, 31 undated). rosario-central (1): Andrada (null). banfield-athletic-club (1): Zarate (null: 15 vs 14 caps in the article).

## Not staged (and why)
- Birth date differs from the staged same-name person (list only, no second id): Raul Bernao (article 4 Nov 1941; staged raul-bernao-1941 has 1941-01-01, which looks like a year placeholder); Carlos Griguol (article contradicts itself, 4 Sep 1936 infobox vs 1934 lead; staged 1934-09-04); Federico Sacchi (used the staged record with 4 Sep 1936; the other staged federico-sacchi-1936 has 9 Aug 1936, as the 1962 squads page prints).
- No club years on the article: Mariotti, Norberto Bautista, Nestor Cardoso, Roque Ditro, Jorge Hugo Fernandez, Enrique Santiago Fernandez, Ernesto Juarez, Jose Mesiano, Jose Vazquez (born 7 Dec 1940, staged jose-vazquez-1942 differs anyway), Alberto Rendo (club table garbled).
- Abroad or not at a 1965 Primera club: Oscar Rossi (Atletico Nacional 1965), Oleniak (Universidad de Chile), Prospitti (Nacional 1965-66, country not given), Pizzuti (career ended 1963).
- Not reached: Abel Vieitez and Miguel Angel Vidal (1964 line-up; en articles not found under the guessed titles), other 1960-66 caps beyond these lists.

## Fold (RP-09c, 2026-12-07)
- `incoming/RP-09c/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/evidence_honours_RP-09c.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_RP-09c.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1965/squads.json`: 0 new, 0 identical, 9 differing, 9 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1965/squads.json: `river-plate-buenos-aires` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1965/squads.json: `boca-juniors` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1965/squads.json: `san-lorenzo-de-almagro` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1965/squads.json: `club-atletico-huracan` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1965/squads.json: `newells-old-boys` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1965/squads.json: `racing-club-avellaneda` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1965/squads.json: `rosario-central` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1965/squads.json: `club-atletico-independiente` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1965/squads.json: `banfield-athletic-club` differs from the top-level record (top-level kept, sources/notes merged)
