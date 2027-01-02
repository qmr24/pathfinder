export type StudentResults = { termResults: { id: string; examinationTitle: string; marksObtained: number; maxMarks: number; grade: string | null }[] };

/** Published examination marks. */
export default function ResultsTable({ results }: { results: StudentResults["termResults"] }) {
  if (results.length === 0) return <p className="mt-3 text-sm text-slate-600">No examination results have been published yet.</p>;
  return <div className="table-wrap mt-3">
    <table className="data-table">
      <thead><tr><th scope="col">Examination</th><th scope="col">Marks</th><th scope="col">Grade</th></tr></thead>
      <tbody>{results.map((result) => <tr key={result.id}>
        <td className="font-medium text-navy-900">{result.examinationTitle}</td>
        <td className="whitespace-nowrap">{result.marksObtained} / {result.maxMarks}</td>
        <td className="font-semibold text-navy-800">{result.grade ?? "—"}</td>
      </tr>)}</tbody>
    </table>
  </div>;
}
