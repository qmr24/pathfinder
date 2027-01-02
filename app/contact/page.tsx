import ContactDetails from "@/components/ContactDetails";
import ContactForm from "@/components/ContactForm";
import { WhatsAppIcon } from "@/components/Icons";
import SocialLinks from "@/components/SocialLinks";
import { isLink, WHATSAPP_URL } from "@/lib/site-config";

export const metadata = { title: "Contact | ELEV8 Circle" };

export default function ContactPage() {
  return (
    <div className="page py-12">
      <p className="eyebrow">Contact</p>
      <h1 className="mt-2 font-display text-4xl text-navy-900">Talk to us</h1>
      <p className="mt-3 max-w-2xl text-slate-700">Questions about registering, your account, an examination or a resource? Send us a message and we will reply by email.</p>
      <div className="mt-8 grid items-start gap-6 lg:grid-cols-[1fr_1.6fr]">
        <div className="space-y-6">
          <section className="card">
            <h2 className="mb-4 text-lg font-semibold text-navy-900">Contact details</h2>
            <ContactDetails />
          </section>
          <section className="card">
            <h2 className="text-lg font-semibold text-navy-900">WhatsApp</h2>
            {isLink(WHATSAPP_URL)
              ? <a href={WHATSAPP_URL} target="_blank" rel="noopener noreferrer" className="btn-primary mt-3"><WhatsAppIcon />Message us on WhatsApp</a>
              : <p className="mt-3 flex items-center gap-2 text-sm text-slate-600"><WhatsAppIcon />WhatsApp contact not added yet</p>}
            <h2 className="mb-3 mt-6 text-lg font-semibold text-navy-900">Social media</h2>
            <SocialLinks />
          </section>
        </div>
        <section className="card">
          <h2 className="text-lg font-semibold text-navy-900">Send a message</h2>
          <ContactForm />
        </section>
      </div>
    </div>
  );
}
