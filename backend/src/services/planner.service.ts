import type { Types } from 'mongoose';
import { env } from '../config/env';
import type { Leg, Place } from '../models/trip.model';
import { DEFAULT_COST_VS_TIME, DEFAULT_MAX_WALK_MINUTES, type ParkingSpot, type User } from '../models/user.model';
import type { PlanRequest } from '../validation/plan-request.validation';
import { BC_UTC_OFFSET_HOURS } from './bc-time';
import { bikeBanReason, type BikeRide } from './bike-on-transit';
import { findBikeStationCandidates, type BikeStation, type BikeStationCandidate } from './bike-station.service';
import { getParkingSpots } from './parking-spot.service';
import { performance } from 'node:perf_hooks';
import {
  chainLowerBound,
  filterChains,
  labelAlternatives,
  pickThree,
  priceChain,
  pruneSpots,
  rankRoutes,
  scheduleBikeTransit,
  scheduleBikeTransitBike,
  scheduleChain,
  scheduleDetailedChain,
  scheduleDetailedSingle,
  selectCandidates,
  type CandidateRoute,
  type CandidateSpot,
  type ChainEstimate,
  type DroppedRoute,
  type PlannerPlace,
  type RouteLabel as CoreRouteLabel,
} from './planner.core';
import {
  computeRouteDetails,
  computeRouteMatrix,
  type MatrixElement,
  type PlannerMode,
  type RouteDetail,
} from './planner.google.service';
import { normalizeRouteLegs } from './route-legs';
import { zonesForTransitLines } from './transit-zones';

const PARKING_BUFFER_SECONDS = 300;
const GOOGLE_DEPARTURE_BUFFER_MS = 60_000;
const BASELINE_DRIVE_ID = 'BASELINE_DRIVE';
const BASELINE_TRANSIT_ID = 'BASELINE_TRANSIT';
const BASELINE_BICYCLE_ID = 'BASELINE_BICYCLE';
const TRANSIT_ONLY_OPTIONS = 3;
// when a picked route fails its detailed check, at most this many others are tried for its label, so a plan's
// detailed-route calls stay bounded (see the cost estimate in plan-quota.service.ts)
const MAX_REPLACEMENT_TRIES = 3;
const MS_PER_HOUR = 3_600_000;

export type RouteLabel = CoreRouteLabel;

export interface PlanLeg extends Omit<Leg, 'mode' | 'transitLines' | 'departAt' | 'arriveAt'> {
  mode: PlannerMode | 'WALK';
  departAt: string;
  arriveAt: string;
  transitLines: RouteDetail['transitLines'];
}

export interface RouteOption {
  label: RouteLabel;
  leaveAt: string;
  arriveAt: string;
  lateByMinutes: number;
  totalDurationSeconds: number;
  totalDistanceMeters: number;
  totalCostCents: number;
  costBreakdown: { fuelCents: number; parkingCents: number; fareCents: number };
  costEstimated: boolean;
  baselineDriveCostCents: number | null;
  transferPoints: Place[];
  transfers: number;
  legs: PlanLeg[];
}

// BICYCLE_TOO_FAR: a bike-only plan found no ride within env.maxBicycleOnlyDistanceMeters
export type PlannerWarning = 'NO_PARKING_SPOTS' | 'GAS_PRICE_MISSING' | 'VEHICLE_MISSING' | 'BICYCLE_TOO_FAR';

export interface PlanResponse {
  options: RouteOption[];
  warnings: PlannerWarning[];
}

type CandidateKind = 'CHAIN' | 'DRIVE' | 'TRANSIT' | 'BICYCLE' | 'BIKE_TRANSIT' | 'TRANSIT_BIKE' | 'BIKE_TRANSIT_BIKE';

interface PlanCandidate extends CandidateRoute {
  kind: CandidateKind;
  spot: CandidateSpot | null;
  drive: MatrixElement | null;
  transit: MatrixElement | null;
  bicycle: MatrixElement | null;
  station: BikeStationCandidate | null; // where the bike meets transit; for BIKE_TRANSIT_BIKE, where it's loaded
  alightStation: BikeStationCandidate | null; // BIKE_TRANSIT_BIKE only: where the bike comes off transit
  transferPlaces: PlannerPlace[];
}

interface DetailedCandidate {
  option: RouteOption;
  score: number;
  spotId: string;
}

/**
 * The Google calls one plan makes, counted for the usage log, with detailed-route answers kept for the plan so the
 * same request (e.g. the plain transit route screening fetched, asked again for the transit option) is sent once.
 */
class PlanGoogle {
  matrixCalls = 0;
  matrixElements = 0;
  detailCalls = 0;
  detailReuses = 0;
  private readonly details = new Map<string, Promise<RouteDetail[]>>();

  matrix(
    origins: readonly PlannerPlace[],
    destinations: readonly PlannerPlace[],
    mode: PlannerMode,
    time: { departureTime?: string; arrivalTime?: string } = {},
  ): Promise<MatrixElement[]> {
    if (origins.length === 0 || destinations.length === 0) return Promise.resolve([]);
    this.matrixCalls += 1;
    this.matrixElements += origins.length * destinations.length; // Google bills every element it returns
    return computeRouteMatrix(origins, destinations, mode, time);
  }

  routes(
    origin: PlannerPlace,
    destination: PlannerPlace,
    mode: PlannerMode,
    time: { departureTime?: string; arrivalTime?: string },
  ): Promise<RouteDetail[]> {
    const key = JSON.stringify([
      origin.lat, origin.lng, destination.lat, destination.lng, mode, time.departureTime ?? null, time.arrivalTime ?? null,
    ]);
    const known = this.details.get(key);
    if (known !== undefined) {
      this.detailReuses += 1;
      return known;
    }
    this.detailCalls += 1;
    const routes = computeRouteDetails(origin, destination, mode, time);
    this.details.set(key, routes);
    return routes;
  }
}

/** Everything about the plan being made that screening and the detailed step share. */
interface PlanContext {
  request: PlanRequest;
  user: User;
  now: Date;
  costVsTime: number;
  maxWalkSeconds: number;
  google: PlanGoogle;
  baselineDriveCostCents: number | null; // set once screening has priced driving
  bicycleTooFar: boolean; // a bike-only ride was found but was longer than its limit
}

const NO_PARKING_SPOT: CandidateSpot = {
  label: '',
  location: { lat: 0, lng: 0 },
  placeId: null,
  rateCents: 0,
  ratePer: 'DAY',
  overnightAllowed: true,
};

function toPlace(place: PlannerPlace): Place {
  return { ...place };
}

function spotPlace(spot: CandidateSpot): PlannerPlace {
  return { label: spot.label, ...spot.location, placeId: spot.placeId };
}

function makeCandidate(input: {
  kind: PlanCandidate['kind'];
  spot: CandidateSpot | null;
  drive: MatrixElement | null;
  transit: MatrixElement | null;
  spotId?: string;
  driveDistanceMeters: number;
  transitDistanceMeters: number;
  schedule: ReturnType<typeof scheduleChain>;
  price: ReturnType<typeof priceChain>;
}): PlanCandidate {
  return {
    ...input.price,
    spotId: input.spotId ?? input.spot?._id?.toString() ?? (input.kind === 'DRIVE' ? BASELINE_DRIVE_ID : BASELINE_TRANSIT_ID),
    label: 'BALANCED',
    leaveAt: input.schedule.leaveAt,
    parkedFromAt: input.schedule.driveArriveAt,
    arriveAt: input.schedule.arriveAt,
    lateByMinutes: input.schedule.lateByMinutes,
    overnightAllowed: input.spot?.overnightAllowed ?? true,
    transferPoint: input.spot === null ? null : spotPlace(input.spot),
    walkSeconds: 0,
    kind: input.kind,
    spot: input.spot,
    drive: input.drive,
    transit: input.transit,
    bicycle: null,
    station: null,
    alightStation: null,
    transferPlaces: [],
  };
}

function bikeStationPlace(station: BikeStation): PlannerPlace {
  return { label: station.name, lat: station.lat, lng: station.lng, placeId: null };
}

// the screened price and schedule of a bike trip lasting [durationSeconds] with [transitMeters] of transit
function screenedBikeTrip(durationSeconds: number, transitMeters: number, withTransit: boolean, context: PlanContext): {
  schedule: ReturnType<typeof scheduleDetailedSingle>;
  price: ReturnType<typeof priceChain>;
} {
  const schedule = scheduleDetailedSingle(durationSeconds, null, null, context.request.arriveBy, context.now);
  const price = priceCandidate({
    user: context.user,
    spot: NO_PARKING_SPOT,
    driveDistanceMeters: 0,
    transitDistanceMeters: transitMeters,
    durationSeconds,
    parkedSeconds: 0,
    costVsTime: context.costVsTime,
    zones: 1,
    includeFuel: false,
    includeFare: withTransit,
  });
  return { schedule, price };
}

function bicycleCandidate(input: {
  kind: 'BICYCLE' | 'BIKE_TRANSIT' | 'TRANSIT_BIKE';
  station: BikeStationCandidate | null;
  bicycle: MatrixElement;
  transit: MatrixElement | null;
  context: PlanContext;
}): PlanCandidate {
  const bicycleFirst = input.kind !== 'TRANSIT_BIKE';
  const transferBufferSeconds = input.station === null
    ? 0
    : bicycleFirst ? env.bikeToTransitBufferSeconds : env.transitToBikeBufferSeconds;
  const durationSeconds = input.bicycle.durationSeconds + (input.transit?.durationSeconds ?? 0) + transferBufferSeconds;
  const { schedule, price } = screenedBikeTrip(
    durationSeconds,
    input.transit?.distanceMeters ?? 0,
    input.transit !== null,
    input.context,
  );
  const stationPlace = input.station === null ? null : bikeStationPlace(input.station);
  return {
    ...price,
    totalDistanceMeters: input.bicycle.distanceMeters + (input.transit?.distanceMeters ?? 0),
    spotId: input.station === null
      ? BASELINE_BICYCLE_ID
      : `${input.kind}:${input.station.source}:${input.station.id}`,
    label: 'BALANCED',
    leaveAt: schedule.leaveAt,
    parkedFromAt: schedule.driveArriveAt,
    arriveAt: schedule.arriveAt,
    lateByMinutes: schedule.lateByMinutes,
    overnightAllowed: true,
    transferPoint: stationPlace,
    transferPlaces: stationPlace === null ? [] : [stationPlace],
    walkSeconds: 0,
    kind: input.kind,
    spot: null,
    drive: null,
    transit: input.transit,
    bicycle: input.bicycle,
    station: input.station,
    alightStation: null,
  };
}

// a bike → transit → bike trip with the bike carried aboard, screened from its two bike rides and its transit ride
function bikeTransitBikeCandidate(input: {
  board: BikeStationCandidate;
  alight: BikeStationCandidate;
  bikeTo: MatrixElement;
  transit: MatrixElement;
  bikeFrom: MatrixElement;
  context: PlanContext;
}): PlanCandidate {
  const durationSeconds = input.bikeTo.durationSeconds + input.transit.durationSeconds + input.bikeFrom.durationSeconds +
    env.bikeToTransitBufferSeconds + env.transitToBikeBufferSeconds;
  const { schedule, price } = screenedBikeTrip(durationSeconds, input.transit.distanceMeters, true, input.context);
  const boardPlace = bikeStationPlace(input.board);
  return {
    ...price,
    totalDistanceMeters: input.bikeTo.distanceMeters + input.transit.distanceMeters + input.bikeFrom.distanceMeters,
    spotId: `BIKE_TRANSIT_BIKE:${input.board.id}>${input.alight.id}`,
    label: 'BALANCED',
    leaveAt: schedule.leaveAt,
    parkedFromAt: schedule.driveArriveAt,
    arriveAt: schedule.arriveAt,
    lateByMinutes: schedule.lateByMinutes,
    overnightAllowed: true,
    transferPoint: boardPlace,
    transferPlaces: [boardPlace, bikeStationPlace(input.alight)],
    walkSeconds: 0,
    kind: 'BIKE_TRANSIT_BIKE',
    spot: null,
    drive: null,
    transit: input.transit,
    bicycle: input.bikeTo,
    station: input.board,
    alightStation: input.alight,
  };
}

function priceCandidate(input: {
  user: User;
  spot: CandidateSpot;
  driveDistanceMeters: number;
  transitDistanceMeters: number;
  durationSeconds: number;
  parkedSeconds: number;
  costVsTime: number;
  zones: number;
  includeFuel: boolean;
  includeFare: boolean;
}): ReturnType<typeof priceChain> {
  return priceChain({
    driveDistanceMeters: input.driveDistanceMeters,
    transitDistanceMeters: input.transitDistanceMeters,
    totalDurationSeconds: input.durationSeconds,
    parkedSeconds: input.parkedSeconds,
    spot: input.spot,
    vehicle: input.user.vehicle,
    gasCentsPerLitre: input.user.lastGasPrice?.centsPerLitre ?? null,
    transit: input.user.transit,
    transitZones: input.zones,
    costVsTime: input.costVsTime,
    includeFuel: input.includeFuel,
    includeFare: input.includeFare,
  });
}

function toDetailedLeg(
  mode: PlannerMode,
  from: PlannerPlace,
  to: PlannerPlace,
  detail: RouteDetail,
  costCents: number,
): PlanLeg {
  return {
    mode,
    from: toPlace(from),
    to: toPlace(to),
    departAt: detail.departAt,
    arriveAt: detail.arriveAt,
    durationSeconds: detail.durationSeconds,
    distanceMeters: detail.distanceMeters,
    costCents,
    polyline: detail.polyline,
    transitLines: detail.transitLines,
    steps: mode === 'TRANSIT' ? [] : detail.navigation,
  };
}

function transitLegs(origin: PlannerPlace, destination: PlannerPlace, detail: RouteDetail, fareCents: number): PlanLeg[] {
  const steps = detail.steps.filter((step) => step.durationSeconds > 0 && step.polyline !== '');
  if (steps.length === 0) return [toDetailedLeg('TRANSIT', origin, destination, detail, fareCents)];

  let fareAssigned = false;
  let previousArrival = detail.departAt;
  return steps.map((step, index) => {
    const departAt = step.departAt || previousArrival;
    const arriveAt = step.arriveAt || new Date(Date.parse(departAt) + step.durationSeconds * 1000).toISOString();
    previousArrival = arriveAt;
    const from: Place = {
      label: step.from.label || (index === 0 ? origin.label : ''),
      lat: step.from.lat,
      lng: step.from.lng,
      placeId: null,
    };
    const to: Place = {
      label: step.to.label || (index === steps.length - 1 ? destination.label : ''),
      lat: step.to.lat,
      lng: step.to.lng,
      placeId: null,
    };
    const costCents = step.mode === 'TRANSIT' && !fareAssigned ? fareCents : 0;
    if (step.mode === 'TRANSIT') fareAssigned = true;
    return {
      mode: step.mode,
      from,
      to,
      departAt,
      arriveAt,
      durationSeconds: step.durationSeconds,
      distanceMeters: step.distanceMeters,
      costCents,
      polyline: step.polyline,
      transitLines: step.transitLine === null ? [] : [step.transitLine],
      steps: step.navigation,
    };
  });
}

function dateOrNull(value: string): Date | null {
  if (value === '') return null;
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? null : date;
}

// "08:12" in B.C. time, or "--:--" when there's no time
function clock(value: string): string {
  const ms = Date.parse(value);
  if (Number.isNaN(ms)) return '--:--';
  return new Date(ms + BC_UTC_OFFSET_HOURS * MS_PER_HOUR).toISOString().slice(11, 16);
}

// one line per route Google returned, so you can see whether a route was ever offered and why it wasn't used. Only
// line names, times and distances are logged, never the places, since those are user data
function logAlternatives(what: string, kept: readonly RouteDetail[], dropped: readonly DroppedRoute<RouteDetail>[]): void {
  const all = [
    ...kept.map((route, index) => ({ route, verdict: `kept #${index + 1}` })),
    ...dropped.map(({ route, reason }) => ({ route, verdict: `dropped: ${reason}` })),
  ];
  for (const [index, { route, verdict }] of all.entries()) {
    const lines = route.transitLines.map((line) => line.shortName || line.name || '?').join(' › ') || 'no transit';
    console.info(
      `Planner alternative ${what} ${index + 1}/${all.length}: ${lines} · ${clock(route.departAt)}→${clock(route.arriveAt)} · ` +
      `${Math.round(route.durationSeconds / 60)} min · ${(route.distanceMeters / 1000).toFixed(1)} km · ` +
      `longest walk ${Math.round(route.longestWalkSeconds / 60)} min · ${verdict}`,
    );
  }
}

/**
 * Google's alternatives for one request that the Planner can use, best first (see rankRoutes), with each one logged.
 * [deadline] is when this part of the trip must arrive by, if the trip has an arrive-by time.
 */
function usableRoutes(
  what: string,
  routes: readonly RouteDetail[],
  context: PlanContext,
  deadline: Date | null,
  reject?: (route: RouteDetail) => string | null,
): RouteDetail[] {
  const { kept, dropped } = rankRoutes(routes, context.maxWalkSeconds, deadline, reject);
  logAlternatives(what, kept, dropped);
  return kept;
}

// rejects a bike route longer than [limitMeters]
function bikeLimit(limitMeters: number): (route: RouteDetail) => string | null {
  return (route) => route.distanceMeters > limitMeters
    ? `bike ${(route.distanceMeters / 1000).toFixed(1)} km > limit ${(limitMeters / 1000).toFixed(1)} km`
    : null;
}

// the rides of a transit route, for TransLink's bike rules
function ridesOf(route: Pick<RouteDetail, 'steps'>): BikeRide[] {
  return route.steps.flatMap((step) => step.mode !== 'TRANSIT' || step.transitLine === null
    ? []
    : [{
        name: step.transitLine.name,
        headsign: step.transitLine.headsign,
        departAt: step.departAt || step.transitLine.departAt,
        arriveAt: step.arriveAt || step.transitLine.arriveAt,
      }]);
}

function bicycleOnlyOption(
  detail: RouteDetail,
  label: RouteLabel,
  context: PlanContext,
): DetailedCandidate {
  const { request, now } = context;
  const schedule = scheduleDetailedSingle(detail.durationSeconds, null, null, request.arriveBy, now);
  const timedDetail = {
    ...detail,
    departAt: schedule.leaveAt.toISOString(),
    arriveAt: new Date(schedule.leaveAt.getTime() + detail.durationSeconds * 1000).toISOString(),
  };
  const price = priceCandidate({
    user: context.user,
    spot: NO_PARKING_SPOT,
    driveDistanceMeters: 0,
    transitDistanceMeters: 0,
    durationSeconds: detail.durationSeconds,
    parkedSeconds: 0,
    costVsTime: context.costVsTime,
    zones: 1,
    includeFuel: false,
    includeFare: false,
  });
  const legs = [toDetailedLeg('BICYCLE', request.origin, request.destination, timedDetail, 0)];
  return {
    option: makeOption([], schedule, price, legs, label, context),
    score: price.score,
    spotId: BASELINE_BICYCLE_ID,
  };
}

async function getDetailedBicycleCandidate(
  candidate: PlanCandidate,
  label: RouteLabel,
  context: PlanContext,
): Promise<DetailedCandidate | null> {
  const { request, now, google } = context;
  if (candidate.kind === 'BICYCLE') {
    const routes = await google.routes(request.origin, request.destination, 'BICYCLE', {});
    const detail = usableRoutes('bicycle', routes, context, null, bikeLimit(env.maxBicycleOnlyDistanceMeters))[0];
    if (detail === undefined) {
      if (routes.some((route) => route.distanceMeters > env.maxBicycleOnlyDistanceMeters)) context.bicycleTooFar = true;
      return null;
    }
    return bicycleOnlyOption(detail, label, context);
  }
  if (candidate.kind === 'BIKE_TRANSIT_BIKE') return getDetailedBikeAboardCandidate(candidate, label, context);

  const station = candidate.station;
  if (station === null) return null;
  const stationLocation = bikeStationPlace(station);
  const bikeFirst = candidate.kind === 'BIKE_TRANSIT';
  const bicycleOrigin = bikeFirst ? request.origin : stationLocation;
  const bicycleDestination = bikeFirst ? stationLocation : request.destination;
  const bicycleRoutes = await google.routes(bicycleOrigin, bicycleDestination, 'BICYCLE', {});
  const bicycleDetail = usableRoutes(
    bikeFirst ? 'bicycle (origin→stop)' : 'bicycle (stop→destination)',
    bicycleRoutes,
    context,
    null,
    bikeLimit(env.maxBikeToTransitDistanceMeters),
  )[0];
  if (bicycleDetail === undefined) return null;

  const bufferSeconds = bikeFirst ? env.bikeToTransitBufferSeconds : env.transitToBikeBufferSeconds;
  const earliestRoutingTime = new Date(now.getTime() + GOOGLE_DEPARTURE_BUFFER_MS);
  const bicycleReadyAt = new Date(
    earliestRoutingTime.getTime() + (bicycleDetail.durationSeconds + bufferSeconds) * 1000,
  );
  // when the transit part must arrive by: the trip's deadline, less the ride and handoff after it for Transit → Bike
  const transitDeadline = request.arriveBy === null
    ? null
    : bikeFirst
      ? request.arriveBy
      : new Date(request.arriveBy.getTime() - (bicycleDetail.durationSeconds + bufferSeconds) * 1000);
  const transitCanMeetDeadline = request.arriveBy !== null &&
    candidate.transit !== null &&
    request.arriveBy.getTime() - candidate.transit.durationSeconds * 1000 >= bicycleReadyAt.getTime();
  const transitTime = bikeFirst
    ? transitCanMeetDeadline && request.arriveBy !== null
      ? { arrivalTime: request.arriveBy.toISOString() }
      : { departureTime: bicycleReadyAt.toISOString() }
    : transitDeadline !== null && transitDeadline.getTime() > earliestRoutingTime.getTime()
      ? { arrivalTime: transitDeadline.toISOString() }
      : { departureTime: earliestRoutingTime.toISOString() };
  const transitOrigin = bikeFirst ? stationLocation : request.origin;
  const transitDestination = bikeFirst ? request.destination : stationLocation;
  const what = bikeFirst ? 'transit (stop→destination)' : 'transit (origin→stop)';
  let transitRoutes = await google.routes(transitOrigin, transitDestination, 'TRANSIT', transitTime);
  let transitDetail = usableRoutes(what, transitRoutes, context, transitDeadline)[0];
  if (transitDetail === undefined) return null;

  let schedule = scheduleBikeTransit(
    bikeFirst ? 'BIKE_TRANSIT' : 'TRANSIT_BIKE',
    bicycleDetail.durationSeconds,
    transitDetail.durationSeconds,
    dateOrNull(transitDetail.departAt),
    dateOrNull(transitDetail.arriveAt),
    request.arriveBy,
    now,
    bufferSeconds,
  );
  if (schedule === null) {
    const earliestTransitTime = bikeFirst ? bicycleReadyAt : earliestRoutingTime;
    transitRoutes = await google.routes(transitOrigin, transitDestination, 'TRANSIT', {
      departureTime: earliestTransitTime.toISOString(),
    });
    transitDetail = usableRoutes(what, transitRoutes, context, transitDeadline)[0];
    if (transitDetail === undefined) return null;
    schedule = scheduleBikeTransit(
      bikeFirst ? 'BIKE_TRANSIT' : 'TRANSIT_BIKE',
      bicycleDetail.durationSeconds,
      transitDetail.durationSeconds,
      dateOrNull(transitDetail.departAt),
      dateOrNull(transitDetail.arriveAt),
      request.arriveBy,
      now,
      bufferSeconds,
    );
  }
  if (schedule === null) return null;
  const price = priceCandidate({
    user: context.user,
    spot: NO_PARKING_SPOT,
    driveDistanceMeters: 0,
    transitDistanceMeters: transitDetail.distanceMeters,
    durationSeconds: Math.max(0, (schedule.arriveAt.getTime() - schedule.leaveAt.getTime()) / 1000),
    parkedSeconds: 0,
    costVsTime: context.costVsTime,
    zones: zonesForTransitLines(transitDetail.transitLines),
    includeFuel: false,
    includeFare: true,
  });
  const bicycleTimedDetail = {
    ...bicycleDetail,
    departAt: schedule.bikeDepartAt.toISOString(),
    arriveAt: schedule.bikeArriveAt.toISOString(),
  };
  const legs = bikeFirst
    ? [
      toDetailedLeg('BICYCLE', request.origin, stationLocation, bicycleTimedDetail, 0),
      ...transitLegs(stationLocation, request.destination, transitDetail, price.costBreakdown.fareCents),
    ]
    : [
      ...transitLegs(request.origin, stationLocation, transitDetail, price.costBreakdown.fareCents),
      toDetailedLeg('BICYCLE', stationLocation, request.destination, bicycleTimedDetail, 0),
    ];
  return {
    option: makeOption(candidate.transferPlaces.map(toPlace), schedule, price, legs, label, context),
    score: price.score,
    spotId: candidate.spotId,
  };
}

/**
 * Details a bike → transit → bike trip with the bike carried aboard: both bike rides at once, then the transit ride
 * timed after the first, keeping only transit routes TransLink lets a bike on (see bike-on-transit.ts).
 */
async function getDetailedBikeAboardCandidate(
  candidate: PlanCandidate,
  label: RouteLabel,
  context: PlanContext,
): Promise<DetailedCandidate | null> {
  const { request, now, google } = context;
  if (candidate.station === null || candidate.alightStation === null) return null;
  const board = bikeStationPlace(candidate.station);
  const alight = bikeStationPlace(candidate.alightStation);
  const [toRoutes, fromRoutes] = await Promise.all([
    google.routes(request.origin, board, 'BICYCLE', {}),
    google.routes(alight, request.destination, 'BICYCLE', {}),
  ]);
  const limit = bikeLimit(env.maxBikeToTransitDistanceMeters);
  const bikeTo = usableRoutes('bicycle (origin→stop)', toRoutes, context, null, limit)[0];
  const bikeFrom = usableRoutes('bicycle (stop→destination)', fromRoutes, context, null, limit)[0];
  if (bikeTo === undefined || bikeFrom === undefined) return null;

  const boardBuffer = env.bikeToTransitBufferSeconds;
  const alightBuffer = env.transitToBikeBufferSeconds;
  const readyAt = new Date(now.getTime() + GOOGLE_DEPARTURE_BUFFER_MS + (bikeTo.durationSeconds + boardBuffer) * 1000);
  const deadline = request.arriveBy === null
    ? null
    : new Date(request.arriveBy.getTime() - (bikeFrom.durationSeconds + alightBuffer) * 1000);
  const departAfterRide = { departureTime: readyAt.toISOString() };
  const transitTime = deadline !== null && candidate.transit !== null &&
    deadline.getTime() - candidate.transit.durationSeconds * 1000 >= readyAt.getTime()
    ? { arrivalTime: deadline.toISOString() }
    : departAfterRide;

  const schedule = async (time: typeof transitTime) => {
    const routes = await google.routes(board, alight, 'TRANSIT', time);
    const transit = usableRoutes('transit with bike aboard', routes, context, deadline, (route) => bikeBanReason(ridesOf(route)))[0];
    if (transit === undefined) return null;
    const timed = scheduleBikeTransitBike({
      bikeToSeconds: bikeTo.durationSeconds,
      bikeFromSeconds: bikeFrom.durationSeconds,
      transitSeconds: transit.durationSeconds,
      transitDepartAt: dateOrNull(transit.departAt),
      transitArriveAt: dateOrNull(transit.arriveAt),
      arriveBy: request.arriveBy,
      now,
      boardBufferSeconds: boardBuffer,
      alightBufferSeconds: alightBuffer,
    });
    return timed === null ? null : { transit, timed };
  };
  const scheduled = await schedule(transitTime) ?? (transitTime === departAfterRide ? null : await schedule(departAfterRide));
  if (scheduled === null) return null;
  const { transit, timed } = scheduled;

  const price = priceCandidate({
    user: context.user,
    spot: NO_PARKING_SPOT,
    driveDistanceMeters: 0,
    transitDistanceMeters: transit.distanceMeters,
    durationSeconds: Math.max(0, (timed.arriveAt.getTime() - timed.leaveAt.getTime()) / 1000),
    parkedSeconds: 0,
    costVsTime: context.costVsTime,
    zones: zonesForTransitLines(transit.transitLines),
    includeFuel: false,
    includeFare: true,
  });
  const legs = [
    toDetailedLeg('BICYCLE', request.origin, board, {
      ...bikeTo, departAt: timed.bikeDepartAt.toISOString(), arriveAt: timed.bikeArriveAt.toISOString(),
    }, 0),
    ...transitLegs(board, alight, transit, price.costBreakdown.fareCents),
    toDetailedLeg('BICYCLE', alight, request.destination, {
      ...bikeFrom, departAt: timed.secondBikeDepartAt.toISOString(), arriveAt: timed.secondBikeArriveAt.toISOString(),
    }, 0),
  ];
  return {
    option: makeOption(candidate.transferPlaces.map(toPlace), timed, price, legs, label, context),
    score: price.score,
    spotId: candidate.spotId,
  };
}

// how many times the trip changes vehicle: car to bus, or bus to train; walking between doesn't count
function vehicleChanges(legs: readonly PlanLeg[]): number {
  return Math.max(0, legs.filter((leg) => leg.mode !== 'WALK').length - 1);
}

// the user's longest allowed walking stretch for this trip: the request's, then their saved one
function maxWalkSeconds(request: PlanRequest, user: User): number {
  return (request.maxWalkMinutes ?? user.maxWalkMinutes ?? DEFAULT_MAX_WALK_MINUTES) * 60;
}

function makeOption(
  transferPoints: Place[],
  schedule: ReturnType<typeof scheduleChain>,
  price: ReturnType<typeof priceChain>,
  legs: PlanLeg[],
  label: RouteLabel,
  context: PlanContext,
): RouteOption {
  const { origin, destination } = context.request;
  const normalizedLegs = normalizeRouteLegs(legs, toPlace(origin), toPlace(destination));
  return {
    label,
    leaveAt: schedule.leaveAt.toISOString(),
    arriveAt: schedule.arriveAt.toISOString(),
    lateByMinutes: schedule.lateByMinutes,
    totalDurationSeconds: Math.max(0, Math.round((schedule.arriveAt.getTime() - schedule.leaveAt.getTime()) / 1000)),
    totalDistanceMeters: normalizedLegs.reduce((total, leg) => total + leg.distanceMeters, 0),
    totalCostCents: price.totalCostCents,
    costBreakdown: price.costBreakdown,
    costEstimated: price.costEstimated,
    baselineDriveCostCents: context.baselineDriveCostCents,
    transferPoints,
    transfers: vehicleChanges(normalizedLegs),
    legs: normalizedLegs,
  };
}

function candidateTransferPoints(candidate: PlanCandidate): Place[] {
  if (candidate.transferPlaces.length > 0) return candidate.transferPlaces.map(toPlace);
  return candidate.spot === null ? [] : [toPlace(spotPlace(candidate.spot))];
}

// a drive-only or transit-only option from its chosen detailed route
function singleModeOption(
  mode: 'DRIVE' | 'TRANSIT',
  detail: RouteDetail,
  label: RouteLabel,
  transferPoints: Place[],
  spotId: string,
  context: PlanContext,
): DetailedCandidate {
  const { request, now } = context;
  const schedule = scheduleDetailedSingle(
    detail.durationSeconds,
    dateOrNull(detail.departAt),
    dateOrNull(detail.arriveAt),
    request.arriveBy,
    now,
  );
  const price = priceCandidate({
    user: context.user,
    spot: NO_PARKING_SPOT,
    driveDistanceMeters: mode === 'DRIVE' ? detail.distanceMeters : 0,
    transitDistanceMeters: mode === 'TRANSIT' ? detail.distanceMeters : 0,
    durationSeconds: detail.durationSeconds,
    parkedSeconds: 0,
    costVsTime: context.costVsTime,
    zones: mode === 'TRANSIT' ? zonesForTransitLines(detail.transitLines) : 1,
    includeFuel: mode === 'DRIVE',
    includeFare: mode === 'TRANSIT',
  });
  const legs = mode === 'TRANSIT'
    ? transitLegs(request.origin, request.destination, detail, price.costBreakdown.fareCents)
    : [toDetailedLeg('DRIVE', request.origin, request.destination, detail, price.costBreakdown.fuelCents)];
  return {
    option: makeOption(transferPoints, schedule, price, legs, label, context),
    score: price.score,
    spotId,
  };
}

async function getDetailedCandidate(
  candidate: PlanCandidate,
  label: RouteLabel,
  context: PlanContext,
): Promise<DetailedCandidate | null> {
  const { request, now, google } = context;
  if (candidate.kind === 'CHAIN') {
    if (candidate.spot === null || candidate.drive === null || candidate.transit === null) return null;
    const transfer = spotPlace(candidate.spot);
    const routingNow = new Date(now.getTime() + GOOGLE_DEPARTURE_BUFFER_MS);
    const estimate = scheduleChain(candidate.drive.durationSeconds, candidate.transit.durationSeconds, request.arriveBy, routingNow);
    const [driveRoutes, transitRoutes] = await Promise.all([
      google.routes(request.origin, transfer, 'DRIVE', { departureTime: estimate.leaveAt.toISOString() }),
      google.routes(transfer, request.destination, 'TRANSIT', request.arriveBy === null
        ? { departureTime: estimate.transitDepartAt.toISOString() }
        : { arrivalTime: request.arriveBy.toISOString() }),
    ]);
    const driveDetail = usableRoutes('drive (origin→spot)', driveRoutes, context, null)[0];
    const transitDetail = usableRoutes('transit (spot→destination)', transitRoutes, context, request.arriveBy)[0];
    if (driveDetail === undefined || transitDetail === undefined) return null;

    const schedule = scheduleDetailedChain(
      driveDetail.durationSeconds,
      transitDetail.durationSeconds,
      dateOrNull(transitDetail.departAt),
      dateOrNull(transitDetail.arriveAt),
      request.arriveBy,
      now,
    );
    const price = priceCandidate({
      user: context.user,
      spot: candidate.spot,
      driveDistanceMeters: driveDetail.distanceMeters,
      transitDistanceMeters: transitDetail.distanceMeters,
      durationSeconds: driveDetail.durationSeconds + PARKING_BUFFER_SECONDS + transitDetail.durationSeconds,
      parkedSeconds: Math.max(0, (schedule.arriveAt.getTime() - schedule.driveArriveAt.getTime()) / 1000),
      costVsTime: context.costVsTime,
      zones: zonesForTransitLines(transitDetail.transitLines),
      includeFuel: true,
      includeFare: true,
    });
    const legs = [
      toDetailedLeg('DRIVE', request.origin, transfer, driveDetail, price.costBreakdown.fuelCents + price.costBreakdown.parkingCents),
      ...transitLegs(transfer, request.destination, transitDetail, price.costBreakdown.fareCents),
    ];
    return {
      option: makeOption(candidateTransferPoints(candidate), schedule, price, legs, label, context),
      score: price.score,
      spotId: candidate.spotId,
    };
  }

  if (candidate.kind === 'BICYCLE' || candidate.kind === 'BIKE_TRANSIT' || candidate.kind === 'TRANSIT_BIKE' ||
    candidate.kind === 'BIKE_TRANSIT_BIKE') {
    return getDetailedBicycleCandidate(candidate, label, context);
  }

  const mode = candidate.kind;
  const earliestDeparture = new Date(now.getTime() + GOOGLE_DEPARTURE_BUFFER_MS);
  const estimatedLeaveAt = request.arriveBy === null ||
    request.arriveBy.getTime() - candidate.totalDurationSeconds * 1000 < earliestDeparture.getTime()
    ? earliestDeparture
    : new Date(request.arriveBy.getTime() - candidate.totalDurationSeconds * 1000);
  const routes = await google.routes(request.origin, request.destination, mode, mode === 'DRIVE' || request.arriveBy === null
    ? { departureTime: estimatedLeaveAt.toISOString() }
    : { arrivalTime: request.arriveBy.toISOString() });
  const detail = usableRoutes(mode === 'DRIVE' ? 'drive' : 'transit', routes, context, mode === 'DRIVE' ? null : request.arriveBy)[0];
  if (detail === undefined) return null;
  return singleModeOption(mode, detail, label, candidateTransferPoints(candidate), candidate.spotId, context);
}

/**
 * The candidates to try in place of a pick for [label] that failed its detailed check: on-time ones not yet tried,
 * best for that label first, at most MAX_REPLACEMENT_TRIES of them.
 */
export function replacementsFor<T extends CandidateRoute>(
  candidates: readonly T[],
  attempted: ReadonlySet<string>,
  label: RouteLabel,
): T[] {
  return candidates
    .filter((candidate) => !attempted.has(candidate.spotId) && candidate.lateByMinutes === 0)
    .sort((a, b) => {
      if (label === 'CHEAPEST') return a.totalCostCents - b.totalCostCents || a.arriveAt.getTime() - b.arriveAt.getTime();
      if (label === 'FASTEST') return a.totalDurationSeconds - b.totalDurationSeconds || a.totalCostCents - b.totalCostCents;
      return a.score - b.score || a.totalCostCents - b.totalCostCents;
    })
    .slice(0, MAX_REPLACEMENT_TRIES);
}

// a spot that may still win, with its drive from the origin and its lower bound
interface SpotBound extends ChainEstimate {
  spot: CandidateSpot;
  drive: MatrixElement;
}

// prices the drive leg and parking of a chain through [spot], screened with matrix times
function chainCandidate(spot: CandidateSpot, drive: MatrixElement, transit: MatrixElement, context: PlanContext): PlanCandidate {
  const schedule = scheduleChain(drive.durationSeconds, transit.durationSeconds, context.request.arriveBy, context.now);
  const price = priceCandidate({
    user: context.user,
    spot,
    driveDistanceMeters: drive.distanceMeters,
    transitDistanceMeters: transit.distanceMeters,
    durationSeconds: drive.durationSeconds + PARKING_BUFFER_SECONDS + transit.durationSeconds,
    parkedSeconds: Math.max(0, (schedule.arriveAt.getTime() - schedule.driveArriveAt.getTime()) / 1000),
    costVsTime: context.costVsTime,
    zones: 1,
    includeFuel: true,
    includeFare: true,
  });
  return makeCandidate({
    kind: 'CHAIN', spot, drive, transit,
    driveDistanceMeters: drive.distanceMeters,
    transitDistanceMeters: transit.distanceMeters,
    schedule,
    price,
  });
}

// prices a drive-only or transit-only route from its matrix element
function baselineCandidate(kind: 'DRIVE' | 'TRANSIT', element: MatrixElement, context: PlanContext): PlanCandidate {
  const isDrive = kind === 'DRIVE';
  const schedule = scheduleDetailedSingle(element.durationSeconds, null, null, context.request.arriveBy, context.now);
  const price = priceCandidate({
    user: context.user,
    spot: NO_PARKING_SPOT,
    driveDistanceMeters: isDrive ? element.distanceMeters : 0,
    transitDistanceMeters: isDrive ? 0 : element.distanceMeters,
    durationSeconds: element.durationSeconds,
    parkedSeconds: 0,
    costVsTime: context.costVsTime,
    zones: 1,
    includeFuel: isDrive,
    includeFare: !isDrive,
  });
  return makeCandidate({
    kind,
    spot: null,
    drive: isDrive ? element : null,
    transit: isDrive ? null : element,
    driveDistanceMeters: isDrive ? element.distanceMeters : 0,
    transitDistanceMeters: isDrive ? 0 : element.distanceMeters,
    schedule,
    price,
  });
}

// the spots that could still beat both baselines, given their drives and a lower bound on their transit rides
function survivingSpots(
  spots: readonly CandidateSpot[],
  driveByDestination: ReadonlyMap<number, MatrixElement>,
  baselines: readonly PlanCandidate[],
  context: PlanContext,
): SpotBound[] {
  const bounds = spots.flatMap((spot, index) => {
    const drive = driveByDestination.get(index);
    if (drive === undefined) return [];
    return [{
      spot,
      drive,
      ...chainLowerBound({
        driveSeconds: drive.durationSeconds,
        driveMeters: drive.distanceMeters,
        spot,
        destination: context.request.destination,
        user: context.user,
        costVsTime: context.costVsTime,
      }),
    }];
  });
  const known = baselines.map((baseline) => ({
    durationSeconds: baseline.totalDurationSeconds,
    costCents: baseline.totalCostCents,
    score: baseline.score,
  }));
  const costReference = baselines.find((baseline) => baseline.kind === 'TRANSIT')?.totalCostCents ?? null;
  return pruneSpots(bounds, known, costReference);
}

// runs [work] and measures how long it took, for the screening log
async function timed<T>(work: () => Promise<T>): Promise<{ result: T; milliseconds: number }> {
  const startedAt = performance.now();
  const result = await work();
  return { result, milliseconds: performance.now() - startedAt };
}

// one line per plan, so the cost and latency of pruning can be measured
function logScreening(stats: { spots: number; pruned: number; elements: number; firstWaveMs: number; secondWaveMs: number }): void {
  console.info(
    `Planner screening: ${stats.elements} matrix elements for ${stats.spots} spots, ${stats.pruned} pruned, ` +
    `wave 1 ${Math.round(stats.firstWaveMs)} ms, wave 2 ${Math.round(stats.secondWaveMs)} ms`,
  );
}

/**
 * Screens every route the Planner could offer with Route Matrix times. Wave 1 prices the drives to every spot and
 * both baselines at once; spots that can't beat a baseline even with the fastest possible transit ride are then
 * pruned, and wave 2 prices transit only from the spots that survive. When [knownTransit] is given (the plain
 * transit route screening already fetched), the direct transit ride isn't priced again.
 */
async function screenCandidates(
  spots: readonly CandidateSpot[],
  canDrive: boolean,
  canTransit: boolean,
  context: PlanContext,
  knownTransit: MatrixElement | null | undefined,
): Promise<PlanCandidate[]> {
  const { request, now, google } = context;
  const transitTime = request.arriveBy === null
    ? { departureTime: new Date(now.getTime() + PARKING_BUFFER_SECONDS * 1000).toISOString() }
    : { arrivalTime: request.arriveBy.toISOString() };
  const driveDestinations = [...spots.map(spotPlace), request.destination];
  const priceDirectTransit = canTransit && knownTransit === undefined;
  const firstWave = await timed(() => Promise.all([
    canDrive
      ? google.matrix([request.origin], driveDestinations, 'DRIVE', {
        departureTime: new Date(now.getTime() + GOOGLE_DEPARTURE_BUFFER_MS).toISOString(),
      })
      : Promise.resolve([]),
    priceDirectTransit ? google.matrix([request.origin], [request.destination], 'TRANSIT', transitTime) : Promise.resolve([]),
  ]));
  const [driveMatrix, transitMatrix] = firstWave.result;
  const driveByDestination = new Map(driveMatrix.map((element) => [element.destinationIndex, element]));
  const directDrive = driveByDestination.get(spots.length);
  const directTransit = priceDirectTransit ? transitMatrix[0] : knownTransit ?? undefined;
  const baselines = [
    ...(directDrive === undefined ? [] : [baselineCandidate('DRIVE', directDrive, context)]),
    ...(directTransit === undefined || !canTransit ? [] : [baselineCandidate('TRANSIT', directTransit, context)]),
  ];

  const drivableSpots = spots.filter((_, index) => driveByDestination.has(index)).length;
  const survivors = survivingSpots(spots, driveByDestination, baselines, context);
  const secondWave = await timed(() => google.matrix(
    survivors.map(({ spot }) => spotPlace(spot)),
    [request.destination],
    'TRANSIT',
    transitTime,
  ));
  const transitBySurvivor = new Map(secondWave.result.map((element) => [element.originIndex, element]));
  const chains = survivors.flatMap(({ spot, drive }, index) => {
    const transit = transitBySurvivor.get(index);
    return transit === undefined ? [] : [chainCandidate(spot, drive, transit, context)];
  });

  logScreening({
    spots: spots.length,
    pruned: drivableSpots - survivors.length,
    elements: (canDrive ? driveDestinations.length : 0) + (priceDirectTransit ? 1 : 0) + survivors.length,
    firstWaveMs: firstWave.milliseconds,
    secondWaveMs: secondWave.milliseconds,
  });
  return [...chains, ...baselines];
}

function transitScreenTime(request: PlanRequest, now: Date): { departureTime?: string; arrivalTime?: string } {
  return request.arriveBy === null
    ? { departureTime: new Date(now.getTime() + GOOGLE_DEPARTURE_BUFFER_MS).toISOString() }
    : { arrivalTime: request.arriveBy.toISOString() };
}

/** Where a plain transit route boards (or leaves) a vehicle, and which of its steps does. */
interface PlainStop {
  station: BikeStation;
  routeIndex: number;
  stepIndex: number;
}

// a stop's id: its location to about a metre, so the same stop on two of Google's alternatives is one candidate
function stopId(lat: number, lng: number): string {
  return `${lat.toFixed(5)},${lng.toFixed(5)}`;
}

/** The stops where the plain transit [routes] board a vehicle ('BOARD') or get off one ('ALIGHT'). */
export function plainStops(routes: readonly RouteDetail[], side: 'BOARD' | 'ALIGHT'): PlainStop[] {
  return routes.flatMap((route, routeIndex) => route.steps.flatMap((step, stepIndex) => {
    if (step.mode !== 'TRANSIT') return [];
    const line = step.transitLine;
    const location = side === 'BOARD'
      ? line?.departureStopLocation ?? { lat: step.from.lat, lng: step.from.lng }
      : line?.arrivalStopLocation ?? { lat: step.to.lat, lng: step.to.lng };
    const stopName = side === 'BOARD' ? line?.departureStop : line?.arrivalStop;
    const stepLabel = side === 'BOARD' ? step.from.label : step.to.label;
    const name = [stopName, stepLabel].find(Boolean) ?? 'Transit stop'; // Google leaves some stop names empty, so '' falls through too
    return [{
      station: { id: stopId(location.lat, location.lng), name, lat: location.lat, lng: location.lng, source: 'TRANSIT_ROUTE' as const },
      routeIndex,
      stepIndex,
    }];
  }));
}

/**
 * The transit part of plain [route] from step [from] to step [to] (null: the route's own start or end, walks
 * included), timed by the route's timetable, as a matrix element so it screens like one. Falls back to the steps'
 * durations when Google gave no times.
 */
export function plainSegment(route: RouteDetail, from: number | null, to: number | null): MatrixElement & { rides: BikeRide[] } {
  const first = from ?? 0;
  const last = to ?? route.steps.length - 1;
  const steps = route.steps.slice(first, last + 1);
  const startAt = Date.parse(from === null ? route.departAt : route.steps.at(from)?.departAt ?? '');
  const endAt = Date.parse(to === null ? route.arriveAt : route.steps.at(to)?.arriveAt ?? '');
  const timetabled = !Number.isNaN(startAt) && !Number.isNaN(endAt) && endAt >= startAt;
  return {
    originIndex: 0,
    destinationIndex: 0,
    durationSeconds: timetabled
      ? Math.round((endAt - startAt) / 1000)
      : steps.reduce((total, step) => total + step.durationSeconds, 0),
    distanceMeters: steps.reduce((total, step) => total + step.distanceMeters, 0),
    rides: ridesOf({ steps }),
  };
}

// the quickest timed segment among [options], or undefined when there are none
function quickest<T extends MatrixElement>(options: readonly T[]): T | undefined {
  return options.reduce<T | undefined>((best, option) =>
    best === undefined || option.durationSeconds < best.durationSeconds ? option : best, undefined);
}

function uniqueStations(stops: readonly PlainStop[]): BikeStation[] {
  const byId = new Map(stops.map((stop) => [stop.station.id, stop.station]));
  return [...byId.values()];
}

/**
 * Screens direct bicycle and bike/transit journeys. The transfer points are the stops the plain transit route
 * [plain] boards and leaves at (timed from that route's own timetable, so they cost no Route Matrix transit elements)
 * and up to three seeded stations per side, whose transit is priced with Route Matrix after the bike rides, so the
 * transit departs once the bike has got there. Bike rides over their limit are dropped here, before any detail.
 */
async function screenBicycleCandidates(
  canBicycle: boolean,
  canTransit: boolean,
  plain: readonly RouteDetail[],
  context: PlanContext,
): Promise<PlanCandidate[]> {
  if (!canBicycle) return [];
  const { request, now, google } = context;
  const onlyLimit = env.maxBicycleOnlyDistanceMeters;
  const transferLimit = env.maxBikeToTransitDistanceMeters;
  const candidates: PlanCandidate[] = [];
  const addDirect = (direct: MatrixElement | undefined): void => {
    if (direct === undefined) return;
    if (direct.distanceMeters > onlyLimit) context.bicycleTooFar = true;
    else candidates.push(bicycleCandidate({ kind: 'BICYCLE', station: null, bicycle: direct, transit: null, context }));
  };
  if (!canTransit) {
    addDirect((await google.matrix([request.origin], [request.destination], 'BICYCLE'))[0]);
    return candidates;
  }

  const boardStops = plainStops(plain, 'BOARD');
  const alightStops = plainStops(plain, 'ALIGHT');
  const [originStations, destinationStations] = await Promise.all([
    findBikeStationCandidates({
      origin: request.origin,
      destination: request.destination,
      bikeLegEndpoint: 'ORIGIN',
      maxCyclingDistanceMeters: transferLimit,
      transitStops: uniqueStations(boardStops),
    }),
    findBikeStationCandidates({
      origin: request.origin,
      destination: request.destination,
      bikeLegEndpoint: 'DESTINATION',
      maxCyclingDistanceMeters: transferLimit,
      transitStops: uniqueStations(alightStops),
    }),
  ]);

  // wave 1: every bike ride, the direct one folded into the ride to the origin-side stops
  const [fromOrigin, toDestination] = await Promise.all([
    google.matrix([request.origin], [request.destination, ...originStations.map(bikeStationPlace)], 'BICYCLE'),
    google.matrix(destinationStations.map(bikeStationPlace), [request.destination], 'BICYCLE'),
  ]);
  addDirect(fromOrigin.find((element) => element.destinationIndex === 0));
  const bikeTo = new Map(fromOrigin.flatMap((element) => element.destinationIndex === 0 || element.distanceMeters > transferLimit
    ? []
    : [[element.destinationIndex - 1, element] as const]));
  const bikeFrom = new Map(toDestination.flatMap((element) => element.distanceMeters > transferLimit
    ? []
    : [[element.originIndex, element] as const]));

  // wave 2: transit for the seeded stations, timed after the quickest bike ride to them (or by the deadline)
  const priced = (stations: readonly BikeStationCandidate[], rides: ReadonlyMap<number, MatrixElement>) =>
    stations.flatMap((station, index) => station.source === 'TRANSIT_ROUTE' || !rides.has(index) ? [] : [{ station, index }]);
  const pricedOrigin = priced(originStations, bikeTo);
  const pricedDestination = priced(destinationStations, bikeFrom);
  // the quickest bike ride to or from [stations]; 0 when there are none, as then no transit is priced for them
  const quickestRide = (stations: readonly { index: number }[], rides: ReadonlyMap<number, MatrixElement>): number => {
    const seconds = stations.flatMap(({ index }) => {
      const ride = rides.get(index);
      return ride === undefined ? [] : [ride.durationSeconds];
    });
    return seconds.length === 0 ? 0 : Math.min(...seconds);
  };
  const earliest = now.getTime() + GOOGLE_DEPARTURE_BUFFER_MS;
  const afterRideTime = request.arriveBy === null
    ? { departureTime: new Date(earliest + (quickestRide(pricedOrigin, bikeTo) + env.bikeToTransitBufferSeconds) * 1000).toISOString() }
    : { arrivalTime: request.arriveBy.toISOString() };
  const beforeRideDeadline = request.arriveBy === null
    ? null
    : request.arriveBy.getTime() - (quickestRide(pricedDestination, bikeFrom) + env.transitToBikeBufferSeconds) * 1000;
  const beforeRideTime = beforeRideDeadline !== null && beforeRideDeadline > earliest
    ? { arrivalTime: new Date(beforeRideDeadline).toISOString() }
    : { departureTime: new Date(earliest).toISOString() };
  const [fromStations, toStations] = await Promise.all([
    google.matrix(pricedOrigin.map(({ station }) => bikeStationPlace(station)), [request.destination], 'TRANSIT', afterRideTime),
    google.matrix([request.origin], pricedDestination.map(({ station }) => bikeStationPlace(station)), 'TRANSIT', beforeRideTime),
  ]);
  const transitAfter = new Map<number, MatrixElement>();
  for (const element of fromStations) {
    const entry = pricedOrigin[element.originIndex];
    if (entry !== undefined) transitAfter.set(entry.index, element);
  }
  const transitBefore = new Map<number, MatrixElement>();
  for (const element of toStations) {
    const entry = pricedDestination[element.destinationIndex];
    if (entry !== undefined) transitBefore.set(entry.index, element);
  }

  for (const [index, station] of originStations.entries()) {
    const bicycle = bikeTo.get(index);
    const transit = station.source === 'TRANSIT_ROUTE'
      ? quickest(boardStops.flatMap((stop) => {
        const route = plain[stop.routeIndex];
        return stop.station.id !== station.id || route === undefined ? [] : [plainSegment(route, stop.stepIndex, null)];
      }))
      : transitAfter.get(index);
    if (bicycle !== undefined && transit !== undefined) {
      candidates.push(bicycleCandidate({ kind: 'BIKE_TRANSIT', station, bicycle, transit, context }));
    }
  }
  for (const [index, station] of destinationStations.entries()) {
    const bicycle = bikeFrom.get(index);
    const transit = station.source === 'TRANSIT_ROUTE'
      ? quickest(alightStops.flatMap((stop) => {
        const route = plain[stop.routeIndex];
        return stop.station.id !== station.id || route === undefined ? [] : [plainSegment(route, null, stop.stepIndex)];
      }))
      : transitBefore.get(index);
    if (bicycle !== undefined && transit !== undefined) {
      candidates.push(bicycleCandidate({ kind: 'TRANSIT_BIKE', station, bicycle, transit, context }));
    }
  }
  candidates.push(...bikeAboardCandidates({
    originStations, destinationStations, boardStops, alightStops, plain, bikeTo, bikeFrom, context,
  }));
  return candidates;
}

/**
 * Bike → transit → bike trips with the bike carried aboard: for each origin-side and destination-side stop that
 * one plain transit route boards and later leaves at, the ride between them timed from that route. A pair whose ride
 * TransLink bans bikes on is left out.
 */
function bikeAboardCandidates(input: {
  originStations: readonly BikeStationCandidate[];
  destinationStations: readonly BikeStationCandidate[];
  boardStops: readonly PlainStop[];
  alightStops: readonly PlainStop[];
  plain: readonly RouteDetail[];
  bikeTo: ReadonlyMap<number, MatrixElement>;
  bikeFrom: ReadonlyMap<number, MatrixElement>;
  context: PlanContext;
}): PlanCandidate[] {
  const candidates: PlanCandidate[] = [];
  for (const [boardIndex, board] of input.originStations.entries()) {
    const bikeTo = input.bikeTo.get(boardIndex);
    if (board.source !== 'TRANSIT_ROUTE' || bikeTo === undefined) continue;
    for (const [alightIndex, alight] of input.destinationStations.entries()) {
      const bikeFrom = input.bikeFrom.get(alightIndex);
      if (alight.source !== 'TRANSIT_ROUTE' || bikeFrom === undefined) continue;
      const segments = input.boardStops.flatMap((boardStop) => {
        const route = input.plain[boardStop.routeIndex];
        if (boardStop.station.id !== board.id || route === undefined) return [];
        return input.alightStops.flatMap((alightStop) => alightStop.station.id !== alight.id ||
          alightStop.routeIndex !== boardStop.routeIndex || alightStop.stepIndex < boardStop.stepIndex
          ? []
          : [plainSegment(route, boardStop.stepIndex, alightStop.stepIndex)]);
      }).filter((segment) => bikeBanReason(segment.rides) === null);
      const transit = quickest(segments);
      if (transit !== undefined) {
        candidates.push(bikeTransitBikeCandidate({ board, alight, bikeTo, transit, bikeFrom, context: input.context }));
      }
    }
  }
  return candidates;
}

/**
 * A transit-only plan: one detailed request, whose alternatives become up to three options, best first by real
 * arrival (or latest departure that makes an arrive-by time), the first called Fastest and the others by what sets
 * them apart. With an arrive-by time no option makes, only the earliest arrival is offered.
 */
async function planTransitOnly(context: PlanContext): Promise<RouteOption[]> {
  const { request, now, google } = context;
  const routes = await google.routes(request.origin, request.destination, 'TRANSIT', transitScreenTime(request, now));
  const usable = usableRoutes('transit', routes, context, request.arriveBy);
  const options = usable.map((detail) => singleModeOption('TRANSIT', detail, 'FASTEST', [], BASELINE_TRANSIT_ID, context).option);
  const onTime = options.filter((option) => option.lateByMinutes === 0);
  const offered = onTime.length > 0 ? onTime.slice(0, TRANSIT_ONLY_OPTIONS) : options.slice(0, 1);
  const labels = labelAlternatives(offered.map((option) => ({
    transfers: option.transfers,
    walkSeconds: option.legs.filter((leg) => leg.mode === 'WALK').reduce((total, leg) => total + leg.durationSeconds, 0),
  })));
  return offered.map((option, index) => ({ ...option, label: labels.at(index) ?? 'ALTERNATIVE' }));
}

/** Screens every mode and kind of trip the request allows, then details the up to three it picks. */
async function planMixed(
  userId: Types.ObjectId,
  context: PlanContext,
  warnings: PlannerWarning[],
): Promise<RouteOption[]> {
  const { request, user, now, google } = context;
  const canDrive = request.modes.includes('DRIVE');
  const canTransit = request.modes.includes('TRANSIT');
  const canBicycle = request.modes.includes('BICYCLE');
  const savedSpots: ParkingSpot[] = canDrive ? await getParkingSpots(userId) : [];
  const spots = canDrive && canTransit
    ? selectCandidates(request.origin, request.destination, savedSpots as CandidateSpot[])
    : [];

  if (canDrive && savedSpots.length === 0) warnings.push('NO_PARKING_SPOTS');
  if (canDrive && user.lastGasPrice === null) warnings.push('GAS_PRICE_MISSING');
  if (canDrive && user.vehicle === null) warnings.push('VEHICLE_MISSING');

  // Bike + Transit starts from the plain transit route: its stops are the bike's transfer points, it stands in for
  // the direct transit matrix element, and the transit option's detailed step reuses it
  const plain = canBicycle && canTransit
    ? await google.routes(request.origin, request.destination, 'TRANSIT', transitScreenTime(request, now))
    : null;
  let knownTransit: MatrixElement | null | undefined;
  if (plain !== null) {
    const best = usableRoutes('transit (screening)', plain, context, request.arriveBy)[0];
    knownTransit = best === undefined ? null : { ...plainSegment(best, null, null), durationSeconds: best.durationSeconds };
  }
  const [mainCandidates, bicycleCandidates] = await Promise.all([
    screenCandidates(spots, canDrive, canTransit, context, knownTransit),
    screenBicycleCandidates(canBicycle, canTransit, plain ?? [], context),
  ]);
  const candidates = [...mainCandidates, ...bicycleCandidates];

  const feasible = filterChains(candidates, now, user.timezone ?? 'UTC');
  const initialPicks = pickThree(feasible);
  context.baselineDriveCostCents = candidates.find((candidate) => candidate.kind === 'DRIVE')?.costBreakdown.fuelCents ?? null;
  const initialDetails = await Promise.all(initialPicks.map((candidate) => getDetailedCandidate(candidate, candidate.label, context)));

  const selected: DetailedCandidate[] = [];
  const lateFallbacks: DetailedCandidate[] = [];
  const attempted = new Set(initialPicks.map((candidate) => candidate.spotId));

  for (const [index, picked] of initialPicks.entries()) {
    const detail = initialDetails.at(index);
    if (detail !== null && detail !== undefined && detail.option.lateByMinutes === 0) {
      selected.push(detail);
      continue;
    }
    if (detail !== null && detail !== undefined) lateFallbacks.push(detail);

    for (const replacement of replacementsFor(feasible, attempted, picked.label)) {
      attempted.add(replacement.spotId);
      const replacementDetail = await getDetailedCandidate(replacement, picked.label, context);
      if (replacementDetail === null) continue;
      if (replacementDetail.option.lateByMinutes === 0) {
        selected.push(replacementDetail);
        break;
      }
      lateFallbacks.push(replacementDetail);
    }
  }

  if (selected.length === 0 && lateFallbacks.length > 0) {
    lateFallbacks.sort((a, b) => Date.parse(a.option.arriveAt) - Date.parse(b.option.arriveAt));
    const earliest = lateFallbacks[0];
    if (earliest !== undefined) selected.push({ ...earliest, option: { ...earliest.option, label: 'FASTEST' } });
  }
  return selected.map(({ option }) => option);
}

// one line per plan with its Google usage, to check against the cost estimate in plan-quota.service.ts
function logUsage(context: PlanContext, options: number): void {
  const { google } = context;
  console.info(
    `Planner usage: modes ${[...context.request.modes].sort().join('+')}, ${google.matrixCalls} Route Matrix calls ` +
    `(${google.matrixElements} elements), ${google.detailCalls} route-detail calls (${google.detailReuses} reused), ` +
    `${options} options`,
  );
}

export async function planTrip(userId: Types.ObjectId, user: User, request: PlanRequest): Promise<PlanResponse> {
  const warnings: PlannerWarning[] = [];
  const context: PlanContext = {
    request,
    user,
    now: new Date(),
    costVsTime: request.costVsTime ?? user.costVsTime ?? DEFAULT_COST_VS_TIME,
    maxWalkSeconds: maxWalkSeconds(request, user),
    google: new PlanGoogle(),
    baselineDriveCostCents: null,
    bicycleTooFar: false,
  };
  const only = request.modes.length === 1 ? request.modes[0] : undefined;
  const options = only === 'TRANSIT'
    ? await planTransitOnly(context)
    : await planMixed(userId, context, warnings);
  if (only === 'BICYCLE' && options.length === 0 && context.bicycleTooFar) warnings.push('BICYCLE_TOO_FAR');
  logUsage(context, options.length);
  return { options, warnings };
}
