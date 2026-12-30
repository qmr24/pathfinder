import { forward } from "@/lib/server/forward";

export function GET(request: Request) {
  return forward(request, "/api/student/examinations");
}
