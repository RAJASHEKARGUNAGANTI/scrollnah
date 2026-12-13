import type { MetadataRoute } from "next";
import { siteUrl } from "@/lib/site";

// /robots.txt: every crawler may read the site, search engines and AI tools alike (named below so it's
// clear they're welcome). Only the API is left out. Points to the sitemap.
export default function robots(): MetadataRoute.Robots {
  const base = siteUrl();
  return {
    rules: [
      {
        userAgent: ["*", "Googlebot", "Bingbot", "GPTBot", "OAI-SearchBot", "ClaudeBot", "PerplexityBot", "Google-Extended", "Applebot-Extended"],
        allow: "/",
        disallow: "/api/",
      },
    ],
    sitemap: new URL("/sitemap.xml", base).toString(),
  };
}
