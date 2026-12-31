import { assertEquals } from "jsr:@std/assert@1.0.19";
import { Buffer } from "node:buffer";
import { createECDH, randomBytes } from "node:crypto";
import { decrypt } from "http_ece";
import postgres from "postgres";

const sendPushUrl = "http://127.0.0.1:54321/functions/v1/send-push";
const database = postgres(
	"postgresql://postgres:postgres@127.0.0.1:54322/postgres",
);

Deno.test.afterAll(async () => {
	await database`delete from auth.users where email like '%@push.leafarium.test'`;
	await database.end();
});

Deno.test("should push a reply to the Tree it answers", async () => {
	// Arrange
	await using browser = new FakeBrowser();
	const mina = await plantTree("Mina");
	const arisu = await plantTree("Arisu");
	const leafId = await grow({ treeId: mina.id, body: "Grown by Mina" });
	await browser.subscribe(mina.id);

	// Act
	const replyId = await grow({
		treeId: arisu.id,
		body: "Reply by Arisu",
		repliedLeafId: leafId,
	});

	// Assert
	assertEquals(await browser.nextNotification(), {
		title: "Arisu replied to your Leaf",
		body: "Reply by Arisu",
		page: `?leaf=${replyId}`,
		tag: `reply:${replyId}`,
	});
});

Deno.test("should push a like and a share with the Leaf they are about", async () => {
	// Arrange
	await using browser = new FakeBrowser();
	const mina = await plantTree("Mina");
	const arisu = await plantTree("Arisu");
	const leafId = await grow({ treeId: mina.id, body: "Grown by Mina" });
	await browser.subscribe(mina.id);

	// Act
	await database`insert into public.likes (tree_id, leaf_id) values (${arisu.id}, ${leafId})`;
	const like = await browser.nextNotification();
	await database`insert into public.shares (tree_id, leaf_id) values (${arisu.id}, ${leafId})`;
	const share = await browser.nextNotification();

	// Assert
	assertEquals(like, {
		title: "Arisu liked your Leaf",
		body: "Grown by Mina",
		page: `?leaf=${leafId}`,
		tag: `like:${arisu.id}:${leafId}`,
	});
	assertEquals(share, {
		title: "Arisu shared your Leaf",
		body: "Grown by Mina",
		page: `?leaf=${leafId}`,
		tag: `share:${arisu.id}:${leafId}`,
	});
});

Deno.test("should push a new follower and then its new Leaf", async () => {
	// Arrange
	await using browserOfMina = new FakeBrowser();
	await using browserOfArisu = new FakeBrowser();
	const mina = await plantTree("Mina");
	const arisu = await plantTree("Arisu");
	await browserOfMina.subscribe(mina.id);
	await browserOfArisu.subscribe(arisu.id);

	// Act
	await database`insert into public.follows (follower_id, followed_id) values (${arisu.id}, ${mina.id})`;
	const follow = await browserOfMina.nextNotification();
	const leafId = await grow({
		treeId: mina.id,
		body: "A long Leaf. ".repeat(500),
	});
	const newLeaf = await browserOfArisu.nextNotification();

	// Assert
	assertEquals(follow, {
		title: "Arisu followed you",
		body: `@${arisu.handle}`,
		page: `?tree=${arisu.handle}`,
		tag: `follow:${arisu.id}`,
	});
	assertEquals(newLeaf, {
		title: "New Leaf from Mina",
		body: "A long Leaf. ".repeat(500).slice(0, 200),
		page: `?leaf=${leafId}`,
		tag: `new_leaf:${leafId}`,
	});
});

Deno.test("should forget a browser that ended its subscription", async () => {
	// Arrange
	await using browser = new FakeBrowser();
	browser.subscriptionEnded = true;
	const mina = await plantTree("Mina");
	const arisu = await plantTree("Arisu");
	await browser.subscribe(mina.id);

	// Act
	await database`insert into public.follows (follower_id, followed_id) values (${arisu.id}, ${mina.id})`;

	// Assert
	await browser.nextNotification();
	await waitUntil(async () => (await subscriptionCount(mina.id)) === 0);
});

Deno.test("should refuse a request without the secret", async () => {
	// Act
	const response = await fetch(sendPushUrl, {
		method: "POST",
		headers: { "Content-Type": "application/json" },
		body: JSON.stringify({ event: "follow", subscriptions: [] }),
	});

	// Assert
	assertEquals(
		{ status: response.status, body: await response.json() },
		{ status: 401, body: { error: "wrong_secret" } },
	);
});

class FakeBrowser {
	subscriptionEnded = false;
	private readonly keys = createECDH("prime256v1");
	private readonly publicKey = this.keys.generateKeys("base64url");
	private readonly auth = randomBytes(16).toString("base64url");
	private readonly received: Uint8Array[] = [];
	private readonly pushService = Deno.serve(
		{ hostname: "0.0.0.0", port: 0, onListen: () => {} },
		async (request) => {
			this.received.push(await request.bytes());
			return new Response(null, { status: this.subscriptionEnded ? 410 : 201 });
		},
	);

	async subscribe(treeId: string) {
		const endpoint = `http://host.docker.internal:${this.pushService.addr.port}/${crypto.randomUUID()}`;
		await database`
			insert into public.push_subscriptions (endpoint, tree_id, p256dh, auth)
			values (${endpoint}, ${treeId}, ${this.publicKey}, ${this.auth})`;
	}

	async nextNotification(): Promise<unknown> {
		await waitUntil(async () => this.received.length > 0);
		const encrypted = this.received.shift() ?? new Uint8Array();
		const decrypted = decrypt(Buffer.from(encrypted), {
			version: "aes128gcm",
			privateKey: this.keys,
			authSecret: this.auth,
		});
		return JSON.parse(decrypted.toString());
	}

	async [Symbol.asyncDispose]() {
		await this.pushService.shutdown();
	}
}

async function plantTree(
	name: string,
): Promise<{ id: string; handle: string }> {
	const id = crypto.randomUUID();
	const handle = `t_${id.replaceAll("-", "").slice(0, 20)}`;
	await database`
		insert into auth.users (id, aud, role, email, is_anonymous)
		values (${id}, 'authenticated', 'authenticated', ${`${id}@push.leafarium.test`}, false)`;
	await database`insert into public.profiles (id, handle, name) values (${id}, ${handle}, ${name})`;
	return { id, handle };
}

async function grow(leaf: {
	treeId: string;
	body: string;
	repliedLeafId?: string;
}): Promise<string> {
	const [{ id }] = await database`
		insert into public.leaves (tree_id, body, replied_leaf_id)
		values (${leaf.treeId}, ${leaf.body}, ${leaf.repliedLeafId ?? null})
		returning id`;
	return id;
}

async function subscriptionCount(treeId: string): Promise<number> {
	const [{ count }] =
		await database`select count(*)::int as count from public.push_subscriptions where tree_id = ${treeId}`;
	return count;
}

async function waitUntil(condition: () => Promise<boolean>) {
	const deadline = Date.now() + 15_000;
	while (!(await condition())) {
		if (Date.now() > deadline) throw new Error("Waited too long");
		await new Promise((resolve) => setTimeout(resolve, 50));
	}
}
