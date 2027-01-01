import { test } from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { isOutage, lastRead, PUBLISH_STEP, tooLong, UNAVAILABLE } from "../src/outage.mjs";

const job = (conclusion, completed_at) => ({ steps: [{ name: "Actualizar catálogo", conclusion: "success", completed_at }, { name: PUBLISH_STEP, conclusion, completed_at }] });

test("a refusal or server trouble is an outage; a moved feed is not", () => {
  for (const s of [403, 429, 500, 503]) assert.equal(isOutage(s), true, String(s));
  for (const s of [400, 404, 410]) assert.equal(isOutage(s), false, String(s));
});

test("only runs that got past the feed count as a read", () => {
  const read = "2026-12-31T15:31:05Z";
  assert.equal(lastRead([job("skipped", "2027-01-01T15:56:05Z"), job("success", read), job("success", "2026-12-30T15:22:03Z")]), Date.parse(read));
  assert.equal(lastRead([job("skipped", read), { steps: [] }, {}]), null);
});

test("two bad days are quiet, the third one fails", () => {
  const last = Date.parse("2026-12-31T15:31:05Z");
  assert.equal(tooLong(last, Date.parse("2027-01-01T15:56:05Z")), false);
  assert.equal(tooLong(last, Date.parse("2027-01-02T18:00:00Z")), false);
  assert.equal(tooLong(last, Date.parse("2027-01-03T14:40:00Z")), true);
  assert.equal(tooLong(null), true);
});

test("the workflow uses the same step name and exit code", async () => {
  const yml = await readFile(new URL("../../../.github/workflows/catalog.yml", import.meta.url), "utf8");
  assert.ok(yml.includes(`- name: ${PUBLISH_STEP}\n`) || yml.includes(`- name: ${PUBLISH_STEP}\r\n`));
  assert.ok(yml.includes(`-eq ${UNAVAILABLE} `));
});
