/**
 * ELEV8 Circle details shown on the public site. Replace each PASTE_..._HERE value with the real
 * one. Anything still holding a placeholder is shown as "not added yet" and is never a link.
 */
export const ORGANISATION_NAME = "ELEV8 Circle";
export const TAGLINE = "Elevating minds, shaping futures";
export const DESCRIPTION =
  "ELEV8 Circle supports G.C.E. A/L Commerce students in Sri Lanka with enrolment, examinations, results and learning resources in one place.";
export const LOGO_PATH = "/elev8-logo.png";

export const CONTACT_EMAIL: string = process.env.NEXT_PUBLIC_CONTACT_EMAIL || "PASTE_EMAIL_ADDRESS_HERE";
export const CONTACT_PHONE: string = "PASTE_PHONE_NUMBER_HERE";
export const CONTACT_ADDRESS: string = "PASTE_ADDRESS_HERE";

export const INSTAGRAM_URL: string = "PASTE_INSTAGRAM_LINK_HERE";
export const LINKEDIN_URL: string = "PASTE_LINKEDIN_LINK_HERE";
export const WHATSAPP_URL: string = "PASTE_WHATSAPP_LINK_HERE";
export const FACEBOOK_URL: string = "PASTE_FACEBOOK_LINK_HERE";
export const YOUTUBE_URL: string = "PASTE_YOUTUBE_LINK_HERE";

export const isConfigured = (value: string) => value !== "" && !value.startsWith("PASTE_");
export const isLink = (value: string) => value.startsWith("https://");
