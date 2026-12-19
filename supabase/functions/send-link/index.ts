import { accountExists, admin } from "../_shared/admin.ts";
import { appPage, reply, replyToPreflight } from "../_shared/http.ts";
import { sendMail } from "../_shared/mail.ts";
import { signUpTokenFor } from "../_shared/sign-up-token.ts";

Deno.serve(async (request) => {
	if (request.method === "OPTIONS") return replyToPreflight();
	const { email } = await request.json().catch(() => ({}));
	if (typeof email !== "string" || !email.includes("@")) {
		return reply(400, { error: "invalid_email" });
	}
	const address = email.trim();
	if (await accountExists(address)) {
		await sendSignInLink(address);
	} else {
		await sendSignUpLink(address);
	}
	return reply(200, {});
});

async function sendSignInLink(address: string) {
	const { data, error } = await admin.auth.admin.generateLink({
		type: "magiclink",
		email: address,
	});
	if (error) throw error;
	const link = appPage({ sign_in: data.properties.hashed_token });
	await sendMail({
		to: address,
		subject: "Your Leafarium sign-in link",
		text: [
			"Open this link to sign in to Leafarium:",
			"",
			link,
			"",
			"The link works once and expires in one hour.",
			"If you did not ask for it, you can ignore this email.",
		].join("\n"),
	});
}

async function sendSignUpLink(address: string) {
	const link = appPage({ sign_up: await signUpTokenFor(address) });
	await sendMail({
		to: address,
		subject: "Create your Leafarium account",
		text: [
			"Open this link to choose your name and handle and create your Leafarium account:",
			"",
			link,
			"",
			"The link expires in one hour. Nothing is saved until you create the account.",
			"If you did not ask for it, you can ignore this email.",
		].join("\n"),
	});
}
