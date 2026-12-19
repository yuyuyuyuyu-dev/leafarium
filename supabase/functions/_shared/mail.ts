import nodemailer from "npm:nodemailer@10.6.8";
import { required } from "./env.ts";

const port = Number(required("SMTP_PORT"));
const user = Deno.env.get("SMTP_USER");

const transport = nodemailer.createTransport({
	host: required("SMTP_HOST"),
	port,
	secure: port === 465,
	auth: user ? { user, pass: required("SMTP_PASS") } : undefined,
});

export async function sendMail(mail: {
	to: string;
	subject: string;
	text: string;
}) {
	await transport.sendMail({ from: required("MAIL_FROM"), ...mail });
}
