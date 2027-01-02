import { NextResponse } from "next/server";
import {
  backendHeaders,
  forwardBackendCookies,
  getBackendUrl,
} from "@/lib/server/backend-proxy";

export async function POST(request: Request) {
  const backendUrl = getBackendUrl();

  if (!backendUrl) {
    return NextResponse.json(
      { message: "Registration service is not configured." },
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

  if (!body || typeof body !== "object") {
    return NextResponse.json(
      { message: "Invalid registration details." },
      { status: 400 }
    );
  }

  const data = body as Record<string, unknown>;

  const email = typeof data.email === "string" ? data.email.trim() : "";
  const firstName = typeof data.firstName === "string" ? data.firstName.trim() : "";
  const lastName = typeof data.lastName === "string" ? data.lastName.trim() : "";
  const phoneNumber = typeof data.phoneNumber === "string" ? data.phoneNumber.trim() : "";
  const dateOfBirth = typeof data.dateOfBirth === "string" ? data.dateOfBirth : "";
  const address = typeof data.address === "string" ? data.address.trim() : "";
  const nic = typeof data.nic === "string" ? data.nic.trim().toUpperCase() : "";
  const school = typeof data.school === "string" ? data.school.trim() : "";
  const alExamYear = data.alExamYear;

  if (
    !email ||
    email.length > 255 ||
    !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) ||
    !firstName ||
    firstName.length > 100 ||
    !lastName ||
    lastName.length > 100 ||
    phoneNumber.length > 30 ||
    address.length > 500 ||
    !/^([0-9]{9}[VX]|[0-9]{12})$/.test(nic) ||
    !school ||
    school.length > 200 ||
    !Number.isInteger(alExamYear) ||
    (alExamYear as number) < 2000 ||
    (alExamYear as number) > 2100
  ) {
    return NextResponse.json(
      { message: "Please check your registration details." },
      { status: 400 }
    );
  }

  if (dateOfBirth && !/^\d{4}-\d{2}-\d{2}$/.test(dateOfBirth)) {
    return NextResponse.json(
      { message: "Please provide a valid date of birth." },
      { status: 400 }
    );
  }

  try {
    const response = await fetch(`${backendUrl}/api/registrations`, {
      method: "POST",
      headers: backendHeaders(request),
      body: JSON.stringify({
        email,
        firstName,
        lastName,
        phoneNumber: phoneNumber || null,
        dateOfBirth: dateOfBirth || null,
        address: address || null,
        nic,
        school,
        alExamYear,
      }),
      cache: "no-store",
    });

    const result = await response.json().catch(() => null);

    if (!response.ok && response.status >= 500) {
      return NextResponse.json(
        { message: "The registration service is temporarily unavailable." },
        { status: 502 }
      );
    }

    const nextResponse = NextResponse.json(
      {
        message:
          typeof result?.message === "string"
            ? result.message
            : response.ok
              ? "Your application has been submitted successfully."
              : "Unable to submit your application.",
      },
      { status: response.status }
    );

    return forwardBackendCookies(response, nextResponse);
  } catch {
    return NextResponse.json(
      { message: "Unable to connect to the registration service." },
      { status: 502 }
    );
  }
}
