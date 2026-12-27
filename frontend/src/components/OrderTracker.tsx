import type { Order, OrderStatus } from "../types";

const STAGES: [OrderStatus, string][] = [
  ["PLACED", "Order placed"], ["ACCEPTED", "Accepted"], ["PREPARING", "Cooking"],
  ["OUT_FOR_DELIVERY", "On the way"], ["DELIVERED", "Delivered"],
];

export default function OrderTracker({ order, onCancel }: { order: Order; onCancel: () => void }) {
  const current = STAGES.findIndex(([status]) => status === order.status);
  return (
    <section aria-label="Your order" className="px-1">
      <h2 className="font-display text-2xl font-bold">{order.restaurant_name}</h2>
      <p>₹{order.total}{order.status === "CANCELLED" && ", cancelled"}</p>
      {order.status !== "CANCELLED" && (
        <ol className="mt-3">
          {STAGES.map(([status, label], i) => (
            <li key={status} aria-current={i === current ? "step" : undefined} className="relative flex items-center gap-3 pb-3 last:pb-0">
              {i < STAGES.length - 1 && (
                <span className={`absolute top-5 left-[9px] h-full w-0.5 ${i < current ? "bg-brinjal" : "bg-brinjal/25"}`} />
              )}
              <span className={`relative size-5 rounded-full border-2 border-brinjal ${i <= current ? "bg-brinjal" : "bg-haldi"}`} />
              <span className={i === current ? "text-lg font-semibold" : i > current ? "text-brinjal/80" : ""}>{label}</span>
            </li>
          ))}
        </ol>
      )}
      {order.can_cancel && (
        <button onClick={onCancel} className="mt-3 font-semibold underline underline-offset-4">Cancel order</button>
      )}
    </section>
  );
}
