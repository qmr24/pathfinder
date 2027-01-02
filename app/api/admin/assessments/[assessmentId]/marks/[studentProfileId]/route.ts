import { NextRequest, NextResponse } from "next/server";
import { backendHeaders, forwardBackendCookies, getBackendUrl } from "@/lib/server/backend-proxy";

type Context = { params: Promise<{ assessmentId: string; studentProfileId: string }> };

export async function PUT(request: NextRequest, context: Context) {
  const backendUrl = getBackendUrl();
  if (!backendUrl) return NextResponse.json({ message: "Academic service is not configured." }, { status: 503 });
  try {
    const { assessmentId, studentProfileId } = await context.params;
    const response = await fetch(`${backendUrl}/api/admin/assessments/${encodeURIComponent(assessmentId)}/marks/${encodeURIComponent(studentProfileId)}`, {
      method: "PUT", headers: backendHeaders(request), body: await request.text(), cache: "no-store",
    });
    const result = new NextResponse(await response.text(), { status: response.status, headers: { "Content-Type": response.headers.get("Content-Type") || "application/json", "Cache-Control": "no-store" } });
    return forwardBackendCookies(response, result);
  } catch {
    return NextResponse.json({ message: "Unable to connect to the academic service." }, { status: 502 });
  }
}
