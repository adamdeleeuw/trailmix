import type { Request, Response } from 'express';
import type { AuthLocals } from '../middleware/require-session.middleware';
import type { LiveUpdate } from '../models/live-update.model';
import { liveFeeds } from '../services/live-feeds';
import { liveUpdateFor } from '../services/live-updates.service';
import {
  deletePlannedTrip,
  findLiveTrip,
  findTripsByUserId,
  saveTrip,
  updateTripStatus,
  type TripResult,
} from '../services/trip.service';
import { parseObjectId } from '../validation/common.validation';
import { parseFromLeg, parseNewTrip, parseStatusChange } from '../validation/trip.validation';

const OK = 200;
const CREATED = 201;
const NO_CONTENT = 204;
const BAD_REQUEST = 400;
const NOT_FOUND = 404;
const CONFLICT = 409;

const INVALID_TRIP_ERROR = 'Invalid trip';
const NOT_FOUND_ERROR = 'Trip not found';
const ALREADY_ACTIVE_ERROR = 'Another trip is already active'; // the app matches this to ask "End your current trip?"

/** The status and error a rejected trip write is sent as. */
function rejectionFor(status: Exclude<TripResult['status'], 'SAVED'>): { status: number; error: string } {
  switch (status) {
    case 'INVALID':
      return { status: BAD_REQUEST, error: INVALID_TRIP_ERROR };
    case 'NOT_FOUND':
      return { status: NOT_FOUND, error: NOT_FOUND_ERROR };
    case 'ALREADY_ACTIVE':
      return { status: CONFLICT, error: ALREADY_ACTIVE_ERROR };
    case 'NOT_ALLOWED':
      return { status: CONFLICT, error: "Not allowed in the trip's current status" };
  }
}

/** Sends a saved trip with the given status, or the error for why it wasn't saved. */
function sendResult(res: Response, result: TripResult, successStatus: number): void {
  if (result.status === 'SAVED') {
    res.status(successStatus).json({ trip: result.trip });
    return;
  }
  const { status, error } = rejectionFor(result.status);
  res.status(status).json({ error });
}

/**
 * Returns the signed-in user's trips for History, newest first.
 *
 * @remarks
 * `GET /api/users/me/trips`, requires a session.
 * - `200 { trips }`: each a `TripResponse` (see `toTripResponse`), empty for a new user.
 * - `401 { error }`: no valid session, or the account was deleted.
 * - `500 { error }`: database error.
 */
export async function getMyTrips(_req: Request, res: Response<unknown, AuthLocals>): Promise<void> {
  const trips = await findTripsByUserId(res.locals.auth.user._id);
  res.status(OK).json({ trips });
}

/**
 * Saves a route from Trip Preview as a trip, for Save for later or Start.
 *
 * @remarks
 * `POST /api/users/me/trips`, requires a session. The body is
 * `{ option, status, arriveBy?, actualStart? }` (see `parseNewTrip`).
 * - `201 { trip }`: the saved `TripResponse`, PLANNED or ACTIVE.
 * - `400 { error }`: a field is missing or invalid, or the totals don't add up, and nothing is saved.
 * - `401 { error }`: no valid session, or the account was deleted.
 * - `409 { error }`: an ACTIVE trip was asked for, but the user already has one.
 * - `500 { error }`: database error.
 */
export async function createTrip(req: Request, res: Response<unknown, AuthLocals>): Promise<void> {
  const newTrip = parseNewTrip(req.body);
  if (newTrip === undefined) {
    res.status(BAD_REQUEST).json({ error: INVALID_TRIP_ERROR });
    return;
  }
  sendResult(res, await saveTrip(res.locals.auth.user._id, newTrip), CREATED);
}

/**
 * Starts one of the signed-in user's planned trips, or ends their active one.
 *
 * @remarks
 * `PATCH /api/users/me/trips/:id`, requires a session. The body is
 * `{ status, actualStart?, actualEnd?, cancellationProgress? }` (see `parseStatusChange`). Used by Start in
 * History, and by End and "End trip early?" in Navigation.
 * - `200 { trip }`: the updated `TripResponse`.
 * - `400 { error }`: the status or time is invalid, or the trip would end before it started.
 * - `401 { error }`: no valid session, or the account was deleted.
 * - `404 { error }`: the user has no trip with that ID, including another user's trip.
 * - `409 { error }`: the trip's status can't move to the new one (e.g. it already ended),
 *   or starting it would make a second ACTIVE trip.
 * - `500 { error }`: database error.
 */
export async function changeTripStatus(req: Request, res: Response<unknown, AuthLocals>): Promise<void> {
  const tripId = parseObjectId(req.params.id);
  if (tripId === undefined) {
    res.status(NOT_FOUND).json({ error: NOT_FOUND_ERROR });
    return;
  }
  const change = parseStatusChange(req.body);
  if (change === undefined) {
    res.status(BAD_REQUEST).json({ error: 'Invalid status change' });
    return;
  }
  sendResult(res, await updateTripStatus(res.locals.auth.user._id, tripId, change), OK);
}

/**
 * Deletes one of the signed-in user's planned trips, from History.
 *
 * @remarks
 * `DELETE /api/users/me/trips/:id`, requires a session. Only PLANNED trips can be
 * deleted, so finished trips stay in History and its totals.
 * - `204`: deleted.
 * - `401 { error }`: no valid session.
 * - `404 { error }`: the user has no trip with that ID, including another user's trip.
 * - `409 { error }`: the trip isn't PLANNED, and nothing changes.
 * - `500 { error }`: database error.
 */
export async function removeTrip(req: Request, res: Response<unknown, AuthLocals>): Promise<void> {
  const tripId = parseObjectId(req.params.id);
  const result = tripId === undefined ? 'NOT_FOUND' : await deletePlannedTrip(res.locals.auth.user._id, tripId);
  if (result === 'DELETED') {
    res.status(NO_CONTENT).end();
    return;
  }
  const { status, error } = rejectionFor(result);
  res.status(status).json({ error });
}

/** How often an open live stream checks for a new update. Answered from the poller's memory, so it costs no TransLink request. */
export const STREAM_CHECK_MS = 5_000;
/** Every this many checks (20 s) the stream sends a heartbeat comment, so proxies keep it open, and checks the trip is still active. */
export const STREAM_HEARTBEAT_CHECKS = 4;

/**
 * Pushes TransLink's live times and alerts for the signed-in user's active trip to Navigation (#87), as Server-Sent
 * Events.
 *
 * @remarks
 * `GET /api/users/me/trips/:id/live/stream?fromLeg=N`, requires a session. `fromLeg` is the leg the rider is on
 * (default 0); legs before it are done, and once no transit leg is left only alerts are polled. The app opens it once
 * per leg and keeps it open. Errors before the stream starts are ordinary JSON responses:
 * - `200 text/event-stream`: a `data: <LiveUpdate>` event at once (see `models/live-update.model.ts`), then another
 *   only when something but `updatedAt` changes (checked every {@link STREAM_CHECK_MS}), and a `: ping` comment every 20 s. The
 *   stream ends when the trip stops being active. When TransLink can't be used (no key, the daily cap, a refusal, an
 *   error, stale or undecodable data) the update is `live: false` with the scheduled times.
 * - `400 { error }`: `fromLeg` isn't a leg of the trip.
 * - `401 { error }`: no valid session, or the account was deleted.
 * - `404 { error }`: the user has no trip with that ID, including another user's trip.
 * - `409 { error }`: the trip isn't ACTIVE.
 * - `500 { error }`: database error.
 */
export async function streamLiveUpdates(req: Request, res: Response<unknown, AuthLocals>): Promise<void> {
  const userId = res.locals.auth.user._id;
  const tripId = parseObjectId(req.params.id);
  if (tripId === undefined) {
    res.status(NOT_FOUND).json({ error: NOT_FOUND_ERROR });
    return;
  }
  const trip = await findLiveTrip(userId, tripId);
  if (trip.status === 'NOT_FOUND') {
    res.status(NOT_FOUND).json({ error: NOT_FOUND_ERROR });
    return;
  }
  if (trip.status === 'NOT_ACTIVE') {
    res.status(CONFLICT).json({ error: 'Trip is not active' });
    return;
  }
  const fromLeg = parseFromLeg(req.query.fromLeg, trip.legs.length);
  if (fromLeg === undefined) {
    res.status(BAD_REQUEST).json({ error: 'Invalid fromLeg' });
    return;
  }

  const id = tripId.toHexString();
  // what the rider would see: updatedAt moves on every TransLink poll, and the app doesn't show it
  const seen = (update: LiveUpdate) => JSON.stringify({ ...update, updatedAt: null });
  // the first update comes before the headers, so a failure here is still an ordinary 500
  const first = await liveUpdateFor(id, trip.legs, fromLeg);
  let last = seen(first);
  res.status(OK).set({ 'Content-Type': 'text/event-stream', 'Cache-Control': 'no-cache', Connection: 'keep-alive' });
  res.write(`data: ${JSON.stringify(first)}\n\n`);

  let closed = false;
  let timer: unknown = null;
  let checks = 0;
  res.on('close', () => {
    closed = true;
    if (timer !== null) liveFeeds.clearTimer(timer);
    timer = null;
  });

  const check = async (): Promise<void> => {
    timer = null;
    checks += 1;
    try {
      if (checks % STREAM_HEARTBEAT_CHECKS === 0) {
        if ((await findLiveTrip(userId, tripId)).status !== 'ACTIVE') {
          res.end(); // the trip ended elsewhere; the app's reconnect gets 404 or 409 and stops
          return;
        }
        if (!closed) res.write(': ping\n\n');
      }
      const update = await liveUpdateFor(id, trip.legs, fromLeg);
      if (!closed && seen(update) !== last) {
        last = seen(update);
        res.write(`data: ${JSON.stringify(update)}\n\n`);
      }
    } catch (error) {
      console.error('Live update stream failed:', error instanceof Error ? error.name : 'unknown'); // never the message
      res.end(); // the app reconnects
      return;
    }
    if (!closed) timer = liveFeeds.setTimer(check, STREAM_CHECK_MS);
  };
  if (!closed) timer = liveFeeds.setTimer(check, STREAM_CHECK_MS);
}
