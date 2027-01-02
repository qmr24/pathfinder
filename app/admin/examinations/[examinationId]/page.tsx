import { notFound } from "next/navigation";
import ExamManagement from "@/components/ExamManagement";
import { requireRole } from "@/lib/server/auth";

export const dynamic = "force-dynamic";

export default async function ExaminationPage({ params }: { params: Promise<{ examinationId: string }> }) {
  await requireRole("ADMIN");
  const { examinationId } = await params;
  // The id becomes part of API paths, so only a UUID is accepted.
  if (!/^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i.test(examinationId)) notFound();

  return <div className="page py-8 sm:py-12"><ExamManagement examinationId={examinationId} /></div>;
}
