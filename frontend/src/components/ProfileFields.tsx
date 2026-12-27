import { useState } from "react";
import type { Diet, ProfileInput } from "../types";

const DIETS: [Diet, string][] = [["veg", "Veg"], ["jain", "Jain"], ["eggetarian", "Eggetarian"], ["nonveg", "Non-veg"]];
const ALLERGENS: [string, string][] = [
  ["dairy", "Dairy"], ["gluten", "Gluten"], ["soy", "Soy"], ["peanut", "Peanut"],
  ["tree_nut", "Tree nuts"], ["egg", "Egg"], ["shellfish", "Shellfish"],
];
const CITIES = ["Bengaluru", "Chennai", "Delhi", "Hyderabad", "Mumbai", "Pune"];

export const EMPTY_PROFILE: ProfileInput = {
  diet: "veg", allergens: [], city: "Bengaluru", address: "", budget: 500, lat: null, lng: null,
};
export const inputStyle = "w-full rounded-lg border-2 border-brinjal/25 bg-white px-3 py-2 focus:border-brinjal focus:outline-none";

function Pill(props: { type: "radio" | "checkbox"; checked: boolean; label: string; onChange: () => void }) {
  return (
    <label className={`cursor-pointer rounded-full border-2 px-3.5 py-1 has-focus-visible:outline-3 has-focus-visible:outline-offset-2 ${
      props.checked ? "border-brinjal bg-brinjal text-white" : "border-brinjal/25"}`}>
      <input type={props.type} name={props.type === "radio" ? "diet" : undefined} checked={props.checked}
        onChange={props.onChange} className="sr-only" />
      {props.label}
    </label>
  );
}

export default function ProfileFields({ value, onChange }: { value: ProfileInput; onChange: (p: ProfileInput) => void }) {
  const [locationNote, setLocationNote] = useState("");
  const set = (change: Partial<ProfileInput>) => onChange({ ...value, ...change });
  // The old map position no longer matches a new address, so it is cleared.
  const move = (change: Partial<ProfileInput>) => { set({ ...change, lat: null, lng: null }); setLocationNote(""); };

  function useMyLocation() {
    if (!navigator.geolocation) return setLocationNote("Your browser can't share a location.");
    setLocationNote("Finding you…");
    navigator.geolocation.getCurrentPosition(
      ({ coords }) => { set({ lat: coords.latitude, lng: coords.longitude }); setLocationNote("Location added."); },
      () => setLocationNote("Couldn't get your location. We'll use the city centre."),
    );
  }

  return (
    <div className="space-y-5">
      <fieldset>
        <legend className="mb-1.5 font-semibold">I eat</legend>
        <div className="flex flex-wrap gap-2">
          {DIETS.map(([id, label]) => (
            <Pill key={id} type="radio" label={label} checked={value.diet === id} onChange={() => set({ diet: id })} />
          ))}
        </div>
      </fieldset>

      <fieldset>
        <legend className="mb-1.5 font-semibold">I'm allergic to</legend>
        <div className="flex flex-wrap gap-2">
          {ALLERGENS.map(([id, label]) => {
            const on = value.allergens.includes(id);
            return <Pill key={id} type="checkbox" label={label} checked={on}
              onChange={() => set({ allergens: on ? value.allergens.filter((a) => a !== id) : [...value.allergens, id] })} />;
          })}
        </div>
        <p className="mt-2 text-sm text-brinjal/75">Menus list only these seven. For any other allergy, check with the restaurant.</p>
      </fieldset>

      <div className="grid gap-4 sm:grid-cols-2">
        <label className="block">
          <span className="mb-1 block font-semibold">City</span>
          <select value={value.city} onChange={(e) => move({ city: e.target.value })} className={inputStyle}>
            {CITIES.map((c) => <option key={c}>{c}</option>)}
          </select>
        </label>
        <label className="block">
          <span className="mb-1 block font-semibold">Usual budget (₹)</span>
          <input type="number" min={1} max={100000} required value={value.budget || ""}
            onChange={(e) => set({ budget: Number(e.target.value) })} className={inputStyle} />
        </label>
      </div>

      <div>
        <label className="block">
          <span className="mb-1 block font-semibold">Delivery address</span>
          <input required maxLength={255} autoComplete="street-address" value={value.address}
            onChange={(e) => move({ address: e.target.value })} className={inputStyle} />
        </label>
        <button type="button" onClick={useMyLocation} className="mt-2 text-sm font-semibold underline underline-offset-4">
          Use my location for better delivery times
        </button>
        <span role="status" className="ml-3 text-sm">{locationNote}</span>
      </div>
    </div>
  );
}
