import { useEffect, useRef, useState, type FormEvent } from "react";
import type { Profile } from "../types";
import { useGenie } from "../useGenie";
import Bill from "./Bill";
import OrderTracker from "./OrderTracker";
import PreviewCard from "./PreviewCard";
import ToolTrace from "./ToolTrace";

const IDEAS = ["Something spicy under ₹300, within 30 minutes", "A light lunch, not too oily", "Meetha kuch, under ₹150"];

export default function ChatPage(props: { profile: Profile; onEditProfile: () => void; onLogOut: () => void }) {
  const genie = useGenie(props.profile.id);
  const { messages, cart, order, busy } = genie;
  const [cartOpen, setCartOpen] = useState(false);
  const input = useRef<HTMLInputElement>(null);
  const end = useRef<HTMLDivElement>(null);

  useEffect(() => {
    end.current?.scrollIntoView({ block: "end" });
  }, [messages]);

  function submit(event: FormEvent) {
    event.preventDefault();
    void genie.send(genie.draft);
  }

  function previewOrder() {
    setCartOpen(false);
    void genie.send("Preview my order");
  }

  // Order updates can arrive while a preview is waiting, so they don't count as a reply.
  const lastReplyId = messages.findLast((m) => m.role !== "note")?.id;

  return (
    <div className="flex h-dvh flex-col lg:grid lg:grid-cols-[1fr_400px]">
      <main className={`min-h-0 flex-1 flex-col lg:flex ${cartOpen ? "hidden" : "flex"}`}>
        <header className="flex items-center justify-between gap-3 border-b border-brinjal/15 px-4 py-2.5 sm:px-6">
          <h1 className="font-display text-xl font-bold sm:text-2xl">Twiggy Genie</h1>
          <nav className="flex gap-3 text-sm font-semibold sm:gap-5 sm:text-base">
            <button disabled={busy} onClick={genie.startNewChat}>New chat</button>
            <button disabled={busy} onClick={props.onEditProfile}>Profile</button>
            <button disabled={busy} onClick={props.onLogOut}>Log out</button>
          </nav>
        </header>

        <div role="log" aria-live="polite" aria-busy={busy} className="flex-1 overflow-y-auto px-4 py-6 sm:px-6">
          <div className="mx-auto max-w-2xl space-y-5">
            {messages.length === 0 && (
              <div className="pt-[12vh]">
                <p className="font-display text-4xl leading-tight font-bold">What are you hungry for?</p>
                <p className="mt-2 text-brinjal/80">Genie already knows your diet and allergies. Try one of these:</p>
                <div className="mt-5 flex flex-col items-start gap-2">
                  {IDEAS.map((idea) => (
                    <button key={idea} onClick={() => genie.send(idea)} className="rounded-2xl rounded-bl-none bg-mist px-4 py-2 text-left">{idea}</button>
                  ))}
                </div>
              </div>
            )}

            {messages.map((m) => {
              if (m.role === "note") return <p key={m.id} className="border-l-4 border-haldi pl-3 font-semibold">{m.text}</p>;
              if (m.role === "user") {
                return <p key={m.id} className="ml-auto w-fit max-w-[85%] rounded-2xl rounded-br-none bg-brinjal px-4 py-2 wrap-anywhere text-white">{m.text}</p>;
              }
              const last = m.id === lastReplyId;
              return (
                <div key={m.id}>
                  <ToolTrace tools={m.tools} />
                  {m.preview
                    ? <PreviewCard preview={m.preview} waiting={last && !busy} onYes={() => genie.send("yes")} onChange={() => input.current?.focus()} />
                    : <p className="max-w-prose wrap-anywhere whitespace-pre-line">{m.text || (last && busy ? "Thinking…" : "")}</p>}
                </div>
              );
            })}
            <div ref={end} />
          </div>
        </div>

        <div className="border-t border-brinjal/15 px-4 py-3 sm:px-6">
          <div className="mx-auto max-w-2xl">
            {genie.error && <p role="alert" className="mb-2 font-semibold text-chilli">{genie.error}</p>}
            <form onSubmit={submit} className="flex gap-2">
              <input ref={input} aria-label="Message Genie" placeholder="Tell Genie what you'd like" maxLength={2000}
                value={genie.draft} onChange={(e) => genie.setDraft(e.target.value)}
                className="min-w-0 flex-1 rounded-lg border-2 border-brinjal/25 px-4 py-2.5 text-base focus:border-brinjal focus:outline-none" />
              {busy
                ? <button key="stop" type="button" disabled={!genie.canStop} onClick={genie.stop} className="rounded-lg border-2 border-brinjal px-5 font-semibold disabled:opacity-50">Stop</button>
                : <button key="send" disabled={!genie.draft.trim()} className="rounded-lg bg-brinjal px-5 font-semibold text-white disabled:opacity-50">Send</button>}
            </form>
          </div>
        </div>
      </main>

      <aside className={`min-h-0 flex-1 space-y-6 overflow-y-auto bg-haldi p-5 lg:block lg:p-7 ${cartOpen ? "block" : "hidden"}`}>
        {order && <OrderTracker order={order} onCancel={() => genie.cancelOrder(order.order_id)} />}
        <Bill cart={cart} disabled={busy} onQuantity={genie.setQuantity} onOrder={previewOrder} />
        {cartOpen && genie.error && <p role="alert" className="font-semibold">{genie.error}</p>}
      </aside>

      <button onClick={() => setCartOpen(!cartOpen)} className="flex justify-between bg-brinjal px-5 py-3 font-semibold text-white lg:hidden">
        <span>{cartOpen ? "Back to chat" : order ? "Cart and order" : "View cart"}</span>
        <span className="tabular-nums">{cart?.total ? `₹${cart.total}` : ""}</span>
      </button>
    </div>
  );
}
