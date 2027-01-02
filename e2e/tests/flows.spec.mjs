import { expect, test } from "@playwright/test";
import { checkPage } from "../checks.mjs";

const ADMIN = { email: process.env.ADMIN_EMAIL, password: process.env.ADMIN_PASSWORD };
const ann = { first: "Ann", last: "Perera", email: "ann@e2e.invalid", nic: "200011112222", password: "ann-password-123" };
const ben = { first: "Ben", last: "Silva", email: "ben@e2e.invalid", nic: "200033334444", password: "ben-password-123" };

test.describe.configure({ mode: "serial" });

let admin, annPage, benPage;

// Web fonts are not under test and must not make runs depend on a third party.
const blockFonts = (context) => context.route(/fonts\.(googleapis|gstatic)\.com/, (route) => route.abort());

test.beforeEach(async ({ context }) => { await blockFonts(context); });

test.beforeAll(async ({ browser, baseURL }) => {
  const open = async () => {
    const context = await browser.newContext({ baseURL });
    await blockFonts(context);
    const page = await context.newPage();
    page.on("dialog", (dialog) => dialog.accept());
    return page;
  };
  [admin, annPage, benPage] = [await open(), await open(), await open()];
});

async function linkFor(request, email, path) {
  let link;
  await expect.poll(async () => {
    const mails = await (await request.get("http://127.0.0.1:8025/")).json();
    link = mails.filter((mail) => mail.to.includes(email))
      .map((mail) => mail.html.match(new RegExp(`href="[^"]*(${path}\\?token=[^"]+)"`))?.[1])
      .filter(Boolean).pop();
    return Boolean(link);
  }, { message: `${path} email for ${email}` }).toBe(true);
  return link;
}

async function signIn(page, email, password) {
  await page.goto("/login");
  await page.getByLabel("Email address").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(password);
  await page.getByRole("button", { name: "Sign in", exact: true }).click();
}

/** Calls an API as the signed-in browser would, including a CSRF token. */
async function call(page, method, url, data) {
  const csrf = await (await page.request.get("/api/auth/csrf")).json();
  return page.request.fetch(url, { method, data, headers: { [csrf.headerName]: csrf.token } });
}

const section = async (name) => {
  await admin.goto(`/admin/dashboard#${name}`);
  await admin.reload();
};

test("public pages are accessible and fit every screen", async ({ page }) => {
  for (const path of ["/", "/about", "/contact", "/login", "/register", "/forgot-password", "/reset-password?token=x", "/activate?token=x", "/marks", "/resources"]) {
    await page.goto(path);
    await checkPage(page, path);
  }
});

test("registration validates input and accepts applications", async () => {
  for (const [page, student] of [[annPage, ann], [benPage, ben]]) {
    await page.goto("/register");
    await page.getByLabel("First Name").fill(student.first);
    await page.getByLabel("Last Name").fill(student.last);
    await page.getByLabel("Email Address").fill(student.email);
    await page.getByLabel("NIC Number").fill("123");
    await page.getByLabel("School Name").fill("Central College");
    await page.getByLabel("A/L Examination Year").fill("2027");
    await page.getByRole("button", { name: "Submit Application" }).click();
    await expect(page.getByRole("alert").filter({ hasText: "valid Sri Lankan NIC" })).toBeVisible();
    await page.getByLabel("NIC Number").fill(student.nic);
    await page.getByRole("button", { name: "Submit Application" }).click();
    await expect(page.getByRole("heading", { name: "Application Submitted" })).toBeVisible();
  }
  const duplicate = await call(annPage, "POST", "/api/registrations",
    { email: ann.email, firstName: "A", lastName: "B", nic: "200055556666", school: "S", alExamYear: 2027 });
  expect(duplicate.status()).toBe(409);
});

test("administrator approves, students activate and sign in", async ({ request }) => {
  await signIn(admin, ADMIN.email, ADMIN.password);
  await expect(admin).toHaveURL(/\/admin\/dashboard/);
  for (const student of [ann, ben]) {
    const card = admin.locator("article", { hasText: student.email });
    await card.getByRole("button", { name: "Approve" }).click();
    await expect(card).toHaveCount(0);
  }
  for (const [page, student] of [[annPage, ann], [benPage, ben]]) {
    const link = await linkFor(request, student.email, "/activate");
    await page.goto(link);
    await page.getByLabel("New Password").fill(student.password);
    await page.getByLabel("Confirm Password").fill(student.password);
    await page.getByRole("button", { name: "Activate Account" }).click();
    await expect(page.getByRole("link", { name: "Sign in" }).last()).toBeVisible();
    await page.goto(link);
    await page.getByLabel("New Password").fill(student.password);
    await page.getByLabel("Confirm Password").fill(student.password);
    await page.getByRole("button", { name: "Activate Account" }).click();
    await expect(page.getByRole("alert").filter({ hasText: /invalid|expired/i })).toBeVisible();
    await signIn(page, student.email, student.password);
    await expect(page).toHaveURL(/\/student\/dashboard/);
  }
});

test("subjects, enrolment and monthly marks", async () => {
  await section("assessments");
  await admin.getByLabel("Subject code").fill("E2E");
  await admin.getByLabel("Subject name").fill("Browser Studies");
  await admin.getByRole("button", { name: "Add subject" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "Subject created." })).toBeVisible();
  await admin.getByRole("combobox", { name: /^Subject/ }).selectOption({ label: "E2E — Browser Studies" });
  await admin.getByLabel("Assessment title").fill("Unit test one");
  await admin.getByLabel("Batch", { exact: true }).selectOption("2027");
  await admin.getByRole("button", { name: "Create assessment" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "Assessment created." })).toBeVisible();

  await annPage.goto("/student/dashboard");
  await annPage.getByRole("button", { name: "Enrol in E2E" }).click();
  await expect(annPage.getByRole("button", { name: "Leave subject E2E" })).toBeVisible();

  await section("students");
  const card = admin.locator("article", { hasText: ben.email });
  await card.getByRole("button", { name: "View details and subjects" }).click();
  await card.getByRole("button", { name: "Assign E2E" }).click();
  await expect(card.getByRole("button", { name: "Remove enrolment in E2E" })).toBeVisible();

  await section("assessments");
  await admin.locator("div", { has: admin.getByText("Unit test one") }).getByRole("button", { name: "Manage marks" }).last().click();
  for (const [student, marks, remarks] of [[ann, "81", "Ann remark"], [ben, "47", "Ben remark"]]) {
    const row = admin.getByRole("form", { name: `Mark for ${student.first} ${student.last}` });
    await row.getByLabel("Marks", { exact: true }).fill(marks);
    await row.getByLabel("Remarks").fill(remarks);
    await row.getByRole("button", { name: "Save draft" }).click();
    await expect(admin.getByRole("status").filter({ hasText: `Draft mark saved for ${student.first}` })).toBeVisible();
    await expect(row.getByLabel("Remarks")).toHaveValue(remarks);
  }
  await annPage.goto("/marks");
  await expect(annPage.getByText("No monthly results have been published yet.")).toBeVisible();
  await admin.getByRole("button", { name: "Publish marks" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "Published 2 marks." })).toBeVisible();
  await annPage.reload();
  await expect(annPage.getByRole("cell", { name: "81 / 100" })).toBeVisible();
  await expect(annPage.getByText("47 / 100")).toHaveCount(0);
});

test("examinations and term results", async () => {
  await section("examinations");
  await admin.getByLabel("Examination title").fill("Term One Paper");
  await admin.getByLabel("Examination date").fill("2099-03-01");
  await admin.getByLabel("Start time").fill("09:00");
  await admin.getByLabel("End time").fill("12:00");
  await admin.getByLabel("Venue").fill("Main Hall");
  await admin.getByRole("button", { name: "Create examination" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "created as a draft" })).toBeVisible();
  await admin.getByRole("button", { name: "Publish", exact: true }).click();
  await expect(admin.getByRole("status").filter({ hasText: "status updated" })).toBeVisible();
  await annPage.goto("/student/dashboard");
  await expect(annPage.getByRole("heading", { name: "Term One Paper" })).toBeVisible();

  const form = admin.getByRole("form", { name: "Enter a result" });
  await form.getByLabel("Student").selectOption(ann.email);
  await form.getByLabel(/^Marks/).fill("66");
  await form.getByLabel("Grade").fill("B");
  await form.getByRole("button", { name: "Save draft" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "saved as a draft" })).toBeVisible();
  await annPage.goto("/marks");
  await expect(annPage.getByText("No term examination results have been published yet.")).toBeVisible();
  await admin.getByRole("button", { name: `Publish result for ${ann.email}` }).click();
  await expect(admin.getByRole("status").filter({ hasText: "Result published." })).toBeVisible();
  await annPage.reload();
  await expect(annPage.getByRole("cell", { name: "66 / 100" })).toBeVisible();
  await benPage.goto("/marks");
  await expect(benPage.getByText("47 / 100")).toBeVisible();
  await expect(benPage.getByText("66 / 100")).toHaveCount(0);
});

test("students book a seat, cancel it and book again", async () => {
  await annPage.goto("/student/dashboard");
  await annPage.getByRole("button", { name: "Enrol in examination Term One Paper" }).click();
  await expect(annPage.getByRole("status").filter({ hasText: "Seat booked" })).toBeVisible();
  await annPage.getByRole("button", { name: "Cancel booking for Term One Paper" }).click();
  await expect(annPage.getByRole("status").filter({ hasText: "Booking cancelled" })).toBeVisible();
  await annPage.getByRole("button", { name: "Enrol in examination Term One Paper" }).click();
  await expect(annPage.getByText("You have a seat.")).toBeVisible();
  await section("examinations");
  await expect(admin.getByRole("heading", { name: "Seat bookings (1)" })).toBeVisible();
});

test("a cancelled examination stays visible to the students who booked it", async () => {
  await section("examinations");
  await admin.getByLabel("Examination title").fill("Paper to cancel");
  await admin.getByLabel("Examination date").fill("2099-04-01");
  await admin.getByLabel("Start time").fill("09:00");
  await admin.getByLabel("End time").fill("11:00");
  await admin.getByLabel("Venue").fill("Room 2");
  await admin.getByRole("button", { name: "Create examination" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "created as a draft" })).toBeVisible();
  await admin.getByRole("button", { name: "Publish", exact: true }).click();
  await expect(admin.getByRole("status").filter({ hasText: "status updated" })).toBeVisible();

  await annPage.goto("/student/dashboard");
  await annPage.getByRole("button", { name: "Enrol in examination Paper to cancel" }).click();
  await expect(annPage.getByRole("status").filter({ hasText: "Seat booked" })).toBeVisible();

  await admin.getByRole("button", { name: "Cancel examination" }).click();
  await expect(admin.getByRole("heading", { name: "Seat bookings (0)" })).toBeVisible();

  await annPage.reload();
  await expect(annPage.getByText("This examination was cancelled.")).toBeVisible();
  await expect(annPage.getByText("Booking status: Examination cancelled")).toBeVisible();
  await expect(annPage.getByRole("button", { name: "Enrol in examination Paper to cancel" })).toHaveCount(0);
  await expect(annPage.getByRole("button", { name: "Cancel booking for Paper to cancel" })).toHaveCount(0);
});

test("only visitors are offered the application form", async ({ page }) => {
  await page.goto("/");
  await expect(page.getByRole("navigation", { name: "Main" }).getByRole("link", { name: "Apply" })).toBeVisible();
  for (const signedIn of [admin, annPage]) {
    await signedIn.goto("/");
    const nav = signedIn.getByRole("navigation", { name: "Main" });
    await expect(nav.getByRole("link", { name: "Dashboard" })).toBeVisible();
    await expect(nav.getByRole("link", { name: "Apply" })).toHaveCount(0);
  }
});

test("password fields can be shown and hidden", async ({ page }) => {
  for (const [path, label] of [["/login", "Password"], ["/reset-password?token=x", "New password"], ["/activate?token=x", "New Password"]]) {
    await page.goto(path);
    await page.waitForLoadState("networkidle");
    const field = page.getByLabel(label, { exact: true });
    await field.fill("typed-secret-value");
    await expect(field).toHaveAttribute("type", "password");
    await page.getByRole("button", { name: "Show password" }).first().click();
    await expect(field).toHaveAttribute("type", "text");
    await expect(field).toHaveValue("typed-secret-value");
    await page.getByRole("button", { name: "Hide password" }).click();
    await expect(field).toHaveAttribute("type", "password");
  }
});

test("announcements and resources reach students only once published", async () => {
  await section("announcements");
  await admin.getByLabel("Title").fill("Holiday notice");
  await admin.getByLabel("Message").fill("Classes resume on Monday.");
  await admin.getByRole("button", { name: "Save draft" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "Announcement saved." })).toBeVisible();
  await annPage.goto("/student/dashboard");
  await expect(annPage.getByText("No current announcements.")).toBeVisible();
  await admin.getByRole("button", { name: "Publish Holiday notice" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "Announcement published." })).toBeVisible();
  await annPage.reload();
  await expect(annPage.getByRole("heading", { name: "Holiday notice" })).toBeVisible();

  await section("resources");
  await admin.getByLabel("Resource title").fill("Revision notes");
  await admin.getByLabel("File name").fill("notes.pdf");
  await admin.getByLabel("External file link").fill("https://example.com/notes.pdf");
  await admin.getByLabel("File size (MB)").fill("0.5");
  await admin.getByRole("button", { name: "Save draft" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "saved as a draft" })).toBeVisible();
  await admin.getByRole("button", { name: "Publish Revision notes" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "Resource published." })).toBeVisible();
  await admin.getByRole("button", { name: "Edit Revision notes" }).click();
  await admin.getByRole("button", { name: "Update resource" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "Resource updated." })).toBeVisible();
  await annPage.goto("/resources");
  await expect(annPage.getByRole("heading", { name: "Revision notes" })).toBeVisible();
});

test("each batch sees only its own resources", async () => {
  await section("resources");
  await admin.getByLabel("Resource title").fill("Only for 2025");
  await admin.getByLabel("File name").fill("old.pdf");
  await admin.getByLabel("External file link").fill("https://example.com/old.pdf");
  await admin.getByLabel("File size (MB)").fill("1");
  await admin.getByLabel("Who is this for?").selectOption("BATCH");
  await admin.getByLabel("Batch", { exact: true }).selectOption("2025");
  await admin.getByRole("button", { name: "Publish resource" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "Resource published." })).toBeVisible();
  // Ann is in the 2027 batch.
  await annPage.goto("/resources");
  await expect(annPage.getByRole("heading", { name: "Revision notes" })).toBeVisible();
  await expect(annPage.getByText("Only for 2025")).toHaveCount(0);
  const visible = await (await annPage.request.get("/api/student/resources")).json();
  expect(visible.map((item) => item.title)).not.toContain("Only for 2025");
});

test("signed-in screens are accessible and fit every screen", async () => {
  for (const name of ["applications", "students", "assessments", "examinations", "resources", "announcements"]) {
    await section(name);
    await checkPage(admin, `admin ${name}`);
  }
  for (const path of ["/student/dashboard", "/marks", "/resources"]) {
    await annPage.goto(path);
    await checkPage(annPage, `student ${path}`);
  }
});

test("students and visitors cannot use administrator functions", async ({ page }) => {
  const adminUrls = ["/api/admin/students", "/api/admin/registrations/pending", "/api/admin/subjects",
    "/api/admin/assessments", "/api/admin/examinations", "/api/admin/resources", "/api/admin/announcements"];
  const students = await (await admin.request.get("/api/admin/students")).json();
  const benProfile = students.find((student) => student.email === ben.email);
  for (const url of [...adminUrls, `/api/admin/students/${benProfile.id}`, `/api/admin/students/${benProfile.id}/enrolments`]) {
    expect.soft((await annPage.request.get(url)).status(), `student GET ${url}`).toBe(403);
    expect.soft((await page.request.get(url)).status(), `visitor GET ${url}`).toBe(401);
  }
  expect((await call(annPage, "PUT", `/api/admin/students/${benProfile.id}/status`, { suspended: true })).status()).toBe(403);
  for (const url of ["/api/student/profile", "/api/student/results", "/api/student/resources"]) {
    expect.soft((await page.request.get(url)).status(), `visitor GET ${url}`).toBe(401);
  }
  const withoutToken = await annPage.request.put("/api/student/enrolments", { data: { subjectId: benProfile.id, active: true } });
  expect(withoutToken.status()).toBe(403);
  await annPage.goto("/admin/dashboard");
  await expect(annPage).toHaveURL(/\/student\/dashboard/);
  await page.goto("/admin/dashboard");
  await expect(page).toHaveURL(/\/login/);
  const own = await (await annPage.request.get("/api/student/profile")).json();
  expect(own.email).toBe(ann.email);
});

test("profile edits, suspension and reactivation", async () => {
  await section("students");
  const card = admin.locator("article", { hasText: ben.email });
  await card.getByRole("button", { name: "View details and subjects" }).click();
  await card.getByRole("button", { name: "Edit profile" }).click();
  await card.getByLabel("School").fill("Updated College");
  await card.getByRole("button", { name: "Save profile" }).click();
  await expect(card.getByRole("status").filter({ hasText: "Profile updated." })).toBeVisible();
  await card.getByRole("button", { name: "Suspend" }).click();
  await expect(card.getByRole("status").filter({ hasText: "Student suspended." })).toBeVisible();
  expect((await benPage.request.get("/api/student/profile")).status()).toBe(401);
  await signIn(benPage, ben.email, ben.password);
  await expect(benPage.getByRole("alert").filter({ hasText: /./ })).toBeVisible();
  await card.getByRole("button", { name: "Reactivate" }).click();
  await expect(card.getByRole("status").filter({ hasText: "Student reactivated." })).toBeVisible();
  await signIn(benPage, ben.email, ben.password);
  await expect(benPage).toHaveURL(/\/student\/dashboard/);
});

test("logout, password recovery and sign-in limit", async ({ request }) => {
  await annPage.goto("/student/dashboard");
  await annPage.getByRole("button", { name: "Logout" }).click();
  await expect(annPage).toHaveURL(/\/$/);
  await annPage.goto("/student/dashboard");
  await expect(annPage).toHaveURL(/\/login/);

  await annPage.goto("/forgot-password");
  await annPage.getByLabel("Email address").fill(ann.email);
  await annPage.getByRole("button", { name: "Send reset link" }).click();
  await expect(annPage.getByRole("status")).toContainText("reset link is on its way");
  const link = await linkFor(request, ann.email, "/reset-password");
  await annPage.goto(link);
  await annPage.getByLabel("New password", { exact: true }).fill("a-new-password-456");
  await annPage.getByLabel("Confirm password").fill("a-new-password-456");
  await annPage.getByRole("button", { name: "Change password" }).click();
  await expect(annPage.getByRole("link", { name: "Sign in" })).toBeVisible();
  await signIn(annPage, ann.email, ann.password);
  await expect(annPage.getByRole("alert").filter({ hasText: /./ })).toBeVisible();
  await signIn(annPage, ann.email, "a-new-password-456");
  await expect(annPage).toHaveURL(/\/student\/dashboard/);

  const statuses = [];
  for (let attempt = 0; attempt < 6; attempt++) {
    statuses.push((await call(benPage, "POST", "/api/auth/login", { email: "nobody@e2e.invalid", password: "wrong-password" })).status());
  }
  expect(statuses).toEqual([401, 401, 401, 401, 401, 429]);
});
