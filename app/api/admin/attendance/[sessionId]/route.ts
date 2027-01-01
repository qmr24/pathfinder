import { forward } from "@/lib/server/forward";

export async function GET(request: Request, context: { params: Promise<{ sessionId: string }> }) {
  const { sessionId } = await context.params;
  return forward(request, `/api/admin/attendance/${encodeURIComponent(sessionId)}`);
}
export async function PUT(request: Request, context: { params: Promise<{ sessionId: string }> }) {
  const { sessionId } = await context.params;
  return forward(request, `/api/admin/attendance/${encodeURIComponent(sessionId)}`);
}
export async function DELETE(request: Request, context: { params: Promise<{ sessionId: string }> }) {
  const { sessionId } = await context.params;
  return forward(request, `/api/admin/attendance/${encodeURIComponent(sessionId)}`);
}
