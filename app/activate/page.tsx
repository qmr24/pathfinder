import ActivationForm from "./ActivationForm";

interface ActivatePageProps {
  searchParams: Promise<{
    token?: string | string[];
  }>;
}

export default async function ActivatePage({
  searchParams,
}: ActivatePageProps) {
  const params = await searchParams;
  const token = Array.isArray(params.token)
    ? params.token[0] ?? null
    : params.token ?? null;

  return <ActivationForm token={token} />;
}
