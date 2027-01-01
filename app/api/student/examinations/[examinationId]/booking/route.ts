import { forward } from "@/lib/server/forward";

export async function POST(request: Request, context: { params: Promise<{ examinationId: string }> }) {
  const { examinationId } = await context.params;
  return forward(request, `/api/student/examinations/${encodeURIComponent(examinationId)}/booking`);
}
export async function DELETE(request: Request, context: { params: Promise<{ examinationId: string }> }) {
  const { examinationId } = await context.params;
  return forward(request, `/api/student/examinations/${encodeURIComponent(examinationId)}/booking`);
}
