// Supabase Edge Function: delete-account (#55)
// Permanently deletes the authenticated caller's uploaded avatars, public schema data
// (via public.delete_my_account_data), and Supabase Auth user record.
//
// Deploy with:
//   supabase functions deploy delete-account
//
// Required environment variables (automatically provided by hosted Supabase):
//   SUPABASE_URL
//   SUPABASE_ANON_KEY
//   SUPABASE_SERVICE_ROLE_KEY

import { createClient, type SupabaseClient } from "npm:@supabase/supabase-js@2";

const corsHeaders: Record<string, string> = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, DELETE, OPTIONS",
};

const AVATARS_BUCKET = "avatars";
const LIST_PAGE_SIZE = 100;
const REMOVE_BATCH_SIZE = 100;

function jsonResponse(body: Record<string, unknown>, status: number): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

async function listAllPathsUnderPrefix(
  adminClient: SupabaseClient,
  bucket: string,
  prefix: string,
): Promise<string[]> {
  const paths: string[] = [];
  let offset = 0;

  while (true) {
    const { data, error } = await adminClient.storage.from(bucket).list(prefix, {
      limit: LIST_PAGE_SIZE,
      offset,
    });
    if (error) {
      throw new Error(`Failed to list storage objects under ${prefix}: ${error.message}`);
    }
    const items = data ?? [];
    for (const item of items) {
      const childPath = `${prefix}/${item.name}`;
      if (item.id === null) {
        const nested = await listAllPathsUnderPrefix(adminClient, bucket, childPath);
        paths.push(...nested);
      } else {
        paths.push(childPath);
      }
    }
    if (items.length < LIST_PAGE_SIZE) {
      break;
    }
    offset += items.length;
  }

  return paths;
}

async function deleteUserAvatars(adminClient: SupabaseClient, userId: string): Promise<number> {
  const objectPaths = await listAllPathsUnderPrefix(adminClient, AVATARS_BUCKET, userId);
  if (objectPaths.length === 0) {
    return 0;
  }

  for (let i = 0; i < objectPaths.length; i += REMOVE_BATCH_SIZE) {
    const batch = objectPaths.slice(i, i + REMOVE_BATCH_SIZE);
    const { error } = await adminClient.storage.from(AVATARS_BUCKET).remove(batch);
    if (error) {
      throw new Error(`Failed to remove avatar objects: ${error.message}`);
    }
  }
  return objectPaths.length;
}

Deno.serve(async (req: Request): Promise<Response> => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (req.method !== "POST" && req.method !== "DELETE") {
    return jsonResponse({ error: "Method not allowed." }, 405);
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
  const supabaseAnonKey = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
  if (!supabaseUrl || !supabaseAnonKey || !serviceRoleKey) {
    return jsonResponse({ error: "Account deletion service is misconfigured." }, 500);
  }

  const authHeader = req.headers.get("Authorization") ?? "";
  const tokenMatch = authHeader.match(/^Bearer\s+(.+)$/i);
  const accessToken = tokenMatch?.[1]?.trim() ?? "";
  if (!accessToken) {
    return jsonResponse({ error: "Authentication required." }, 401);
  }

  const adminClient = createClient(supabaseUrl, serviceRoleKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });

  // Always derive the account ID from the verified JWT, never from the request body.
  const { data: userData, error: userError } = await adminClient.auth.getUser(accessToken);
  if (userError || !userData?.user?.id) {
    return jsonResponse({ error: "Invalid or expired session." }, 401);
  }
  const userId = userData.user.id;

  try {
    // 1. Delete uploaded avatar objects from Storage before deleting profile/auth rows.
    const removedAvatars = await deleteUserAvatars(adminClient, userId);

    // 2. Delete all user-owned public schema rows using the caller-scoped JWT.
    const userClient = createClient(supabaseUrl, supabaseAnonKey, {
      global: { headers: { Authorization: `Bearer ${accessToken}` } },
      auth: { persistSession: false, autoRefreshToken: false },
    });
    const { error: rpcError } = await userClient.rpc("delete_my_account_data");
    if (rpcError) {
      throw new Error(`Failed to delete account data: ${rpcError.message}`);
    }

    // 3. Delete the Supabase Auth user record (revokes sessions & cascades remaining FKs).
    const { error: deleteUserError } = await adminClient.auth.admin.deleteUser(userId);
    if (deleteUserError) {
      throw new Error(`Failed to delete auth user: ${deleteUserError.message}`);
    }

    return jsonResponse({ deleted: true, removedAvatars }, 200);
  } catch (err) {
    const message = err instanceof Error ? err.message : "Failed to delete account.";
    console.error("delete-account failed:", message);
    return jsonResponse({ error: message }, 500);
  }
});
