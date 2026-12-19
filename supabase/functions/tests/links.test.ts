import { assertEquals, assertMatch } from "jsr:@std/assert@1.0.19";
import postgres from "npm:postgres@4.3.0";

const functionsUrl = "http://127.0.0.1:54321/functions/v1";
const authUrl = "http://127.0.0.1:54321/auth/v1";
const mailpitUrl = "http://127.0.0.1:54324/api/v1";
const database = postgres(
	"postgresql://postgres:postgres@127.0.0.1:54322/postgres",
);

Deno.test.afterAll(async () => {
	await database`delete from auth.users where email like '%@links.leafarium.test'`;
	await database.end();
});

Deno.test("should email a sign-up link to a new address without saving it", async () => {
	// Arrange
	const address = newAddress();

	// Act
	const response = await call("send-link", { email: address });

	// Assert
	assertEquals(response.status, 200);
	assertEquals(
		(await latestMailTo(address)).subject,
		"Create your Leafarium account",
	);
	assertEquals(await accountCount(address), 0);
});

Deno.test("should answer an existing account the same way as a new address", async () => {
	// Arrange
	const existing = await accountWithTree();
	const address = newAddress();

	// Act
	const toExisting = await call("send-link", { email: existing.address });
	const toNew = await call("send-link", { email: address });

	// Assert
	assertEquals(
		{ status: toExisting.status, body: await toExisting.text() },
		{ status: toNew.status, body: await toNew.text() },
	);
});

Deno.test("should email a sign-in link to an existing account", async () => {
	// Arrange
	const existing = await accountWithTree();

	// Act
	await call("send-link", { email: existing.address });

	// Assert
	const mail = await latestMailTo(existing.address);
	assertEquals(mail.subject, "Your Leafarium sign-in link");
	assertEquals(
		await signedInEmail(linkParameter(mail.text, "sign_in")),
		existing.address,
	);
});

Deno.test("should create the account with the chosen Tree when the sign-up link is followed", async () => {
	// Arrange
	const address = newAddress();
	const handle = newHandle();
	await call("send-link", { email: address });
	const token = linkParameter((await latestMailTo(address)).text, "sign_up");

	// Act
	const response = await call("create-account", {
		token,
		name: "Arisu Tachibana",
		handle,
	});

	// Assert
	const { token_hash } = await response.json();
	assertEquals(await signedInEmail(token_hash), address);
	assertEquals(await treeOf(address), { name: "Arisu Tachibana", handle });
});

Deno.test("should finish an account that was left without a Tree", async () => {
	// Arrange
	const address = newAddress();
	await database`
		insert into auth.users (
			id, instance_id, aud, role, email, is_anonymous, created_at, updated_at,
			confirmation_token, recovery_token, email_change_token_new, email_change,
			email_change_token_current, phone_change, phone_change_token, reauthentication_token
		)
		values (
			gen_random_uuid(), '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', ${address}, false, now(), now(),
			'', '', '', '', '', '', '', ''
		)`;
	await call("send-link", { email: address });
	const token = linkParameter((await latestMailTo(address)).text, "sign_up");
	await (
		await call("create-account", { token, name: "Late", handle: newHandle() })
	).body?.cancel();

	// Act
	await call("send-link", { email: address });

	// Assert
	assertEquals(
		(await latestMailTo(address)).subject,
		"Your Leafarium sign-in link",
	);
});

Deno.test("should not save the address when the chosen handle is taken", async () => {
	// Arrange
	const existing = await accountWithTree();
	const address = newAddress();
	await call("send-link", { email: address });
	const token = linkParameter((await latestMailTo(address)).text, "sign_up");

	// Act
	const response = await call("create-account", {
		token,
		name: "Mina",
		handle: existing.handle.toUpperCase(),
	});

	// Assert
	assertEquals(
		{ status: response.status, body: await response.json() },
		{ status: 409, body: { error: "handle_taken" } },
	);
	assertEquals(await accountCount(address), 0);
});

Deno.test("should refuse a sign-up link that was changed", async () => {
	// Arrange
	const address = newAddress();
	await call("send-link", { email: address });
	const token = linkParameter((await latestMailTo(address)).text, "sign_up");
	const [, signature] = token.split(".");
	const changedPayload = btoa(
		JSON.stringify({ email: newAddress(), expires_at: Date.now() + 60_000 }),
	)
		.replaceAll("=", "")
		.replaceAll("+", "-")
		.replaceAll("/", "_");

	// Act
	const response = await call("create-account", {
		token: `${changedPayload}.${signature}`,
		name: "Mina",
		handle: newHandle(),
	});

	// Assert
	assertEquals(
		{ status: response.status, body: await response.json() },
		{ status: 410, body: { error: "link_expired" } },
	);
});

function newAddress(): string {
	return `${crypto.randomUUID()}@links.leafarium.test`;
}

function newHandle(): string {
	return `t_${crypto.randomUUID().replaceAll("-", "").slice(0, 20)}`;
}

function call(name: string, body: object): Promise<Response> {
	return fetch(`${functionsUrl}/${name}`, {
		method: "POST",
		headers: { "Content-Type": "application/json" },
		body: JSON.stringify(body),
	});
}

async function accountWithTree(): Promise<{ address: string; handle: string }> {
	const address = newAddress();
	const handle = newHandle();
	await call("send-link", { email: address });
	const token = linkParameter((await latestMailTo(address)).text, "sign_up");
	await (
		await call("create-account", { token, name: "Existing", handle })
	).body?.cancel();
	return { address, handle };
}

async function latestMailTo(
	address: string,
): Promise<{ subject: string; text: string }> {
	const found = await (
		await fetch(
			`${mailpitUrl}/search?query=${encodeURIComponent(`to:"${address}"`)}`,
		)
	).json();
	const message = await (
		await fetch(`${mailpitUrl}/message/${found.messages[0].ID}`)
	).json();
	return { subject: message.Subject, text: message.Text };
}

function linkParameter(text: string, name: string): string {
	assertMatch(text, new RegExp(`${name}=`));
	return (
		new URL(text.match(/https?:\/\/\S+/)?.[0] ?? "").searchParams.get(name) ??
		""
	);
}

async function signedInEmail(tokenHash: string): Promise<string> {
	const response = await fetch(`${authUrl}/verify`, {
		method: "POST",
		headers: {
			"Content-Type": "application/json",
			apikey: await publishableKey(),
		},
		body: JSON.stringify({ type: "magiclink", token_hash: tokenHash }),
	});
	return (await response.json()).user.email;
}

async function publishableKey(): Promise<string> {
	const status = await new Deno.Command("npm", {
		args: ["run", "--silent", "supabase", "--", "status", "--output", "json"],
		stderr: "null",
	}).output();
	return JSON.parse(new TextDecoder().decode(status.stdout)).PUBLISHABLE_KEY;
}

async function accountCount(address: string): Promise<number> {
	const [{ count }] =
		await database`select count(*)::int as count from auth.users where email = ${address}`;
	return count;
}

async function treeOf(
	address: string,
): Promise<{ name: string; handle: string }> {
	const [tree] = await database`
		select p.name, p.handle
		from public.profiles p
		join auth.users u on u.id = p.id
		where u.email = ${address}`;
	return { name: tree.name, handle: tree.handle };
}
