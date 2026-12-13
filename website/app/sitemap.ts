import type { MetadataRoute } from "next";
import { siteUrl } from "@/lib/site";

// /sitemap.xml: the pages search engines should know about (submit it in Google Search Console and
// Bing Webmaster Tools). Pages only reached from emails (vote, newsletter) are left out on purpose.
export default function sitemap(): MetadataRoute.Sitemap {
  const base = siteUrl();
  const page = (path: string, priority: number) => ({ url: new URL(path, base).toString(), lastModified: new Date(), priority });
  return [page("/", 1), page("/feedback", 0.6), page("/privacy", 0.4)];
}
