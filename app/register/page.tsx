import VisitorsOnly from "@/components/VisitorsOnly";
import RegistrationForm from "./RegistrationForm";

export const metadata = { title: "Apply | ELEV8 Circle" };

export default function RegisterPage() {
  return <VisitorsOnly><RegistrationForm /></VisitorsOnly>;
}
