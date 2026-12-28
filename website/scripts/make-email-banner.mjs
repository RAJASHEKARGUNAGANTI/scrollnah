// Turns newsletter/email-banner.html into lib/email-banner.ts (needs Google Chrome and ffmpeg on this Mac).
// Run from the website folder: node scripts/make-email-banner.mjs
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";
import { pathToFileURL } from "node:url";

const dir = mkdtempSync(join(tmpdir(), "email-banner-"));
try {
  const [full, small] = [join(dir, "full.png"), join(dir, "small.png")];
  execFileSync("/Applications/Google Chrome.app/Contents/MacOS/Google Chrome", [
    "--headless=new", "--disable-gpu", "--allow-file-access-from-files", "--hide-scrollbars", `--user-data-dir=${join(dir, "chrome")}`,
    "--force-device-scale-factor=2", "--window-size=600,176", "--virtual-time-budget=3000", `--screenshot=${full}`,
    pathToFileURL(resolve("newsletter/email-banner.html")).href,
  ], { stdio: "ignore" });
  // Flat colours: 48 of them are enough, and it's a quarter of the size.
  execFileSync("ffmpeg", ["-v", "error", "-y", "-i", full, "-vf",
    "split[a][b];[a]palettegen=max_colors=48:stats_mode=single[p];[b][p]paletteuse=dither=none", small]);
  const png = readFileSync(small);
  writeFileSync("lib/email-banner.ts",
    `// Made by scripts/make-email-banner.mjs from newsletter/email-banner.html. Don't edit by hand.\n` +
    `// Kept in the code, so the email carries its own picture: nothing loads from the internet (no tracking).\n` +
    `export const BANNER_PNG_BASE64 =\n  "${png.toString("base64")}";\n`);
  console.log(`lib/email-banner.ts written (picture ${Math.round(png.length / 1024)} KB)`);
} finally {
  rmSync(dir, { recursive: true, force: true });
}
