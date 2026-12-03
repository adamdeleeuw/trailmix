import type { Transit } from '../models/user.model';

// Default gas and vehicle values are provisional CP2 assumptions: issue #72
// requires regional defaults but provides no numeric source or values. Checked 2026-11-02;
// replace with a verified local source before treating estimated costs as authoritative.
export const DEFAULT_GAS_CENTS_PER_LITRE = 190;
export const DEFAULT_LITRES_PER_100KM = 9;

// Fare values are whole cents from TransLink's Pricing and Fare Zones page,
// checked 2026-11-02: https://www.translink.ca/transit-fares/pricing-and-fare-zones
export const STORED_VALUE_FARES: Readonly<Record<'ADULT' | 'CONCESSION' | 'CONTACTLESS', readonly [number, number, number]>> = {
  ADULT: [285, 420, 540],
  CONCESSION: [230, 340, 460],
  CONTACTLESS: [350, 510, 670],
};

export function singleTransitFareCents(transit: Transit | null, zones: number): number {
  if (transit?.fareType === 'UPASS') return 0;
  if (transit?.fareType === 'CONCESSION_MONTHLY_PASS') return 0;
  if (transit?.fareType === 'ADULT_MONTHLY_PASS' && (transit.monthlyPassZones ?? 0) >= zones) return 0;

  if (transit?.fareType === 'CONCESSION_STORED_VALUE') return fareForZones(STORED_VALUE_FARES.CONCESSION, zones);
  if (transit?.fareType === 'ADULT_STORED_VALUE' || transit?.fareType === 'ADULT_MONTHLY_PASS') {
    return fareForZones(STORED_VALUE_FARES.ADULT, zones);
  }
  return fareForZones(STORED_VALUE_FARES.CONTACTLESS, zones);
}

/** Picks a fare row's 1-, 2- or 3-zone price, where the 3-zone price also covers longer trips. */
function fareForZones(fares: readonly [number, number, number], zones: number): number {
  const [oneZone, twoZones, threeZones] = fares;
  if (zones <= 1) return oneZone;
  return zones >= 3 ? threeZones : twoZones;
}