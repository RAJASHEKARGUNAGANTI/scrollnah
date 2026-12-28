// Makes the pictures inside the emails and puts them into lib/email-pictures.ts: the banner
// (newsletter/email-banner.html) and the footer's icons (the website's own, from components/Icon.tsx).
// Email apps don't show SVG, so they become PNGs. Needs Google Chrome and ffmpeg on this Mac.
// Run from the website folder: node scripts/make-email-pictures.mjs
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";
import { pathToFileURL } from "node:url";

// The footer's icons, each with the colour of its circle (so it also shows when an email app goes dark).
const ICONS = {
  android: "#C6F432", chrome: "#B9A8FF", brave: "#FF6B35", edge: "#7DE2FF",
  firefox: "#FF6B35", globe: "#C6F432", youtube: "#FF6B35", instagram: "#FF9EB5",
};
const SIZE = 28; // as shown in the email; the picture has 3 times as many pixels, for sharp phones
const SCALE = 3;

const dir = mkdtempSync(join(tmpdir(), "email-pictures-"));
const chrome = (page, out, width, height, scale) =>
  execFileSync("/Applications/Google Chrome.app/Contents/MacOS/Google Chrome", [
    "--headless=new", "--disable-gpu", "--allow-file-access-from-files", "--hide-scrollbars", `--user-data-dir=${join(dir, "chrome")}`,
    "--default-background-color=00000000", `--force-device-scale-factor=${scale}`, `--window-size=${width},${height}`,
    "--virtual-time-budget=3000", `--screenshot=${out}`, pathToFileURL(page).href,
  ], { stdio: "ignore" });
const ffmpeg = (...args) => execFileSync("ffmpeg", ["-v", "error", "-y", ...args]);

try {
  const pictures = {};

  // The banner. Flat colours: 48 of them are enough, and it's a quarter of the size.
  chrome(resolve("newsletter/email-banner.html"), join(dir, "banner-full.png"), 600, 176, 2);
  ffmpeg("-i", join(dir, "banner-full.png"), "-vf",
    "split[a][b];[a]palettegen=max_colors=48:stats_mode=single[p];[b][p]paletteuse=dither=none", join(dir, "banner.png"));
  pictures.banner = readFileSync(join(dir, "banner.png"));

  // The icons: all on one sheet, then cut apart.
  const source = readFileSync("components/Icon.tsx", "utf8");
  const drawing = (name) => {
    const found = source.match(new RegExp(`^  ${name}: \\((.+)\\),$`, "m"));
    if (!found) throw new Error(`components/Icon.tsx has no icon called "${name}"`);
    return found[1].replace(/<\/?>/g, "");
  };
  const names = Object.keys(ICONS);
  const sheet = join(dir, "icons.html");
  writeFileSync(sheet, `<!DOCTYPE html><style>*{margin:0}body{display:flex}div{width:${SIZE}px;height:${SIZE}px;border-radius:50%;display:grid;place-items:center}</style>`
    + names.map((name) => `<div style="background:${ICONS[name]}"><svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="#16131F" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">${drawing(name)}</svg></div>`).join(""));
  chrome(sheet, join(dir, "icons.png"), Math.max(500, SIZE * names.length), 200, SCALE);
  names.forEach((name, i) => {
    const px = SIZE * SCALE;
    ffmpeg("-i", join(dir, "icons.png"), "-vf", `crop=${px}:${px}:${i * px}:0`, "-compression_level", "100", "-pred", "mixed", join(dir, `${name}.png`));
    pictures[name] = readFileSync(join(dir, `${name}.png`));
  });

  writeFileSync("lib/email-pictures.ts",
    `// Made by scripts/make-email-pictures.mjs. Don't edit by hand.\n` +
    `// Kept in the code, so the emails carry their own pictures: nothing loads from the internet (no tracking).\n` +
    `export const PICTURES = {\n${Object.entries(pictures).map(([name, png]) => `  ${name}: "${png.toString("base64")}",\n`).join("")}};\n`);
  for (const [name, png] of Object.entries(pictures)) console.log(name.padEnd(10), `${(png.length / 1024).toFixed(1)} KB`);
} finally {
  rmSync(dir, { recursive: true, force: true });
}
