import { MailIcon, PhoneIcon, PinIcon } from "@/components/Icons";
import { CONTACT_ADDRESS, CONTACT_EMAIL, CONTACT_PHONE, isConfigured } from "@/lib/site-config";

const details = [
  ["Email", CONTACT_EMAIL, MailIcon, (value: string) => `mailto:${value}`],
  ["Phone", CONTACT_PHONE, PhoneIcon, (value: string) => `tel:${value.replace(/[^+\d]/g, "")}`],
  ["Address", CONTACT_ADDRESS, PinIcon, null],
] as const;

export default function ContactDetails({ dark = false }: { dark?: boolean }) {
  return <ul className="space-y-3 text-sm">
    {details.map(([name, value, Glyph, href]) => <li key={name} className="flex items-start gap-3">
      <span className={`mt-0.5 ${dark ? "text-navy-200" : "text-navy-700"}`}><Glyph /></span>
      <span className="min-w-0 break-words">
        <span className="sr-only">{name}: </span>
        {!isConfigured(value) ? <span className={dark ? "text-navy-200" : "text-slate-600"}>{name} not added yet</span>
          : href ? <a className="underline underline-offset-2" href={href(value)}>{value}</a> : value}
      </span>
    </li>)}
  </ul>;
}
