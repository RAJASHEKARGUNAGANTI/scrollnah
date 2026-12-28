// Sends ScrollNah's emails. What they look like and say is in lib/email.ts.
// Today: Gmail with an App password. Later, with an own domain: set SMTP_URL and MAIL_FROM and nothing in
// the code changes (see "Keeping emails out of spam" in README.md).
// Also used by scripts/send-newsletter.mjs, straight from Node: that's why imports here end in ".ts".
import nodemailer from "nodemailer";
import { confirmEmail, feedbackEmail, voteEmail } from "./email.ts";
import type { FeedbackInput } from "./feedback";

/** The mail connection with its sender, or null when it isn't set up. */
export function mailer() {
  const { GMAIL_USER: user, GMAIL_APP_PASSWORD: pass, SMTP_URL, MAIL_FROM } = process.env;
  if (SMTP_URL && MAIL_FROM) {
    // Answers go to the Gmail, as an address that only sends has no inbox.
    return { transport: nodemailer.createTransport(SMTP_URL), sender: { from: { name: "ScrollNah", address: MAIL_FROM }, replyTo: user || undefined } };
  }
  if (!user || !pass) return null;
  return { transport: nodemailer.createTransport({ service: "gmail", auth: { user, pass } }), sender: { from: { name: "ScrollNah", address: user } } };
}

/** Marks an email as sent by a website, so "I'm on holiday" replies don't come back. */
const AUTOMATIC = { "Auto-Submitted": "auto-generated" };

export async function notifyNewFeedback(f: FeedbackInput): Promise<void> {
  const mail = mailer();
  const to = process.env.NOTIFY_EMAIL || process.env.GMAIL_USER;
  if (!mail || !to) return; // email not set up yet: the message is still saved in MongoDB
  await mail.transport.sendMail({ ...mail.sender, to, replyTo: f.email || undefined, headers: AUTOMATIC, ...feedbackEmail(f) });
}

/** The newsletter's "please confirm" email. */
export async function sendConfirmEmail(to: string, confirmLink: string): Promise<void> {
  const mail = mailer();
  if (!mail) throw new Error("Email isn't set up");
  await mail.transport.sendMail({ ...mail.sender, to, headers: AUTOMATIC, ...confirmEmail(confirmLink) });
}

/** The idea-vote link. The address isn't saved anywhere on the website. */
export async function sendVoteLinkEmail(to: string, voteLink: string, budget: number, maxPerIdea: number): Promise<void> {
  const mail = mailer();
  if (!mail) throw new Error("Email isn't set up");
  await mail.transport.sendMail({ ...mail.sender, to, headers: AUTOMATIC, ...voteEmail(voteLink, budget, maxPerIdea) });
}
