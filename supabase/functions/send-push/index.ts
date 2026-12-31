import { admin } from "../_shared/admin.ts";
import { required } from "../_shared/env.ts";
import { reply } from "../_shared/http.ts";
import {
	type PushMessage,
	type PushSubscription,
	sendPush,
} from "../_shared/push.ts";

declare const EdgeRuntime: { waitUntil(work: Promise<unknown>): void };

type Actor = { id: string; name: string; handle: string };
type Leaf = { id: string; body: string };
type PushRequest =
	| {
			event: "reply" | "like" | "share" | "new_leaf";
			actor: Actor;
			leaf: Leaf;
			subscriptions: PushSubscription[];
	  }
	| { event: "follow"; actor: Actor; subscriptions: PushSubscription[] };

Deno.serve(async (request) => {
	if (
		request.headers.get("X-Send-Push-Secret") !== required("SEND_PUSH_SECRET")
	) {
		return reply(401, { error: "wrong_secret" });
	}
	const asked: PushRequest = await request.json();
	EdgeRuntime.waitUntil(sendToAll(asked.subscriptions, messageAbout(asked)));
	return reply(202, {});
});

function messageAbout(asked: PushRequest): PushMessage {
	const { event, actor } = asked;
	switch (event) {
		case "reply":
			return {
				title: `${actor.name} replied to your Leaf`,
				body: asked.leaf.body,
				page: leafPage(asked.leaf),
				tag: `reply:${asked.leaf.id}`,
			};
		case "like":
			return {
				title: `${actor.name} liked your Leaf`,
				body: asked.leaf.body,
				page: leafPage(asked.leaf),
				tag: `like:${actor.id}:${asked.leaf.id}`,
			};
		case "share":
			return {
				title: `${actor.name} shared your Leaf`,
				body: asked.leaf.body,
				page: leafPage(asked.leaf),
				tag: `share:${actor.id}:${asked.leaf.id}`,
			};
		case "new_leaf":
			return {
				title: `New Leaf from ${actor.name}`,
				body: asked.leaf.body,
				page: leafPage(asked.leaf),
				tag: `new_leaf:${asked.leaf.id}`,
			};
		case "follow":
			return {
				title: `${actor.name} followed you`,
				body: `@${actor.handle}`,
				page: `?${new URLSearchParams({ tree: actor.handle })}`,
				tag: `follow:${actor.id}`,
			};
	}
}

function leafPage(leaf: Leaf): string {
	return `?${new URLSearchParams({ leaf: leaf.id })}`;
}

async function sendToAll(
	subscriptions: PushSubscription[],
	message: PushMessage,
) {
	await Promise.all(
		subscriptions.map(async (subscription) => {
			try {
				const result = await sendPush(subscription, message);
				if (result === "subscription_ended") {
					await forget(subscription);
				}
			} catch (error) {
				console.error("A push notification could not be sent", error);
			}
		}),
	);
}

async function forget(subscription: PushSubscription) {
	const { error } = await admin
		.from("push_subscriptions")
		.delete()
		.eq("endpoint", subscription.endpoint);
	if (error) throw error;
}
