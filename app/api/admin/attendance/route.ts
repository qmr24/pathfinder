import { forward } from "@/lib/server/forward";

export function GET(request: Request) {
  return forward(request, "/api/admin/attendance");
}
export function POST(request: Request) {
  return forward(request, "/api/admin/attendance");
}
