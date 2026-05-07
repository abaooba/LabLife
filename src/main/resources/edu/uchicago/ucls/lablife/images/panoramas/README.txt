Drop 360° equirectangular photos in this folder.

How to capture one (free, phone only):
  1. Install the "Google Street View" app (iOS/Android).
  2. Open it, tap the camera icon → "Camera" → 360 photo.
  3. Stand in the middle of the room and follow the on-screen dots
     until the sphere is complete (~30 seconds).
  4. Export the result. The file you get is a single wide JPG
     (typically 4096x2048 or larger, 2:1 aspect).

NOTE: iPhone's built-in Camera "Pano" mode is NOT a 360° sphere —
it only sweeps horizontally. Don't use it here.

Naming and database:
  Save the file as <room>.jpg, e.g.:
      c309.jpg
  Then in the rooms table, point panorama_path at it:
      UPDATE rooms
      SET panorama_path = 'images/panoramas/c309.jpg'
      WHERE room_number = 'C309';

The Map screen shows the 360° viewer automatically when
panorama_path is set; otherwise it falls back to flat photos.
