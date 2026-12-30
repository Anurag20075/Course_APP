import { useState, useRef, useEffect, type FormEvent } from "react";
import {
  Link,
  NavLink,
  Navigate,
  useLocation,
  useNavigate,
} from "react-router-dom";
import { motion, useReducedMotion } from "motion/react";
import {
  ArrowRight,
  ArrowUpRight,
  UserRound,
  Settings,
  KeyRound,
  Eye,
  EyeOff,
  LoaderCircle,
  LogOut,
  PencilLine,
} from "lucide-react";
import { PublicHeader, PublicFooter } from "../../shared/layout/PublicLayout";
import { apiFetch, logout, useSession } from "../../shared/session";
import "./account.css";

type Profile = {
  username: string;
  email: string;
  role: string;
  displayName: string | null;
  bio: string | null;
  learningAccess: boolean;
  createdAt: string | null;
};
async function parse(res: Response): Promise<Profile> {
  if (!res.ok) throw Error();
  const data = await res.json();
  if (
    !data ||
    !["username", "email", "role"].every(
      (field) => typeof data[field] === "string",
    ) ||
    !["displayName", "bio", "createdAt"].every(
      (field) => data[field] == null || typeof data[field] === "string",
    ) ||
    typeof data.learningAccess !== "boolean"
  )
    throw Error();
  return data;
}
const pages = [
  { path: "/profile", title: "My Profile", Icon: UserRound },
  { path: "/profile/edit", title: "Edit Profile", Icon: PencilLine },
  { path: "/settings", title: "Account Settings", Icon: Settings },
  { path: "/settings/password", title: "Change Password", Icon: KeyRound },
];
function Spinner() {
  return (
    <LoaderCircle className="motion-safe:animate-spin" aria-hidden="true" />
  );
}
function PasswordField({ name, label }: { name: string; label: string }) {
  const [show, toggle] = useState(false);
  return (
    <div className="acctField">
      <label htmlFor={name}>{label}</label>
      <div className="relative">
        <input
          type={show ? "text" : "password"}
          id={name}
          name={name}
          required
          autoComplete={
            name === "currentPassword" ? "current-password" : "new-password"
          }
          maxLength={72}
        />
        <button
          type="button"
          aria-label={(show ? "Hide " : "Show ") + label}
          onClick={() => toggle(!show)}
        >
          {show ? <EyeOff size={20} /> : <Eye size={20} />}
        </button>
      </div>
    </div>
  );
}
function AccountForm({
  onChanged,
  profile,
  password,
}: {
  profile: Profile;
  password: boolean;
  onChanged: () => void;
}) {
  const [bio, setBio] = useState(profile.bio ?? "");
  const [error, fail] = useState("");
  const [busy, wait] = useState(false);
  const operation = useRef<AbortController | null>(null);
  const navigate = useNavigate();
  useEffect(() => () => operation.current?.abort(), []);
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (operation.current) return;
    const form = e.currentTarget;
    const data = new FormData(form);
    const get = (field: string) => String(data.get(field) ?? "");
    const displayName = get("displayName").trim();
    const currentPassword = get("currentPassword"),
      newPassword = get("newPassword");
    function invalid(name: string, text: string) {
      fail(text);
      const field = form.elements.namedItem(name);
      if (field instanceof HTMLInputElement) field.focus();
    }
    if (password) {
      const bytes = (text: string) => new TextEncoder().encode(text).length;
      if (!currentPassword.trim() || bytes(currentPassword) > 72)
        return invalid(
          "currentPassword",
          "Enter your current password (up to 72 bytes).",
        );
      if (
        !newPassword.trim() ||
        newPassword.length < 8 ||
        bytes(newPassword) > 72
      )
        return invalid(
          "newPassword",
          "Use at least 8 characters and at most 72 bytes.",
        );
      if (newPassword === currentPassword)
        return invalid("newPassword", "Choose a different password.");
      if (get("confirm") !== newPassword)
        return invalid("confirm", "The passwords do not match.");
    } else if (!displayName)
      return invalid("displayName", "Enter a display name.");
    const controller = new AbortController();
    operation.current = controller;
    wait(true);
    fail("");
    try {
      const response = await apiFetch(password ? "/me/password" : "/me", {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        signal: AbortSignal.any([
          controller.signal,
          AbortSignal.timeout(20000),
        ]),
        body: JSON.stringify(
          password
            ? { currentPassword, newPassword }
            : { displayName, bio: bio.trim() },
        ),
      });
      if (controller.signal.aborted) return;
      if (password && response.status === 403)
        return invalid(
          "currentPassword",
          "Check your current password and try again.",
        );
      if (password && response.status === 409)
        return invalid("newPassword", "Choose a different password.");
      if (response.status === 400)
        return fail("Check your entries and try again.");
      if (password) {
        if (response.status !== 204) throw Error();
        form.reset();
        onChanged();
      } else {
        await parse(response);
        if (!controller.signal.aborted)
          navigate("/profile", { replace: true, state: { saved: true } });
      }
    } catch {
      if (!controller.signal.aborted)
        fail(
          password
            ? "We couldn’t confirm the change. Check your connection and sign in again if needed."
            : "We couldn’t confirm your changes. Please try again.",
        );
    } finally {
      operation.current = null;
      if (!controller.signal.aborted) wait(false);
    }
  }
  return (
    <form onSubmit={submit} onChange={() => fail("")} aria-busy={busy}>
      <fieldset disabled={busy}>
        {password ? (
          <>
            <p>Changing your password signs you out of all sessions.</p>
            <PasswordField name="currentPassword" label="Current password" />
            <PasswordField name="newPassword" label="New password" />
            <div className="acctHint">
              At least 8 characters, up to 72 bytes.
            </div>
            <PasswordField name="confirm" label="Confirm new password" />
          </>
        ) : (
          <>
            <p>Your username and sign-in email stay the same.</p>
            <div className="acctField">
              <label htmlFor="displayName">Display name</label>
              <input
                id="displayName"
                name="displayName"
                defaultValue={profile.displayName || profile.username}
                required
                maxLength={120}
                autoComplete="name"
              />
            </div>
            <div className="acctField">
              <label htmlFor="bio">
                Bio <span>{bio.length} / 1000</span>
              </label>
              <textarea
                id="bio"
                name="bio"
                rows={6}
                maxLength={1000}
                value={bio}
                onChange={(e) => setBio(e.target.value)}
                placeholder="What are you learning or working on?"
              />
            </div>
          </>
        )}
        {error && <div role="alert">{error}</div>}
        <div className="acctActions">
          <button className="btn">
            {busy ? (
              <>
                <Spinner />
                Saving…
              </>
            ) : password ? (
              "Change password"
            ) : (
              "Save changes"
            )}
          </button>
          {!busy && (
            <Link to={password ? "/settings" : "/profile"}>Cancel</Link>
          )}
        </div>
      </fieldset>
    </form>
  );
}
function SettingsPanel() {
  const [reduced, set] = useState(
    document.documentElement.hasAttribute("data-less-motion"),
  );
  function update(value: boolean) {
    set(value);
    document.documentElement.toggleAttribute("data-less-motion", value);
    window.dispatchEvent(new Event("motion-preference"));
    try {
      localStorage.setItem("learnspace.reduceMotion", String(value));
    } catch {
      /* Preference remains active in the current tab. */
    }
  }
  return (
    <>
      <Link className="acctRow" to="/profile/edit">
        <div>
          <strong>Edit profile</strong>Change your display name and bio.
        </div>
        <ArrowRight />
      </Link>
      <Link className="acctRow" to="/settings/password">
        <div>
          <strong>Change password</strong>Update how you sign in.
        </div>
        <KeyRound />
      </Link>
      <label className="acctRow">
        <span>
          <strong>Reduce motion</strong>Limit animations in this browser. System
          preferences still apply.
        </span>
        <input
          type="checkbox"
          checked={reduced}
          onChange={(e) => update(e.target.checked)}
        />
      </label>
      <button className="acctRow" onClick={() => logout()}>
        <strong>Sign out</strong>
        <LogOut />
      </button>
    </>
  );
}
function AccountBody({ onChanged }: { onChanged: () => void }) {
  const { pathname, state } = useLocation();
  const [profile, set] = useState<Profile>();
  const [error, fail] = useState(false);
  const [version, retry] = useState(0);
  const reduced = useReducedMotion();
  const page =
    pages.find((p) => p.path === pathname.replace(/\/$/, "")) ?? pages[0];
  useEffect(() => {
    const controller = new AbortController();
    apiFetch("/me", {
      cache: "no-store",
      signal: AbortSignal.any([controller.signal, AbortSignal.timeout(15000)]),
    })
      .then(parse)
      .then((value) => {
        if (!controller.signal.aborted) set(value);
      })
      .catch(() => {
        if (!controller.signal.aborted) fail(true);
      });
    return () => controller.abort();
  }, [version]);
  if (error)
    return (
      <div className="wrap feedback" role="alert">
        Couldn’t load your account.{" "}
        <button
          className="underline"
          onClick={() => {
            fail(false);
            retry((v) => v + 1);
          }}
        >
          Try again
        </button>
      </div>
    );
  if (!profile)
    return (
      <div className="wrap feedback action" role="status">
        <Spinner /> Loading account…
      </div>
    );
  const name = profile.displayName || profile.username;
  return (
    <div className="wrap accountGrid">
      <div className="accountSide">
        <div className="accountBadge">
          <div className="monogram" aria-hidden="true">
            {Array.from(name)[0]?.toUpperCase()}
            <span>✳</span>
          </div>
          <strong>{name}</strong>@{profile.username}
        </div>
        <div role="navigation" aria-label="Account">
          {pages.map(({ path, title, Icon }) => (
            <NavLink key={path} end to={path}>
              <Icon />
              {title}
            </NavLink>
          ))}
        </div>
      </div>
      <motion.section
        initial={reduced ? false : { opacity: 0, y: 14 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.32 }}
      >
        <div className="eyebrow">Learnspace / Account</div>
        <h1>
          {page.title}
          <span>.</span>
        </h1>
        {page.path === "/profile" ? (
          <>
            {state?.saved && <div role="status">Profile updated.</div>}
            <div className="bioBlock">
              <h2>{name}</h2>
              <p>{profile.bio || "Add a short bio to introduce yourself."}</p>
              <Link className="btn" to="/profile/edit">
                Edit profile <PencilLine />
              </Link>
            </div>
            <dl>
              {[
                ["Username", profile.username],
                ["Email", profile.email],
                ["Account role", profile.role.toLowerCase()],
                [
                  "Member since",
                  profile.createdAt &&
                  Number.isFinite(Date.parse(profile.createdAt))
                    ? new Date(profile.createdAt).toLocaleDateString(
                        undefined,
                        { month: "long", year: "numeric" },
                      )
                    : "Unavailable",
                ],
              ].map(([key, value]) => (
                <div key={key}>
                  <dt>{key}</dt>
                  <dd>{value}</dd>
                </div>
              ))}
            </dl>
            {profile.learningAccess && (
              <div className="acctActions">
                <Link className="action" to="/my-learning">
                  My Learning <ArrowUpRight />
                </Link>
                <Link className="action" to="/certificates">
                  My Certificates <ArrowUpRight />
                </Link>
              </div>
            )}
          </>
        ) : page.path === "/settings" ? (
          <SettingsPanel />
        ) : (
          <AccountForm
            onChanged={onChanged}
            profile={profile}
            password={page.path === "/settings/password"}
          />
        )}
      </motion.section>
    </div>
  );
}
export default function Account() {
  const [changed, setChanged] = useState(false);
  useEffect(() => {
    if (changed) logout();
  }, [changed]);
  const session = useSession();
  const { pathname, state } = useLocation();
  if (changed)
    return session ? (
      <div role="status">Signing out…</div>
    ) : (
      <Navigate replace to="/login" state={{ passwordChanged: true }} />
    );
  if (!session)
    return (
      <Navigate
        replace
        to={"/login?learning=" + encodeURIComponent(pathname)}
        state={state}
      />
    );
  return (
    <div className="landing account" id="top">
      <PublicHeader />
      <main>
        <AccountBody
          onChanged={() => setChanged(true)}
          key={pathname + session.email}
        />
      </main>
      <PublicFooter />
    </div>
  );
}
