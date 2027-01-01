// Runs in GitHub Actions after the feed couldn't be read: passes if it was read recently, fails
// (and GitHub sends its email) if it has been unreadable for about three days.
import { lastRead, tooLong } from "./outage.mjs";

const { GITHUB_API_URL: api, GITHUB_REPOSITORY: repo, GITHUB_TOKEN: token } = process.env;
async function get(path) {
  const res = await fetch(`${api}/repos/${repo}/actions/${path}`, {
    headers: { Authorization: `Bearer ${token}`, Accept: "application/vnd.github+json" },
    signal: AbortSignal.timeout(30_000),
  });
  if (!res.ok) throw new Error(`HTTP ${res.status} from GitHub's ${path}`);
  return res.json();
}

const { workflow_runs: runs } = await get("workflows/catalog.yml/runs?branch=main&status=completed&per_page=15");
const jobs = (await Promise.all(runs.map((r) => get(`runs/${r.id}/jobs`)))).flatMap((r) => r.jobs);
const last = lastRead(jobs);
const since = last === null ? "sin lecturas recientes" : `última lectura: ${new Date(last).toISOString()}`;
if (tooLong(last)) {
  console.log(`::error::El RSS de One Pace lleva unos 3 días sin poder leerse (${since}). El catálogo publicado sigue igual.`);
  process.exitCode = 1;
} else {
  console.log(`::warning::Hoy no se pudo leer el RSS de One Pace (${since}). El catálogo sigue igual; se intenta mañana.`);
}
