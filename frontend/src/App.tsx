import { useEffect, useState } from "react";
import { api, clearToken, getToken, saveToken } from "./api";
import AuthPage from "./components/AuthPage";
import ChatPage from "./components/ChatPage";
import ProfilePage from "./components/ProfilePage";
import type { Profile } from "./types";

export default function App() {
  const [profile, setProfile] = useState<Profile | null>(null);
  const [loading, setLoading] = useState(getToken() !== null);
  const [error, setError] = useState("");
  const [editing, setEditing] = useState(false);

  function logOut() {
    clearToken();
    setProfile(null);
    setEditing(false);
  }

  function loadProfile() {
    setLoading(true);
    setError("");
    return api.profile().then(setProfile).catch((e: Error) => setError(e.message)).finally(() => setLoading(false));
  }

  useEffect(() => {
    if (getToken()) void loadProfile();
    window.addEventListener("twiggy:logout", logOut);
    return () => window.removeEventListener("twiggy:logout", logOut);
  }, []);

  if (loading) return <p className="grid h-dvh place-items-center">Opening Twiggy…</p>;

  if (!profile && getToken()) {
    return (
      <div className="grid h-dvh place-content-center gap-4 p-6 text-center">
        <p>{error}</p>
        <button onClick={loadProfile} className="rounded-lg bg-brinjal px-5 py-2.5 font-semibold text-white">Try again</button>
      </div>
    );
  }
  if (!profile) return <AuthPage onToken={(token) => { saveToken(token); void loadProfile(); }} />;
  if (editing) {
    return <ProfilePage profile={profile} onClose={() => setEditing(false)} onSaved={(p) => { setProfile(p); setEditing(false); }} />;
  }
  return <ChatPage key={profile.id} profile={profile} onEditProfile={() => setEditing(true)} onLogOut={logOut} />;
}
