import { test } from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { merge, parseFeed } from "../src/feed.mjs";
import { parseTitles } from "../src/titles.mjs";
import { validate } from "../src/validate.mjs";

const item = ({ id = "a-02", name = "A &amp; B 02", date = "Sat, 26 Dec 2026 00:00:00 GMT", cats = ["cut/regular"], subs = "en, es-LatAm", audio = "ja" } = {}) => `<item>
  <title>[One Pace][1-2] ${name} [1080p].mkv</title><pubDate>${date}</pubDate>
  ${cats.map((c) => `<category domain="https://onepace.net/releases">${c}</category>`).join("")}
  <description><![CDATA[<dl><dt>Covered manga chapters</dt><dd>609–610</dd><dt>Covered anime episodes</dt><dd>528</dd>
  <dt>Subtitle tracks</dt>
  <dd>${subs}</dd><dt>Audio tracks</dt><dd>${audio}</dd></dl>${id ? `<a href="https://onepace.net/go/${id}?crc32=2730F74C">x</a>` : ""}]]></description></item>`;
const OLD = "Mon, 26 Oct 2026 20:00:00 GMT";
const feed = (...items) => parseFeed(`<rss>${[...items, ...Array(100).fill(item({ id: "a-01", date: OLD }))].join("")}</rss>`);
const ep = (id, part) => ({ id, arc: id.slice(0, id.lastIndexOf("-")), part, title: id, toBeRedone: true, chapters: "", animeEpisodes: "", durationMin: 20, image: null, sub: { 720: "AbCd1234" }, dub: null, extended: null });
const base = () => ({
  schema: 1, version: "old", generatedAt: "2026-11-27T00:05:13.118Z",
  arcs: [{ slug: "a", title: "Arco A", unreleased: 2, episodes: [ep("a-01", 1), ep("a-03", 3)] }, { slug: "a-b", title: "Arco AB", episodes: [ep("a-b-01", 1)] },
    ...Array.from({ length: 10 }, (_, i) => ({ slug: `z${i}`, title: "Z", episodes: [] }))],
});
const find = (c, id) => c.arcs.flatMap((a) => a.episodes).find((e) => e.id === id);

test("reads a release from the feed", () => {
  const [r] = feed(item({ audio: "en, es-LatAm, ja" }));
  assert.deepEqual(r, { id: "a-02", title: "[One Pace][1-2] A & B 02 [1080p].mkv", date: Date.parse("2026-12-26"), current: true, toBeRedone: false, chapters: "609–610", animeEpisodes: "528", sub: true, dub: true, subEn: true, dubEn: true });
});

test("adds a new episode in order, playable through One Pace's link", () => {
  const { catalog } = merge(base(), feed(item()));
  assert.deepEqual(catalog.arcs[0].episodes.map((e) => e.id), ["a-01", "a-02", "a-03"]);
  assert.equal(find(catalog, "a-02").title, "Arco A 02");
  assert.deepEqual(find(catalog, "a-02").go, ["sub"]);
  assert.equal(catalog.arcs[0].unreleased, 1);
  assert.ok(validate(catalog, base()));
});

test("a redone episode uses the new link but keeps the old id for older apps", () => {
  const e = find(merge(base(), feed(item({ id: "a-03" }))).catalog, "a-03");
  assert.deepEqual([e.go, e.sub, e.toBeRedone], [["sub"], { 720: "AbCd1234" }, false]);
});

test("picks the longest arc, decimals included, and reports unknown arcs", () => {
  const { catalog, skipped } = merge(base(), feed(item({ id: "a-b-01.5" }), item({ id: "nuevo-arco-01" })));
  assert.equal(find(catalog, "a-b-01.5").part, 1.5);
  assert.deepEqual(skipped, ["nuevo-arco-01"]); // its title doesn't match its link
});

test("ignores batches, outdated, other cuts and old releases", () => {
  const { catalog } = merge(base(), feed(item({ id: null }), item({ cats: ["cut/regular", "outdated"] }), item({ cats: ["cut/extended"] }), item({ date: OLD })));
  assert.equal(find(catalog, "a-02"), undefined);
});

test("an episode without Latin Spanish is listed but not playable", () => {
  assert.equal(find(merge(base(), feed(item({ subs: "en, fr" }))).catalog, "a-02").go, undefined);
});

test("creates an arc the catalog doesn't have yet", () => {
  const { catalog } = merge(base(), feed(item({ id: "elbaph-01", name: "Elbaph 01" }), item({ id: "elbaph-02", name: "Elbaph 02" })), new Map([["elbaph-01", "Settling the Score"]]));
  const arc = catalog.arcs.at(-1);
  assert.deepEqual([arc.slug, arc.title, arc.episodes.map((e) => e.id)], ["elbaph", "Elbaph", ["elbaph-01", "elbaph-02"]]);
  assert.deepEqual(arc.episodes[0].en, { title: "Settling the Score", go: ["sub"] });
  assert.ok(validate(catalog, base()));
});

test("English comes from every release, old ones included, and is never lost", () => {
  const old = feed(item({ id: "a-01", date: OLD, subs: "en", audio: "en, ja" }));
  const { catalog } = merge(base(), old, new Map([["a-01", "First"]]));
  assert.deepEqual(find(catalog, "a-01").en, { title: "First", go: ["sub", "dub"] });
  assert.equal(find(catalog, "a-01").go, undefined);
  assert.deepEqual(find(merge(catalog, feed()).catalog, "a-01").en, { title: "First", go: ["sub", "dub"] });
  assert.equal(find(catalog, "a-03").en.title, "Arco A 03");
});

test("reads the official English titles", () => {
  const t = parseTitles("# x\nwci_01.eptitle=Sweet \\u2013 Home\nloguetown_01.5.eptitle=Daddy the Father\ndbf_01.eptitle=\nnope_01.eptitle=X\n");
  assert.deepEqual([...t], [["whole-cake-island-01", "Sweet – Home"], ["loguetown-01.5", "Daddy the Father"]]);
});

test("running twice changes nothing", () => {
  const releases = feed(item());
  const first = merge(base(), releases).catalog;
  assert.equal(merge(first, releases).catalog, first);
});

test("fails loudly when the feed layout changes", () => {
  assert.throws(() => parseFeed("<rss></rss>"), /layout changed/);
});

test("validate rejects values that would change the app's URLs, and lost episodes", () => {
  const bad = [
    (c) => (c.arcs[0].episodes[0].sub[720] = "../../user/x"),
    (c) => (c.arcs[0].episodes[0].sub["4k"] = "AbCd1234"),
    (c) => (c.arcs[0].episodes[0].extended = { sub: { 720: "a/b" }, dub: null }),
    (c) => (c.arcs[0].image = "//evil.example/x.jpg"),
    (c) => (c.arcs[0].slug = "../x"),
    (c) => (c.arcs[0].episodes[0].id = "Bad Id"),
    (c) => (c.arcs[0].episodes[1].id = "a-01"),
    (c) => (c.arcs[0].episodes[0].go = ["../x"]),
    (c) => (c.arcs[0].episodes[0].en = { title: "ok", go: ["../x"] }),
    (c) => (c.arcs[0].episodes[0].en = { title: "", go: [] }),
    (c) => c.arcs[0].episodes.pop(),
  ];
  assert.ok(validate(base(), base()));
  for (const mutate of bad) {
    const c = base();
    mutate(c);
    assert.throws(() => validate(c, base()), /suspicious|bad|unexpected|dropped/);
  }
});

test("the published catalog passes validation", async () => {
  assert.ok(validate(JSON.parse(await readFile(new URL("../../../catalog.json", import.meta.url), "utf8"))));
});
