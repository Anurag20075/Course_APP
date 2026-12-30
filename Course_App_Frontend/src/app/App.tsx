import InstructorDashboard from "../features/instructor/InstructorDashboard";
import InstructorApplication from "../features/instructor/InstructorApplication";
import Account from "../features/account/Account";
import Certificates from "../features/certificates/Certificates";
import Quizzes from "../features/quizzes/Quizzes";
import MyLearning from "../features/learning/MyLearning";
import Library from "../features/courses/Library";
import { useSession } from "../shared/session";
import { Navigate, useNavigate } from "react-router-dom";
import { useEffect, useState } from "react";
import { MotionConfig } from "motion/react";
import { BrowserRouter, Routes, Route, useLocation } from "react-router-dom";
import Home from "../features/home/Home";
import Auth from "../features/auth/Auth";
function Pages() {
  const { pathname, search, hash } = useLocation();
  const navigate = useNavigate();
  const session = useSession();
  const learningPath = new URLSearchParams(search).get("learning");
  const verifying = /^\/(?:certificates\/)?verify(?:\/|$)/.test(pathname);
  const returnCourse = new URLSearchParams(search).get("course");
  useEffect(() => {
    function expired() {
      if (verifying) return;
      navigate(
        /^\/courses\/\d+$/.test(pathname)
          ? "/login?course=" + pathname.split("/")[2]
          : pathname.startsWith("/instructor/") ||
              pathname.startsWith("/profile") ||
              pathname.startsWith("/settings") ||
              pathname.startsWith("/certificates") ||
              pathname.startsWith("/my-learning") ||
              pathname.startsWith("/learn/")
            ? "/login?learning=" + encodeURIComponent(pathname)
            : "/login",
        { replace: true, state: { expired: true } },
      );
    }
    window.addEventListener("session-expired", expired);
    return () => window.removeEventListener("session-expired", expired);
  }, [navigate, pathname, verifying]);
  useEffect(() => {
    if (hash) document.getElementById(hash.slice(1))?.scrollIntoView();
    else window.scrollTo(0, 0);
    const titles: Record<string, string> = {
      "/become-instructor": "Become an Instructor",
      "/instructor/dashboard": "Instructor Dashboard",
      "/instructor/apply": "Instructor Application",
      "/instructor/application-status": "Application Status",
      "/profile": "My Profile",
      "/profile/edit": "Edit Profile",
      "/settings": "Account Settings",
      "/settings/password": "Change Password",
    };
    document.title = titles[pathname]
      ? titles[pathname] + " | Learnspace"
      : (verifying
          ? "Verify certificate"
          : pathname.startsWith("/certificates")
            ? pathname === "/certificates"
              ? "My Certificates"
              : "Certificate viewer"
            : pathname.startsWith("/my-learning") ||
                pathname.startsWith("/learn/")
              ? "My Learning"
              : pathname.startsWith("/courses")
                ? "Explore Courses"
                : ({ "/login": "Sign In", "/register": "Create Account" }[
                    pathname
                  ] ?? "Learn today")) + " | Learnspace";
  }, [pathname, hash, verifying]);
  if (session && (pathname === "/login" || pathname === "/register"))
    return (
      <Navigate
        replace
        to={
          learningPath &&
          /^\/(?:instructor\/(?:apply|application-status|dashboard)|profile(?:\/edit)?|settings(?:\/password)?|certificates(?:\/[a-fA-F0-9-]{36})?|my-learning(?:\/[1-9]\d*(?:\/quizzes(?:\/[1-9]\d*(?:\/attempt|\/results\/[1-9]\d*)?)?)?)?|learn\/[1-9]\d*\/[1-9]\d*)$/.test(
            learningPath,
          )
            ? learningPath
            : returnCourse && /^[0-9]+$/.test(returnCourse)
              ? "/courses/" + returnCourse
              : search.includes("intent=teach")
                ? "/become-instructor"
                : "/"
        }
      />
    );
  return (
    <Routes>
      <Route path="/instructor/dashboard" element={<InstructorDashboard />} />
      <Route path="/become-instructor" element={<InstructorApplication />} />
      <Route path="/instructor/apply" element={<InstructorApplication />} />
      <Route
        path="/instructor/application-status"
        element={<InstructorApplication />}
      />
      <Route path="/profile" element={<Account />} />
      <Route path="/profile/edit" element={<Account />} />
      <Route path="/settings" element={<Account />} />
      <Route path="/settings/password" element={<Account />} />
      <Route path="/certificates/:code?" element={<Certificates />} />
      <Route path="/verify/:code?" element={<Certificates publicView />} />
      <Route
        path="/certificates/verify/:code?"
        element={<Certificates publicView />}
      />
      <Route path="/my-learning/:courseId/quizzes" element={<Quizzes />} />
      <Route
        path="/my-learning/:courseId/quizzes/:quizId"
        element={<Quizzes />}
      />
      <Route
        path="/my-learning/:courseId/quizzes/:quizId/attempt"
        element={<Quizzes />}
      />
      <Route
        path="/my-learning/:courseId/quizzes/:quizId/results/:attemptId"
        element={<Quizzes />}
      />
      <Route path="/learn/:courseId/:lessonId" element={<MyLearning />} />
      <Route path="/my-learning/:courseId?" element={<MyLearning />} />
      <Route path="/courses" element={<Library />} />
      <Route path="/courses/:courseId" element={<Library />} />
      <Route path="/" element={<Home />} />
      <Route path="/login" element={<Auth />} />
      <Route path="/register" element={<Auth />} />
    </Routes>
  );
}
export default function App() {
  const [reduced, setReduced] = useState(() => {
    try {
      return localStorage.getItem("learnspace.reduceMotion") === "true";
    } catch {
      return false;
    }
  });
  useEffect(() => {
    document.documentElement.toggleAttribute("data-less-motion", reduced);
    const update = () =>
      setReduced(document.documentElement.hasAttribute("data-less-motion"));
    window.addEventListener("motion-preference", update);
    return () => window.removeEventListener("motion-preference", update);
  }, [reduced]);
  return (
    <MotionConfig reducedMotion={reduced ? "always" : "user"}>
      <BrowserRouter>
        <Pages />
      </BrowserRouter>
    </MotionConfig>
  );
}
