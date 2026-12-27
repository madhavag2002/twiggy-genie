import { useState, type FormEvent } from "react";
import { api } from "../api";
import ProfileFields, { EMPTY_PROFILE, inputStyle } from "./ProfileFields";

export default function AuthPage({ onToken }: { onToken: (token: string) => void }) {
  const [signingUp, setSigningUp] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [profile, setProfile] = useState(EMPTY_PROFILE);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const { token } = signingUp ? await api.signUp(email, password, profile) : await api.logIn(email, password);
      onToken(token);
    } catch (e) {
      setError((e as Error).message);
      setBusy(false);
    }
  }

  return (
    <main className="min-h-dvh lg:grid lg:grid-cols-[5fr_6fr]">
      <section className="flex flex-col justify-between gap-6 bg-haldi p-6 sm:p-10 lg:sticky lg:top-0 lg:h-dvh lg:p-14">
        <p className="font-display text-2xl font-bold">Twiggy Genie</p>
        <div className="max-w-md">
          <h1 className="font-display text-4xl leading-[1.05] font-bold text-balance sm:text-5xl lg:text-6xl">
            Say what you're hungry for.
          </h1>
          <p className="mt-4 text-lg lg:text-xl">
            Genie finds it, checks it against your diet and allergies, and orders only after you say yes.
          </p>
        </div>
        <p className="hidden max-w-sm rounded-2xl rounded-bl-none bg-white p-4 text-lg lg:block">
          Kuch spicy, ₹300 ke andar, 30 minutes mein. No peanuts please.
        </p>
      </section>

      <section className="grid place-items-center p-6 sm:p-10">
        <form onSubmit={submit} className="w-full max-w-lg space-y-5">
          <h2 className="font-display text-3xl font-bold">{signingUp ? "Create your account" : "Log in"}</h2>
          <label className="block">
            <span className="mb-1 block font-semibold">Email</span>
            <input type="email" required autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} className={inputStyle} />
          </label>
          <label className="block">
            <span className="mb-1 block font-semibold">Password</span>
            <input type="password" required minLength={signingUp ? 8 : undefined} maxLength={64}
              autoComplete={signingUp ? "new-password" : "current-password"}
              value={password} onChange={(e) => setPassword(e.target.value)} className={inputStyle} />
            {signingUp && <span className="text-sm text-brinjal/75">At least 8 characters</span>}
          </label>
          {signingUp && <ProfileFields value={profile} onChange={setProfile} />}
          {error && <p role="alert" className="font-semibold text-chilli">{error}</p>}
          <button disabled={busy} className="w-full rounded-lg bg-brinjal py-3 text-lg font-semibold text-white disabled:opacity-60">
            {signingUp ? "Create account" : "Log in"}
          </button>
          <button type="button" onClick={() => { setSigningUp(!signingUp); setError(""); }} className="underline underline-offset-4">
            {signingUp ? "I already have an account" : "I'm new here. Create an account"}
          </button>
        </form>
      </section>
    </main>
  );
}
