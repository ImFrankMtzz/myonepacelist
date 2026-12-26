// Keeps MyOnePaceList's catalog up to date from One Pace's official release feed (RSS).
// The feed is the only source read by a program: onepace.net's robots.txt asks bots to stay out of
// /watch and /go/. The feed has no video ids, so an episode released after BASELINE is marked with
// `go: ["sub"|"dub"]` and the app opens One Pace's own /go/ link when the user presses play.
import { createHash } from "node:crypto";

export const SCHEMA = 1;
export const FEED_URL = "https://onepace.net/en/releases/rss.xml";
/** The last catalog with direct ids was built that day; older releases are already in it. */
export const BASELINE = Date.parse("2026-11-27T00:00:00Z");
const LATAM = "es-LatAm";

const ENTITIES = { amp: "&", lt: "<", gt: ">", quot: '"', apos: "'" };
const decode = (s) =>
  s.replace(/&(#x?[0-9a-f]+|\w+);/gi, (m, e) => {
    if (e[0] !== "#") return ENTITIES[e] ?? m;
    const n = e[1].toLowerCase() === "x" ? parseInt(e.slice(2), 16) : parseInt(e.slice(1), 10);
    return n > 0 && n <= 0x10ffff ? String.fromCodePoint(n) : m;
  });

/** Feed text -> releases, in feed order. Batches (whole arcs) have no episode link and get id null. */
export function parseFeed(xml) {
  const items = xml.match(/<item>[\s\S]*?<\/item>/g) ?? [];
  const releases = items.map((item) => {
    const tag = (name) => decode(new RegExp(`<${name}[^>]*>([\\s\\S]*?)</${name}>`).exec(item)?.[1] ?? "").trim();
    const field = (name) => decode(new RegExp(`<dt>${name}</dt>\\s*<dd>([\\s\\S]*?)</dd>`).exec(item)?.[1] ?? "").trim();
    const langs = (name) => field(name).split(",").map((s) => s.trim());
    const categories = [...item.matchAll(/<category[^>]*>([\s\S]*?)<\/category>/g)].map((m) => m[1].trim());
    return {
      id: /\/go\/([a-z0-9.-]+)\?crc32=/.exec(item)?.[1] ?? null,
      title: tag("title"),
      date: Date.parse(tag("pubDate")),
      current: categories.includes("cut/regular") && !categories.includes("outdated"),
      toBeRedone: categories.includes("to-be-redone"),
      chapters: field("Covered manga chapters"),
      animeEpisodes: field("Covered anime episodes"),
      sub: langs("Subtitle tracks").includes(LATAM),
      dub: langs("Audio tracks").includes(LATAM),
    };
  });
  if (releases.length < 100 || !releases.some((r) => r.id && r.current && !Number.isNaN(r.date)))
    throw new Error(`feed layout changed? ${releases.length} items`);
  return releases;
}

/** "loguetown-01.5" + the arc it belongs to -> 1.5 */
function locate(arcs, id) {
  const arc = arcs.filter((a) => id.startsWith(a.slug + "-")).sort((a, b) => b.slug.length - a.slug.length)[0];
  const suffix = arc && id.slice(arc.slug.length + 1);
  return arc && /^\d+(\.\d+)?$/.test(suffix) ? { arc, suffix, part: Number(suffix) } : null;
}

/** Applies releases published since BASELINE to `previous`. Never removes anything. */
export function merge(previous, releases, now = new Date()) {
  const arcs = structuredClone(previous.arcs);
  const skipped = [];
  for (const r of releases) {
    if (!r.id || !r.current || !(r.date >= BASELINE)) continue;
    let ep = arcs.flatMap((a) => a.episodes).find((e) => e.id === r.id);
    if (!ep) {
      const at = locate(arcs, r.id);
      if (!at) { skipped.push(r.id); continue; }
      const { arc, suffix, part } = at;
      ep = {
        id: r.id, arc: arc.slug, part, title: `${arc.title} ${suffix}`, description: "", special: false,
        toBeRedone: false, chapters: "", animeEpisodes: "", durationMin: 0, image: null, sub: null, dub: null, extended: null,
      };
      const next = arc.episodes.findIndex((e) => e.part > part);
      arc.episodes.splice(next < 0 ? arc.episodes.length : next, 0, ep);
      if (arc.unreleased > 0) arc.unreleased--;
    }
    ep.toBeRedone = r.toBeRedone;
    if (r.chapters) ep.chapters = r.chapters;
    if (r.animeEpisodes) ep.animeEpisodes = r.animeEpisodes;
    const go = ["sub", "dub"].filter((l) => r[l] || ep.go?.includes(l));
    if (go.length) ep.go = go;
  }
  const version = createHash("sha256").update(JSON.stringify(arcs)).digest("hex").slice(0, 16);
  if (version === previous.version) return { catalog: previous, skipped };
  return { catalog: { schema: SCHEMA, version, generatedAt: now.toISOString(), source: FEED_URL, arcs }, skipped };
}
