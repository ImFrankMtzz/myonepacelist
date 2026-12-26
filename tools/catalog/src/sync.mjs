// Usage: node src/sync.mjs catalogFile [copy...]
// Reads One Pace's release feed once, updates the catalog and writes it to every file only when it
// changed. Exit code 0 = ok (changed or not), 1 = failure.
import { readFile, writeFile } from "node:fs/promises";
import { FEED_URL, merge, parseFeed } from "./feed.mjs";
import { validate } from "./validate.mjs";

const outs = process.argv.slice(2);
if (!outs.length) throw new Error("usage: node src/sync.mjs catalog.json [copy...]");
const previous = JSON.parse(await readFile(outs[0], "utf8"));

const res = await fetch(FEED_URL, {
  headers: { "User-Agent": "MyOnePaceList-catalog-sync (+https://github.com/ImFrankMtzz/myonepacelist)" },
  signal: AbortSignal.timeout(60_000),
});
if (!res.ok) throw new Error(`HTTP ${res.status} from ${FEED_URL}`);
const { catalog, skipped } = merge(previous, parseFeed(await res.text()));
validate(catalog, previous);

if (skipped.length) console.log(`skipped (unknown arc): ${skipped.join(", ")}`);
const summary = `${catalog.version} (${catalog.arcs.length} arcs, ${catalog.arcs.reduce((n, a) => n + a.episodes.length, 0)} episodes)`;
if (catalog === previous) {
  console.log(`unchanged ${summary}`);
} else {
  for (const f of outs) await writeFile(f, JSON.stringify(catalog, null, 1) + "\n");
  console.log(`updated -> ${summary}`);
}
