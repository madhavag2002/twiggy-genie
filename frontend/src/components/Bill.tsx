import type { Cart } from "../types";

interface Props {
  cart: Cart | null;
  disabled: boolean;
  onQuantity: (dishId: string, quantity: number) => void;
  onOrder: () => void;
}

export default function Bill({ cart, disabled, onQuantity, onOrder }: Props) {
  const step = "grid size-8 place-items-center rounded-md bg-mist text-lg leading-none disabled:opacity-50";
  return (
    <section aria-label="Your cart" className="bill bg-white px-5 pt-5">
      <h2 className="text-center font-display text-2xl font-bold">
        {cart?.items.length ? cart.restaurant_name : "Your cart"}
      </h2>
      {!cart?.items.length ? (
        <p className="py-6 text-center">Nothing here yet. Tell Genie what you'd like.</p>
      ) : (
        <>
          <p className="border-b-2 border-dashed border-brinjal/30 pb-3 text-center">Arrives in about {cart.eta_minutes} minutes</p>
          <ul className="divide-y divide-dashed divide-brinjal/20">
            {cart.items.map((item) => (
              <li key={item.dish_id} className="py-3">
                <div className="flex justify-between gap-3">
                  <span className="font-semibold">{item.name}</span>
                  <span className="tabular-nums">₹{item.line_total}</span>
                </div>
                <div className="mt-1.5 flex items-center gap-3">
                  <button disabled={disabled} className={step} aria-label={`One less ${item.name}`}
                    onClick={() => onQuantity(item.dish_id, item.quantity - 1)}>−</button>
                  <span className="min-w-5 text-center font-semibold tabular-nums">{item.quantity}</span>
                  <button disabled={disabled} className={step} aria-label={`One more ${item.name}`}
                    onClick={() => onQuantity(item.dish_id, item.quantity + 1)}>+</button>
                  <span className="text-sm text-brinjal/75">₹{item.unit_price} each</span>
                </div>
                {item.blocked_reason && (
                  <p className="mt-1 text-sm font-semibold text-chilli">
                    {item.blocked_reason.replace(/^[A-Z_]+: /, "")}. Remove it to order.
                  </p>
                )}
              </li>
            ))}
          </ul>
          <p className="flex items-baseline justify-between border-t-2 border-dashed border-brinjal/30 pt-3">
            <span className="font-semibold">Total</span>
            <span className="font-display text-3xl font-bold tabular-nums">₹{cart.total}</span>
          </p>
          <button disabled={disabled} onClick={onOrder}
            className="mt-3 w-full rounded-lg bg-brinjal py-3 font-semibold text-white disabled:opacity-60">Preview order</button>
        </>
      )}
    </section>
  );
}
