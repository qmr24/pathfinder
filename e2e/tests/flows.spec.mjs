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
  await section("applications");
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

const manage = async (title) => {
  await section("examinations");
  await admin.getByRole("link", { name: `Manage ${title}` }).click();
  await expect(admin.getByRole("heading", { level: 1, name: title })).toBeVisible();
};

async function createExamination(title, date, venue) {
  await section("examinations");
  await admin.getByLabel("Examination name").fill(title);
  await admin.getByLabel("Examination date").fill(date);
  await admin.getByLabel("Start time").fill("09:00");
  await admin.getByLabel("End time").fill("12:00");
  await admin.getByLabel("Venue").fill(venue);
  await admin.getByRole("button", { name: "Create examination" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "created as a draft" })).toBeVisible();
  await manage(title);
  await admin.getByRole("button", { name: "Publish", exact: true }).click();
  await expect(admin.getByRole("status").filter({ hasText: "status updated" })).toBeVisible();
}

test("subjects and enrolment", async () => {
  await section("subjects");
  await admin.getByLabel("Subject code").fill("E2E");
  await admin.getByLabel("Subject name").fill("Browser Studies");
  await admin.getByRole("button", { name: "Add subject" }).click();
  await expect(admin.getByRole("status").filter({ hasText: "Subject created." })).toBeVisible();

  await annPage.goto("/student/dashboard");
  await annPage.getByRole("button", { name: "Enrol in E2E" }).click();
  await expect(annPage.getByRole("button", { name: "Leave subject E2E" })).toBeVisible();

  await section("students");
  const card = admin.locator("article", { hasText: ben.email });
  await card.getByRole("button", { name: "View details and subjects" }).click();
  await card.getByRole("button", { name: "Assign E2E" }).click();
  await expect(card.getByRole("button", { name: "Remove enrolment in E2E" })).toBeVisible();
});

test("enrolled students appear at once and can be marked before the examination", async () => {
  await createExamination("Term One Paper", "2099-03-01", "Main Hall");
  await expect(admin.getByText("No students have enrolled yet.")).toBeVisible();

  await annPage.goto("/student/dashboard");
  await annPage.getByRole("button", { name: "Enrol in examination Term One Paper" }).click();
  await expect(annPage.getByRole("status").filter({ hasText: "Seat booked" })).toBeVisible();

  await admin.getByRole("button", { name: "Refresh list" }).click();
  await expect(admin.getByRole("heading", { name: "Enrolled students (1)" })).toBeVisible();
  await expect(admin.getByText(`NIC: ${ann.nic}`)).toBeVisible();
  await expect(admin.getByText("Marks pending", { exact: true }).last()).toBeVisible();

  const row = admin.getByRole("form", { name: `Marks for ${ann.email}` });
  await row.getByLabel(/^Marks/).fill("101");
  await row.getByRole("button", { name: `Save marks for ${ann.email}` }).click();
  await expect(admin.getByText("Marks entered, not published")).toHaveCount(0);
  await row.getByLabel(/^Marks/).fill("60");
  await row.getByRole("button", { name: `Save marks for ${ann.email}` }).click();
  await expect(admin.getByText("Marks entered, not published")).toBeVisible();
  await row.getByLabel(/^Marks/).fill("66");
  await row.getByLabel("Grade").fill("B");
  await row.getByRole("button", { name: `Save marks for ${ann.email}` }).click();
  await expect(row.getByLabel(/^Marks/)).toHaveValue("66");
  await annPage.goto("/marks");
  await expect(annPage.getByText("No examination results have been published yet.")).toBeVisible();

  await row.getByRole("button", { name: `Publish result for ${ann.email}` }).click();
  await expect(admin.getByText("Marks published")).toBeVisible();
  await annPage.reload();
  await expect(annPage.getByRole("cell", { name: "66 / 100" })).toBeVisible();

  // Ben never enrolled: marks can still be recorded for him.
  await admin.getByText("Add marks for a student who did not enrol").click();
  const extra = admin.getByRole("form", { name: "Add marks without a booking" });
  await extra.getByLabel("Student").selectOption(ben.email);
  await extra.getByLabel(/^Marks/).fill("47");
  await extra.getByRole("button", { name: "Save and publish" }).click();
  await expect(admin.getByText("Not enrolled")).toBeVisible();
  await benPage.goto("/marks");
  await expect(benPage.getByRole("cell", { name: "47 / 100" })).toBeVisible();
  await expect(benPage.getByText("66 / 100")).toHaveCount(0);

  const download = admin.waitForEvent("download");
  await admin.getByRole("button", { name: "Export students and results (CSV)" }).click();
  const csv = await (await download).createReadStream().then(async (stream) => (await stream.toArray()).join(""));
  expect(csv).toContain(ann.nic);
  expect(csv).toContain('"66"');
  expect(csv).toContain('"Not enrolled"');
});

test("students cancel a seat and book again", async () => {
  await annPage.goto("/student/dashboard");
  await annPage.getByRole("button", { name: "Cancel booking for Term One Paper" }).click();
  await expect(annPage.getByRole("status").filter({ hasText: "Booking cancelled" })).toBeVisible();
  await annPage.getByRole("button", { name: "Enrol in examination Term One Paper" }).click();
  await expect(annPage.getByText("You have a seat.")).toBeVisible();
  const exams = await (await annPage.request.get("/api/student/examinations")).json();
  const again = await call(annPage, "POST", `/api/student/examinations/${exams[0].id}/booking`);
  expect(again.status()).toBe(400);
  await manage("Term One Paper");
  await expect(admin.getByRole("heading", { name: "Enrolled students (1)" })).toBeVisible();
});

test("a cancelled examination stays visible to the students who booked it", async () => {
  await createExamination("Paper to cancel", "2099-04-01", "Room 2");
  await annPage.goto("/student/dashboard");
  await annPage.getByRole("button", { name: "Enrol in examination Paper to cancel" }).click();
  await expect(annPage.getByRole("status").filter({ hasText: "Seat booked" })).toBeVisible();

  await admin.getByRole("button", { name: "Cancel examination" }).click();
  await expect(admin.getByRole("heading", { name: "Enrolled students (0)" })).toBeVisible();
  await expect(admin.getByText(ann.email, { exact: true })).toBeVisible();
  await expect(admin.getByText("No marks: the examination was cancelled.")).toBeVisible();

  await annPage.reload();
  await expect(annPage.getByText("This examination was cancelled.")).toBeVisible();
  await expect(annPage.getByText("Booking status: Examination cancelled")).toBeVisible();
  await expect(annPage.getByRole("button", { name: "Enrol in examination Paper to cancel" })).toHaveCount(0);
  await expect(annPage.getByRole("button", { name: "Cancel booking for Paper to cancel" })).toHaveCount(0);
});

test("navigation follows the session", async ({ page }) => {
  await page.goto("/");
  const visitor = page.getByRole("navigation", { name: "Main" });
  await expect(visitor.getByRole("link", { name: "Login" })).toBeVisible();
  await expect(visitor.getByRole("link", { name: "Apply / Register" })).toBeVisible();
  await expect(visitor.getByRole("link", { name: /Dashboard/ })).toHaveCount(0);
  for (const [signedIn, dashboard] of [[admin, "Admin Dashboard"], [annPage, "Student Dashboard"]]) {
    await signedIn.goto("/");
    await signedIn.reload();
    const nav = signedIn.getByRole("navigation", { name: "Main" });
    await expect(nav.getByRole("link", { name: dashboard })).toBeVisible();
    await expect(nav.getByRole("button", { name: "Logout" })).toBeVisible();
    await expect(nav.getByRole("link", { name: "Login" })).toHaveCount(0);
    await expect(signedIn.getByRole("link", { name: /Apply|Register/ })).toHaveCount(0);
    await signedIn.goto("/login");
    await expect(signedIn).toHaveURL(/dashboard/);
  }
  await annPage.goto("/register");
  await expect(annPage.getByRole("heading", { name: "You are already signed in" })).toBeVisible();

  await page.setViewportSize({ width: 360, height: 760 });
  await page.getByRole("button", { name: "Toggle menu" }).click();
  await expect(visitor.getByRole("link", { name: "Apply / Register" })).toBeVisible();
});

test("the contact form validates and delivers to the organisation", async ({ page, request }) => {
  await page.goto("/contact");
  await page.getByLabel("Full name").fill("Curious Parent");
  await page.getByLabel("Email address").fill("parent@e2e.invalid");
  await page.getByLabel("Subject").fill("Admissions");
  await page.getByLabel("Message").fill("short");
  await page.getByRole("button", { name: "Send message" }).click();
  await expect(page.getByRole("status")).toHaveCount(0);
  await page.getByLabel("Message").fill("How do I register my child? <b>Thanks</b>");
  await page.getByRole("button", { name: "Send message" }).click();
  await expect(page.getByRole("status").filter({ hasText: "has been sent" })).toBeVisible();
  await expect(page.getByLabel("Message")).toHaveValue("");
  await expect.poll(async () => {
    const mails = await (await request.get("http://127.0.0.1:8025/")).json();
    return mails.find((mail) => mail.to.includes(process.env.CONTACT_RECIPIENT_EMAIL));
  }).toMatchObject({ reply_to: "parent@e2e.invalid", subject: "[Website contact] Admissions", html: expect.stringContaining("&lt;b&gt;") });
  const noToken = await page.request.post("/api/contact", { data: { fullName: "A", email: "a@e2e.invalid", subject: "s", message: "long enough message" } });
  expect(noToken.status()).toBe(403);
});

test("no broken links, missing images, script errors or server failures", async ({ page }) => {
  const problems = [];
  const links = new Set();
  const visit = async (target, path) => {
    const onError = (error) => problems.push(`${path}: ${error.message}`);
    const onConsole = (message) => { if (message.type() === "error" && !message.text().startsWith("Failed to load resource")) problems.push(`${path}: ${message.text()}`); };
    const onResponse = (response) => { if (response.status() >= 500 || (response.status() === 404 && !response.url().includes("fonts."))) problems.push(`${path}: ${response.status()} ${response.url()}`); };
    target.on("pageerror", onError); target.on("console", onConsole); target.on("response", onResponse);
    await target.goto(path);
    await target.waitForLoadState("networkidle");
    problems.push(...(await target.evaluate(() => [...document.images].filter((image) => !image.complete || image.naturalWidth === 0).map((image) => `missing image ${image.src}`))));
    for (const href of await target.evaluate(() => [...document.querySelectorAll('a[href^="/"]')].map((link) => link.getAttribute("href")))) links.add(href.split("#")[0]);
    target.off("pageerror", onError); target.off("console", onConsole); target.off("response", onResponse);
  };
  // Fonts are blocked on purpose in this suite, so their failures are filtered above.
  for (const path of ["/", "/about", "/contact", "/login", "/register", "/forgot-password"]) await visit(page, path);
  for (const path of ["/admin/dashboard", "/admin/dashboard#examinations"]) await visit(admin, path);
  for (const path of ["/student/dashboard", "/marks", "/resources"]) await visit(annPage, path);
  for (const href of links) {
    const response = await (href.startsWith("/admin") ? admin : annPage).request.get(href);
    if (response.status() >= 400) problems.push(`link ${href}: ${response.status()}`);
  }
  expect(problems).toEqual([]);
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
  for (const name of ["dashboard", "applications", "students", "subjects", "resources", "examinations", "announcements"]) {
    await section(name);
    await checkPage(admin, `admin ${name}`);
  }
  await manage("Term One Paper");
  await checkPage(admin, "admin examination management");
  for (const path of ["/student/dashboard", "/marks", "/resources"]) {
    await annPage.goto(path);
    await checkPage(annPage, `student ${path}`);
  }
});

test("students and visitors cannot use administrator functions", async ({ page }) => {
  const adminUrls = ["/api/admin/students", "/api/admin/registrations/pending", "/api/admin/subjects",
    "/api/admin/examinations", "/api/admin/resources", "/api/admin/announcements"];
  const students = await (await admin.request.get("/api/admin/students")).json();
  const benProfile = students.find((student) => student.email === ben.email);
  const [exam] = await (await admin.request.get("/api/admin/examinations")).json();
  for (const url of [...adminUrls, `/api/admin/examinations/${exam.id}/bookings`, `/api/admin/examinations/${exam.id}/results`, `/api/admin/students/${benProfile.id}`, `/api/admin/students/${benProfile.id}/enrolments`]) {
    expect.soft((await annPage.request.get(url)).status(), `student GET ${url}`).toBe(403);
    expect.soft((await page.request.get(url)).status(), `visitor GET ${url}`).toBe(401);
  }
  expect((await call(annPage, "POST", `/api/admin/examinations/${exam.id}/results`, { studentEmail: ann.email, marksObtained: 100, publish: true })).status()).toBe(403);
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
