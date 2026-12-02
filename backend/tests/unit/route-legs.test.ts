import { normalizeRouteLegs, type NormalizableLeg } from '../../src/services/route-legs';

const ORIGIN = { label: 'Shannon Park', lat: 49, lng: -123, placeId: null };
const DESTINATION = { label: 'UBC Exchange Bay 1', lat: 49.01, lng: -123.01, placeId: null };
const FIRST_SEGMENT = '???A';
const SECOND_SEGMENT = '?AA?';
const THIRD_SEGMENT = 'AAA?';

function leg(
  mode: NormalizableLeg['mode'],
  polyline = FIRST_SEGMENT,
  durationSeconds = 120,
  distanceMeters = 100,
  fromLabel = '',
  toLabel = '',
): NormalizableLeg {
  return {
    mode,
    from: { label: fromLabel, lat: ORIGIN.lat, lng: ORIGIN.lng, placeId: null },
    to: { label: toLabel, lat: DESTINATION.lat, lng: DESTINATION.lng, placeId: null },
    departAt: '2026-11-02T16:00:00.000Z',
    arriveAt: new Date(Date.parse('2026-11-02T16:00:00.000Z') + durationSeconds * 1000).toISOString(),
    durationSeconds,
    distanceMeters,
    costCents: 0,
    polyline,
    transitLines: mode === 'TRANSIT'
      ? [{
        name: '99 B-Line',
        shortName: '',
        vehicle: 'Bus',
        colour: '#00843D',
        headsign: 'UBC',
        departureStop: 'UBC Exchange Bay 1',
        arrivalStop: 'Downtown',
        stopCount: 8,
        departureStopLocation: null,
        arrivalStopLocation: null,
        departAt: null,
        arriveAt: null,
      }]
      : [],
    steps: [],
  };
}

/** A turn-by-turn instruction, told apart by its text. */
function turn(instruction: string) {
  return { instruction, maneuver: 'TURN_LEFT', lat: ORIGIN.lat, lng: ORIGIN.lng };
}

function totals(legs: readonly NormalizableLeg[]) {
  return legs.reduce((sum, item) => ({
    durationSeconds: sum.durationSeconds + item.durationSeconds,
    distanceMeters: sum.distanceMeters + item.distanceMeters,
    costCents: sum.costCents + item.costCents,
  }), { durationSeconds: 0, distanceMeters: 0, costCents: 0 });
}

describe('normalizeRouteLegs', () => {
  // Input: a single non-trivial walking leg
  // Expected status code: N/A (pure function)
  // Expected output: one walk with its geometry and timing unchanged
  // Mock behavior: none
  test('leaves a single walk alone', () => {
    const walk = leg('WALK', FIRST_SEGMENT, 120, 100, 'Origin', 'Destination');

    expect(normalizeRouteLegs([walk], ORIGIN, DESTINATION)).toEqual([walk]);
  });

  // Input: walks separated by transit and drive legs
  // Expected status code: N/A (pure function)
  // Expected output: no walk is merged across either non-walk leg
  // Mock behavior: none
  test('does not merge walks separated by transit or drive', () => {
    const input = [
      leg('WALK', FIRST_SEGMENT, 120, 100, 'A', 'B'),
      leg('TRANSIT', FIRST_SEGMENT, 300, 500, 'B', 'C'),
      leg('WALK', FIRST_SEGMENT, 120, 100, 'C', 'D'),
      leg('DRIVE', FIRST_SEGMENT, 300, 500, 'D', 'E'),
      leg('WALK', FIRST_SEGMENT, 120, 100, 'E', 'F'),
    ];

    expect(normalizeRouteLegs(input, ORIGIN, DESTINATION).map(({ mode }) => mode))
      .toEqual(['WALK', 'TRANSIT', 'WALK', 'DRIVE', 'WALK']);
  });

  // Input: consecutive walks plus a transit leg, before and after normalization
  // Expected status code: N/A (pure function)
  // Expected output: total duration, distance, and cost are identical
  // Mock behavior: none
  test('preserves duration, distance, and cost totals', () => {
    const input = [
      { ...leg('WALK', FIRST_SEGMENT, 20, 10), costCents: 1 },
      { ...leg('WALK', SECOND_SEGMENT, 30, 20), costCents: 2 },
      { ...leg('TRANSIT', THIRD_SEGMENT, 300, 500), costCents: 285 },
    ];

    expect(totals(normalizeRouteLegs(input, ORIGIN, DESTINATION))).toEqual(totals(input));
  });

  // Input: a drive followed by a trivial walk, each with one instruction
  // Expected status code: N/A (pure function)
  // Expected output: the walk is absorbed into the drive, which keeps both instructions in the order they're travelled
  // Mock behavior: none
  test('keeps turn-by-turn steps in order when absorbing a trivial walk', () => {
    const driveThenTrivialWalk = [
      { ...leg('DRIVE', FIRST_SEGMENT, 600, 5000), steps: [turn('Drive east')] },
      { ...leg('WALK', SECOND_SEGMENT, 30, 20), steps: [turn('Walk to the door')] },
    ];

    const [drive] = normalizeRouteLegs(driveThenTrivialWalk, ORIGIN, DESTINATION);

    expect(drive?.steps.map(({ instruction }) => instruction)).toEqual(['Drive east', 'Walk to the door']);
  });
});
