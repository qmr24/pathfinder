"use client";

import Link from "next/link";
import ContactDetails from "@/components/ContactDetails";
import { dashboardFor, useSession } from "@/components/Session";
import SocialLinks from "@/components/SocialLinks";
import { DESCRIPTION, LOGO_PATH, ORGANISATION_NAME, TAGLINE } from "@/lib/site-config";

export default function Footer() {
  const { user, checked } = useSession();
  const links = [
    ["/", "Home"], ["/about", "About"], ["/contact", "Contact"],
    ...(!checked ? [] : user ? [[dashboardFor(user.role), user.role === "ADMIN" ? "Admin Dashboard" : "Student Dashboard"]] : [["/login", "Login"], ["/register", "Register"]]),
  ];

  return (
    <footer className="on-dark mt-auto bg-navy-900 text-navy-100">
      <div className="page grid gap-10 py-12 sm:grid-cols-2 lg:grid-cols-[1.4fr_0.8fr_1fr_1.2fr]">
        <div>
          <div className="flex items-center gap-3">
            <img src={LOGO_PATH} alt={`${ORGANISATION_NAME} logo`} width={72} height={72} className="h-[4.5rem] w-[4.5rem] rounded-full bg-white" />
            <div>
              <p className="font-display text-xl text-white">{ORGANISATION_NAME}</p>
              <p className="text-xs text-navy-200">{TAGLINE}</p>
            </div>
          </div>
          <p className="mt-4 max-w-sm text-sm leading-relaxed">{DESCRIPTION}</p>
        </div>
        <nav aria-label="Footer">
          <h2 className="text-sm font-semibold text-white">Quick links</h2>
          <ul className="mt-3 space-y-1 text-sm">
            {links.map(([href, label]) => <li key={href}><Link href={href} className="inline-block py-1 hover:text-white hover:underline">{label}</Link></li>)}
          </ul>
        </nav>
        <div>
          <h2 className="mb-3 text-sm font-semibold text-white">Contact</h2>
          <ContactDetails dark />
        </div>
        <div>
          <h2 className="mb-3 text-sm font-semibold text-white">Follow us</h2>
          <SocialLinks dark />
        </div>
      </div>
      <div className="border-t border-white/10">
        <p className="page py-4 text-xs text-navy-200">© {new Date().getFullYear()} {ORGANISATION_NAME}. All rights reserved.</p>
      </div>
    </footer>
  );
}
