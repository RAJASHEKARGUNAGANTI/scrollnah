import { site, siteUrl } from "@/lib/site";

// /llms.txt: a plain-text summary of ScrollNah for AI tools (the llmstxt.org format: a title, a one-line
// summary, facts, then links). Built once at deploy time, with the site's own address.
export const dynamic = "force-static";

export function GET() {
  const url = (path: string) => new URL(path, siteUrl()).toString();
  const text = `# ScrollNah

> ${site.summary}

ScrollNah is made by an independent developer (Raj). It is free, with no ads, no account and no paid version.
The app has no internet permission, so usage data never leaves the phone.

## Key facts
- Platform: Android 8 and newer. No iPhone version yet.
- Size: under 2 MB.
- Daily time limits for any app (5 minutes to 3 hours), weekend limits, open limits and shared budgets.
- Three strictness levels: Chill (a gentle nudge), Firm (a Pause screen with one slow breath before reopening), Beast (locked until midnight).
- Break reminders after a long stretch on one app, as a notification or a mascot bubble.
- Mascots: Blobby, an orange blob whose mood follows today's screen time, or Bloomy, a plant that grows a flower for every 7 good days.
- Optional, off-by-default Reels & Shorts counter (Instagram Reels, YouTube Shorts, Facebook Reels, Snapchat Spotlight and LinkedIn's video feed) using Android's Accessibility service; it saves only minutes and a count.
- Focus mode with a full-screen timer, bedtime and work hours, streaks, a weekly report and home-screen widgets.
- Backups to a file the user picks, optionally saved every day (for example into a Google Drive folder), plus Android's own Google backup.
- Uses Android's Usage access to measure time in apps. It can't read messages, photos or screen content.

## Links
- [Google Play](${site.playStore}): install ScrollNah
- [Website](${url("/")}): features, FAQ and the newsletter
- [Feedback](${url("/feedback")}): feature requests and bug reports
- [Privacy](${url("/privacy")}): what the app and website keep
- [Source code and APK](${site.github}): GitHub, open source
`;
  return new Response(text, { headers: { "Content-Type": "text/plain; charset=utf-8" } });
}
