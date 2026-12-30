const contactEmail = process.env.NEXT_PUBLIC_CONTACT_EMAIL;

export default function ContactPage() {
  return (
    <div className="max-w-2xl mx-auto px-6 py-16">
      <h1 className="font-display text-4xl text-navy-900 mb-2">Contact us</h1>
      <p className="text-gray-600 mb-10">
        Have a question about your account, your results or a resource?
      </p>
      <div className="rounded-lg border border-gray-200 bg-gray-50 px-6 py-8">
        {contactEmail ? (
          <p className="text-sm text-gray-700">
            Email us at{" "}
            <a className="font-medium text-navy-900 underline" href={`mailto:${contactEmail}`}>
              {contactEmail}
            </a>
            .
          </p>
        ) : (
          <p className="text-sm text-gray-700">Please contact your institute administrator.</p>
        )}
      </div>
    </div>
  );
}
