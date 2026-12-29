import { NextRequest, NextResponse } from "next/server";
import { backendHeaders, forwardBackendCookies, getBackendUrl } from "@/lib/server/backend-proxy";

type Context = { params: Promise<{ id: string }> };

export async function PATCH(request: NextRequest, context: Context) {
  const backendUrl = getBackendUrl();
  if (!backendUrl) return NextResponse.json({ message: "Announcement service is not configured." }, { status: 503 });
  try {
    const { id } = await context.params;
    const response = await fetch(`${backendUrl}/api/admin/announcements/${encodeURIComponent(id)}/publication`, { method: "PATCH", headers: backendHeaders(request), body: await request.text(), cache: "no-store" });
    const result = new NextResponse(await response.text(), { status: response.status, headers: { "Content-Type": response.headers.get("Content-Type") || "application/json", "Cache-Control": "no-store" } });
    return forwardBackendCookies(response, result);
  } catch {
    return NextResponse.json({ message: "Unable to connect to announcement service." }, { status: 502 });
  }
}
