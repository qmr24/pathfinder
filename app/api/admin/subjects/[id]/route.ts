import { NextRequest, NextResponse } from "next/server";
import { backendHeaders, forwardBackendCookies, getBackendUrl } from "@/lib/server/backend-proxy";

type Context = { params: Promise<{ id: string }> };

async function forward(request: NextRequest, context: Context, method: "PUT" | "PATCH") {
  const backendUrl = getBackendUrl();
  if (!backendUrl) return NextResponse.json({ message: "Subject service is not configured." }, { status: 503 });
  try {
    const { id } = await context.params;
    const path = method === "PATCH" ? `/api/admin/subjects/${id}/status` : `/api/admin/subjects/${id}`;
    const response = await fetch(`${backendUrl}${path}`, {
      method,
      headers: backendHeaders(request),
      body: await request.text(),
      cache: "no-store",
    });
    const result = new NextResponse(await response.text(), {
      status: response.status,
      headers: { "Content-Type": response.headers.get("Content-Type") || "application/json", "Cache-Control": "no-store" },
    });
    return forwardBackendCookies(response, result);
  } catch {
    return NextResponse.json({ message: "Unable to connect to the subject service." }, { status: 502 });
  }
}

export function PUT(request: NextRequest, context: Context) { return forward(request, context, "PUT"); }
export function PATCH(request: NextRequest, context: Context) { return forward(request, context, "PATCH"); }
