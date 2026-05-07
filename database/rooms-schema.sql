CREATE TABLE IF NOT EXISTS rooms (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    name           TEXT    NOT NULL,
    room_number    TEXT,
    building       TEXT,
    floor          INTEGER,
    category       TEXT,
    description    TEXT,
    photo_path     TEXT,
    panorama_path  TEXT,
    map_x          REAL,
    map_y          REAL
);

CREATE INDEX IF NOT EXISTS idx_rooms_name        ON rooms(name);
CREATE INDEX IF NOT EXISTS idx_rooms_room_number ON rooms(room_number);
CREATE INDEX IF NOT EXISTS idx_rooms_category    ON rooms(category);

INSERT INTO rooms (name, room_number, building, floor, category, description, photo_path, map_x, map_y) VALUES
('Main Office',          'MA-101', 'Belfield',     1, 'office',     'Front office and reception for U-High students.',                  NULL, 0.10, 0.20),
('Counseling Office',    'MA-110', 'Belfield',     1, 'office',     'Student counselors, college counseling, and wellness support.',    NULL, 0.14, 0.22),
('Library',              'GP-200', 'Gordon Parks', 2, 'library',    'U-High library with study space, computers, and a print station.', NULL, 0.40, 0.50),
('Gordon Parks Cafeteria', 'GP-100', 'Gordon Parks', 1, 'cafeteria',  'Main lunch and gathering space.',                                  NULL, 0.45, 0.30),
('Gym (Kovler)',         'KG-1',   'Kovler',       1, 'gym',        'Main gymnasium used for PE and athletics.',                        NULL, 0.80, 0.55),
('Gordon Parks Theater', 'GP-150', 'Gordon Parks', 1, 'auditorium', 'Main theater used for assemblies and performances.',               NULL, 0.42, 0.35),
('Robotics Lab',         'BE-220', 'Belfield',     2, 'lab',        'Robotics and engineering workspace.',                              NULL, 0.18, 0.55),
('Chemistry Lab',        'BE-310', 'Belfield',     3, 'lab',        'Wet lab with fume hoods used by chemistry classes.',               NULL, 0.20, 0.72),
('Biology Lab',          'BE-315', 'Belfield',     3, 'lab',        'Biology classroom with prep room and microscopes.',                NULL, 0.22, 0.74),
('Physics Lab',          'BE-320', 'Belfield',     3, 'lab',        'Physics classroom with experiment benches.',                       NULL, 0.24, 0.76),
('Art Studio',           'BE-205', 'Belfield',     2, 'studio',     'Visual arts studio with sinks and easels.',                        NULL, 0.16, 0.50),
('Music Room',           'GP-130', 'Gordon Parks', 1, 'studio',     'Choir and instrumental rehearsal room.',                           NULL, 0.46, 0.40),
('Maker Space',          'BE-225', 'Belfield',     2, 'lab',        '3D printing, laser cutting, and prototyping.',                     NULL, 0.20, 0.58),
('Black Box Theater',    'GP-160', 'Gordon Parks', 1, 'auditorium', 'Small black box used for student productions and rehearsals.',     NULL, 0.44, 0.38),
('College Counseling',   'MA-115', 'Belfield',     1, 'office',     'Dedicated college counseling suite.',                              NULL, 0.12, 0.24),
('Dean of Students',     'MA-120', 'Belfield',     1, 'office',     'Office of the Dean of Students.',                                  NULL, 0.13, 0.26),
('Health Office',        'MA-105', 'Belfield',     1, 'office',     'School nurse and health services.',                                NULL, 0.11, 0.21),
('Tech Help Desk',       'GP-205', 'Gordon Parks', 2, 'office',     'IT support for student devices and accounts.',                     NULL, 0.41, 0.52),
('Outdoor Field',        'FLD-1',  'Jackman',      1, 'field',      'Main athletic field.',                                             NULL, 0.90, 0.10),
('Locker Rooms',         'KG-2',   'Kovler',       1, 'gym',        'Athletics locker rooms.',                                          NULL, 0.82, 0.58);
