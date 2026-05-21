import { useMemo, useState } from "react";

const WALKING_SPEED_METERS_PER_MINUTE = 83;

const STUDY_AREAS = [
  "Regenstein Library",
  "Crerar Library",
  "Mansueto Library",
  "Harper Memorial Library",
  "Booth & Keller Reading Room",
];

const TRANSIT_STOPS = [
  { id: "metra-59", name: "59th St", type: "Metra" },
  { id: "metra-55-57", name: "55th-57th St", type: "Metra" },
  { id: "metra-51-53", name: "51st/53rd St", type: "Metra" },
  { id: "metra-63", name: "63rd St", type: "Metra" },
  { id: "green-cottage", name: "Cottage Grove", type: "CTA Green Line" },
  { id: "bus-55", name: "55th St bus stops", type: "CTA Bus" },
  { id: "bus-53", name: "53rd St bus stops", type: "CTA Bus" },
];

const DISTANCES_BY_STUDY_AREA = {
  "Regenstein Library": {
    "metra-59": 650,
    "metra-55-57": 700,
    "metra-51-53": 1450,
    "metra-63": 1550,
    "green-cottage": 1150,
    "bus-55": 650,
    "bus-53": 1200,
  },
  "Crerar Library": {
    "metra-59": 850,
    "metra-55-57": 950,
    "metra-51-53": 1650,
    "metra-63": 1350,
    "green-cottage": 900,
    "bus-55": 900,
    "bus-53": 1450,
  },
  "Mansueto Library": {
    "metra-59": 700,
    "metra-55-57": 720,
    "metra-51-53": 1500,
    "metra-63": 1500,
    "green-cottage": 1100,
    "bus-55": 700,
    "bus-53": 1250,
  },
  "Harper Memorial Library": {
    "metra-59": 500,
    "metra-55-57": 900,
    "metra-51-53": 1700,
    "metra-63": 1300,
    "green-cottage": 1050,
    "bus-55": 900,
    "bus-53": 1500,
  },
  "Booth & Keller Reading Room": {
    "metra-59": 650,
    "metra-55-57": 1100,
    "metra-51-53": 1900,
    "metra-63": 1150,
    "green-cottage": 850,
    "bus-55": 1050,
    "bus-53": 1700,
  },
};

function walkingMinutes(distanceMeters) {
  return Math.max(1, Math.round(distanceMeters / WALKING_SPEED_METERS_PER_MINUTE));
}

export default function WalkingTimeEstimator() {
  const [selectedStudyArea, setSelectedStudyArea] = useState(STUDY_AREAS[0]);
  const [favoriteStopIds, setFavoriteStopIds] = useState([]);

  const stopsWithTimes = useMemo(() => {
    const distances = DISTANCES_BY_STUDY_AREA[selectedStudyArea];
    return TRANSIT_STOPS.map((stop) => ({
      ...stop,
      distanceMeters: distances[stop.id],
      minutes: walkingMinutes(distances[stop.id]),
      isFavorite: favoriteStopIds.includes(stop.id),
    })).sort((a, b) => {
      if (a.isFavorite !== b.isFavorite) return a.isFavorite ? -1 : 1;
      return a.minutes - b.minutes;
    });
  }, [favoriteStopIds, selectedStudyArea]);

  function toggleFavorite(stopId) {
    setFavoriteStopIds((currentFavorites) =>
      currentFavorites.includes(stopId)
        ? currentFavorites.filter((id) => id !== stopId)
        : [...currentFavorites, stopId],
    );
  }

  return (
    <section className="mx-auto max-w-2xl rounded-lg border border-gray-200 bg-white p-5 shadow-sm">
      <div className="mb-4">
        <h2 className="text-xl font-bold text-[#800000]">Walking Time Estimator</h2>
        <p className="mt-1 text-sm text-gray-600">
          Estimate walks from UChicago study areas to nearby transit stops.
        </p>
      </div>

      <label className="block text-sm font-semibold text-gray-700" htmlFor="study-area">
        Starting point
      </label>
      <select
        id="study-area"
        value={selectedStudyArea}
        onChange={(event) => setSelectedStudyArea(event.target.value)}
        className="mt-2 w-full rounded-md border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 shadow-sm focus:border-[#800000] focus:outline-none focus:ring-2 focus:ring-[#800000]/20"
      >
        {STUDY_AREAS.map((area) => (
          <option key={area} value={area}>
            {area}
          </option>
        ))}
      </select>

      <div className="mt-5 grid gap-3">
        {stopsWithTimes.map((stop) => (
          <article
            key={stop.id}
            className={`rounded-lg border p-4 ${
              stop.isFavorite
                ? "border-[#800000] bg-[#800000]/5"
                : "border-gray-200 bg-gray-50"
            }`}
          >
            <div className="flex items-start justify-between gap-3">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <h3 className="font-semibold text-gray-900">{stop.name}</h3>
                  {stop.isFavorite && (
                    <span className="rounded-full bg-[#800000]/10 px-2 py-0.5 text-xs font-bold text-[#800000]">
                      Pinned
                    </span>
                  )}
                </div>
                <p className="mt-1 text-sm text-gray-600">{stop.type}</p>
              </div>
              <div className="flex shrink-0 flex-col items-end gap-2">
                <button
                  type="button"
                  onClick={() => toggleFavorite(stop.id)}
                  aria-pressed={stop.isFavorite}
                  className={`rounded-full border px-3 py-1 text-xs font-bold transition ${
                    stop.isFavorite
                      ? "border-[#800000] bg-[#800000] text-white"
                      : "border-gray-300 bg-white text-gray-700 hover:border-[#800000] hover:text-[#800000]"
                  }`}
                >
                  {stop.isFavorite ? "Unpin" : "Pin"}
                </button>
                <span className="rounded-full bg-[#800000] px-3 py-1 text-sm font-bold text-white">
                  {stop.minutes} min walk
                </span>
              </div>
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
