import { forward } from "@/lib/server/forward";

export async function PUT(request: Request, context: { params: Promise<{ examinationId: string, bookingId: string }> }) {
  const { examinationId, bookingId } = await context.params;
  return forward(request, `/api/admin/examinations/${encodeURIComponent(examinationId)}/bookings/${encodeURIComponent(bookingId)}`);
}
