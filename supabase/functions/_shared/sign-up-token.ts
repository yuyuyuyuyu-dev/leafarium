import {
	decodeBase64Url,
	encodeBase64Url,
} from "jsr:@std/encoding@1.0.11/base64url";
import { required } from "./env.ts";

const lifetimeMilliseconds = 60 * 60 * 1000;

export async function signUpTokenFor(email: string): Promise<string> {
	const payload = encodeBase64Url(
		JSON.stringify({ email, expires_at: Date.now() + lifetimeMilliseconds }),
	);
	return `${payload}.${encodeBase64Url(await signatureOf(payload))}`;
}

export async function emailIn(token: string): Promise<string | null> {
	try {
		const [payload, signature] = token.split(".");
		const genuine = await crypto.subtle.verify(
			"HMAC",
			await signingKey(),
			decodeBase64Url(signature),
			new TextEncoder().encode(payload),
		);
		if (!genuine) return null;
		const { email, expires_at } = JSON.parse(
			new TextDecoder().decode(decodeBase64Url(payload)),
		);
		return Date.now() < expires_at ? email : null;
	} catch {
		return null;
	}
}

async function signatureOf(payload: string): Promise<ArrayBuffer> {
	return crypto.subtle.sign(
		"HMAC",
		await signingKey(),
		new TextEncoder().encode(payload),
	);
}

function signingKey(): Promise<CryptoKey> {
	return crypto.subtle.importKey(
		"raw",
		new TextEncoder().encode(required("SIGN_UP_LINK_SECRET")),
		{ name: "HMAC", hash: "SHA-256" },
		false,
		["sign", "verify"],
	);
}
