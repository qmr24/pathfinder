import type { Audience } from "@/components/AudienceFields";
import { Badge } from "@/components/ui";

export type Examination = {
  id: string; title: string; description: string | null; startsAt: string; endsAt: string; venue: string; capacity: number; maxMarks: number; status: string;
  bookingOpensAt: string | null; bookingClosesAt: string | null; audience: Audience; subjectId: string | null; subjectName: string | null; batchYear: number | null;
};

export const statusNames: Record<string, string> = { DRAFT: "Draft", PUBLISHED: "Published", COMPLETED: "Completed", CANCELLED: "Cancelled" };
const tones = { DRAFT: "amber", PUBLISHED: "green", COMPLETED: "grey", CANCELLED: "red" } as const;

export function ExamStatus({ status }: { status: string }) {
  return <Badge tone={tones[status as keyof typeof tones] ?? "grey"}>{statusNames[status] ?? status}</Badge>;
}

export const moment = (iso: string) => new Date(iso).toLocaleString(undefined, { dateStyle: "medium", timeStyle: "short" });
