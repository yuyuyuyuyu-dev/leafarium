import { createClient } from "npm:@supabase/supabase-js@2.120.1";
import { required } from "./env.ts";

export const admin = createClient(
	required("SUPABASE_URL"),
	JSON.parse(required("SUPABASE_SECRET_KEYS")).default,
	{ auth: { autoRefreshToken: false, persistSession: false } },
);

export async function accountExists(email: string): Promise<boolean> {
	const { data, error } = await admin.rpc("account_exists", { email });
	if (error) throw error;
	return data;
}

export async function handleIsFree(handle: string): Promise<boolean> {
	const { data, error } = await admin.rpc("handle_is_free", { handle });
	if (error) throw error;
	return data;
}
