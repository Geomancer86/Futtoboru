# POS-65: usual positions, Argentina 1967 and England 1965-66 (staging)

CSV: `positions_1965-67_POS-65.csv` (720 rows: 684 Argentina, 36 England). Columns: pack, club, person_id, name, position, reading_rule (with n = reads at that slot / all reads), source, confidence.

## Argentina 1967 (all 33 real squads; 684 men, 507 "sourced", 177 "low")
- Source: AFA "Crónicas y Estadísticas 1a División 1967" (historical-lineups.com PDF), 809 printed Metropolitano/Nacional line-ups (the pack's own source; 1003 printed, 194 skipped where the text parse was not a clean 1;4;3;3).
- **Reading rule (AR67-433):** every XI is printed as groups split by `;`: 1 goalkeeper; 4 backs; 3 midfielders; 3 forwards, each group listed right to left (Boca: Suñé, Magdalena, Silveira, Marzolini). Slot = group + place: backs 1 and 4 full-back, backs 2 and 3 centre-half; the 3 mids half-back; forwards right-wing, centre-forward, left-wing. The shirt number is not printed. The man's position = his most played slot.
- "sourced" = at least 2 printed reads and the top slot in 60%+ of them; "low" = 1 read or a split. All reads are one printed source (no second source cross-check done; the es Wikipedia / BDFA pass was not reached).
- Caveat: a 4-3-3 left forward is called left-wing even for an inside-left (Maschio 19 of 21 reads, Racing); the 2-3-5 pack slots are therefore a mapping, not the man's article position. A code lane may remap the 4-3-3 centre mid to wing-half/inside by the D86 shapes.
- Coverage (men, sourced/low): Racing 27 (20/7), Boca 28 (22/6), River 28 (22/6), Independiente 16 (15/1), Estudiantes 17 (16/1), Velez 25, Huracan 26, San Lorenzo 22, Newell's 25, Rosario Central 21, Quilmes 24, Union 26, Colon 28, Chacarita 29, Argentinos 26, Banfield 24, Atlanta 24, Lanus 21, Platense 16, Ferro 25, Gimnasia LP 20, Deportivo Espanol 25 (all 17-23 sourced). Interior clubs are thin: San Martin (Mendoza) 10 (0/10), San Lorenzo MdP 10 (0/10), Central Cordoba SdE 12 (2/10), Chaco For Ever 13 (2/11), Olimpo 13, Racing Cordoba 17, Sp. Guzman 13, Almagro, Defensores de Belgrano, Los Andes, Tigre 15-19 (mostly sourced).
- Pack placeholders disagree often (Estudiantes, Independiente: keepers set half-back).

## England 1965-66 (Liverpool 16 and Manchester United 20 men only; all "low")
- Source: en Wikipedia club season pages, squad table Pos column: Liverpool DF/MF/FW/GK (line only), Manchester United FB/HB/FW/GK. One read each, no slot, no shirt numbers.
- Not reached: Everton and Chelsea season pages have no squad table; the Leeds page URL 404'd; 18 other First Division clubs untouched. englandfootballonline and RSSSF/11v11 line-ups still to read.
- Vocabulary: FB = full-back, HB = half-back, GK = goalkeeper, DF = defender, MF = midfielder, FW = forward (staged aliases the validator accepts; defender, midfielder and forward are line words, not slots).

## For the code lane
1. Apply Argentina rows of confidence "sourced" to `season-1967/seasons/1967/squads.json` positions (source = the PDF url) over placeholders; leave "low" as is unless the placeholder is a goalkeeper mismatch.
2. Do not apply the England rows (line words only); wait for slot-level line-ups.
