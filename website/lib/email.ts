// How ScrollNah's emails look: the banner, the card, the lime button, and the words of each email.
// Email apps are old-fashioned, so this uses tables and inline styles, and no web fonts. Every email also
// has a plain-text version (spam filters like that, and so do people who turn HTML off).
// No hidden preview line on purpose: Gmail's sender guidelines say hidden text can get an email marked as spam.
// Also used by scripts/send-newsletter.mjs, straight from Node: that's why imports here end in ".ts".
import { PICTURES } from "./email-pictures.ts";
import type { FeedbackInput } from "./feedback";
import { site } from "./site.ts";

export type Email = {
  subject: string;
  text: string;
  html: string;
  attachments: { filename: string; content: Buffer; contentType: string; cid: string; contentDisposition: "inline" }[];
};

const SITE = "https://scrollnah.vercel.app";
const INK = "#16131F", LILAC = "#F2EEFF", LIME = "#C6F432", MUTED = "#5B566B";
const FONT = "font-family:'DM Sans',-apple-system,'Segoe UI',Roboto,Helvetica,Arial,sans-serif";
const HEAD = "font-family:'Bricolage Grotesque','Arial Black',-apple-system,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-weight:800;letter-spacing:-0.02em";

type Picture = keyof typeof PICTURES;

/** The banner and the footer's icons travel inside the email. In the HTML they're "cid:name@scrollnah". */
const ATTACHED: Email["attachments"] = (Object.keys(PICTURES) as Picture[]).map((name) => ({
  filename: `${name}.png`,
  content: Buffer.from(PICTURES[name], "base64"),
  contentType: "image/png",
  cid: `${name}@scrollnah`,
  contentDisposition: "inline",
}));

/** Text that's safe to put into HTML. Everything people typed goes through here. */
export const escapeHtml = (s: string) =>
  s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;").replace(/'/g, "&#39;");

const p = (html: string) => `<p style="margin:0 0 16px;${FONT};font-size:17px;line-height:1.55;color:${INK}">${html}</p>`;
const small = (html: string) => `<p style="margin:0 0 10px;${FONT};font-size:14px;line-height:1.5;color:${MUTED}">${html}</p>`;

/** A button with the app's hard shadow. The shadow is a dark box behind it, as email apps drop real ones. */
const button = (label: string, link: string) => `
<table role="presentation" cellpadding="0" cellspacing="0" border="0" style="margin:8px 0 24px"><tr>
<td bgcolor="${INK}" style="background:${INK};border-radius:17px;padding:2px 5px 5px 2px">
<table role="presentation" cellpadding="0" cellspacing="0" border="0"><tr><td bgcolor="${LIME}" style="background:${LIME};border-radius:15px">
<a href="${escapeHtml(link)}" style="display:inline-block;padding:15px 28px;${FONT};font-size:18px;line-height:1.2;font-weight:700;color:${INK};text-decoration:none">${escapeHtml(label)}</a>
</td></tr></table></td></tr></table>`;

/** The links under every email, taken from lib/site.ts, with their icons. One without an address is left out. */
type FooterLink = [name: string, url: string, ...icons: Picture[]];
const withAddress = (links: FooterLink[]) => links.filter(([, url]) => url);
const GET_IT = withAddress([
  ["Android app", site.playStore, "android"], ["Chrome and Brave", site.chromeStore, "chrome", "brave"],
  ["Edge", site.edgeStore, "edge"], ["Firefox", site.firefoxStore, "firefox"], ["Website", SITE, "globe"],
]);
const FOLLOW = withAddress([["YouTube", site.youtube, "youtube"], ["Instagram", site.instagram, "instagram"]]);
const MAKER = "@meandmytheta";

/** Decoration only (the name is next to it), so no alt text: screen readers skip it. */
const icon = (name: Picture) =>
  `<img src="cid:${name}@scrollnah" width="28" height="28" alt="" style="display:inline-block;vertical-align:middle;border:0;margin-right:5px">`;

const pills = (title: string, links: FooterLink[]) => `
<p style="margin:0 0 8px;${FONT};font-size:14px;line-height:1.4;font-weight:700;color:${INK}">${title}</p>
<p style="margin:0 0 14px;${FONT};font-size:14px;line-height:1.2">${links.map(([name, url, ...icons]) =>
  `<a href="${escapeHtml(url)}" style="display:inline-block;margin:0 3px 8px;padding:4px 14px 4px 5px;background:#FFFFFF;border:2px solid ${INK};border-radius:22px;font-weight:700;color:${INK};text-decoration:none;white-space:nowrap">${icons.map(icon).join("")}<span style="vertical-align:middle">${name}</span></a>`).join(" ")}</p>`;

const FOOTER = pills("Get ScrollNah", GET_IT) + pills(`Follow ${MAKER}`, FOLLOW);

/** The same footer for the plain-text version. */
const TEXT_FOOTER = [
  "", "---", `ScrollNah is made by ${MAKER}. Free, no ads, no account.`,
  ...[...GET_IT, ...FOLLOW].map(([name, url]) => `${name}: ${url}`),
].join("\n");

type Page = { title: string; body: string; footer?: string };

function page({ title, body, footer = "" }: Page): string {
  return `<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="color-scheme" content="light"><meta name="supported-color-schemes" content="light"><title>${escapeHtml(title)}</title></head>
<body style="margin:0;padding:0;background:${LILAC}">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" bgcolor="${LILAC}" style="background:${LILAC}"><tr><td align="center" style="padding:24px 12px">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="max-width:600px"><tr>
<td bgcolor="${INK}" style="background:${INK};border-radius:26px;padding:2px 7px 7px 2px">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" bgcolor="#FFFFFF" style="background:#FFFFFF;border-radius:24px;overflow:hidden">
<tr><td style="border-bottom:2px solid ${INK};border-radius:24px 24px 0 0;overflow:hidden;background:#B9A8FF;font-size:0;line-height:0">
<img src="cid:banner@scrollnah" width="591" alt="ScrollNah" style="display:block;width:100%;height:auto;border:0;border-radius:24px 24px 0 0;${HEAD};font-size:28px;line-height:1.4;color:${INK}"></td></tr>
<tr><td style="padding:30px 28px 18px">
<h1 style="margin:0 0 16px;${HEAD};font-size:29px;line-height:1.15;color:${INK}">${escapeHtml(title)}</h1>
${body}</td></tr></table></td></tr>
<tr><td align="center" style="padding:26px 10px 8px">${FOOTER}
<p style="margin:0 0 10px;${FONT};font-size:14px;line-height:1.5;color:${MUTED}">ScrollNah is made by <a href="${escapeHtml(site.youtube)}" style="color:${INK};font-weight:700">${MAKER}</a>. Free, no ads, no account.</p>
${footer}</td></tr></table></td></tr></table></body></html>`;
}

const SIGN_OFF = ["", "Raj, who makes ScrollNah", TEXT_FOOTER].join("\n");

/** The newsletter's "please confirm" email. */
export function confirmEmail(link: string): Email {
  const ask = "This address was typed into the newsletter box on the ScrollNah website. Confirm it, and you'll hear about new versions, new mascots and what's coming, about once a month.";
  const next = "The button opens the website. Press \"Yes, sign me up\" there and you're done.";
  const ignore = "Not you? Ignore this email. Nothing else will be sent, and the request is deleted in 7 days.";
  return {
    subject: "Confirm your ScrollNah newsletter sign-up",
    text: ["Almost there!", "", ask, "", "Confirm here, then press \"Yes, sign me up\":", link, "", ignore, SIGN_OFF].join("\n"),
    html: page({
      title: "Almost there!",
      body: p(escapeHtml(ask)) + button("Confirm my sign-up", link) + small(escapeHtml(next)) + small(escapeHtml(ignore)),
    }),
    attachments: ATTACHED,
  };
}

/** The idea-vote link. */
export function voteEmail(link: string, budget: number, maxPerIdea: number): Email {
  const ask = `You have ${budget} votes. Put them on the ideas you want most, up to ${maxPerIdea} on one idea.`;
  const again = "The link works for 7 days, and you can open it again to change your votes.";
  const ignore = "Didn't ask for this? Ignore this email. The website doesn't keep your address.";
  const dots = Array.from({ length: budget }, (_, i) =>
    `<td style="padding-right:8px"><div style="width:30px;height:30px;line-height:30px;text-align:center;background:${LIME};border:2px solid ${INK};border-radius:17px;${FONT};font-size:15px;font-weight:700;color:${INK}">${i + 1}</div></td>`).join("");
  return {
    subject: "Your ScrollNah vote link",
    text: ["What should ScrollNah get next?", "", ask, "", "Vote here:", link, "", again, "", ignore, SIGN_OFF].join("\n"),
    html: page({
      title: "What should ScrollNah get next?",
      body: p(escapeHtml(ask))
        + `<table role="presentation" cellpadding="0" cellspacing="0" border="0" style="margin:0 0 18px"><tr>${dots}</tr></table>`
        + button("Choose my ideas", link) + small(escapeHtml(again)) + small(escapeHtml(ignore)),
    }),
    attachments: ATTACHED,
  };
}

const TYPE_NAMES = { feedback: "Feedback", feature: "Feature request", bug: "Bug report" } as const;

/** What the developer gets when someone sends the feedback form. */
export function feedbackEmail(f: FeedbackInput): Email {
  const name = TYPE_NAMES[f.type];
  const facts: [string, string][] = [
    ["App version", f.appVersion || "-"], ["Installed from", f.source], ["Phone", f.device || "-"],
    ["Android", f.android || "-"], ["Reply to", f.email || "(no email given)"],
  ];
  const box = (s: string) =>
    `<div style="margin:0 0 18px;padding:16px 18px;background:${LILAC};border:2px solid ${INK};border-radius:16px;${FONT};font-size:17px;line-height:1.5;color:${INK};white-space:pre-wrap;word-break:break-word">${escapeHtml(s)}</div>`;
  const row = ([k, v]: [string, string]) =>
    `<tr><td style="padding:5px 16px 5px 0;${FONT};font-size:15px;color:${MUTED};white-space:nowrap" valign="top">${k}</td><td style="padding:5px 0;${FONT};font-size:15px;font-weight:700;color:${INK};word-break:break-word">${escapeHtml(v)}</td></tr>`;
  return {
    subject: `[ScrollNah] ${name}: ${f.message.split("\n")[0].slice(0, 60)}`.replace(/[\r\n]+/g, " "),
    text: [`${name} from the ScrollNah website`, "", f.message, ...(f.steps ? ["", "Steps:", f.steps] : []), "", ...facts.map(([k, v]) => `${k}: ${v}`), TEXT_FOOTER].join("\n"),
    html: page({
      title: `New ${name.toLowerCase()}`,
      body: box(f.message) + (f.steps ? small("Steps") + box(f.steps) : "")
        + `<table role="presentation" cellpadding="0" cellspacing="0" border="0" style="margin:0 0 18px">${facts.map(row).join("")}</table>`
        + (f.email ? small("Just reply to this email to answer them.") : ""),
    }),
    attachments: ATTACHED,
  };
}

/** **bold**, [words](https://link) and bare https:// links, inside one line of an issue. */
function inline(s: string): string {
  const link = (url: string, words: string) => `<a href="${url}" style="color:${INK};font-weight:700">${words}</a>`;
  return escapeHtml(s)
    .replace(/\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)|(https?:\/\/[^\s<)]*[^\s<).,!?])/g, (_, words, url, bare) =>
      bare ? link(bare, bare.replace(/^https?:\/\/(www\.)?/, "")) : link(url, words))
    .replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>");
}

/** A newsletter issue: paragraphs, "- " lists and "## " headings, with a personal unsubscribe link. */
export function newsletterEmail(subject: string, body: string, unsubscribeLink: string): Email {
  const blocks = body.trim().split(/\n{2,}/).map((block) => {
    const lines = block.split("\n");
    if (block.startsWith("## ")) return `<h2 style="margin:24px 0 10px;${HEAD};font-size:21px;line-height:1.2;color:${INK}">${inline(block.slice(3))}</h2>`;
    if (lines.every((l) => l.startsWith("- "))) {
      return `<table role="presentation" cellpadding="0" cellspacing="0" border="0" style="margin:0 0 16px">${lines.map((l) =>
        `<tr><td valign="top" style="padding:9px 12px 0 0"><div style="width:10px;height:10px;background:${LIME};border:2px solid ${INK};border-radius:7px;font-size:0;line-height:0">&nbsp;</div></td><td style="padding:0 0 10px;${FONT};font-size:17px;line-height:1.5;color:${INK}">${inline(l.slice(2))}</td></tr>`).join("")}</table>`;
    }
    return p(lines.map(inline).join("<br>"));
  });
  const plain = body.trim().replace(/^## /gm, "").replace(/\*\*([^*]+)\*\*/g, "$1").replace(/\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)/g, "$1: $2");
  return {
    subject,
    text: `${plain}\n${TEXT_FOOTER}\n\nYou're getting this because you signed up at ${SITE}.\nUnsubscribe: ${unsubscribeLink}\n`,
    html: page({
      title: subject,
      body: blocks.join("\n"),
      footer: small(`You're getting this because you signed up on the ScrollNah website. <a href="${escapeHtml(unsubscribeLink)}" style="color:${INK}">Unsubscribe</a>`),
    }),
    attachments: ATTACHED,
  };
}
