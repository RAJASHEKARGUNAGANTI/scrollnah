# HANDOFF: how to pick ScrollNah up in a new Claude session or account

Last updated: **2026-12-31**. Keep this file current: update it at the end of every task (see the last section).

This repo is **public on GitHub**. Nothing secret goes in this file: no passwords, keys, tokens, email addresses or phone serial numbers.

## 1. Start here

Read in this order:
1. **`CLAUDE.md`**: loaded automatically. Product spec, design system, architecture and the developer's rules.
2. **This file**: where things stand today, pending tasks, decisions made in chat, standing rules, environment tips and what lives only on this Mac.
3. **`CLAUDE_UPDATES.md`**: the full history and test notes, newest first. "Version 2.6.3" at the top is the latest release; new work goes in a "Next" section above it.

All the 2.6.3 work is merged into `main` (2026-12-13). New work starts on a `feature/` branch from `main`.

Ways the developer may start a new session:
- "Read HANDOFF.md and tell me what's pending."
- "Continue with <task> from HANDOFF.md."

## 2. Where things stand (2027-01-01)

**App versions**
- **GitHub:** **2.6.5 (code 34), released 2026-12-17**, tag `v2.6.5`, APK on GitHub Releases (2.6.4, code 33, was 2026-12-15).
- **Google Play:** **2.6.3 (code 31) is live since 2026-12-13** (uploaded by the developer and approved the same day, like 2.6.2; the listing showed 7 five-star reviews). The Accessibility declaration form has no description box and its questions didn't change, so it wasn't resubmitted; the old demo video was kept (if Google asks for a new one, record the 2.6.3 disclosure and a Facebook or Snapchat video being counted). Data safety unchanged.
- **Google Play:** **2.6.5 (code 34) is live** (seen 2026-12-21; the developer uploaded it). The website says "On Google Play and GitHub now" (`newVersionOnPlay = true`).
- **Next Play upload:** 2.6.6 (see below).
- **2.6.5 has:** the second app-time fix (YouTube showed 50 min instead of 3 on the Nothing Phone on 16 Dec), the safety net against Android's own totals (both ways), the website-time cap, the hidden Count check, Settings search, and the idea printer on the Pause screen with ideas that open apps (see CLAUDE_UPDATES.md "2.6.5").
- **2.6.6 (code 35) is built and ready for Play (2027-01-01), on `release/2.6.6` (pushed, NOT merged into `main`, no tag, no GitHub release yet).** It has: LinkedIn feed videos counted, "Show an idea first" (off by default), the step-by-step Pause screen with "My plan" (Classic stays the default), and the reel count that can be dragged anywhere or swiped away until next time. The developer uploads `release/ScrollNah-2.6.6-play.aab` (on the Mac only) with "What's new in 2.6.6" from `store/listing.md`; no new permissions, so no form changes. Still needs the developer's OK: merge into `main` (this also puts the website's "New in 2.6.6" live, saying Play gets it after review), tag `v2.6.6`, the GitHub release, then `newVersionOnPlay = true` once Play shows it.
- **Next version after that:** 2.6.7, code **36** or higher. Stay on 2.6.x for both stores until the developer says otherwise.
- **Still to check:** the usage-records check on the iQOO and the Redmi (read only, when plugged in), and the idea printer, the lime idea page, the step-by-step Pause screen and the movable count on a real phone.
- **Browser extension:** **live on the Chrome Web Store** (since 2026-12-16; 15 installs in its first days), **Firefox Add-ons** (public, seen 2026-12-21: https://addons.mozilla.org/firefox/addon/scrollnah-scroll-less/). **and Microsoft Edge Add-ons** (live 2026-12-21: https://microsoftedge.microsoft.com/addons/detail/scrollnah-scroll-less/gbgihodclekblojpbedfgkjipafgobom). All three store links are in `website/lib/site.ts`; the website shows an "Add to" button for each. `feature/firefox-live` (merged 2026-12-21) added the Firefox button ("Coming soon to Edge" stays), the extension in `llms.txt` and the README; `feature/website-extension` adds the rest: an FAQ "Is there a version for my computer?", the extension as its own app in the search-engine data (`SoftwareApplication`, built from the live store links), "For your browser" in the header and footer, an "Also for your browser" pill with the browser icons at the top, and takes "ScrollNah for your browser" off the "What's next" vote list (votes saved for it are ignored). The header now switches to its menu below 1140 px (five links). Browser icons (Chrome, Firefox, Edge, Brave; our own 2px line drawings in `components/Icon.tsx`, not the official logos) sit on the store buttons ("Add to Chrome or Brave", "Add to Firefox"), the "Coming soon to Edge" badge and the hero pill; they follow `browserStores` in `page.tsx`. Chrome shows "Proceed with caution" to users with Enhanced Safe Browsing until the developer account is a few months old (Google's rule for new developers; nothing to fix). The store page's "users" lags installs by days, and Brave installs may not count as users.
- **Google search (2026-12-24):** the home page is indexed and shows up for "scrollnah"; `/feedback` and `/privacy` aren't indexed yet (nothing blocks them, low priority). Google shows the site's name as "Vercel": the site has asked for "ScrollNah" since 2026-12-11 (`WebSite` structured data, `og:site_name`), and since 2026-12-28 also gives its own address as Google's backup name (next: the developer presses Request indexing in Search Console). It can take days to weeks after a recrawl; only an own domain removes "vercel" for good.
- **Emails (live since 2026-12-28):** the website's four emails (newsletter confirm, vote link, feedback to the developer, newsletter issues) have ScrollNah's look (`website/lib/email.ts`): a banner with the logo and both mascots carried inside the email (nothing loads from the internet), a card, a lime button, and a plain-text version. Every email ends with the same footer: Android app, the three extension stores, website, YouTube, Instagram and "made by @meandmytheta" (links from `website/lib/site.ts`, icons made from the website's own by `website/scripts/make-email-pictures.mjs`). They landed in spam because a free Gmail sends automatic emails with `vercel.app` links; code can't fully fix that. The lasting fix is an own domain with a mail service: the code is ready for it (`SMTP_URL` + `MAIL_FROM`, steps in `website/README.md`, "Keeping emails out of spam"). **Next newsletter:** `newsletter/issues/2027-01-new-year.md` (written 2026-12-28, not sent; 1 confirmed subscriber then). Send it with the steps in `website/README.md`, only with the developer's OK. Still to do: a spam check with a different email address (sign up on the live website); the tests so far went from the developer's Gmail to itself. The office Wi-Fi blocks mail and database ports: use the phone's hotspot for test emails and the newsletter script.
- **The developer's phones:** an iQOO with a GitHub build (it had the keep-running test APK), and a Nothing Phone 2a with the Play version (used for the Facebook, Snapchat and LinkedIn tests).

**Branches**

| Branch | State |
|---|---|
| `main` (pushed) | **2.6.5** (tag `v2.6.5`) + the website's 2.6.5 update. |
| `release/2.6.6` (pushed) | 2.6.6, ready for Play, not merged yet. Holds `feature/linkedin-feed-videos`, `feature/do-this-instead` and `feature/move-reel-badge` (can be deleted once it's merged; ask first). |
| `release/2.6.5` (pushed) | The 2.6.5 release, merged into `main`. Kept for fixes (a fix = `release/2.6.6` from `v2.6.5`). |
| Merged into 2.6.5, can be deleted | `feature/usage-stuck-screen` and `feature/settings-search` (below). **Ask before deleting.** |
| `feature/usage-stuck-screen` (merged) | App time fix 2 for 2.6.5 (`UsageSessions`: a "stopped" after another app came to the front closes the screen; only a real "screen on" restarts open apps; recount once more) + the safety net against Android's own totals, both ways (`UsageSafetyNet`) + the website-time cap + the hidden Count check page; **and `feature/settings-search`** (cut from it): search in Settings (`data/SettingsSearch.kt`) + the Pause screen's idea machine, now an "idea printer" whose ticket you tear off (`ui/screens/IdeaMachine.kt`, `data/IdeaSpin.kt`, DB 10; tearing the ticket = "I'll do it", which opens the idea's app, e.g. Phone for "Call someone" or the user's Duolingo, else the home screen: `data/IdeaApps.kt`, `ui/screens/InsteadApps.kt`), released as 2.6.5 on 2026-12-17. Tested on the Nothing Phone's real records and the emulator. |
| `release/2.6.4` (pushed) | The 2.6.4 release (the Android 17 app-time fix, the "My streak" card, the Drive note in Auto-save, the streak kept after a reinstall), merged into `main`. Kept for fixes (a fix = `release/2.6.5` from `v2.6.4`). |
| `release/2.6.3` (pushed) | The 2.6.3 release, merged into `main`. |
| Merged into 2.6.3, can be deleted | `feature/keep-running` (Autostart step, `KeepAliveJob`, the bell, names in notes, typed focus length), `feature/reel-count-apps` ("Counts toward it"), `feature/auto-backup` (Google backup rules, Auto-save), `feature/more-reel-apps` (Facebook, Facebook Lite, Snapchat, LinkedIn; idle check). **Ask before deleting.** |
| `feature/handoff` | This file and `tools/adb-ui.sh`; merged into `main` 2026-12-11. |
| Merged into 2.6.4, can be deleted | `feature/usage-stopped-events` (the app-time fix: `data/UsageSessions.kt`, the one-time recount) `feature/streak-card` (the "My streak" card) and `feature/drive-and-streak-gap`. |
| `feature/browser-extension` (pushed) | The browser extension, ready for the stores: **merged into `main` on 2026-12-15** (privacy page `/privacy#extension` and the "coming soon" browser section are live). Keep it for store fixes until all three stores have approved. |
| `feature/phone-sync` (pushed) | The extension branch as it was on 2026-11-26, with the app's "Copy limits to computer" button (`data/LimitsExport.kt`). For the phone sync later; not for merging as it is. |
| `feature/notes-2.3.5` (pushed) | Notes for the cancelled 2.3.5. Keep or delete: the developer's call. |
| `release/2.3.5` + tag `v2.3.5` (pushed) | Built, never shipped (superseded by 2.6.2). |
| Merged, can be deleted | `feature/seo`, `feature/home-first-frame`, `feature/play-2.6.2-listing`. **Ask before deleting any branch.** |

**Website:** live at https://scrollnah.vercel.app; Vercel deploys it from `main`. "New in 2.6.3" went live on 2026-12-13; its note says it's on Google Play and GitHub. The search work went live on 2026-12-11 (robots, sitemap, llms.txt, structured data, FAQ). Google Search Console is verified, and the sitemap and an indexing request are submitted. Bing Webmaster Tools was imported from Search Console. On 2026-12-11 the home page was "Discovered – currently not indexed": normal for a new site.

**Social:**
- 2.6.2 Shorts and Reels on @meandmytheta are scheduled for 10–17 Dec at 19:00 IST.
- A LinkedIn cut is made in `channel-intro/youtube/videos/2.6.2/linkedin/` (calm narrator, 35 s), waiting for the developer to listen to it.
- These were made in a separate session of the old account, which a new account can't see. Its files are in `channel-intro/`, and its decisions are in section 5.

## 3. Pending tasks

- **Two ideas in design (2026-12-31), drawings only, nothing built, both for after 2.6.6.** Drawings are on the developer's Mac in `design/review/` (not in the repo).
  - **21-day challenge** (`21-day-challenge/`; the developer first asked for a mode harder than Beast that can't be changed or uninstalled): optional, not a fourth strictness. Beast rules, everything only gets stricter for 21 days, day 1 is a trial, "Emergency exit" = ask, wait 24 h, confirm. Going over a limit doesn't restart it. Optional "Make ScrollNah harder to remove" uses the existing device admin receiver (off by itself at the end); Android always lets the owner turn it off, so never write "can't be uninstalled". Never use Accessibility for that (Play forbids it), and the Play texts now say device admin is for Parent lock only. Reward: a graduation cap / new pot colour. Don't claim "21 days makes a habit".
  - **18+ filter** (`18-plus-filter/`): one switch, no pasting. Tried on the emulator with a throwaway app: a `VpnService` that only calls `addDnsServer("1.1.1.3")` / `"1.0.0.3"` with a dummy address, `allowFamily(AF_INET6)`, `allowBypass()` and **no routes** needs **no internet permission**, passes no traffic and uses no measurable CPU; Cloudflare's test address `nudity.testcategory.com` was blocked, normal sites opened, Google was sent to safe search (YouTube wasn't restricted). Limits: Android's scary VPN question, a key icon, one VPN at a time, blocked pages are blank, posts inside apps still show, Cloudflare sees site names (say so before turning it on, and in the privacy policy). Play needs a VpnService declaration with a short video; "parental control" and "app usage tracking" are listed exceptions, but adult filters aren't mentioned, so ship it in its own update. Backup plan: Android's Private DNS setting (`family.cloudflare-dns.com`), pasted by hand.

- **LinkedIn feed videos not counted (2026-12-31):** fixed on `feature/linkedin-feed-videos` (from `main`, pushed, not merged), for 2.6.6; details at the top of `CLAUDE_UPDATES.md`. The final version is tested on the developer's Nothing Phone with the real LinkedIn (both players). Left: merge, with the developer's OK. `feature/do-this-instead` (green page, step-by-step Pause screen) is also waiting to be merged for 2.6.6.

**A. Waiting on the developer**
1. **Done 2026-12-13: 2.6.3 is live on Google Play** (approved the same day). The website says "On Google Play and GitHub now". Still the developer's (if not done): paste the updated full description from `store/listing.md` (3992/4000) into Play Console > Main store listing.
2. **Optional:** move the iQOO from the GitHub build to the Play version: backup in Settings > Data, uninstall, install from Play, restore, add the widgets again. Claude can do the uninstall, restore and permissions over adb; the developer installs from Play.
3. **Done 2026-12-13:** 2.6.3 released on GitHub, with the keep-running work (tested on the developer's phone), Facebook/Snapchat/LinkedIn counting (tested on the Nothing Phone 2a), "Counts toward it" and the backups. The XDA post and website say 2.6.3.
4. **Things only the developer can do:**
   - Post the XDA thread (`store/xda-post.txt`).
   - Add the website to the YouTube and Instagram bios and to LinkedIn Featured.
   - Check the Play Console "Website" field says https://scrollnah.vercel.app.
   - Maybe paste the newer full description from `store/listing.md` into Play Console. Not known if it's done.
5. **Decide on a domain.** On 2026-12-11, scrollnah.com, .app and .in had no DNS records, but whois was inconclusive. If one is bought:
   - Add it in Vercel; `siteUrl()` follows it automatically.
   - Change the address hard-coded in `docs/index.html`.
   - Add the new address as a property in Search Console and Bing.

**A2. Google Drive backup: built on `feature/auto-backup` (2026-12-13, developer: "yes build the google backup and auto-save").** Options (1) and (2) below are done and tested on the emulator, and shipped in 2.6.3; (3) was not built. Play Data safety was checked for 2.6.3: unchanged ("App doesn't collect or share data"). Original findings: Findings: the app already has `android:allowBackup="true"` with no rules, so Android's own Google backup (Auto Backup, about once a day when idle, charging and on Wi-Fi; restored when the phone is set up from that backup or the app is reinstalled with the same Google account) already includes ScrollNah's data, untested, including device-specific files that shouldn't move to a new phone (watch_gap, inbox, ask sessions, fingerprint flag, debug files), and the privacy policy doesn't mention it. A restore needs the same signing key, so GitHub-build backups don't restore into the Play build. Options proposed: (1) do Android's backup properly (rules file, restore handling, a Settings > Data line, privacy policy + Data safety check), no internet permission; (2) an "auto-save backup file" once a day to a place the user picks, e.g. a Google Drive folder through Android's file picker (the Drive app uploads it; still no internet permission); (3) our own Drive sign-in sync: not recommended (needs the internet permission, Google sign-in library, Google's OAuth review, privacy changes).

**B. Release steps** (how 2.6.3 was done, 2026-12-13; repeat for 2.6.4)
- `release/X.Y.Z` from `main` → bump `versionCode`/`versionName` in `app/build.gradle.kts` → `./gradlew clean testGithubDebugUnitTest testPlayDebugUnitTest assembleGithubRelease bundlePlayRelease` → copy to `release/ScrollNah-X.Y.Z.apk` and `release/ScrollNah-X.Y.Z-play.aab` → check the signing key (`apksigner verify --print-certs`, `AC:58:24...`) → upgrade test on the emulator (old version with demo data, then the new one over it, as a side-by-side copy with a temporary `applicationIdSuffix` never committed) → notes, website "New in", `store/listing.md` "What's new", `store/xda-post.txt` (version, size, SHA-256) → commit, tag `vX.Y.Z`, merge into `main`, push → `gh release create vX.Y.Z release/ScrollNah-X.Y.Z.apk --target <full SHA> --latest`.

**C. Proposed, not started** (the developer hadn't picked yet; the suggested order was guides first)
1. **Guide pages** on the website (`feature/guides`):
   - "How to stop Xiaomi, vivo or Samsung from closing apps" (also the help page for the Autostart step)
   - "How to limit Instagram Reels on Android"
   - "How to set a time limit on YouTube Shorts"
2. **Ready-to-paste texts:** an AlternativeTo listing (as an alternative to Digital Wellbeing, BrainPal, ScreenZen, one sec), an IzzyOnDroid inclusion request (the app is MIT-licensed with APKs on GitHub Releases), a LinkedIn post, and a dev.to or Medium article.
3. **IndexNow**, so Bing hears about each deploy right away.
4. **Product Hunt launch** at 2.6.3.

**A3. 2.6.4 (code 33) is released on GitHub (2026-12-15); the developer uploads the Play AAB (code 33; the first build, code 32, was replaced the same day to add the Drive note and the streak-after-reinstall fix).**

**D. Check around 2026-12-18:** Search Console > URL inspection for https://scrollnah.vercel.app/ should say "URL is on Google". Also check that Bing has it.

**E. Extension launch (developer, 2026-12-13: "make everything ready for extension launch"; he buys the Chrome account):** all three stores at once, no phone sync. Ready on `feature/browser-extension`: merged with `main`, packages `extension/dist/scrollnah-{chrome,firefox,source}-1.0.0.zip` (`node build.mjs --source`, 22 tests pass; the zips are build output, not committed), 5 new store pictures (no. 5 is now bedtime and work hours), listing and reviewer notes without the phone import. Tested 2026-12-13: Chromium (setup, settings, popup, over-limit Reddit -> Pause page, bedtime -> Pause page, time counted 28 of 34 s in a visible window, no page errors) and Firefox (installs like "Load Temporary Add-on", background runs, setup opens by itself, over-limit YouTube -> Pause page; Playwright can't read extension pages in Firefox, so its UI text was checked in Chromium only). Progress 2026-12-15: merged into `main`; **Chrome Web Store account made** (fee paid, publisher renamed "ScrollNah", item "ScrollNah: Scroll Less" saved as a draft with the zip and pictures). The Chrome account is a different Google account from the one that verified the site in Search Console, so its code was added as a second `verification.google` value in `website/app/layout.tsx` (live); the developer verifies it in Search Console (URL prefix, HTML tag) so the store's "Official URL" can be `scrollnah.vercel.app`. The developer then verified `scrollnah.vercel.app` for that account with a second Search Console file (`website/public/googleeeba96b801e22405.html`, live). **Chrome: submitted for review on 2026-12-15** (version 1.0.0, item id `gedlaljgkomhpebbmjgflnkclbapabph`; store link once live: https://chromewebstore.google.com/detail/gedlaljgkomhpebbmjgflnkclbapabph). **Edge: submitted for review on 2026-12-15** (Partner Center, individual account, publisher "ScrollNah"; same Chrome zip; extension id `gbgihodclekblojpbedfgkjipafgobom`, Store ID `0RDCKD99JT21`; Microsoft says up to 7 business days; store link once live: https://microsoftedge.microsoft.com/addons/detail/gbgihodclekblojpbedfgkjipafgobom). **Firefox: submitted on 2026-12-15** (addons.mozilla.org, desktop only, Firefox for Android not ticked as it was never tested; slug `scrollnah-scroll-less`, store link once live: https://addons.mozilla.org/firefox/addon/scrollnah-scroll-less/; source zip checked: rebuilding it with `node build.mjs` gives files identical to the uploaded Firefox zip; reviewer notes include the build steps). All three stores are now in review. Next: when each approves, its link goes into `website/lib/site.ts` (`chromeStore`, `edgeStore`, `firefoxStore`), then merge into `main`. `store/launch-kit.md` (also on that branch) is an older app launch kit from 2026-11-26; the newer Reddit and AlternativeTo kits are on `feature/reddit-post`.

**F. Ideas backlog**
- Friend challenges and AI weekly insights: only after v1, need a server, never ship an API key in the APK.
- More mascots.
- Weekly tips.
- No iPhone version planned.

## 4. Decisions made in chat (not obvious from the code)

**Keeping ScrollNah running (`feature/keep-running`)**
- Cause of "it only blocks after I open the app once a day": brands like Xiaomi, vivo/iQOO, OPPO, Samsung and Huawei stop apps that weren't opened for a while and block Android's own restart. A user's force stop can't be undone by any app.
- The fix has three parts:
  - an Autostart step that opens the brand's own page
  - a JobScheduler check every 15 minutes
  - a note behind the bell when limited apps were used while it wasn't running (at least 10 min stopped and 5 min missed)
- **No Android notification for that note**: the developer's choice. The restart itself is silent; only the minimum-priority "keeping watch" notification comes back.
- Wording: "Blobby: Alex, I was asleep for a while" / "From 8:38 AM I missed 52 min on …" / "One switch keeps me awake." It says "asleep", not "your phone stopped me", because it could also have been a force stop.
- **BrainPal** (com.brainrot.android, 1M+) runs everything inside its Accessibility service, which Android keeps alive. Don't copy that:
  - CLAUDE.md and our Play declaration allow Accessibility only for Reels/Shorts and website addresses.
  - UPI and bank apps refuse to open while any Accessibility service is on.
  - Our Reels tracker already restarts the blocker every minute when it's on.

**The bell (in-app notes)**
- Next to the light/dark button, with an orange dot when anything is unread.
- Notes only inside the app, never Android notifications.
- Newest first, at most 50, each kept a month, not in Backup.
- New kinds: add to `NoteKind` and `NoteWords`, then call `Inbox.post`.

**The user's name**
- Only in occasional, friendly messages: the bell notes, the morning flower note, the evening streak nudge, the Sunday week note and the slow-down plan.
- Never in frequent or lock-screen-sensitive ones: break reminders, limit nudges, the Pause stand-in, "keeping watch".
- First name only, and none if it's over 12 letters (`data/Greeting.kt`).

**Focus Custom**
- 5 to 240 minutes; Beast can't end focus early, so no longer.
- Typing any number is allowed. − / + step to the nearest neat time (5-minute steps up to an hour, 15 after).

**Reels tracking scope**
- Since 2.6.3: Instagram Reels, YouTube Shorts, Facebook Reels (Facebook and Facebook Lite), Snapchat Spotlight and LinkedIn's video feed. In browsers: minute limits for the websites (and snapchat.com/spotlight).
- Adding another app means updating the tracker disclosure, `docs/privacy-policy.md`, the website and the Play Accessibility declaration (probably with a new demo video), then a new Play review.
- The main Facebook app has no view names, so it's found by the player's kind and shape, never by words (they change with the language). Test new apps on a real phone with a side-by-side test copy (`app.scrollnah.test`), see `CLAUDE_UPDATES.md`.

**Search and AI presence (live on `main`)**
- `site.summary` in `website/lib/site.ts` is the one sentence to repeat everywhere.
- Search Console is a **URL-prefix property** verified two ways: the file `website/public/google5644d19a922d53e1.html` and the meta tag in `website/app/layout.tsx`. **Never remove either.**
- The old GitHub Pages home (`docs/index.html`) redirects to the website. The privacy policy stays on GitHub Pages because Play links to it.

**XDA thread**
- Text in `store/xda-post.txt`: BBCode, written as Raj, calm and factual.
- Includes the APK SHA-256 and signing fingerprint.

**Social videos** (from the video session)
- Mascot kid voices:
  - **Blobby:** Gemini voice "Laomedeia", formant shift ×1.15 + pitch ×1.09.
  - **Bloomy:** Gemini voice "Leda", formant shift ×1.18 + pitch ×1.122.
  - Same settings for English and Telugu. Script: `channel-intro/youtube/videos/2.6.2/trailer/kidtest/kid.sh`.
- Posts are scheduled by Claude in Chrome on the developer's accounts: YouTube Studio and Meta Business Suite for @meandmytheta. The developer signs in themselves.
- Instagram gets "Mascot voices are AI-generated." in the caption, because Business Suite has no AI-label switch.
- The developer wants recordings of these automation runs for LinkedIn. Remind them to start Cmd+Shift+5 first.
- The LinkedIn cut template is `channel-intro/youtube/videos/2.6.2/linkedin/build.py` (HyperFrames).

## 5. Standing rules from the developer (besides CLAUDE.md)

**Git and releases**
- **Commit and push `feature/…` branches often** (developer, 2026-12-11: "do it frequently in feature"), after each working step, so nothing exists only on one Mac. Only public-safe content: the repo is public.
- Merging into `main` (which deploys the website), releases, tags and deleting branches still need the developer's go-ahead. Never commit straight to `main`: work on `feature/…`, release on `release/X.Y.Z`.
- Ask before deleting any branch.
- End commit messages with the attribution line the session's instructions give.
- Never commit: `keystore/`, `keystore.properties`, `local.properties`, `.env` files, build outputs, `release/`, `brag-output*/`, `store/*.mp4`.
- Also leave these untracked folders out of commits: `design/Screenshot_*`, `design/review/`, `store/logo/`, `.claude/`, `extension/` leftovers, `channel-intro/`.
- Version codes only go up across both stores.

**Google Play**
- No new Play upload while a version is in review.
- No coffee or donation link in the Play app or on the website's `/feedback` page, which the Play app opens.
- **Browser extension launch (2026-12-13):** all three stores at once (the developer pays Chrome's US$5), without the phone sync. "Copy limits to computer" waits on `feature/phone-sync` for later. Checklist at the top of `extension/store/README.md`.

**Secrets and accounts**
- Secrets live only in `.env` files and are never printed (for example `GEMINI_API_KEY`).
- Never type the developer's passwords, PINs or codes; they sign in themselves. Never solve CAPTCHAs or Turnstile.
- The developer's email address is private.

**Testing**
- Ask before downloading files.
- Stop any emulator or server you start.
- Restore emulator and phone settings after testing: demo mode, screen size, font scale, battery whitelist, strictness.
- Ask before long test runs on the developer's phone, since they use it at the same time.

**Writing**
- Plain, calm wording for permissions and setup.
- The developer is learning: explain changes briefly and keep code simple, with short comments.
- No `vercel.app` links in Reddit posts (Reddit filters them); use the Play link.

## 6. Environment and testing tips

**Checking app times on a real phone** (2026-12-15): `adb shell dumpsys usagestats > file` gives Android's raw events (time, type, app, screen class) and its own totals ("In-memory daily stats", which is what Digital Wellbeing shows). Compare those totals with ScrollNah for the same hours; to run `UsageSessions` over such a file, write a throwaway unit test that parses it (don't commit it or the file: it's the developer's personal data and the repo is public).

**Emulator**
- Start it with `~/Library/Android/sdk/emulator/emulator -avd Unscroll_Pixel -no-snapshot-save -no-audio -no-boot-anim`, run in the background. Plain `emulator` isn't on the PATH.
- Stop it with `adb emu kill`.
- **Demo mode** (fake data for screenshots, debug builds) is on while the file `files/demo_mode` exists. Turn it off with `adb shell run-as app.scrollnah mv files/demo_mode files/demo_mode.off`, and back on with the reverse. In demo mode, real usage (`sessionsBetween`) is empty.

**Changing app settings**
- Edit a preferences file by pushing it to `/data/local/tmp`, then `adb shell "run-as app.scrollnah cp /data/local/tmp/x.xml shared_prefs/x.xml"` with the app stopped (`am force-stop app.scrollnah`).
- The debug log is `files/blocker.log` (debug builds only).
- **UI helper:** `tools/adb-ui.sh dump` lists the texts on screen with their tap points; `tools/adb-ui.sh tap "Text"` taps one.

**Handy commands**
- Open YouTube: `adb shell "am start -n 'com.google.android.youtube/.app.honeycomb.Shell\$HomeActivity'"`. The `$` must be escaped.
- Run the keep-alive job now: `adb shell cmd jobscheduler run -f app.scrollnah 4101`.
- Battery whitelist: `adb shell dumpsys deviceidle whitelist +app.scrollnah` (or `-` to remove).
- Small-phone check: in CLAUDE.md (720x1280, density 320, font 1.3, then reset).

**Real phones**
- **iQOO I2221** (Android 16): the developer's own phone, preferred for tests.
- **Redmi Note 9 Pro Max** (Android 12, MIUI 14) has quirks:
  - The Pause screen needs App info > Other permissions > "Display pop-up windows while running in the background".
  - `adb shell input` doesn't work.
  - "Install via USB" won't stay on: push the APK to `/sdcard/Download` and let the developer install it.
  - Never keep two ScrollNah builds installed.
- GitHub builds (our key, SHA-256 `AC:58:24…`) and Play installs (Google's key `40:0F:DE:87…`) can't update each other: switching needs an uninstall.

**Mac and network**
- macOS blocks reading `~/Downloads` from the shell. Ask the developer to move files into the project folder.
- The office network blocks MongoDB's port 27017. The phone hotspot works.
- Local preview servers (website, HyperFrames videos) are in `.claude/launch.json`, local and not in git. The app's built-in browser blocks the HyperFrames preview player; use snapshots or Chrome.

## 7. Services and where they're set up (no secrets)

| Service | What for | Notes |
|---|---|---|
| GitHub `RAJASHEKARGUNAGANTI/scrollnah` (public, MIT) | Code, releases (APKs), GitHub Pages | Pages serve `docs/` from `main`: the privacy policy URL that Play uses, plus the redirect home page. The repo's website field is set to the site. |
| Vercel project "scrollnah" | The website | Root directory `website`, deploys `main`, skips builds when `website/` didn't change (`vercel.json`). Settings (MongoDB, Turnstile, mail, HASH_SALT) live in Vercel's environment variables; `/api/health` checks them. |
| MongoDB Atlas | Feedback, newsletter, idea votes | Connection string in Vercel and in `website/.env`. |
| Cloudflare Turnstile | Bot check on the website's forms | |
| Google Play Console | `app.scrollnah` | Upload key = our keystore; Play re-signs installs. Answers for the forms are in `store/play-console-answers.md`. |
| Google Search Console | URL-prefix property for https://scrollnah.vercel.app/ | Verified with the HTML file and the meta tag. Sitemap submitted 2026-12-11. |
| Bing Webmaster Tools | Same site, imported from Search Console | 2026-12-11 |
| YouTube and Instagram @meandmytheta ("ME and MY THETA") | Promo videos | Scheduled through YouTube Studio and Meta Business Suite. |
| Gemini TTS / ElevenLabs-style sounds | Mascot voices and sounds | Key in `channel-intro/youtube/videos/.env`. |

## 8. Only on this Mac (back these up privately; never into the public repo)

- **`keystore/` + `keystore.properties`: critical.** Without them, GitHub APK updates can't be signed, and Play needs an upload-key reset. Keep a copy in a password manager or an encrypted drive.
- **`website/.env`, `channel-intro/youtube/videos/.env`:** secrets. Vercel also has the website's live values.
- **`channel-intro/`:** all promo video projects (left out of git through `.git/info/exclude`).
- **`~/AI Video Editor/`** (outside the repo, 2026-12-24): the workspace for talking-head Shorts about ScrollNah. Its own `CLAUDE.md` has the steps and rules; `tools/start_video.py` turns a clip into a vertical project with pauses cut and captions. Nothing from it goes into this repo.
- **`vido/`** (untracked, 2026-12-26): four AI-made Telugu clips (Shareu Bhai, a lion) and `vido/final/`, the finished 60 s ad made from them, with its edit project and README. Scheduled on YouTube and Instagram for 2026-12-27, 7:30 AM IST (cover: the developer's `vido/thumbnail.png`). Keep it out of commits.
- **`release/`:** signed APK and AAB copies. Rebuildable from tags, but the exact files match the published checksums.
- **`store/fgs-demo.mp4`, `store/accessibility-demo.mp4`:** the Play declaration videos.
- `brag-output*/`, `design/review/`, `design/Screenshot_*`, `store/logo/`, and `.claude/launch.json`.
- **Git:** everything worth keeping was pushed on 2026-12-11. Only the merged branches `feature/seo`, `feature/home-first-frame`, `feature/play-2.6.2-listing` and `feature/handoff` are local (their work is in `main`). From now on, feature branches are pushed as work goes.
- **Claude's memory for this project:** `~/.claude/projects/-Users-rajashekargunnaganti-unscroll/memory/`. It's summarised in this file. Another Claude account on the same Mac usually sees the same folder; on another Mac it won't exist.
- **User-level Claude skills** (`~/.claude/skills`: hyperframes, brag and others): only on this Mac.

## 9. Keeping this file current

At the end of every task, update sections 2 and 3: what changed, what's pending now, which branch the work is on. Add new decisions to section 4 and new standing rules to section 5. Keep it short: details belong in `CLAUDE_UPDATES.md`.
