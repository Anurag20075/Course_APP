import { logout, useSession } from "../session";
import { useState, useRef, type ReactNode } from "react";
import { motion } from "motion/react";
import { Link, NavLink } from "react-router-dom";
import { ArrowRight, Menu, X, BookOpen } from "lucide-react";
import "./landing.css";

export function Logo() {
  return (
    <Link className="logo" to="/">
      <BookOpen size={32} strokeWidth={2.5} />
      learnspace<span>.</span>
    </Link>
  );
}
const enter = { opacity: 0, y: 16 },
  show = { opacity: 1, y: 0 };
export function Reveal({ children }: { children: ReactNode }) {
  return (
    <motion.div
      initial={enter}
      whileInView={show}
      viewport={{ once: true, margin: "0px 0px -30px" }}
      transition={{ duration: 0.48 }}
    >
      {children}
    </motion.div>
  );
}

export function PublicHeader() {
  const session = useSession();
  const [menu, setMenu] = useState(false);
  const toggle = useRef<HTMLButtonElement>(null);
  return (
    <header
      className="wrap flex items-center justify-between"
      onKeyDown={(e) => {
        if (e.key === "Escape") {
          setMenu(false);
          toggle.current?.focus();
        }
      }}
      onBlur={(e) => {
        if (!e.currentTarget.contains(e.relatedTarget)) setMenu(false);
      }}
    >
      <Logo />
      <button
        id="menu"
        ref={toggle}
        aria-label="Navigation"
        aria-expanded={menu}
        aria-controls="links"
        onClick={() => setMenu(!menu)}
      >
        {menu ? <X /> : <Menu />}
      </button>
      <nav
        id="links"
        className={menu ? "open" : ""}
        onClick={() => setMenu(false)}
      >
        <NavLink to="/courses">Explore Courses</NavLink>
        {session && session.role !== "ADMIN" ? (
          <NavLink to="/my-learning">My Learning</NavLink>
        ) : (
          <Link to="/#preview">How it works</Link>
        )}
        {session?.role === "INSTRUCTOR" ? (
          <NavLink to="/instructor/dashboard">Instructor Dashboard</NavLink>
        ) : (
          session?.role !== "ADMIN" && (
            <NavLink to="/become-instructor">Become an Instructor</NavLink>
          )
        )}
        {!session && (
          <Link className="mobileLogin" to="/login">
            Login
          </Link>
        )}
        {session && (
          <Link className="mobileLogin" to="/profile">
            My Profile
          </Link>
        )}
      </nav>
      <div className="flex items-center gap-7">
        {session ? (
          <>
            <Link className="desktopLogin" to="/profile">
              My Profile
            </Link>
            <button className="btn" onClick={() => logout()}>
              Sign out
            </button>
          </>
        ) : (
          <>
            <Link className="desktopLogin" to="/login">
              Login
            </Link>
            <Link className="btn" to="/register">
              Get Started <ArrowRight />
            </Link>
          </>
        )}
      </div>
    </header>
  );
}
export function PublicFooter() {
  const session = useSession();
  return (
    <footer>
      <div className="wrap">
        <Logo />
        <div>
          <strong>Explore</strong>
          <Link to="/courses">Courses</Link>
          <Link to="/#preview">Product preview</Link>
          <Link to="/verify">Verify certificate</Link>
        </div>
        <div>
          <strong>Account</strong>
          {session && session.role !== "ADMIN" && (
            <Link to="/instructor/application-status">Application status</Link>
          )}
          {session && (
            <>
              <Link to="/profile">My Profile</Link>
              <Link to="/settings">Account Settings</Link>
            </>
          )}
          {session?.role !== "ADMIN" && (
            <Link to="/certificates">My Certificates</Link>
          )}
          {session && session.role !== "ADMIN" && (
            <Link to="/my-learning">My Learning</Link>
          )}
          {session ? (
            <button onClick={() => logout()}>Sign out</button>
          ) : (
            <>
              <Link to="/login">Login</Link>
              <Link to="/register">Sign up</Link>
            </>
          )}
        </div>
        <div>
          <strong>Learnspace</strong>
          {session?.role === "INSTRUCTOR" ? (
            <NavLink to="/instructor/dashboard">Instructor Dashboard</NavLink>
          ) : (
            session?.role !== "ADMIN" && (
              <NavLink to="/become-instructor">Become an Instructor</NavLink>
            )
          )}
          <Link to="/#faq">FAQ</Link>
          <a href="#top">Back to top ↑</a>
        </div>
      </div>
    </footer>
  );
}
