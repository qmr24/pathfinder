import { NextRequest, NextResponse } from "next/server";
import { backendHeaders, forwardBackendCookies, getBackendUrl } from "@/lib/server/backend-proxy";

async function forward(request: NextRequest, method: "GET" | "POST") {
  const backendUrl = getBackendUrl();
  if (!backendUrl) {
    return NextResponse.json({ message: "Academic service is not configured." }, { status: 503 });
  }
  try {
    const response = await fetch(`${backendUrl}/api/admin/assessments`, {
      method,
      headers: backendHeaders(request),
      ...(method === "POST" ? { body: await request.text() } : {}),
      cache: "no-store",
    });
    const result = new NextResponse(await response.text(), {
      status: response.status,
      headers: {
        "Content-Type": response.headers.get("Content-Type") || "application/json",
        "Cache-Control": "no-store",
      },
    });
    return forwardBackendCookies(response, result);
  } catch {
    return NextResponse.json({ message: "Unable to connect to the academic service." }, { status: 502 });
  }
}

export function GET(request: NextRequest) {
  return forward(request, "GET");
}

export function POST(request: NextRequest) {
  return forward(request, "POST");
}
