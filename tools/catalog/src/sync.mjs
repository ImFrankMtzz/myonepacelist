// Usage: node src/sync.mjs catalogFile [copy...]
// Reads One Pace's release feed once, updates the catalog and writes it to every file only when it
// changed. Exit code 0 = ok (changed or not), 75 = the feed can't be read right now, 1 = failure.
import { readFile, writeFile } from "node:fs/promises";
import { FEED_URL, merge, parseFeed } from "./feed.mjs";
import { isOutage, UNAVAILABLE } from "./outage.mjs";
import { parseTitles, TITLES_URL } from "./titles.mjs";
import { validate } from "./validate.mjs";

const outs = process.argv.slice(2);
if (!outs.length) throw new Error("usage: node src/sync.mjs catalog.json [copy...]");
const previous = JSON.parse(await readFile(outs[0], "utf8"));

async function read(url) {
  const res = await fetch(url, {
    headers: { "User-Agent": "MyOnePaceList-catalog-sync (+https://github.com/ImFrankMtzz/myonepacelist)" },
    signal: AbortSignal.timeout(60_000),
  });
  if (!res.ok) throw Object.assign(new Error(`HTTP ${res.status} from ${url}`), { status: res.status });
  return res.text();
}

// Without a status it never answered (network error or timeout).
const feed = await read(FEED_URL).catch((e) => {
  if (e.status && !isOutage(e.status)) throw e;
  console.log(`feed unavailable: ${e.message}`);
  process.exit(UNAVAILABLE);
});
const releases = parseFeed(feed);
// Titles are a nicety: without them new episodes are called "Arc NN" until the next run.
const titles = await read(TITLES_URL).then(parseTitles).catch((e) => (console.log(`no English titles: ${e.message}`), new Map()));
const { catalog, skipped } = merge(previous, releases, titles);
validate(catalog, previous);

if (skipped.length) console.log(`skipped (unknown arc): ${skipped.join(", ")}`);
const summary = `${catalog.version} (${catalog.arcs.length} arcs, ${catalog.arcs.reduce((n, a) => n + a.episodes.length, 0)} episodes)`;
if (catalog === previous) {
  console.log(`unchanged ${summary}`);
} else {
  for (const f of outs) await writeFile(f, JSON.stringify(catalog, null, 1) + "\n");
  console.log(`updated -> ${summary}`);
}
