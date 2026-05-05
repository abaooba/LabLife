-- Attach photos to rooms.
-- photo_path is a comma-separated list of classpath-relative paths
-- under src/main/resources/edu/uchicago/ucls/lablife/.
--
-- Drop your image files into:
--   src/main/resources/edu/uchicago/ucls/lablife/images/rooms/
-- and reference them as 'images/rooms/<filename>'.

UPDATE rooms
SET photo_path = 'images/rooms/c309-door.png,images/rooms/c309-sign.png,images/rooms/c309-interior.png'
WHERE room_number = 'C309';

-- Add more like this:
-- UPDATE rooms SET photo_path = 'images/rooms/library-1.jpg,images/rooms/library-2.jpg' WHERE room_number = 'GP-200';
