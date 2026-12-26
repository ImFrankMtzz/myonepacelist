// Official English episode titles, from One Pace's public subtitles repository
// (its README allows reuse and asks for credit: see README.md and the app's "About").
export const TITLES_URL = "https://raw.githubusercontent.com/one-pace/one-pace-public-subtitles/main/main/title.properties";

const SLUGS = {
  romancedawn: "romance-dawn", orangetown: "orange-town", syrupvillage: "syrup-village", gaimon: "gaimon", baratie: "baratie",
  arlongpark: "arlong-park", loguetown: "loguetown", reversemountain: "reverse-mountain", whiskypeak: "whisky-peak",
  littlegarden: "little-garden", drumisland: "drum-island", alabasta: "alabasta", jaya: "jaya", skypiea: "skypiea",
  dbf: "long-ring-long-land", waterseven: "water-seven", enieslobby: "enies-lobby", postenieslobby: "post-enies-lobby",
  thrillerbark: "thriller-bark", sabaody: "sabaody-archipelago", amazonlily: "amazon-lily", impeldown: "impel-down",
  marineford: "marineford", postwar: "post-war", rts: "return-to-sabaody", fmi: "fishman-island", punkhazard: "punk-hazard",
  dressrosa: "dressrosa", zou: "zou", wci: "whole-cake-island", reverie: "reverie", wano: "wano", egghead: "egghead", elbaph: "elbaph",
};

/** title.properties -> Map("whole-cake-island-01" -> "…"). Unknown keys and empty titles are left out. */
export function parseTitles(text) {
  const out = new Map();
  for (const m of text.matchAll(/^([a-z0-9]+)_(\d+(?:\.\d+)?)\.eptitle=(.*)$/gm)) {
    const title = m[3].replace(/\\u([0-9a-f]{4})/gi, (_, h) => String.fromCharCode(parseInt(h, 16))).replace(/\\(.)/g, "$1").trim();
    if (SLUGS[m[1]] && title) out.set(`${SLUGS[m[1]]}-${m[2]}`, title);
  }
  return out;
}
