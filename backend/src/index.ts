import { createApp } from './app';
import { connectDatabase, disconnectDatabase } from './config/db';
import { assertEnv, env } from './config/env';
import { loadDataKey } from './services/field-crypto';

const FAILURE_CODE = 1;

async function main(): Promise<void> {
  assertEnv(); // fail fast if config is missing
  await loadDataKey(); // before any request, so user data is never read or written without it
  await connectDatabase(env.mongodbUri);

  const server = createApp().listen(env.port, () => {
    console.log(`Server listening on port ${env.port}`);
    if (env.rateLimitsDisabled) console.warn('RATE_LIMITS_DISABLED: per-address and per-user request limits are off');
  });

  // once the server and database are closed nothing keeps the event loop alive, so node exits on its own
  for (const signal of ['SIGINT', 'SIGTERM'] as const) {
    process.on(signal, () => {
      server.close(() => {
        disconnectDatabase().catch((err: unknown) => {
          console.error(err);
          process.exitCode = FAILURE_CODE;
        });
      });
      server.closeAllConnections(); // close() waits for open connections, and a live-update stream never finishes on its own
    });
  }
}

main().catch(async (err: unknown) => {
  console.error(err);
  process.exitCode = FAILURE_CODE;
  await disconnectDatabase(); // startup may have failed after connecting, which would keep node alive
});
