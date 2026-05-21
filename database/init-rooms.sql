-- Full room initialization for UCLS Lab Schools campus
-- Covers: Main Campus (Judd/Gordon Parks/Blaine South) Levels 00-04 + Sunny/Kovler Floors 1-3
-- Building codes: C-prefix=Judd, N-prefix=Gordon Parks, S-prefix=Blaine, KV/SU-prefix=Kovler

CREATE TABLE IF NOT EXISTS rooms (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    name          TEXT    NOT NULL,
    room_number   TEXT,
    building      TEXT,
    floor         INTEGER,
    category      TEXT,
    subject       TEXT,
    description   TEXT,
    photo_path    TEXT,
    panorama_path TEXT,
    map_x         REAL,
    map_y         REAL
);

CREATE INDEX IF NOT EXISTS idx_rooms_name        ON rooms(name);
CREATE INDEX IF NOT EXISTS idx_rooms_room_number ON rooms(room_number);
CREATE INDEX IF NOT EXISTS idx_rooms_category    ON rooms(category);
CREATE INDEX IF NOT EXISTS idx_rooms_building    ON rooms(building);

-- ─────────────────────────────────────────────────────────────────────────────
-- LEVEL 00  (Main Campus basement / ground floor)
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('Building & Grounds',      'C004', 'Judd', 0, 'office',    'Admin',   'Facilities and building management office.',          0.11, 0.71),
('Room C007',               'C007', 'Judd', 0, 'classroom', NULL,      'Classroom on Level 00.',                              0.14, 0.47),
('Room C008',               'C008', 'Judd', 0, 'classroom', NULL,      'Classroom on Level 00.',                              0.17, 0.47),
('Information Services',    'C009', 'Judd', 0, 'office',    'Admin',   'Reprographics and information services.',             0.14, 0.55),
('Room C010',               'C010', 'Judd', 0, 'classroom', NULL,      'Classroom on Level 00.',                              0.17, 0.55),
('Room C011',               'C011', 'Judd', 0, 'classroom', NULL,      'Classroom on Level 00.',                              0.11, 0.55),
('Room C012',               'C012', 'Judd', 0, 'classroom', NULL,      'Classroom on Level 00.',                              0.20, 0.47),
('Room C013',               'C013', 'Judd', 0, 'classroom', NULL,      'Classroom on Level 00.',                              0.20, 0.55),
('Journalism',              'C014', 'Judd', 0, 'studio',    'Arts',    'Journalism and student media workspace.',             0.23, 0.47),
('Parent Association',      'C018', 'Judd', 0, 'office',    'Admin',   'Parent association office and resources.',            0.11, 0.31),
('Dining Hall',             'C021', 'Judd', 0, 'cafeteria', 'Dining',  'Main student dining hall.',                           0.17, 0.63),
('Faculty Lounge',          'C022', 'Judd', 0, 'office',    'Admin',   'Faculty break and meeting lounge.',                   0.14, 0.63),
('MS Dean''s Office',       'C023', 'Judd', 0, 'office',    'Admin',   'Middle School Dean of Students office.',              0.11, 0.39),
('Senior Lounge',           'C024', 'Judd', 0, 'office',    'Admin',   'Senior student lounge and common area.',              0.23, 0.39),
('Copy Center & Mail Room', 'C033', 'Judd', 0, 'office',    'Admin',   'Copying, printing, and mail distribution center.',   0.20, 0.71);

-- ─────────────────────────────────────────────────────────────────────────────
-- LEVEL 01  –  Gordon Parks Arts Center
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('Alumni & Development',         'N104', 'Gordon Parks', 1, 'office',    'Admin',   'Alumni relations and development office.',            0.41, 0.31),
('MS Drama Studio',              'N106', 'Gordon Parks', 1, 'studio',    'Arts',    'Markovitz Family MS Drama Studio.',                   0.43, 0.31),
('Sherry Lansing Theatre',       'N107', 'Gordon Parks', 1, 'auditorium','Arts',    'Main performance theater named after Sherry Lansing.', 0.45, 0.44),
('Gallery',                      'N108', 'Gordon Parks', 1, 'studio',    'Arts',    'Art gallery and exhibition space.',                    0.47, 0.31),
('Parks Assembly Hall',          'N109', 'Gordon Parks', 1, 'auditorium','Admin',   'Gordon Parks assembly and event hall.',                0.41, 0.38),
('Orchestra Room',               'N110', 'Gordon Parks', 1, 'studio',    'Arts',    'Orchestra rehearsal room.',                            0.43, 0.38),
('Band Room',                    'N112', 'Gordon Parks', 1, 'studio',    'Arts',    'Concert band and ensemble rehearsal room.',            0.45, 0.38),
('Operations & Safety',          'N113', 'Gordon Parks', 1, 'office',    'Admin',   'Building operations and safety office.',               0.47, 0.38),
('Scene Shop',                   'N115', 'Gordon Parks', 1, 'studio',    'Arts',    'Theater scene construction and storage.',              0.41, 0.50),
('Room N119',                    'N119', 'Gordon Parks', 1, 'classroom', NULL,      'Classroom in Gordon Parks.',                           0.43, 0.50),
('MS Learning & Counseling',     'N122', 'Gordon Parks', 1, 'office',    'Admin',   'Middle School learning support and counseling.',       0.45, 0.50);

-- ─────────────────────────────────────────────────────────────────────────────
-- LEVEL 01  –  U-High / Judd Hall
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('Board Room',               'C103', 'Judd', 1, 'meeting',   'Admin',   'Administrative board room.',                          0.11, 0.23),
('Admissions',               'C104', 'Judd', 1, 'office',    'Admin',   'Student admissions office.',                          0.11, 0.31),
('Room C105',                'C105', 'Judd', 1, 'classroom', NULL,      'Classroom in Judd Hall.',                             0.14, 0.31),
('Student Services',         'C108', 'Judd', 1, 'office',    'Admin',   'Student services and support office.',                0.11, 0.39),
('Educational Programs',     'C109', 'Judd', 1, 'office',    'Admin',   'Educational programs administration.',                0.14, 0.39),
('Room C110',                'C110', 'Judd', 1, 'classroom', NULL,      'Classroom in Judd Hall.',                             0.17, 0.23),
('Director''s Office',       'C111', 'Judd', 1, 'office',    'Admin',   'School director''s office.',                          0.11, 0.47),
('Room C116',                'C116', 'Judd', 1, 'classroom', NULL,      'Classroom in Judd Hall.',                             0.14, 0.47),
('Room C117',                'C117', 'Judd', 1, 'classroom', NULL,      'Classroom in Judd Hall.',                             0.17, 0.47),
('History',                  'C119', 'Judd', 1, 'classroom', 'History', 'History classroom.',                                  0.14, 0.55),
('History',                  'C121', 'Judd', 1, 'classroom', 'History', 'History classroom.',                                  0.17, 0.55),
('History',                  'C123', 'Judd', 1, 'classroom', 'History', 'History classroom.',                                  0.20, 0.55),
('History',                  'C125', 'Judd', 1, 'classroom', 'History', 'History classroom.',                                  0.14, 0.63),
('History',                  'C127', 'Judd', 1, 'classroom', 'History', 'History classroom.',                                  0.17, 0.63),
('Nurse',                    'C124', 'Judd', 1, 'office',    'Admin',   'School nurse and first aid.',                         0.17, 0.31),
('HS Office',                'C129', 'Judd', 1, 'office',    'Admin',   'High School main office.',                            0.20, 0.31),
('Learning & Counseling',    'C131', 'Judd', 1, 'office',    'Admin',   'Learning support and counseling services.',           0.20, 0.39),
('HS Learning & Counseling', 'C134', 'Judd', 1, 'office',    'Admin',   'High School learning support and counseling.',        0.20, 0.47),
('Rowley MS Library',        'C135', 'Judd', 1, 'library',   'Reference','Middle School library and media center.',            0.23, 0.39),
('Room C141',                'C141', 'Judd', 1, 'classroom', NULL,      'Classroom in Judd Hall.',                             0.23, 0.55),
('Room C142',                'C142', 'Judd', 1, 'classroom', NULL,      'Classroom in Judd Hall.',                             0.23, 0.63),
('MS Office',                'C143', 'Judd', 1, 'office',    'Admin',   'Middle School main office.',                          0.23, 0.47);

-- ─────────────────────────────────────────────────────────────────────────────
-- LEVEL 01  –  Blaine South
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('Room S102',        'S102', 'Blaine', 1, 'classroom', NULL,   'Classroom in Blaine South.',                0.22, 0.23),
('Room S103',        'S103', 'Blaine', 1, 'classroom', NULL,   'Classroom in Blaine South.',                0.25, 0.23),
('Room S106',        'S106', 'Blaine', 1, 'classroom', NULL,   'Classroom in Blaine South.',                0.22, 0.39),
('South Office',     'S107', 'Blaine', 1, 'office',    'Admin','South building main office.',              0.22, 0.31),
('South Office',     'S108', 'Blaine', 1, 'office',    'Admin','South building office.',                   0.25, 0.31),
('Conference Room',  'S111', 'Blaine', 1, 'meeting',   'Admin','Conference and meeting room.',             0.25, 0.47),
('Nurse',            'S112', 'Blaine', 1, 'office',    'Admin','School nurse and health services.',        0.28, 0.31),
('Room S113',        'S113', 'Blaine', 1, 'classroom', NULL,   'Classroom in Blaine South.',                0.28, 0.39),
('Room S114',        'S114', 'Blaine', 1, 'classroom', NULL,   'Classroom in Blaine South.',                0.22, 0.47),
('Room S118',        'S118', 'Blaine', 1, 'classroom', NULL,   'Classroom in Blaine South.',                0.25, 0.55),
('Room S119',        'S119', 'Blaine', 1, 'classroom', NULL,   'Classroom in Blaine South.',                0.28, 0.47),
('Home Economics',   'S120', 'Blaine', 1, 'classroom', 'Arts', 'Home economics and culinary classroom.',   0.28, 0.55);

-- ─────────────────────────────────────────────────────────────────────────────
-- LEVEL 02  –  Gordon Parks
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('Library',              'N202', 'Gordon Parks', 2, 'library',   'Reference','U-High library main reading room.',              0.41, 0.31),
('Library Conference',   'N204', 'Gordon Parks', 2, 'meeting',   'Reference','Library conference and seminar room.',           0.43, 0.31),
('Library Reading Room', 'N205', 'Gordon Parks', 2, 'library',   'Reference','Quiet reading and study area.',                  0.45, 0.31),
('Music Office',         'N206', 'Gordon Parks', 2, 'office',    'Arts',    'Music department administrative office.',          0.47, 0.31),
('Room N208',            'N208', 'Gordon Parks', 2, 'classroom', 'Arts',    'Music classroom.',                                 0.41, 0.38),
('Music Library',        'N209', 'Gordon Parks', 2, 'library',   'Arts',    'Music scores, recordings, and listening library.', 0.43, 0.38),
('Room N210',            'N210', 'Gordon Parks', 2, 'classroom', NULL,      'Classroom in Gordon Parks.',                       0.45, 0.38),
('Room N211',            'N211', 'Gordon Parks', 2, 'classroom', NULL,      'Classroom in Gordon Parks.',                       0.47, 0.38),
('Room N212',            'N212', 'Gordon Parks', 2, 'classroom', NULL,      'Classroom in Gordon Parks.',                       0.41, 0.44),
('Room N213',            'N213', 'Gordon Parks', 2, 'classroom', NULL,      'Classroom in Gordon Parks.',                       0.43, 0.44),
('Room N214',            'N214', 'Gordon Parks', 2, 'classroom', NULL,      'Classroom in Gordon Parks.',                       0.45, 0.44),
('Room N215',            'N215', 'Gordon Parks', 2, 'classroom', NULL,      'Classroom in Gordon Parks.',                       0.47, 0.44),
('Room N216',            'N216', 'Gordon Parks', 2, 'classroom', NULL,      'Classroom in Gordon Parks.',                       0.41, 0.50),
('Costume Room',         'N217', 'Gordon Parks', 2, 'studio',    'Arts',    'Theater costume storage and design room.',         0.43, 0.50),
('Make-up Room',         'N218', 'Gordon Parks', 2, 'studio',    'Arts',    'Theater make-up and dressing room.',               0.45, 0.50),
('Make-up Room',         'N219', 'Gordon Parks', 2, 'studio',    'Arts',    'Theater make-up and dressing room.',               0.47, 0.50),
('Room N230',            'N230', 'Gordon Parks', 2, 'classroom', NULL,      'Classroom in Gordon Parks.',                       0.41, 0.55),
('Room N232',            'N232', 'Gordon Parks', 2, 'classroom', NULL,      'Classroom in Gordon Parks.',                       0.43, 0.55);

-- ─────────────────────────────────────────────────────────────────────────────
-- LEVEL 02  –  U-High / Judd Hall
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('Art Classroom',         'C202', 'Judd', 2, 'studio',    'Arts',     'Visual arts studio with sinks and project tables.',   0.11, 0.23),
('English Office',        'C203', 'Judd', 2, 'office',    'English',  'English department office.',                          0.11, 0.31),
('HS Library',            'C205', 'Judd', 2, 'library',   'Reference','High School library and media center.',               0.14, 0.31),
('History Office',        'C208', 'Judd', 2, 'office',    'History',  'History department office.',                          0.11, 0.39),
('Digital Media',         'C210', 'Judd', 2, 'lab',       'Arts',     'Digital media production lab.',                       0.14, 0.23),
('Service Learning',      'C211', 'Judd', 2, 'classroom', 'Admin',    'Service learning coordination office and classroom.', 0.17, 0.23),
('Language Lab',          'C212', 'Judd', 2, 'lab',       'WL',       'World language audio/video language lab.',            0.17, 0.31),
('Science',               'C213', 'Judd', 2, 'lab',       'Science',  'Science laboratory.',                                 0.14, 0.47),
('Science',               'C215', 'Judd', 2, 'lab',       'Science',  'Science laboratory.',                                 0.17, 0.47),
('Science',               'C217', 'Judd', 2, 'lab',       'Science',  'Science laboratory.',                                 0.14, 0.55),
('Science',               'C225', 'Judd', 2, 'lab',       'Science',  'Science laboratory.',                                 0.17, 0.55),
('Computer Lab',          'C216', 'Judd', 2, 'lab',       'Science',  'Computer lab.',                                       0.20, 0.23),
('Computer Lab',          'C222', 'Judd', 2, 'lab',       'Science',  'Computer lab.',                                       0.20, 0.31),
('Computer Lab',          'C224', 'Judd', 2, 'lab',       'Science',  'Computer lab.',                                       0.20, 0.39),
('Computer Lab',          'C226', 'Judd', 2, 'lab',       'Science',  'Computer lab.',                                       0.20, 0.47),
('Computer Science Office','C218','Judd', 2, 'office',    'Science',  'Computer science department office.',                 0.14, 0.39),
('Humanities Office',     'C228', 'Judd', 2, 'office',    'History',  'Humanities department office.',                       0.11, 0.47),
('Room C231',             'C231', 'Judd', 2, 'classroom', NULL,       'Classroom in Judd Hall.',                             0.23, 0.23),
('Room C232',             'C232', 'Judd', 2, 'classroom', NULL,       'Classroom in Judd Hall.',                             0.23, 0.31),
('Room C233',             'C233', 'Judd', 2, 'classroom', NULL,       'Classroom in Judd Hall.',                             0.23, 0.39),
('Room C234',             'C234', 'Judd', 2, 'classroom', NULL,       'Classroom in Judd Hall.',                             0.23, 0.47),
('Room C237',             'C237', 'Judd', 2, 'classroom', NULL,       'Classroom in Judd Hall.',                             0.23, 0.55);

-- ─────────────────────────────────────────────────────────────────────────────
-- LEVEL 02  –  Blaine South
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('LS Theatre',            'S201', 'Blaine', 2, 'auditorium','Arts',    'Lower School theater and performance space.',        0.22, 0.39),
('Computer Lab',          'S203', 'Blaine', 2, 'lab',       'Science', 'Lower School computer laboratory.',                 0.25, 0.23),
('Library Classroom',     'S207', 'Blaine', 2, 'library',   'Reference','Library classroom and reading room.',              0.22, 0.47),
('Knes Family LS Library','S208', 'Blaine', 2, 'library',   'Reference','Knes Family Lower School library.',                0.25, 0.47),
('Auxiliary Programs',    'S209', 'Blaine', 2, 'classroom', 'Admin',   'Auxiliary and extended programs space.',            0.28, 0.39),
('Auxiliary Programs',    'S210', 'Blaine', 2, 'classroom', 'Admin',   'Auxiliary programs classroom.',                     0.28, 0.47),
('Room S211',             'S211', 'Blaine', 2, 'classroom', NULL,      'Classroom in Blaine South.',                         0.22, 0.31),
('LS Learning & Counseling','S215','Blaine',2, 'office',    'Admin',   'Lower School learning support and counseling.',     0.25, 0.31),
('Teacher Work Room',     'S216', 'Blaine', 2, 'office',    'Admin',   'Teacher planning and work room.',                   0.28, 0.31),
('Music Room',            'S219', 'Blaine', 2, 'studio',    'Arts',    'Lower School music classroom.',                     0.22, 0.55),
('Room S220',             'S220', 'Blaine', 2, 'classroom', NULL,      'Classroom in Blaine South.',                         0.25, 0.55),
('Science',               'S221', 'Blaine', 2, 'lab',       'Science', 'Science laboratory.',                               0.28, 0.55),
('Science',               'S222', 'Blaine', 2, 'lab',       'Science', 'Science laboratory.',                               0.28, 0.63);

-- ─────────────────────────────────────────────────────────────────────────────
-- LEVEL 03  –  Gordon Parks
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('English',         'N301', 'Gordon Parks', 3, 'classroom', 'English', 'English classroom.',                     0.41, 0.31),
('English',         'N302', 'Gordon Parks', 3, 'classroom', 'English', 'English classroom.',                     0.43, 0.31),
('Operations',      'N303', 'Gordon Parks', 3, 'office',    'Admin',   'Building operations office.',            0.45, 0.31),
('Art Office',      'N304', 'Gordon Parks', 3, 'office',    'Arts',    'Visual arts department office.',         0.47, 0.31),
('Kiln Room',       'N305', 'Gordon Parks', 3, 'studio',    'Arts',    'Ceramic kiln and pottery studio.',       0.41, 0.38),
('Room N306',       'N306', 'Gordon Parks', 3, 'classroom', NULL,      'Classroom in Gordon Parks.',              0.43, 0.38),
('Room N308',       'N308', 'Gordon Parks', 3, 'classroom', NULL,      'Classroom in Gordon Parks.',              0.45, 0.38),
('Control Room',    'N311', 'Gordon Parks', 3, 'office',    'Arts',    'Theater lighting and sound control room.',0.47, 0.38),
('Room N314',       'N314', 'Gordon Parks', 3, 'classroom', NULL,      'Classroom in Gordon Parks.',              0.41, 0.44),
('Room N316',       'N316', 'Gordon Parks', 3, 'classroom', NULL,      'Classroom in Gordon Parks.',              0.43, 0.44),
('Room N318',       'N318', 'Gordon Parks', 3, 'classroom', NULL,      'Classroom in Gordon Parks.',              0.45, 0.44),
('Room N320',       'N320', 'Gordon Parks', 3, 'classroom', NULL,      'Classroom in Gordon Parks.',              0.47, 0.44),
('Room N330',       'N330', 'Gordon Parks', 3, 'classroom', NULL,      'Classroom in Gordon Parks.',              0.41, 0.50),
('Room N331',       'N331', 'Gordon Parks', 3, 'classroom', NULL,      'Classroom in Gordon Parks.',              0.43, 0.50);

-- ─────────────────────────────────────────────────────────────────────────────
-- LEVEL 03  –  U-High / Judd Hall
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('Math',                  'C303', 'Judd', 3, 'classroom', 'Math',    'Math classroom.',                               0.11, 0.23),
('Math',                  'C304', 'Judd', 3, 'classroom', 'Math',    'Math classroom.',                               0.14, 0.23),
('English',               'C305', 'Judd', 3, 'classroom', 'English', 'English classroom.',                            0.11, 0.31),
('English',               'C306', 'Judd', 3, 'classroom', 'English', 'English classroom.',                            0.14, 0.31),
('Writers Center',        'C307', 'Judd', 3, 'library',   'English', 'Writing workshop and tutoring center.',         0.17, 0.31),
('English',               'C308', 'Judd', 3, 'classroom', 'English', 'English classroom.',                            0.11, 0.39),
('English',               'C309', 'Judd', 3, 'classroom', 'English', 'English classroom with seminar-style seating.', 0.14, 0.39),
('Math Office',           'C316', 'Judd', 3, 'office',    'Math',    'Math department office.',                       0.11, 0.47),
('Math',                  'C318', 'Judd', 3, 'classroom', 'Math',    'Math classroom.',                               0.17, 0.23),
('Math',                  'C322', 'Judd', 3, 'classroom', 'Math',    'Math classroom.',                               0.17, 0.39),
('Math',                  'C324', 'Judd', 3, 'classroom', 'Math',    'Math classroom.',                               0.20, 0.31),
('Science',               'C319', 'Judd', 3, 'lab',       'Science', 'Science laboratory.',                           0.20, 0.39),
('Science',               'C323', 'Judd', 3, 'lab',       'Science', 'Science laboratory.',                           0.20, 0.47),
('Science Storage',       'C325A','Judd', 3, 'office',    'Science', 'Science supply and equipment storage.',          0.23, 0.31),
('Science Break-Out Room','C325B','Judd', 3, 'classroom', 'Science', 'Science seminar and break-out room.',            0.23, 0.39),
('Science Office',        'C326', 'Judd', 3, 'office',    'Science', 'Science department office.',                    0.23, 0.23),
('Room C328',             'C328', 'Judd', 3, 'classroom', NULL,      'Classroom in Judd Hall.',                       0.14, 0.47),
('Science',               'C331', 'Judd', 3, 'lab',       'Science', 'Science laboratory.',                           0.17, 0.47),
('Science',               'C339', 'Judd', 3, 'lab',       'Science', 'Science laboratory.',                           0.17, 0.55),
('Room C342',             'C342', 'Judd', 3, 'classroom', NULL,      'Classroom in Judd Hall.',                       0.11, 0.55),
('Room C343A',            'C343A','Judd', 3, 'classroom', NULL,      'Classroom in Judd Hall.',                       0.14, 0.55),
('Room C343B',            'C343B','Judd', 3, 'classroom', NULL,      'Classroom in Judd Hall.',                       0.20, 0.55),
('Room C344',             'C344', 'Judd', 3, 'classroom', NULL,      'Classroom in Judd Hall.',                       0.11, 0.63),
('Room C347',             'C347', 'Judd', 3, 'classroom', NULL,      'Classroom in Judd Hall.',                       0.14, 0.63),
('Room C348',             'C348', 'Judd', 3, 'classroom', NULL,      'Classroom in Judd Hall.',                       0.17, 0.63);

-- ─────────────────────────────────────────────────────────────────────────────
-- LEVEL 03  –  Blaine South
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('Room S301',    'S301', 'Blaine', 3, 'classroom', NULL,      'Classroom in Blaine South.',                 0.22, 0.23),
('Room S303',    'S303', 'Blaine', 3, 'classroom', NULL,      'Classroom in Blaine South.',                 0.25, 0.23),
('Room S304',    'S304', 'Blaine', 3, 'classroom', NULL,      'Classroom in Blaine South.',                 0.28, 0.23),
('Science',      'S306', 'Blaine', 3, 'lab',       'Science', 'Science laboratory.',                        0.22, 0.31),
('Maker Space',  'S307', 'Blaine', 3, 'lab',       'Science', 'Maker space with 3D printers and tools.',    0.25, 0.31),
('Science',      'S308', 'Blaine', 3, 'lab',       'Science', 'Science laboratory.',                        0.28, 0.31),
('Room S309',    'S309', 'Blaine', 3, 'classroom', NULL,      'Classroom in Blaine South.',                 0.22, 0.39),
('Science',      'S310', 'Blaine', 3, 'lab',       'Science', 'Science laboratory.',                        0.25, 0.39),
('Room S314',    'S314', 'Blaine', 3, 'classroom', NULL,      'Classroom in Blaine South.',                 0.22, 0.47),
('Room S315',    'S315', 'Blaine', 3, 'classroom', NULL,      'Classroom in Blaine South.',                 0.25, 0.47),
('Room S316',    'S316', 'Blaine', 3, 'classroom', NULL,      'Classroom in Blaine South.',                 0.28, 0.39),
('Room S319',    'S319', 'Blaine', 3, 'classroom', NULL,      'Classroom in Blaine South.',                 0.22, 0.55),
('Room S320',    'S320', 'Blaine', 3, 'classroom', NULL,      'Classroom in Blaine South.',                 0.25, 0.55),
('Room S321',    'S321', 'Blaine', 3, 'classroom', NULL,      'Classroom in Blaine South.',                 0.28, 0.47);

-- ─────────────────────────────────────────────────────────────────────────────
-- LEVEL 04  –  Judd Hall  (World Language floor)
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('World Language',        'C403', 'Judd', 4, 'classroom', 'WL',  'World language classroom.',           0.11, 0.31),
('World Language',        'C404', 'Judd', 4, 'classroom', 'WL',  'World language classroom.',           0.14, 0.31),
('World Language',        'C405', 'Judd', 4, 'classroom', 'WL',  'World language classroom.',           0.17, 0.31),
('World Language',        'C406', 'Judd', 4, 'classroom', 'WL',  'World language classroom.',           0.11, 0.39),
('World Language',        'C407', 'Judd', 4, 'classroom', 'WL',  'World language classroom.',           0.14, 0.39),
('World Language',        'C408', 'Judd', 4, 'classroom', 'WL',  'World language classroom.',           0.17, 0.39),
('World Language',        'C409', 'Judd', 4, 'classroom', 'WL',  'World language classroom.',           0.11, 0.47),
('World Language Office', 'C415', 'Judd', 4, 'office',    'WL',  'World language department office.',  0.14, 0.23);

-- ─────────────────────────────────────────────────────────────────────────────
-- LEVEL 04  –  Blaine South  (World Language + Art)
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('Room S401',             'S401', 'Blaine', 4, 'classroom', NULL,  'Classroom in Blaine South.',          0.22, 0.23),
('Room S402',             'S402', 'Blaine', 4, 'classroom', NULL,  'Classroom in Blaine South.',          0.25, 0.23),
('Room S405',             'S405', 'Blaine', 4, 'classroom', NULL,  'Classroom in Blaine South.',          0.22, 0.31),
('Room S407',             'S407', 'Blaine', 4, 'classroom', NULL,  'Classroom in Blaine South.',          0.25, 0.31),
('World Language Office', 'S411', 'Blaine', 4, 'office',    'WL',  'World language office in Blaine.',   0.28, 0.23),
('Art Room',              'S413', 'Blaine', 4, 'studio',    'Arts','Art classroom and studio.',           0.22, 0.39),
('World Language',        'S415', 'Blaine', 4, 'classroom', 'WL',  'World language classroom.',          0.25, 0.39),
('World Language',        'S416', 'Blaine', 4, 'classroom', 'WL',  'World language classroom.',          0.28, 0.31),
('Room S417',             'S417', 'Blaine', 4, 'classroom', NULL,  'Classroom in Blaine South.',          0.22, 0.47),
('Room S421',             'S421', 'Blaine', 4, 'classroom', NULL,  'Classroom in Blaine South.',          0.25, 0.47),
('Room S422',             'S422', 'Blaine', 4, 'classroom', NULL,  'Classroom in Blaine South.',          0.28, 0.47);

-- ─────────────────────────────────────────────────────────────────────────────
-- SUNNY / KOVLER ATHLETIC CENTER  –  Floor 1
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('Swimming Pool',           'SU101', 'Kovler', 1, 'gym',    'Athletics','Olympic-style competition swimming pool.',        0.79, 0.53),
('Boys'' Locker Room',      'SU102', 'Kovler', 1, 'gym',    'Athletics','Boys'' athletic locker room.',                   0.79, 0.55),
('Athletic Office',         'SU103', 'Kovler', 1, 'office', 'Athletics','Athletic department office.',                    0.81, 0.55),
('Kitchen',                 'SU105', 'Kovler', 1, 'cafeteria','Dining', 'Athletic center kitchen and concessions.',       0.83, 0.53),
('Boys'' Locker Room',      'SU106', 'Kovler', 1, 'gym',    'Athletics','Boys'' locker room annex.',                     0.79, 0.57),
('Athletic Office',         'SU109', 'Kovler', 1, 'office', 'Athletics','Athletic office.',                               0.82, 0.55),
('Girls'' Locker Room',     'SU110', 'Kovler', 1, 'gym',    'Athletics','Girls'' athletic locker room.',                  0.81, 0.57),
('Athletic Office',         'SU111', 'Kovler', 1, 'office', 'Athletics','Athletic office.',                               0.83, 0.55),
('Girls'' Locker Room',     'SU112', 'Kovler', 1, 'gym',    'Athletics','Girls'' locker room annex.',                    0.79, 0.59),
('Women''s Staff Locker Room','SU114','Kovler',1, 'gym',    'Athletics','Women''s staff locker room.',                    0.81, 0.59),
('Men''s Staff Locker Room','SU116', 'Kovler', 1, 'gym',    'Athletics','Men''s staff locker room.',                     0.83, 0.57),
('Athletic Director''s Office','SU117','Kovler',1,'office', 'Athletics','Athletic director administrative office.',       0.83, 0.59),
('Gymnastics Room',         'SU118', 'Kovler', 1, 'gym',    'Athletics','Gymnastics training room.',                      0.82, 0.57),
('Dance Studio',            'KV121', 'Kovler', 1, 'studio', 'Arts',    'Kovler dance studio.',                            0.81, 0.53);

-- ─────────────────────────────────────────────────────────────────────────────
-- SUNNY / KOVLER  –  Floor 2
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('Kovler Gymnasium',       'KV219', 'Kovler', 2, 'gym',     'Athletics','Kovler gym – John Rogers Court for basketball.',  0.79, 0.53),
('Room SU201',             'SU201', 'Kovler', 2, 'classroom','Admin',   'Classroom/office in Sunny Athletic Center.',      0.81, 0.55),
('Upper Sunny Gym',        'SU202', 'Kovler', 2, 'gym',     'Athletics','Upper level Sunny gym.',                          0.79, 0.55),
('Upper Sunny Gym',        'SU203', 'Kovler', 2, 'gym',     'Athletics','Upper level Sunny gym.',                          0.83, 0.53),
('Mat Room',               'SU206', 'Kovler', 2, 'gym',     'Athletics','Wrestling and gymnastics mat room.',               0.81, 0.53),
('Storage',                'SU207', 'Kovler', 2, 'office',  'Athletics','Athletic equipment storage.',                     0.83, 0.55),
('Trainer''s Room',        'SU209', 'Kovler', 2, 'office',  'Athletics','Athletic trainer''s office and classroom.',       0.79, 0.57);

-- ─────────────────────────────────────────────────────────────────────────────
-- SUNNY / KOVLER  –  Floor 3
-- ─────────────────────────────────────────────────────────────────────────────
INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('Balcony',                'SU301', 'Kovler', 3, 'gym',     'Athletics','Spectator balcony overlook.',                    0.79, 0.53),
('Weight Room',            'SU306', 'Kovler', 3, 'gym',     'Athletics','Weight room and fitness center.',                0.81, 0.55);
