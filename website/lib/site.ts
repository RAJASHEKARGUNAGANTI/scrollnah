// Public links used across the website. Edit them here (they are not secrets).
export const site = {
  name: "ScrollNah",
  // The one sentence that describes ScrollNah everywhere (search results, link previews, AI tools).
  // Keep it the same in the Play listing, GitHub and social bios: repeating it helps search and AI tools.
  summary:
    "ScrollNah is a free Android app that helps you scroll less: set a daily time limit for the apps that eat your day, and a little mascot, Blobby or Bloomy, reacts to every minute.",
  playStore: "https://play.google.com/store/apps/details?id=app.scrollnah",
  apk: "https://github.com/RAJASHEKARGUNAGANTI/scrollnah/releases/latest",
  github: "https://github.com/RAJASHEKARGUNAGANTI/scrollnah",
  // The app's full privacy policy (the link Google Play uses).
  appPrivacy: "https://rajashekargunaganti.github.io/scrollnah/privacy-policy",
  youtube: "https://www.youtube.com/@meandmytheta",
  instagram: "https://www.instagram.com/meandmytheta",
  // Fill these in when you have them. Empty = the button shows "coming soon" (coffee) or is hidden (LinkedIn).
  coffee: "https://www.buymeacoffee.com/rajashekargunaganti",
  linkedin: "", // e.g. "https://www.linkedin.com/in/yourname"
  // The browser extension's store pages. Empty = the website says "coming soon" instead of a button.
  chromeStore: "https://chromewebstore.google.com/detail/scrollnah-scroll-less/gedlaljgkomhpebbmjgflnkclbapabph",
  firefoxStore: "https://addons.mozilla.org/firefox/addon/scrollnah-scroll-less/",
  edgeStore: "https://microsoftedge.microsoft.com/addons/detail/scrollnah-scroll-less/gbgihodclekblojpbedfgkjipafgobom",
};

// The site's own address, for link previews. Vercel fills VERCEL_PROJECT_PRODUCTION_URL in automatically.
export function siteUrl(): URL {
  const host = process.env.VERCEL_PROJECT_PRODUCTION_URL;
  return new URL(host ? `https://${host}` : "http://localhost:3000");
}
