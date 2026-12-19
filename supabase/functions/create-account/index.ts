import { admin, handleIsFree } from "../_shared/admin.ts";
import { reply, replyToPreflight } from "../_shared/http.ts";
import { emailIn } from "../_shared/sign-up-token.ts";

Deno.serve(async (request) => {
	if (request.method === "OPTIONS") return replyToPreflight();
	const { token, name, handle } = await request.json().catch(() => ({}));
	if (
		typeof token !== "string" ||
		typeof name !== "string" ||
		typeof handle !== "string"
	) {
		return reply(400, { error: "invalid_tree" });
	}
	const email = await emailIn(token);
	if (email === null) return reply(410, { error: "link_expired" });
	if (!(await handleIsFree(handle))) {
		return reply(409, { error: "handle_taken" });
	}
	const newAccountId = await createAccountFor(email);
	const { data, error } = await admin.auth.admin.generateLink({
		type: "magiclink",
		email,
	});
	if (error) {
		await forget(newAccountId);
		throw error;
	}
	const planting = await plantTree({ id: data.user.id, name, handle });
	if (planting !== "planted") {
		await forget(newAccountId);
		return planting === "handle_taken"
			? reply(409, { error: "handle_taken" })
			: reply(400, { error: "invalid_tree" });
	}
	if (newAccountId === null) await confirmEmailOf(data.user.id);
	return reply(200, { token_hash: data.properties.hashed_token });
});

async function confirmEmailOf(accountId: string) {
	const { error } = await admin.auth.admin.updateUserById(accountId, {
		email_confirm: true,
	});
	if (error) throw error;
}

async function createAccountFor(email: string): Promise<string | null> {
	const { data, error } = await admin.auth.admin.createUser({
		email,
		email_confirm: true,
	});
	if (error?.code === "email_exists") return null;
	if (error) throw error;
	return data.user.id;
}

async function plantTree(tree: {
	id: string;
	name: string;
	handle: string;
}): Promise<"planted" | "handle_taken" | "invalid"> {
	const { error } = await admin.from("profiles").insert(tree);
	if (error === null) return "planted";
	if (error.code === "23505" && error.message.includes("profiles_pkey")) {
		return "planted";
	}
	if (error.code === "23505") return "handle_taken";
	if (error.code === "23514") return "invalid";
	throw error;
}

async function forget(newAccountId: string | null) {
	if (newAccountId === null) return;
	await admin.auth.admin.deleteUser(newAccountId);
}
