import { NextRequest, NextResponse } from "next/server";
import { backendHeaders, forwardBackendCookies, getBackendUrl } from "@/lib/server/backend-proxy";

export async function GET(request: NextRequest) {
  const backendUrl = getBackendUrl();
  if (!backendUrl) return NextResponse.json({ message: "Student profile service is not configured." }, { status: 503 });
  try {
    const response = await fetch(`${backendUrl}/api/student/profile`, {
      headers: backendHeaders(request), cache: "no-store",
    });
    const result = new NextResponse(await response.text(), {
      status: response.status,
      headers: { "Content-Type": response.headers.get("Content-Type") || "application/json", "Cache-Control": "no-store" },
    });
    return forwardBackendCookies(response, result);
  } catch {
    return NextResponse.json({ message: "Unable to connect to the student profile service." }, { status: 502 });
  }
}
