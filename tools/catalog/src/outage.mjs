// The feed sometimes can't be read (the site refuses GitHub's connection, or is down). That is not
// a bug here: the published catalog stays as it is and the next daily run tries again. We don't
// retry or work around a refusal. Only a long outage is worth an email.

/** sync.mjs exits with this when the feed couldn't be read; any other failure exits with 1. */
export const UNAVAILABLE = 75;
/** Runs are daily and GitHub starts them hours late: 60 h fails on the third day in a row. */
export const MAX_HOURS = 60;
/** The workflow step that only runs after the feed was read. Keep in step with catalog.yml. */
export const PUBLISH_STEP = "Publicar si cambió";

/** Refused, rate limited or server trouble. A 404 is not here: the feed moved and needs a fix. */
export const isOutage = (status) => status === 403 || status === 429 || status >= 500;

/** When the feed was last read, from the jobs of earlier runs; null if none of them did. */
export function lastRead(jobs) {
  const times = jobs.flatMap((j) => j.steps ?? [])
    .filter((s) => s.name === PUBLISH_STEP && s.conclusion === "success")
    .map((s) => Date.parse(s.completed_at)).filter((t) => !Number.isNaN(t));
  return times.length ? Math.max(...times) : null;
}

export const tooLong = (last, now = Date.now()) => last === null || now - last > MAX_HOURS * 3_600_000;
