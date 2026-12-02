import { LoginTicket, OAuth2Client, type TokenPayload } from 'google-auth-library';

import { UserModel, type User } from '../../src/models/user.model';
import { lookupHash } from '../../src/services/field-crypto';
import { createSession } from '../../src/services/session.service';
import { sealSpot, sealUserFields, storedUsers } from '../../src/services/user.service';

let nextGoogleId = 0;

/**
 * Adds a user straight to the test database, sealed the way the services store it, and signs them in, so tests
 * don't need Google.
 *
 * @param overrides - Fields to set on the user instead of the defaults.
 * @returns The stored user and a valid session token for them.
 */
export async function createSignedInUser(
  overrides: Partial<Omit<User, '_id'>> = {},
): Promise<{ user: User; token: string }> {
  nextGoogleId += 1;
  const doc = new UserModel({
    googleId: `google-${nextGoogleId}`,
    email: `user${nextGoogleId}@example.com`,
    name: `Test User ${nextGoogleId}`,
    ...overrides,
  });
  await doc.validate();
  const now = new Date();
  const user: User = { ...doc.toObject(), createdAt: now, updatedAt: now };
  await storedUsers().insertOne({
    ...sealUserFields(user._id, { ...user }),
    _id: user._id,
    googleId: lookupHash(user.googleId),
    parkingSpots: user.parkingSpots.map((spot) => sealSpot(user._id, spot)),
  });
  const token = await createSession(user._id);
  return { user, token };
}

/** Builds the `Authorization` header value for a session token. */
export function bearer(token: string): string {
  return `Bearer ${token}`;
}

/**
 * The claims of a Google ID token for Ada, the test user who signs in with Google.
 *
 * @param overrides - Claims to set instead of Ada's.
 * @returns The token's claims, as Google would verify them.
 */
export function googleClaims(overrides: Partial<TokenPayload> = {}): TokenPayload {
  return {
    iss: 'https://accounts.google.com',
    aud: 'test-client-id.apps.googleusercontent.com',
    iat: 0,
    exp: 0,
    sub: 'google-sub-123',
    email: 'ada@example.com',
    name: 'Ada Lovelace',
    picture: 'https://example.com/ada.png',
    ...overrides,
  };
}

/**
 * Fakes Google's ID token check, since automated tests can't get a real Google token: every token is accepted
 * with `claims`, or with no claims at all when `claims` is null.
 *
 * @param claims - The claims Google returns for any token.
 * @returns The spy on the token check.
 */
export function acceptGoogleSignIn(claims: TokenPayload | null = googleClaims()): jest.SpyInstance {
  return jest
    .spyOn(OAuth2Client.prototype, 'verifyIdToken')
    .mockImplementation((() => Promise.resolve(new LoginTicket('env', claims ?? undefined))) as never);
}
