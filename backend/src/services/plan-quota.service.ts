import mongoose from 'mongoose';
import { UsageModel } from '../models/usage.model';
import { bcDay, bcMonth, nextBcMidnight, nextBcMonth } from './bc-time';

// All users together. Worst month at the 900-plan cap, every mode on, 8 parking spots and 5 bike transfer points a side
// (3 of them seeded stations), at Google's prices checked 2026-11-29
// (https://developers.google.com/maps/billing-and-pricing/pricing; a matrix bills per element, a route per request):
// - Route Matrix Pro (traffic-aware driving), $10 per 1,000 after 5,000 free a month: 9 elements a plan (8 spots + the
//   direct drive) x 900 = 8,100, so 3,100 billed = $31.00. This was the whole #89 estimate (decision 5).
// - Route Matrix Essentials (transit, bike), $5 per 1,000 after 10,000 free: 25 elements a plan (8 spots' transit,
//   1 + 5 bike rides from the origin, 5 to the destination, 3 + 3 seeded stations' transit) x 900 = 22,500, so 12,500
//   billed = $62.50. Plain-route stops are timed from that route's timetable and add no elements.
// - Compute Routes (the detailed routes): about 6-8 a plan, about 7,200 a month, inside the 10,000 free = $0. If every
//   pick failed and all 3 replacements per label were tried (MAX_REPLACEMENT_TRIES in planner.service.ts), a plan
//   could reach 49, up to about $170 more.
// So about US$94 in a bad month, and at most about US$265. Assumes bicycle routing isn't Google's "two-wheeled
// vehicle" Enterprise tier, which the pricing page doesn't say. The "Planner usage" log line counts real usage.
const DEFAULT_DAILY_CAP = 60;
const DEFAULT_MONTHLY_CAP = 900;
const DUPLICATE_KEY = 11000;
const KEEP_AFTER_PERIOD_MS = 24 * 60 * 60 * 1000; // a day of slack before a finished counter is deleted

// an operator can raise a cap in backend/.env for a grading day, without a code change
function cap(rawValue: string | undefined, fallback: number): number {
  const value = Number(rawValue);
  return Number.isSafeInteger(value) && value > 0 ? value : fallback;
}

// adds one to counter [id] unless it has reached [limit], in one atomic step so concurrent plans can't overshoot
async function take(id: string, limit: number, periodEnd: number): Promise<boolean> {
  const filter = { _id: id, count: { $lt: limit } };
  const update = { $inc: { count: 1 }, $setOnInsert: { expiresAt: new Date(periodEnd + KEEP_AFTER_PERIOD_MS) } };
  try {
    // either adds one to a counter under the limit, or creates the period's counter at 1
    await UsageModel.updateOne(filter, update, { upsert: true });
    return true;
  } catch (error) {
    // the counter exists and is full (so the upsert tried to insert a second one), or two plans created it at once
    if (!(error instanceof mongoose.mongo.MongoServerError) || error.code !== DUPLICATE_KEY) throw error;
    return (await UsageModel.updateOne(filter, { $inc: { count: 1 } })).modifiedCount === 1;
  }
}

/**
 * Counts one plan against the all-users daily and monthly caps, before any Google call is made.
 *
 * @returns `undefined` if the plan may go ahead, or the whole seconds until the cap that refused it resets.
 * @throws If the database operation fails.
 */
export async function reservePlan(): Promise<number | undefined> {
  const now = new Date();
  const dayId = `plans:day:${bcDay(now)}`;
  const dayEnd = nextBcMidnight(now).getTime();
  const monthEnd = nextBcMonth(now).getTime();
  const secondsUntil = (instant: number): number => Math.ceil((instant - now.getTime()) / 1000);

  if (!(await take(dayId, cap(process.env.PLAN_DAILY_CAP, DEFAULT_DAILY_CAP), dayEnd))) return secondsUntil(dayEnd);
  if (await take(`plans:month:${bcMonth(now)}`, cap(process.env.PLAN_MONTHLY_CAP, DEFAULT_MONTHLY_CAP), monthEnd)) {
    return undefined;
  }
  await UsageModel.updateOne({ _id: dayId }, { $inc: { count: -1 } }); // the plan isn't made, so it doesn't count today
  return secondsUntil(monthEnd);
}
