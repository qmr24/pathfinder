import { FacebookIcon, InstagramIcon, LinkedInIcon, WhatsAppIcon, YouTubeIcon } from "@/components/Icons";
import { FACEBOOK_URL, INSTAGRAM_URL, isLink, LINKEDIN_URL, WHATSAPP_URL, YOUTUBE_URL } from "@/lib/site-config";

const networks = [
  ["Instagram", INSTAGRAM_URL, InstagramIcon],
  ["LinkedIn", LINKEDIN_URL, LinkedInIcon],
  ["WhatsApp", WHATSAPP_URL, WhatsAppIcon],
  ["Facebook", FACEBOOK_URL, FacebookIcon],
  ["YouTube", YOUTUBE_URL, YouTubeIcon],
] as const;

/** A network without an https link in lib/site-config is drawn dashed and is not a link. */
export default function SocialLinks({ dark = false }: { dark?: boolean }) {
  const live = dark ? "border-navy-300 text-white hover:bg-white/10" : "border-navy-200 text-navy-800 hover:bg-navy-50";
  const idle = dark ? "border-dashed border-navy-400 text-navy-200" : "border-dashed border-slate-400 text-slate-600";
  const pending = networks.some(([, url]) => !isLink(url));

  return <div>
    <ul className="flex flex-wrap gap-2" aria-label="Social media">
      {networks.map(([name, url, Glyph]) => <li key={name}>
        {isLink(url)
          ? <a href={url} target="_blank" rel="noopener noreferrer" aria-label={name} title={name} className={`flex h-11 w-11 items-center justify-center rounded-lg border ${live}`}><Glyph /></a>
          : <span title={`${name} link not added yet`} className={`flex h-11 w-11 cursor-default items-center justify-center rounded-lg border ${idle}`}><Glyph /><span className="sr-only">{name}, not added yet</span></span>}
      </li>)}
    </ul>
    {pending && <p className={`mt-2 text-xs ${dark ? "text-navy-200" : "text-slate-600"}`}>Dashed icons are accounts that have not been added yet.</p>}
  </div>;
}
