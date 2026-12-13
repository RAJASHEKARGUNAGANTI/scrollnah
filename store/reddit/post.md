# Reddit post for ScrollNah 2.6.3 (written 2026-12-13)

**For posting from a phone, use `ScrollNah-Reddit-kit.txt`** (plain text, no Markdown): it has everything below plus setting up r/ScrollNah (description, rules, welcome post, `scrollnah-icon.png`, `scrollnah-community-banner.png`), and the post bodies end with "Updates and feedback: r/ScrollNah".

**Image:** `scrollnah-reddit.jpg` (3840x2160, real 2.6.3 screens from the emulator in demo mode). Source: `banner.html` + `screens/`; to change it, edit the HTML and render again:

```
"/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless=new --hide-scrollbars --allow-file-access-from-files --force-device-scale-factor=2 --window-size=1920,1080 --virtual-time-budget=4000 --screenshot=/tmp/banner.png "file://$PWD/store/reddit/banner.html"
sips -s format jpeg -s formatOptions 92 /tmp/banner.png --out store/reddit/scrollnah-reddit.jpg
```

## Before posting

- **Wait until Google Play shows 2.6.3.** Most Redditors install from Play, and the new apps in the Reels counter (Facebook, Snapchat, LinkedIn) only come with 2.6.3.
- **One subreddit a day.** The same post in many subs at once looks like spam and gets filtered.
- **Read each sub's rules first.** Pick the developer / self-promotion flair if the sub has one. Some subs (r/digitalminimalism) don't allow app posts at all.
- **Links:** use the Play and GitHub links. New domains like vercel.app are often caught by spam filters, so the website is left out.
- **How to post:** Create post > **Images & Video** > upload the image > add the title. If the sub allows text with images, switch the editor to **Markdown mode** and paste the body. If not, post the image and paste the body as your first comment.
- **Stay for the first 2-3 hours** and reply to every comment. That's what keeps a post up.

## Where, and which title

| Subreddit | Title |
|---|---|
| r/androidapps | `[DEV] ScrollNah: a free app that helps you scroll less, with a mascot that reacts to your screen time (no ads, no account, no internet permission)` |
| r/SideProject | `I built a tiny Android app (under 2 MB) to stop my own doomscrolling. Its mascot melts when I overdo it.` |
| r/nosurf | `I made a free, ad-free app that puts one slow breath between you and Instagram` (r/nosurf: shorten the body to the first two paragraphs, "Privacy" and the links) |
| r/opensource or r/fossdroid | `ScrollNah: an open-source (MIT) Android app to limit social media, with no internet permission` |

## Body (paste in Markdown mode)

```
Hi everyone! I'm Raj, and ScrollNah is my first Android app. It's a small, free app that helps you cut back on endless scrolling.

You set a daily budget for the apps that eat your day, and a mascot reacts to every minute: **Blobby**, an orange blob that melts if you overdo it, or **Bloomy**, a plant that grows a flower for every good week. When you hit your limit you get a pause and one slow breath, and you decide how strict it should be.

**What it does**

* Daily limits for any app, with weekend limits, open limits and shared budgets for a group of apps
* Three levels: **Chill** (a gentle nudge), **Firm** (a Pause screen: one slow breath, then 5 more minutes if you really need them) and **Beast** (locked until midnight)
* Break reminders after a long stretch on one app
* Focus mode for any length, plus bedtime and work hours
* A weekly report: where the time went, your "scroll o'clock", and whether the nudges worked
* An optional Reels & Shorts counter: it counts the short videos you scroll in Instagram, YouTube, Facebook, Snapchat and LinkedIn, with a daily number
* Home-screen widgets, including an animated mascot that stands on your wallpaper

**Privacy**

No account, no ads, no analytics, and **no internet permission**, so the app can't send anything anywhere. It's under 2 MB, and the code is open source (MIT).

**New in 2.6.3**

* Short videos in Facebook, Snapchat and LinkedIn count too, and you pick which apps count toward your daily number
* On Xiaomi, vivo, OPPO, Samsung and others, a setup step keeps ScrollNah running even on days you don't open it
* A daily auto-saved backup to a folder you pick, like Google Drive

**Links**

* Google Play: https://play.google.com/store/apps/details?id=app.scrollnah
* GitHub (source code and APK): https://github.com/RAJASHEKARGUNAGANTI/scrollnah

I'd love honest feedback, especially from Xiaomi, vivo, OPPO and Samsung users, since those phones like to stop background apps. And what would make you actually keep an app like this?
```

## Replies to have ready

- **"Why not just use Digital Wellbeing?"** Digital Wellbeing greys an app out for the rest of the day. ScrollNah lets you choose: a nudge, a pause with one breath before you reopen, or a hard lock. It also has break reminders, the Reels counter, streaks and a weekly report.
- **"Why does it need Accessibility?"** Only the optional Reels counter uses it, and it's off by default. Android doesn't tell other apps when you're in Reels or Shorts, so it looks only at those apps' screens and the browser's address bar, and saves only minutes and a count. Some UPI and bank apps refuse to open while any Accessibility service is on; if that happens, switch the counter off.
- **"iPhone?"** Not yet, Android 8 and newer only.
- **"Is it really free?"** Yes. No ads, no paid version, no account.
