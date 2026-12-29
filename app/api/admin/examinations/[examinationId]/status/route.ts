import { forward } from "@/lib/server/forward";

export async function PUT(request: Request, context: { params: Promise<{ examinationId: string }> }) {
  const { examinationId } = await context.params;
  return forward(request, `/api/admin/examinations/${encodeURIComponent(examinationId)}/status`);
}
