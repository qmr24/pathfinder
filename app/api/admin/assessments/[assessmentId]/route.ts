import { forward } from "@/lib/server/forward";

export async function PUT(request: Request, context: { params: Promise<{ assessmentId: string }> }) {
  const { assessmentId } = await context.params;
  return forward(request, `/api/admin/assessments/${encodeURIComponent(assessmentId)}`);
}
