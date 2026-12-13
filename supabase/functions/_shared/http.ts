import { required } from "./env.ts";

const corsHeaders = {
	"Access-Control-Allow-Origin": "*",
	"Access-Control-Allow-Headers":
		"authorization, x-client-info, apikey, content-type",
	"Access-Control-Allow-Methods": "POST, OPTIONS",
};

export function reply(status: number, body: object): Response {
	return new Response(JSON.stringify(body), {
		status,
		headers: { ...corsHeaders, "Content-Type": "application/json" },
	});
}

export function replyToPreflight(): Response {
	return new Response(null, { headers: corsHeaders });
}

export function appPage(query: Record<string, string>): string {
	const page = new URL(required("APP_URL"));
	for (const [name, value] of Object.entries(query)) {
		page.searchParams.set(name, value);
	}
	return page.href;
}
