import { NextRequest, NextResponse } from "next/server";
import { backendHeaders, forwardBackendCookies, getBackendUrl } from "@/lib/server/backend-proxy";

type Context = { params: Promise<{ studentId: string }> };

async function forward(request: NextRequest, context: Context, method: "GET" | "PUT") {
  const backendUrl = getBackendUrl();
  if (!backendUrl) return NextResponse.json({ message: "Enrolment service is not configured." }, { status: 503 });
  try {
    const { studentId } = await context.params;
    const response = await fetch(`${backendUrl}/api/admin/students/${encodeURIComponent(studentId)}/enrolments`, {
      method, headers: backendHeaders(request),
      ...(method === "PUT" ? { body: await request.text() } : {}), cache: "no-store",
    });
    const result = new NextResponse(await response.text(), {
      status: response.status,
      headers: { "Content-Type": response.headers.get("Content-Type") || "application/json", "Cache-Control": "no-store" },
    });
    return forwardBackendCookies(response, result);
  } catch {
    return NextResponse.json({ message: "Unable to connect to the enrolment service." }, { status: 502 });
  }
}

export function GET(request: NextRequest, context: Context) { return forward(request, context, "GET"); }
export function PUT(request: NextRequest, context: Context) { return forward(request, context, "PUT"); }
