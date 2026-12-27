import type { Preview } from "../types";

interface Props {
  preview: Preview;
  waiting: boolean;   // false once the user has replied
  onYes: () => void;
  onChange: () => void;
}

export default function PreviewCard({ preview, waiting, onYes, onChange }: Props) {
  const { cart } = preview;
  return (
    <div className="max-w-md rounded-xl border-2 border-brinjal p-4">
      <p className="font-display text-xl font-bold">
        {preview.second_time ? `₹${cart.total} is a big order. Are you sure?` : `Order from ${cart.restaurant_name}?`}
      </p>
      <ul className="my-2">
        {cart.items.map((item) => (
          <li key={item.dish_id} className="flex justify-between gap-4">
            <span>{item.quantity} × {item.name}</span>
            <span className="tabular-nums">₹{item.line_total}</span>
          </li>
        ))}
      </ul>
      <p className="flex justify-between border-t border-brinjal/20 pt-2 font-semibold">
        <span>Total</span><span className="tabular-nums">₹{cart.total}</span>
      </p>
      <p className="mt-1 text-brinjal/80">About {cart.eta_minutes} minutes to {preview.delivery_address}</p>
      {preview.over_budget && <p className="mt-1 font-semibold">This is above your usual budget.</p>}
      {waiting && (
        <div className="mt-4 flex flex-wrap gap-2">
          <button onClick={onYes} className="rounded-lg bg-leaf px-5 py-2.5 font-semibold text-white">Yes, place it</button>
          <button onClick={onChange} className="rounded-lg border-2 border-brinjal/25 px-4 py-2 font-semibold">Change something</button>
        </div>
      )}
    </div>
  );
}
