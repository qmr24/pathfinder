"use client";

import { FormEvent, useState } from "react";
import Link from "next/link";

export default function RegistrationForm() {
  const [firstName, setFirstName] = useState("");
  const [lastName, setLastName] = useState("");
  const [email, setEmail] = useState("");
  const [phoneNumber, setPhoneNumber] = useState("");
  const [dateOfBirth, setDateOfBirth] = useState("");
  const [address, setAddress] = useState("");

  const [nic, setNic] = useState("");
  const [school, setSchool] = useState("");
  const [alExamYear, setAlExamYear] = useState("");

  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [success, setSuccess] = useState(false);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    setMessage("");
    setSuccess(false);

    if (
      !firstName.trim() ||
      !lastName.trim() ||
      !email.trim() ||
      !nic.trim() ||
      !school.trim() ||
      !alExamYear
    ) {
      setMessage("Please complete all required fields.");
      return;
    }

    const normalizedNic = nic.trim().toUpperCase();

    if (!/^([0-9]{9}[VX]|[0-9]{12})$/.test(normalizedNic)) {
      setMessage("Please enter a valid Sri Lankan NIC number.");
      return;
    }

    const year = Number(alExamYear);

    if (!Number.isInteger(year) || year < 2000 || year > 2100) {
      setMessage("Please enter a valid A/L examination year.");
      return;
    }

    setLoading(true);

    try {
      const csrfResponse = await fetch("/api/auth/csrf", {
        method: "GET",
        credentials: "same-origin",
        cache: "no-store",
      });

      if (!csrfResponse.ok) {
        throw new Error("Unable to obtain a security token.");
      }

      const csrf = await csrfResponse.json();

      if (!csrf.token || csrf.headerName !== "X-CSRF-TOKEN") {
        throw new Error("Invalid security token response.");
      }

      const response = await fetch("/api/registrations", {
        method: "POST",
        credentials: "same-origin",
        headers: {
          "Content-Type": "application/json",
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify({
          firstName: firstName.trim(),
          lastName: lastName.trim(),
          email: email.trim(),
          phoneNumber,
          dateOfBirth,
          address,
          nic: normalizedNic,
          school: school.trim(),
          alExamYear: year,
        }),
      });

      const result = await response.json();

      if (!response.ok) {
        setMessage(result.message || "Unable to submit your application.");
        return;
      }

      setSuccess(true);
      setMessage(result.message);

      setFirstName("");
      setLastName("");
      setEmail("");
      setPhoneNumber("");
      setDateOfBirth("");
      setAddress("");
      setNic("");
      setSchool("");
      setAlExamYear("");
    } catch {
      setMessage("Something went wrong. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  const inputClass =
    "w-full border border-gray-300 rounded-lg px-4 py-3 text-sm focus:outline-none focus:ring-2 focus:ring-navy-500 focus:border-transparent";

  return (
    <section className="min-h-[75vh] bg-navy-50 px-6 py-16">
      <div className="max-w-2xl mx-auto">
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-8 sm:p-10">

          <div className="text-center mb-8">
            <p className="text-navy-700 uppercase tracking-widest text-xs font-semibold mb-3">
              Welcome to Pathfinder
            </p>

            <h1 className="font-display text-3xl sm:text-4xl text-navy-900 mb-3">
              Student Registration
            </h1>

            <p className="text-gray-600 text-sm leading-relaxed">
              Complete the application below to request access to your
              Pathfinder student account.
            </p>
          </div>

          {!success ? (
            <form onSubmit={handleSubmit} className="space-y-5">
              <div className="grid sm:grid-cols-2 gap-5">
                <div>
                  <label htmlFor="firstName" className="block text-sm font-medium text-gray-700 mb-2">
                    First Name *
                  </label>
                  <input
                    id="firstName"
                    type="text"
                    autoComplete="given-name"
                    required
                    maxLength={100}
                    value={firstName}
                    onChange={(event) => setFirstName(event.target.value)}
                    placeholder="Enter first name"
                    className={inputClass}
                  />
                </div>

                <div>
                  <label htmlFor="lastName" className="block text-sm font-medium text-gray-700 mb-2">
                    Last Name *
                  </label>
                  <input
                    id="lastName"
                    type="text"
                    autoComplete="family-name"
                    required
                    maxLength={100}
                    value={lastName}
                    onChange={(event) => setLastName(event.target.value)}
                    placeholder="Enter last name"
                    className={inputClass}
                  />
                </div>
              </div>

              <div>
                <label htmlFor="email" className="block text-sm font-medium text-gray-700 mb-2">
                  Email Address *
                </label>
                <input
                  id="email"
                  type="email"
                  autoComplete="email"
                  required
                  maxLength={255}
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  placeholder="Enter your email address"
                  className={inputClass}
                />
                <p className="text-xs text-gray-600 mt-2">
                  Your application updates and account activation link will be sent here.
                </p>
              </div>

              <div>
                <label htmlFor="nic" className="block text-sm font-medium text-gray-700 mb-2">
                  NIC Number *
                </label>
                <input
                  id="nic"
                  type="text"
                  required
                  maxLength={12}
                  value={nic}
                  onChange={(event) => setNic(event.target.value.toUpperCase())}
                  placeholder="Enter your NIC number"
                  className={inputClass}
                />
                <p className="text-xs text-gray-600 mt-2">
                  Enter your 9-digit NIC with V/X or your 12-digit NIC.
                </p>
              </div>

              <div>
                <label htmlFor="school" className="block text-sm font-medium text-gray-700 mb-2">
                  School Name *
                </label>
                <input
                  id="school"
                  type="text"
                  required
                  maxLength={200}
                  value={school}
                  onChange={(event) => setSchool(event.target.value)}
                  placeholder="Enter your school name"
                  className={inputClass}
                />
              </div>

              <div>
                <label htmlFor="alExamYear" className="block text-sm font-medium text-gray-700 mb-2">
                  A/L Examination Year *
                </label>
                <input
                  id="alExamYear"
                  type="number"
                  required
                  min={2000}
                  max={2100}
                  step={1}
                  value={alExamYear}
                  onChange={(event) => setAlExamYear(event.target.value)}
                  placeholder="e.g. 2027"
                  className={inputClass}
                />
              </div>

              <div>
                <label htmlFor="phoneNumber" className="block text-sm font-medium text-gray-700 mb-2">
                  Phone Number
                </label>
                <input
                  id="phoneNumber"
                  type="tel"
                  autoComplete="tel"
                  maxLength={30}
                  value={phoneNumber}
                  onChange={(event) => setPhoneNumber(event.target.value)}
                  placeholder="Enter your phone number"
                  className={inputClass}
                />
              </div>

              <div>
                <label htmlFor="dateOfBirth" className="block text-sm font-medium text-gray-700 mb-2">
                  Date of Birth
                </label>
                <input
                  id="dateOfBirth"
                  type="date"
                  max={new Date().toISOString().split("T")[0]}
                  value={dateOfBirth}
                  onChange={(event) => setDateOfBirth(event.target.value)}
                  className={inputClass}
                />
              </div>

              <div>
                <label htmlFor="address" className="block text-sm font-medium text-gray-700 mb-2">
                  Address
                </label>
                <textarea
                  id="address"
                  rows={3}
                  maxLength={500}
                  value={address}
                  onChange={(event) => setAddress(event.target.value)}
                  placeholder="Enter your address"
                  className={inputClass}
                />
              </div>

              {message && (
                <div role="alert" className="bg-red-50 border border-red-200 text-red-700 text-sm rounded-lg p-3">
                  {message}
                </div>
              )}

              <button
                type="submit"
                disabled={loading}
                className="w-full bg-navy-900 hover:bg-navy-800 disabled:opacity-50 disabled:cursor-not-allowed text-white font-semibold py-3 rounded-lg transition-colors"
              >
                {loading ? "Submitting application..." : "Submit Application"}
              </button>

              <p className="text-xs text-gray-600 text-center">
                * Required fields
              </p>
            </form>
          ) : (
            <div className="text-center">
              <div className="bg-green-50 border border-green-200 rounded-lg p-5 mb-6">
                <h2 className="text-green-800 font-semibold mb-2">
                  Application Submitted
                </h2>
                <p className="text-green-700 text-sm">{message}</p>
              </div>

              <p className="text-gray-600 text-sm mb-6">
                Your application is awaiting administrator review.
                You will receive an email if your application is approved.
              </p>

              <Link
                href="/"
                className="inline-block bg-navy-900 hover:bg-navy-800 text-white font-semibold px-8 py-3 rounded-lg transition-colors"
              >
                Return to Homepage
              </Link>
            </div>
          )}

          <div className="border-t border-gray-100 mt-8 pt-6 text-center">
            <p className="text-xs text-gray-600">
              Already have an account? Account activation is available through your administrator's approval email.
            </p>
          </div>
        </div>
      </div>
    </section>
  );
}
