import { useState, type FormEvent } from "react";
import { api } from "../api";
import type { Profile, ProfileInput } from "../types";
import ProfileFields from "./ProfileFields";

export default function ProfilePage(props: { profile: Profile; onSaved: (p: Profile) => void; onClose: () => void }) {
  const { id: _id, email, ...initial } = props.profile;
  const [value, setValue] = useState<ProfileInput>(initial);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      props.onSaved(await api.saveProfile(value));
    } catch (e) {
      setError((e as Error).message);
      setBusy(false);
    }
  }

  return (
    <main className="mx-auto max-w-xl p-6 sm:py-12">
      <h1 className="font-display text-3xl font-bold">Your profile</h1>
      <p className="mb-6 text-brinjal/75">{email}</p>
      <form onSubmit={submit} className="space-y-6">
        <ProfileFields value={value} onChange={setValue} />
        {error && <p role="alert" className="font-semibold text-chilli">{error}</p>}
        <div className="flex gap-3">
          <button disabled={busy} className="rounded-lg bg-brinjal px-6 py-2.5 font-semibold text-white disabled:opacity-60">Save profile</button>
          <button type="button" onClick={props.onClose} className="rounded-lg px-4 py-2.5 font-semibold">Go back</button>
        </div>
      </form>
    </main>
  );
}
