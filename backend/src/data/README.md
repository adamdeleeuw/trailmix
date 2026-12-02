# TransLink station seed

`translink-stations.json` is generated from TransLink's [static GTFS feed](https://gtfs-static.translink.ca/gtfs/google_transit.zip).
It includes only GTFS parent stations (`location_type=1`) with at least 24 scheduled
departures on one active weekday during the feed's validity period. A station's
weekday count is calculated from its own stop times and those of child stops, counting
each trip once per weekday; `frequencies.txt` service is expanded by its scheduled
headway. This excludes ordinary individual bus stops while retaining high-service
interchange stations.

To refresh the seed, run from the repository root:

```powershell
python scripts\generate-translink-stations.py
```

The script downloads the latest feed and writes the station list. Counts are based on
the feed's own `feed_info.txt` date range (or the calendar range when feed metadata is
absent), so processing the same archive produces the same result regardless of when
the generator runs. To reproduce from an already downloaded feed or adjust the service
threshold:

```powershell
python scripts\generate-translink-stations.py --feed path\to\google_transit.zip --minimum-weekday-departures 24
```

The threshold is a generation-time filter; review generated changes before committing
them because TransLink publishes updated schedules regularly. GTFS data is provided by
permission of TransLink and is subject to its [GTFS terms of use](https://www.translink.ca/about-us/doing-business-with-translink/app-developer-resources/gtfs/gtfs-data).

`translink-routes.json` and `translink-stops.json`, which LiveUpdates uses to match trips to TransLink's live feeds, come
from the same feed; refresh them with `node scripts/update-translink-gtfs.js` when TransLink publishes a new schedule.

## Candidate discovery and fallback

When both Bike and Transit are on, the Planner first asks Google for the plain transit route between the two places.
The stops its rides board near the origin, and leave near the destination, are the first transfer candidates: biking
straight to the stop skips the walk or feeder bus before it. Their transit times come from that route's own
timetable, so they need no Route Matrix transit elements. Up to three seeded stations per side are added, ranked by
straight-line cycling distance to the chosen cycling endpoint and their offset from the origin-destination corridor,
and their transit is priced with Route Matrix after the bike rides. A stop or station is dropped if it is outside the
cycling limit, more than 1 km behind the origin (or past the destination), or adds more detour than that limit.
Route Matrix bike and transit times, not straight-line distance, then decide which candidate wins. Stops a plain
route boards and later leaves on the same route are also tried as bike → transit → bike trips with the bike carried
aboard; TransLink's Expo and Millennium Line rush-hour ban is applied when the train's headsign says its direction
(see `src/services/bike-on-transit.ts`).

Google Places Nearby Search is used only when fewer than three candidates are found; results must have valid
coordinates and a transit-station type (bus-only stops are rejected). Places results are cached for five minutes and
duplicate locations are removed. If Places is unconfigured, unavailable or empty, the service returns the candidates
it found.

## Settings

- `MAX_BIKE_TO_TRANSIT_DISTANCE_METERS` (default `5000`) limits bike legs that connect to transit, both in candidate
  search and on routed legs. The older `MAX_BICYCLE_LEG_DISTANCE_METERS` and `BIKE_STATION_MAX_CYCLING_DISTANCE_METERS`
  are still read when it is absent.
- `MAX_BICYCLE_ONLY_DISTANCE_METERS` (default `50000`) limits a trip ridden by bike the whole way. A bike-only plan with
  nothing within it returns the `BICYCLE_TOO_FAR` warning.
- Both limits apply when screening with Route Matrix as well as to detailed routes.
- `BIKE_STATION_CANDIDATE_COUNT` (default `5`) is the number of transfer candidates per side. The Google cost estimate
  in `src/services/plan-quota.service.ts` assumes 5.
- `BIKE_TO_TRANSIT_BUFFER_SECONDS` and `TRANSIT_TO_BIKE_BUFFER_SECONDS` each default to `120` seconds (locking or loading
  the bike, and unlocking or unloading it).
- Set `GOOGLE_PLACES_API_KEY` to enable the Places fallback; it should be restricted to the Places API.
