import { NextRequest, NextResponse } from "next/server";
import { backendHeaders, forwardBackendCookies, getBackendUrl } from "@/lib/server/backend-proxy";

async function forward(request: NextRequest, method: "GET" | "PUT") {
  const backendUrl = getBackendUrl();
  if (!backendUrl) {
    return NextResponse.json({ message: "Student service is not configured." }, { status: 503 });
  }
  try {
    const response = await fetch(`${backendUrl}/api/student/enrolments`, {
      method,
      headers: backendHeaders(request),
      ...(method === "PUT" ? { body: await request.text() } : {}),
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
    return NextResponse.json({ message: "Unable to connect to the student service." }, { status: 502 });
  }
}

export function GET(request: NextRequest) {
  return forward(request, "GET");
}

export function PUT(request: NextRequest) {
  return forward(request, "PUT");
}
