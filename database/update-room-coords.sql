-- Room coordinate update: normalized positions matching actual floor plan images
-- mapX = fraction of image width (0-1), mapY = fraction of image height (0-1)
-- Main campus images are 700x950 (scaled from 4500x6300 originals)
-- Kovler images are 700x950 (scaled from 1275x1650 originals)
-- In imageMode: canvas_x = mapX * 700, canvas_y = mapY * 950

-- ── LEVEL 00 ─────────────────────────────────────────────────────────────────
UPDATE rooms SET map_x=0.07, map_y=0.48 WHERE room_number='C004';
UPDATE rooms SET map_x=0.08, map_y=0.38 WHERE room_number='C007';
UPDATE rooms SET map_x=0.11, map_y=0.39 WHERE room_number='C008';
UPDATE rooms SET map_x=0.11, map_y=0.43 WHERE room_number='C009';
UPDATE rooms SET map_x=0.13, map_y=0.44 WHERE room_number='C010';
UPDATE rooms SET map_x=0.08, map_y=0.47 WHERE room_number='C011';
UPDATE rooms SET map_x=0.11, map_y=0.50 WHERE room_number='C012';
UPDATE rooms SET map_x=0.13, map_y=0.53 WHERE room_number='C013';
UPDATE rooms SET map_x=0.14, map_y=0.57 WHERE room_number='C014';
UPDATE rooms SET map_x=0.07, map_y=0.33 WHERE room_number='C018';
UPDATE rooms SET map_x=0.44, map_y=0.57 WHERE room_number='C021';
UPDATE rooms SET map_x=0.38, map_y=0.50 WHERE room_number='C022';
UPDATE rooms SET map_x=0.08, map_y=0.45 WHERE room_number='C023';
UPDATE rooms SET map_x=0.52, map_y=0.45 WHERE room_number='C024';
UPDATE rooms SET map_x=0.84, map_y=0.57 WHERE room_number='C033';

-- ── LEVEL 01 — Gordon Parks ──────────────────────────────────────────────────
UPDATE rooms SET map_x=0.14, map_y=0.10 WHERE room_number='N104';
UPDATE rooms SET map_x=0.23, map_y=0.11 WHERE room_number='N106';
UPDATE rooms SET map_x=0.50, map_y=0.19 WHERE room_number='N107';
UPDATE rooms SET map_x=0.73, map_y=0.09 WHERE room_number='N108';
UPDATE rooms SET map_x=0.44, map_y=0.22 WHERE room_number='N109';
UPDATE rooms SET map_x=0.25, map_y=0.15 WHERE room_number='N110';
UPDATE rooms SET map_x=0.30, map_y=0.15 WHERE room_number='N112';
UPDATE rooms SET map_x=0.77, map_y=0.11 WHERE room_number='N113';
UPDATE rooms SET map_x=0.23, map_y=0.20 WHERE room_number='N115';
UPDATE rooms SET map_x=0.50, map_y=0.26 WHERE room_number='N119';
UPDATE rooms SET map_x=0.74, map_y=0.25 WHERE room_number='N122';

-- ── LEVEL 01 — Judd Hall ─────────────────────────────────────────────────────
UPDATE rooms SET map_x=0.08, map_y=0.44 WHERE room_number='C103';
UPDATE rooms SET map_x=0.08, map_y=0.38 WHERE room_number='C104';
UPDATE rooms SET map_x=0.12, map_y=0.44 WHERE room_number='C105';
UPDATE rooms SET map_x=0.08, map_y=0.34 WHERE room_number='C108';
UPDATE rooms SET map_x=0.12, map_y=0.34 WHERE room_number='C109';
UPDATE rooms SET map_x=0.12, map_y=0.31 WHERE room_number='C110';
UPDATE rooms SET map_x=0.08, map_y=0.30 WHERE room_number='C111';
UPDATE rooms SET map_x=0.08, map_y=0.49 WHERE room_number='C116';
UPDATE rooms SET map_x=0.12, map_y=0.50 WHERE room_number='C117';
UPDATE rooms SET map_x=0.38, map_y=0.40 WHERE room_number='C119';
UPDATE rooms SET map_x=0.42, map_y=0.40 WHERE room_number='C121';
UPDATE rooms SET map_x=0.46, map_y=0.40 WHERE room_number='C123';
UPDATE rooms SET map_x=0.50, map_y=0.40 WHERE room_number='C125';
UPDATE rooms SET map_x=0.54, map_y=0.40 WHERE room_number='C127';
UPDATE rooms SET map_x=0.49, map_y=0.44 WHERE room_number='C124';
UPDATE rooms SET map_x=0.84, map_y=0.32 WHERE room_number='C129';
UPDATE rooms SET map_x=0.84, map_y=0.38 WHERE room_number='C131';
UPDATE rooms SET map_x=0.84, map_y=0.44 WHERE room_number='C134';
UPDATE rooms SET map_x=0.57, map_y=0.47 WHERE room_number='C135';
UPDATE rooms SET map_x=0.90, map_y=0.55 WHERE room_number='C141';
UPDATE rooms SET map_x=0.90, map_y=0.62 WHERE room_number='C142';
UPDATE rooms SET map_x=0.84, map_y=0.58 WHERE room_number='C143';

-- ── LEVEL 01 — Blaine South ──────────────────────────────────────────────────
UPDATE rooms SET map_x=0.13, map_y=0.83 WHERE room_number='S102';
UPDATE rooms SET map_x=0.18, map_y=0.83 WHERE room_number='S103';
UPDATE rooms SET map_x=0.27, map_y=0.83 WHERE room_number='S106';
UPDATE rooms SET map_x=0.34, map_y=0.83 WHERE room_number='S107';
UPDATE rooms SET map_x=0.37, map_y=0.83 WHERE room_number='S108';
UPDATE rooms SET map_x=0.47, map_y=0.83 WHERE room_number='S111';
UPDATE rooms SET map_x=0.42, map_y=0.83 WHERE room_number='S112';
UPDATE rooms SET map_x=0.52, map_y=0.83 WHERE room_number='S113';
UPDATE rooms SET map_x=0.56, map_y=0.83 WHERE room_number='S114';
UPDATE rooms SET map_x=0.65, map_y=0.83 WHERE room_number='S118';
UPDATE rooms SET map_x=0.73, map_y=0.83 WHERE room_number='S119';
UPDATE rooms SET map_x=0.85, map_y=0.83 WHERE room_number='S120';

-- ── LEVEL 02 — Gordon Parks ──────────────────────────────────────────────────
UPDATE rooms SET map_x=0.14, map_y=0.14 WHERE room_number='N202';
UPDATE rooms SET map_x=0.19, map_y=0.11 WHERE room_number='N204';
UPDATE rooms SET map_x=0.16, map_y=0.18 WHERE room_number='N205';
UPDATE rooms SET map_x=0.25, map_y=0.11 WHERE room_number='N206';
UPDATE rooms SET map_x=0.28, map_y=0.14 WHERE room_number='N208';
UPDATE rooms SET map_x=0.28, map_y=0.10 WHERE room_number='N209';
UPDATE rooms SET map_x=0.37, map_y=0.11 WHERE room_number='N210';
UPDATE rooms SET map_x=0.38, map_y=0.15 WHERE room_number='N211';
UPDATE rooms SET map_x=0.49, map_y=0.11 WHERE room_number='N212';
UPDATE rooms SET map_x=0.56, map_y=0.11 WHERE room_number='N213';
UPDATE rooms SET map_x=0.62, map_y=0.11 WHERE room_number='N214';
UPDATE rooms SET map_x=0.67, map_y=0.11 WHERE room_number='N215';
UPDATE rooms SET map_x=0.73, map_y=0.11 WHERE room_number='N216';
UPDATE rooms SET map_x=0.77, map_y=0.15 WHERE room_number='N217';
UPDATE rooms SET map_x=0.80, map_y=0.11 WHERE room_number='N218';
UPDATE rooms SET map_x=0.83, map_y=0.11 WHERE room_number='N219';
UPDATE rooms SET map_x=0.76, map_y=0.23 WHERE room_number='N230';
UPDATE rooms SET map_x=0.81, map_y=0.23 WHERE room_number='N232';

-- ── LEVEL 02 — Judd Hall ─────────────────────────────────────────────────────
UPDATE rooms SET map_x=0.08, map_y=0.62 WHERE room_number='C202';
UPDATE rooms SET map_x=0.08, map_y=0.57 WHERE room_number='C203';
UPDATE rooms SET map_x=0.11, map_y=0.37 WHERE room_number='C205';
UPDATE rooms SET map_x=0.08, map_y=0.53 WHERE room_number='C208';
UPDATE rooms SET map_x=0.31, map_y=0.40 WHERE room_number='C210';
UPDATE rooms SET map_x=0.31, map_y=0.36 WHERE room_number='C211';
UPDATE rooms SET map_x=0.36, map_y=0.50 WHERE room_number='C212';
UPDATE rooms SET map_x=0.40, map_y=0.41 WHERE room_number='C213';
UPDATE rooms SET map_x=0.45, map_y=0.41 WHERE room_number='C215';
UPDATE rooms SET map_x=0.51, map_y=0.41 WHERE room_number='C217';
UPDATE rooms SET map_x=0.56, map_y=0.41 WHERE room_number='C225';
UPDATE rooms SET map_x=0.37, map_y=0.50 WHERE room_number='C216';
UPDATE rooms SET map_x=0.43, map_y=0.50 WHERE room_number='C222';
UPDATE rooms SET map_x=0.48, map_y=0.50 WHERE room_number='C224';
UPDATE rooms SET map_x=0.52, map_y=0.50 WHERE room_number='C226';
UPDATE rooms SET map_x=0.34, map_y=0.45 WHERE room_number='C218';
UPDATE rooms SET map_x=0.08, map_y=0.49 WHERE room_number='C228';
UPDATE rooms SET map_x=0.84, map_y=0.33 WHERE room_number='C231';
UPDATE rooms SET map_x=0.84, map_y=0.38 WHERE room_number='C232';
UPDATE rooms SET map_x=0.84, map_y=0.43 WHERE room_number='C233';
UPDATE rooms SET map_x=0.84, map_y=0.48 WHERE room_number='C234';
UPDATE rooms SET map_x=0.90, map_y=0.52 WHERE room_number='C237';

-- ── LEVEL 02 — Blaine South ──────────────────────────────────────────────────
UPDATE rooms SET map_x=0.08, map_y=0.67 WHERE room_number='S201';
UPDATE rooms SET map_x=0.15, map_y=0.83 WHERE room_number='S203';
UPDATE rooms SET map_x=0.33, map_y=0.83 WHERE room_number='S207';
UPDATE rooms SET map_x=0.42, map_y=0.83 WHERE room_number='S208';
UPDATE rooms SET map_x=0.50, map_y=0.83 WHERE room_number='S209';
UPDATE rooms SET map_x=0.54, map_y=0.83 WHERE room_number='S210';
UPDATE rooms SET map_x=0.24, map_y=0.83 WHERE room_number='S211';
UPDATE rooms SET map_x=0.68, map_y=0.83 WHERE room_number='S215';
UPDATE rooms SET map_x=0.74, map_y=0.83 WHERE room_number='S216';
UPDATE rooms SET map_x=0.83, map_y=0.77 WHERE room_number='S219';
UPDATE rooms SET map_x=0.86, map_y=0.83 WHERE room_number='S220';
UPDATE rooms SET map_x=0.91, map_y=0.82 WHERE room_number='S221';
UPDATE rooms SET map_x=0.94, map_y=0.82 WHERE room_number='S222';

-- ── LEVEL 03 — Gordon Parks ──────────────────────────────────────────────────
UPDATE rooms SET map_x=0.27, map_y=0.10 WHERE room_number='N301';
UPDATE rooms SET map_x=0.32, map_y=0.10 WHERE room_number='N302';
UPDATE rooms SET map_x=0.63, map_y=0.10 WHERE room_number='N303';
UPDATE rooms SET map_x=0.57, map_y=0.15 WHERE room_number='N304';
UPDATE rooms SET map_x=0.22, map_y=0.20 WHERE room_number='N305';
UPDATE rooms SET map_x=0.48, map_y=0.10 WHERE room_number='N306';
UPDATE rooms SET map_x=0.53, map_y=0.10 WHERE room_number='N308';
UPDATE rooms SET map_x=0.73, map_y=0.10 WHERE room_number='N311';
UPDATE rooms SET map_x=0.38, map_y=0.10 WHERE room_number='N314';
UPDATE rooms SET map_x=0.43, map_y=0.10 WHERE room_number='N316';
UPDATE rooms SET map_x=0.68, map_y=0.10 WHERE room_number='N318';
UPDATE rooms SET map_x=0.78, map_y=0.10 WHERE room_number='N320';
UPDATE rooms SET map_x=0.82, map_y=0.20 WHERE room_number='N330';
UPDATE rooms SET map_x=0.87, map_y=0.20 WHERE room_number='N331';

-- ── LEVEL 03 — Judd Hall ─────────────────────────────────────────────────────
UPDATE rooms SET map_x=0.08, map_y=0.49 WHERE room_number='C303';
UPDATE rooms SET map_x=0.08, map_y=0.55 WHERE room_number='C304';
UPDATE rooms SET map_x=0.08, map_y=0.36 WHERE room_number='C305';
UPDATE rooms SET map_x=0.08, map_y=0.40 WHERE room_number='C306';
UPDATE rooms SET map_x=0.13, map_y=0.38 WHERE room_number='C307';
UPDATE rooms SET map_x=0.08, map_y=0.43 WHERE room_number='C308';
UPDATE rooms SET map_x=0.13, map_y=0.43 WHERE room_number='C309';
UPDATE rooms SET map_x=0.08, map_y=0.58 WHERE room_number='C316';
UPDATE rooms SET map_x=0.16, map_y=0.37 WHERE room_number='C318';
UPDATE rooms SET map_x=0.16, map_y=0.43 WHERE room_number='C322';
UPDATE rooms SET map_x=0.36, map_y=0.50 WHERE room_number='C324';
UPDATE rooms SET map_x=0.42, map_y=0.42 WHERE room_number='C319';
UPDATE rooms SET map_x=0.49, map_y=0.42 WHERE room_number='C323';
UPDATE rooms SET map_x=0.54, map_y=0.47 WHERE room_number='C325A';
UPDATE rooms SET map_x=0.54, map_y=0.42 WHERE room_number='C325B';
UPDATE rooms SET map_x=0.57, map_y=0.47 WHERE room_number='C326';
UPDATE rooms SET map_x=0.36, map_y=0.43 WHERE room_number='C328';
UPDATE rooms SET map_x=0.43, map_y=0.47 WHERE room_number='C331';
UPDATE rooms SET map_x=0.58, map_y=0.42 WHERE room_number='C339';
UPDATE rooms SET map_x=0.84, map_y=0.33 WHERE room_number='C342';
UPDATE rooms SET map_x=0.84, map_y=0.39 WHERE room_number='C343A';
UPDATE rooms SET map_x=0.84, map_y=0.44 WHERE room_number='C343B';
UPDATE rooms SET map_x=0.84, map_y=0.49 WHERE room_number='C344';
UPDATE rooms SET map_x=0.90, map_y=0.44 WHERE room_number='C347';
UPDATE rooms SET map_x=0.90, map_y=0.49 WHERE room_number='C348';

-- ── LEVEL 03 — Blaine South ──────────────────────────────────────────────────
UPDATE rooms SET map_x=0.10, map_y=0.82 WHERE room_number='S301';
UPDATE rooms SET map_x=0.19, map_y=0.82 WHERE room_number='S303';
UPDATE rooms SET map_x=0.25, map_y=0.82 WHERE room_number='S304';
UPDATE rooms SET map_x=0.09, map_y=0.86 WHERE room_number='S306';
UPDATE rooms SET map_x=0.20, map_y=0.86 WHERE room_number='S307';
UPDATE rooms SET map_x=0.26, map_y=0.86 WHERE room_number='S308';
UPDATE rooms SET map_x=0.34, map_y=0.82 WHERE room_number='S309';
UPDATE rooms SET map_x=0.34, map_y=0.86 WHERE room_number='S310';
UPDATE rooms SET map_x=0.57, map_y=0.82 WHERE room_number='S314';
UPDATE rooms SET map_x=0.62, map_y=0.82 WHERE room_number='S315';
UPDATE rooms SET map_x=0.47, map_y=0.86 WHERE room_number='S316';
UPDATE rooms SET map_x=0.80, map_y=0.82 WHERE room_number='S319';
UPDATE rooms SET map_x=0.86, map_y=0.82 WHERE room_number='S320';
UPDATE rooms SET map_x=0.93, map_y=0.82 WHERE room_number='S321';

-- ── LEVEL 04 — Judd Hall ─────────────────────────────────────────────────────
UPDATE rooms SET map_x=0.08, map_y=0.60 WHERE room_number='C403';
UPDATE rooms SET map_x=0.08, map_y=0.54 WHERE room_number='C404';
UPDATE rooms SET map_x=0.08, map_y=0.48 WHERE room_number='C405';
UPDATE rooms SET map_x=0.11, map_y=0.56 WHERE room_number='C406';
UPDATE rooms SET map_x=0.11, map_y=0.50 WHERE room_number='C407';
UPDATE rooms SET map_x=0.11, map_y=0.44 WHERE room_number='C408';
UPDATE rooms SET map_x=0.08, map_y=0.42 WHERE room_number='C409';
UPDATE rooms SET map_x=0.12, map_y=0.46 WHERE room_number='C415';

-- ── LEVEL 04 — Blaine South ──────────────────────────────────────────────────
UPDATE rooms SET map_x=0.09, map_y=0.78 WHERE room_number='S401';
UPDATE rooms SET map_x=0.14, map_y=0.82 WHERE room_number='S402';
UPDATE rooms SET map_x=0.24, map_y=0.82 WHERE room_number='S405';
UPDATE rooms SET map_x=0.32, map_y=0.82 WHERE room_number='S407';
UPDATE rooms SET map_x=0.47, map_y=0.82 WHERE room_number='S411';
UPDATE rooms SET map_x=0.55, map_y=0.82 WHERE room_number='S413';
UPDATE rooms SET map_x=0.62, map_y=0.82 WHERE room_number='S415';
UPDATE rooms SET map_x=0.70, map_y=0.82 WHERE room_number='S416';
UPDATE rooms SET map_x=0.76, map_y=0.82 WHERE room_number='S417';
UPDATE rooms SET map_x=0.88, map_y=0.78 WHERE room_number='S421';
UPDATE rooms SET map_x=0.88, map_y=0.82 WHERE room_number='S422';

-- ── KOVLER Floor 1 (coordinates in kovler1.png space) ────────────────────────
UPDATE rooms SET map_x=0.30, map_y=0.20 WHERE room_number='KV121';
UPDATE rooms SET map_x=0.50, map_y=0.85 WHERE room_number='SU101';
UPDATE rooms SET map_x=0.23, map_y=0.70 WHERE room_number='SU102';
UPDATE rooms SET map_x=0.45, map_y=0.57 WHERE room_number='SU103';
UPDATE rooms SET map_x=0.73, map_y=0.25 WHERE room_number='SU105';
UPDATE rooms SET map_x=0.25, map_y=0.64 WHERE room_number='SU106';
UPDATE rooms SET map_x=0.73, map_y=0.57 WHERE room_number='SU109';
UPDATE rooms SET map_x=0.60, map_y=0.65 WHERE room_number='SU110';
UPDATE rooms SET map_x=0.65, map_y=0.58 WHERE room_number='SU111';
UPDATE rooms SET map_x=0.65, map_y=0.72 WHERE room_number='SU112';
UPDATE rooms SET map_x=0.73, map_y=0.65 WHERE room_number='SU114';
UPDATE rooms SET map_x=0.73, map_y=0.71 WHERE room_number='SU116';
UPDATE rooms SET map_x=0.48, map_y=0.57 WHERE room_number='SU117';
UPDATE rooms SET map_x=0.68, map_y=0.38 WHERE room_number='SU118';

-- ── KOVLER Floor 2 (coordinates in kovler2.png space) ────────────────────────
UPDATE rooms SET map_x=0.45, map_y=0.24 WHERE room_number='KV219';
UPDATE rooms SET map_x=0.78, map_y=0.72 WHERE room_number='SU201';
UPDATE rooms SET map_x=0.32, map_y=0.72 WHERE room_number='SU202';
UPDATE rooms SET map_x=0.50, map_y=0.57 WHERE room_number='SU203';
UPDATE rooms SET map_x=0.32, map_y=0.55 WHERE room_number='SU206';
UPDATE rooms SET map_x=0.44, map_y=0.55 WHERE room_number='SU207';
UPDATE rooms SET map_x=0.65, map_y=0.55 WHERE room_number='SU209';

-- ── KOVLER Floor 3 (coordinates in kovler3.png space) ────────────────────────
UPDATE rooms SET map_x=0.50, map_y=0.35 WHERE room_number='SU301';
UPDATE rooms SET map_x=0.50, map_y=0.72 WHERE room_number='SU306';
