import { ReactNode } from "react";

/** Line icons drawn for this site. Decorative: the text beside them carries the meaning. */
function Icon({ className = "h-5 w-5", children }: { className?: string; children: ReactNode }) {
  return <svg aria-hidden="true" className={className} fill="none" stroke="currentColor" strokeWidth={1.8} strokeLinecap="round" strokeLinejoin="round" viewBox="0 0 24 24">{children}</svg>;
}
type Props = { className?: string };

export const MailIcon = (p: Props) => <Icon {...p}><rect x="3" y="5" width="18" height="14" rx="2" /><path d="M4 7l8 6 8-6" /></Icon>;
export const PhoneIcon = (p: Props) => <Icon {...p}><path d="M5 4h4l2 5-2.5 1.5a11 11 0 005 5L15 13l5 2v4a2 2 0 01-2 2A16 16 0 013 6a2 2 0 012-2z" /></Icon>;
export const PinIcon = (p: Props) => <Icon {...p}><path d="M12 21s7-6.2 7-11a7 7 0 10-14 0c0 4.800 7 11 7 11z" /><circle cx="12" cy="10" r="2.500" /></Icon>;
export const UsersIcon = (p: Props) => <Icon {...p}><circle cx="9" cy="8" r="3.500" /><path d="M2.500 20a6.500 6.500 0 0113 0M16 5a3.500 3.500 0 010 7M17.500 14.500a6 6 0 014 5.500" /></Icon>;
export const CalendarIcon = (p: Props) => <Icon {...p}><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M3 10h18M8 3v4M16 3v4" /></Icon>;
export const ChartIcon = (p: Props) => <Icon {...p}><path d="M4 20V4M4 20h16M8 16v-4M12 16V8M16 16v-6" /></Icon>;
export const BookIcon = (p: Props) => <Icon {...p}><path d="M12 6.500C10 5 7 4.500 3 5v13c4-.5 7 0 9 1.500 2-1.500 5-2 9-1.500V5c-4-.5-7 0-9 1.500zM12 6.500v13" /></Icon>;
export const ShieldIcon = (p: Props) => <Icon {...p}><path d="M12 3l8 3v6c0 5-3.500 8-8 9-4.500-1-8-4-8-9V6z" /><path d="M9 12l2 2 4-4" /></Icon>;
export const BellIcon = (p: Props) => <Icon {...p}><path d="M6 16v-5a6 6 0 1112 0v5l2 2H4zM10 21h4" /></Icon>;
export const InstagramIcon = (p: Props) => <Icon {...p}><rect x="3" y="3" width="18" height="18" rx="5" /><circle cx="12" cy="12" r="4" /><path d="M17.500 6.500h.01" /></Icon>;
export const LinkedInIcon = (p: Props) => <Icon {...p}><rect x="3" y="3" width="18" height="18" rx="3" /><path d="M8 10.500V17M8 7.500h.01M12 17v-6.500M12 13c0-1.500 1-2.500 2.500-2.500S16.500 11.500 16.500 13v4" /></Icon>;
export const WhatsAppIcon = (p: Props) => <Icon {...p}><path d="M4 20l1.300-4A8.500 8.500 0 1112 20.500c-1.500 0-2.900-.4-4.100-1z" /><path d="M9 8.500c0 3.500 3 6.500 6.500 6.500l1-1.500-2-1-1 1c-1.300-.6-2.400-1.700-3-3l1-1-1-2z" /></Icon>;
export const FacebookIcon = (p: Props) => <Icon {...p}><path d="M14 21v-8h3l.500-3.500H14V7.500c0-1 .500-2 2-2h1.800V2.700S16.500 2.500 15.200 2.500c-2.600 0-4.200 1.600-4.200 4.500v2.500H8V13h3v8" /></Icon>;
export const YouTubeIcon = (p: Props) => <Icon {...p}><rect x="2.500" y="5.500" width="19" height="13" rx="4" /><path d="M10 9.500l5 2.500-5 2.500z" /></Icon>;
