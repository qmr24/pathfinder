import { NextRequest, NextResponse } from "next/server";
import { backendHeaders, forwardBackendCookies, getBackendUrl } from "@/lib/server/backend-proxy";

type Context = { params: Promise<{ studentId: string }> };

export async function POST(request: NextRequest, context: Context) {
  const backendUrl = getBackendUrl();
  if (!backendUrl) return NextResponse.json({ message: "Registration service is not configured." }, { status: 503 });
  try {
    const { studentId } = await context.params;
    const response = await fetch(`${backendUrl}/api/admin/registrations/${encodeURIComponent(studentId)}/review`, {
      method: "POST", headers: backendHeaders(request), body: await request.text(), cache: "no-store",
    });
    const result = new NextResponse(await response.text(), { status: response.status, headers: { "Content-Type": response.headers.get("Content-Type") || "application/json", "Cache-Control": "no-store" } });
    return forwardBackendCookies(response, result);
  } catch {
    return NextResponse.json({ message: "Unable to connect to registration service." }, { status: 502 });
  }
}
