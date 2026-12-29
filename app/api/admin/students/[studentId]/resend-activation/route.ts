import { forward } from "@/lib/server/forward";

export async function POST(request: Request, context: { params: Promise<{ studentId: string }> }) {
  const { studentId } = await context.params;
  return forward(request, `/api/admin/students/${encodeURIComponent(studentId)}/resend-activation`);
}
