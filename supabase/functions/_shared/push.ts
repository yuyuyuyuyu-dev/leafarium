import { generateRequestDetails, setVapidDetails } from "npm:web-push@4.0.0";
import { required } from "./env.ts";

const secondsToKeepTrying = 24 * 60 * 60;

setVapidDetails(
	required("VAPID_SUBJECT"),
	required("VAPID_PUBLIC_KEY"),
	required("VAPID_PRIVATE_KEY"),
);

export type PushSubscription = {
	endpoint: string;
	keys: { p256dh: string; auth: string };
};

export type PushMessage = {
	title: string;
	body: string;
	page: string;
	tag: string;
};

export async function sendPush(
	subscription: PushSubscription,
	message: PushMessage,
): Promise<"sent" | "subscription_ended"> {
	const { endpoint, method, headers, body } = generateRequestDetails(
		subscription,
		JSON.stringify(message),
		{ TTL: secondsToKeepTrying },
	);
	const response = await fetch(endpoint, { method, headers, body });
	const answer = await response.text();
	if (response.status === 404 || response.status === 410) {
		return "subscription_ended";
	}
	if (!response.ok) {
		throw new Error(`The push service answered ${response.status}: ${answer}`);
	}
	return "sent";
}
