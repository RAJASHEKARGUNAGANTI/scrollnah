import type { Metadata, Viewport } from "next";
import localFont from "next/font/local";
import { Header } from "@/components/Header";
import { Footer } from "@/components/Footer";
import { Reveal } from "@/components/Reveal";
import { site, siteUrl } from "@/lib/site";
import "./globals.css";

// The app's own fonts, served from this site (no Google Fonts request).
const display = localFont({ src: "./fonts/bricolage_grotesque.ttf", weight: "800", variable: "--font-display", display: "swap" });
const body = localFont({ src: "./fonts/dm_sans.ttf", weight: "400 700", variable: "--font-body", display: "swap" });

// Starts with the same sentence as the Play listing and llms.txt, so search engines and AI tools see one story.
const description = `${site.summary} No account, no ads, everything stays on your phone.`;
// "Android app" in the title, so a search for "ScrollNah app" matches it.
const title = "ScrollNah: scroll less, with a little buddy (free Android app)";

export const metadata: Metadata = {
  metadataBase: siteUrl(),
  title: { default: title, template: "%s · ScrollNah" },
  description,
  applicationName: "ScrollNah",
  // Google Search Console's ownership check (a public code, not a secret; keep it, or Search Console loses access).
  // Google Search Console owners: the developer's first account, and the Chrome Web Store account (2026-12-15,
  // so the extension's store page can show scrollnah.vercel.app as its official site).
  verification: { google: ["ud1T2SpCy2YHVdgT2Z-3EWmCKFlTcXGEkzx3z0bZpoM", "Ztk6dF5P7jtfWkN59JGNw6R8a5QLPPzAmq8U5YlNO7M"] },
  openGraph: { title, description, images: ["/img/og.png"], type: "website", siteName: "ScrollNah" },
  twitter: { card: "summary_large_image", images: ["/img/og.png"] },
};

export const viewport: Viewport = {
  themeColor: [
    { media: "(prefers-color-scheme: light)", color: "#f2eeff" },
    { media: "(prefers-color-scheme: dark)", color: "#16131f" },
  ],
};

// Runs before the page paints, so a saved light/dark choice doesn't flash.
const themeScript = `try{var t=localStorage.getItem("theme");if(t==="light"||t==="dark")document.documentElement.setAttribute("data-theme",t)}catch(e){}`;
// Turns on the scroll-in animations (components/Reveal.tsx) before the page paints, unless the visitor asked
// for less motion. If the page's JavaScript hasn't started after 4 s, it switches them off so nothing stays hidden.
const motionScript = `try{if(!matchMedia("(prefers-reduced-motion: reduce)").matches){var d=document.documentElement;d.setAttribute("data-motion","");setTimeout(function(){if(!window.__reveal)d.removeAttribute("data-motion")},4000)}}catch(e){}`;

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" className={`${display.variable} ${body.variable}`} suppressHydrationWarning>
      <head>
        <script dangerouslySetInnerHTML={{ __html: themeScript + motionScript }} />
      </head>
      <body>
        <a className="skip" href="#main">Skip to content</a>
        <Header />
        <main id="main">{children}</main>
        <Footer />
        <Reveal />
      </body>
    </html>
  );
}
