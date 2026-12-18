import { NextResponse } from "next/server";

export async function POST(request: Request) {
  const backendUrl = process.env.BACKEND_API_URL;

  if (!backendUrl) {
    return NextResponse.json(
      { message: "Activation service is not configured." },
      { status: 500 }
    );
  }

  let body: unknown;

  try {
    body = await request.json();
  } catch {
    return NextResponse.json(
      { message: "Invalid request." },
      { status: 400 }
    );
  }

  if (
    typeof body !== "object" ||
    body === null ||
    !("token" in body) ||
    !("password" in body) ||
    typeof body.token !== "string" ||
    typeof body.password !== "string" ||
    !body.token.trim() ||
    body.password.length < 12 ||
    body.password.length > 72
  ) {
    return NextResponse.json(
      { message: "Please provide a valid activation token and password." },
      { status: 400 }
    );
  }

  try {
    const response = await fetch(
      `${backendUrl.replace(/\/+$/, "")}/api/activation`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          token: body.token,
          password: body.password,
        }),
        cache: "no-store",
      }
    );

    const result = await response.json().catch(() => null);

    if (!response.ok && response.status >= 500) {
      return NextResponse.json(
        { message: "The activation service is temporarily unavailable." },
        { status: 502 }
      );
    }

    return NextResponse.json(
      {
        message:
          typeof result?.message === "string"
            ? result.message
            : response.ok
              ? "Your account has been activated successfully."
              : "Unable to activate your account.",
      },
      { status: response.status }
    );
  } catch {
    return NextResponse.json(
      { message: "Unable to connect to the activation service." },
      { status: 502 }
    );
  }
}
