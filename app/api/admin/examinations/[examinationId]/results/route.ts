import { NextRequest, NextResponse } from "next/server";
import { backendHeaders, forwardBackendCookies, getBackendUrl } from "@/lib/server/backend-proxy";

type Context = { params: Promise<{ examinationId: string }> };

async function forward(request: NextRequest, context: Context, method: "GET" | "POST") {
  const backendUrl = getBackendUrl();
  if (!backendUrl) return NextResponse.json({ message: "Exam service is not configured." }, { status: 503 });
  try {
    const { examinationId } = await context.params;
    const response = await fetch(`${backendUrl}/api/admin/examinations/${encodeURIComponent(examinationId)}/results`, {
      method, headers: backendHeaders(request),
      ...(method === "POST" ? { body: await request.text() } : {}), cache: "no-store",
    });
    const result = new NextResponse(await response.text(), { status: response.status, headers: { "Content-Type": response.headers.get("Content-Type") || "application/json", "Cache-Control": "no-store" } });
    return forwardBackendCookies(response, result);
  } catch {
    return NextResponse.json({ message: "Unable to connect to the exam service." }, { status: 502 });
  }
}

export function GET(request: NextRequest, context: Context) { return forward(request, context, "GET"); }
export function POST(request: NextRequest, context: Context) { return forward(request, context, "POST"); }
