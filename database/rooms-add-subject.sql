ALTER TABLE rooms ADD COLUMN subject TEXT;

UPDATE rooms SET subject = 'Science'    WHERE name IN ('Robotics Lab', 'Chemistry Lab', 'Biology Lab', 'Physics Lab', 'Maker Space');
UPDATE rooms SET subject = 'Arts'       WHERE name IN ('Art Studio', 'Music Room', 'Black Box Theater', 'Gordon Parks Theater');
UPDATE rooms SET subject = 'Athletics'  WHERE category IN ('gym', 'field');
UPDATE rooms SET subject = 'Dining'     WHERE category = 'cafeteria';
UPDATE rooms SET subject = 'Reference'  WHERE category = 'library';
UPDATE rooms SET subject = 'Admin'      WHERE category = 'office';

INSERT INTO rooms (name, room_number, building, floor, category, subject, description, map_x, map_y) VALUES
('History 201',  'BE-301', 'Belfield',     3, 'classroom', 'History', 'History classroom with primary-source workspace.',     0.26, 0.78),
('History 202',  'BE-302', 'Belfield',     3, 'classroom', 'History', 'History classroom.',                                   0.28, 0.80),
('English 105',  'GP-220', 'Gordon Parks', 2, 'classroom', 'English', 'English literature classroom.',                        0.41, 0.54),
('English 106',  'GP-221', 'Gordon Parks', 2, 'classroom', 'English', 'English classroom with seminar seating.',              0.42, 0.56),
('Math 210',     'BE-210', 'Belfield',     2, 'classroom', 'Math',    'Math classroom with whiteboards on three walls.',      0.19, 0.52),
('Math 211',     'BE-211', 'Belfield',     2, 'classroom', 'Math',    'Math classroom.',                                      0.21, 0.54);
