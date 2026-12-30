import { forward } from "@/lib/server/forward";
import { NextRequest, NextResponse } from "next/server";
import { backendHeaders, forwardBackendCookies, getBackendUrl } from "@/lib/server/backend-proxy";

type Context = { params: Promise<{ studentId: string }> };

export async function GET(request: NextRequest, context: Context) {
  const backendUrl = getBackendUrl();
  if (!backendUrl) return NextResponse.json({ message: "Student service is not configured." }, { status: 503 });
  try {
    const { studentId } = await context.params;
    const response = await fetch(`${backendUrl}/api/admin/students/${encodeURIComponent(studentId)}`, {
      headers: backendHeaders(request), cache: "no-store",
    });
    const result = new NextResponse(await response.text(), {
      status: response.status,
      headers: { "Content-Type": response.headers.get("Content-Type") || "application/json", "Cache-Control": "no-store" },
    });
    return forwardBackendCookies(response, result);
  } catch {
    return NextResponse.json({ message: "Unable to connect to the student service." }, { status: 502 });
  }
}

export async function PUT(request: Request, context: { params: Promise<{ studentId: string }> }) {
  const { studentId } = await context.params;
  return forward(request, `/api/admin/students/${encodeURIComponent(studentId)}`);
}
