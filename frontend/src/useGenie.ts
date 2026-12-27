import { useCallback, useEffect, useRef, useState } from "react";
import { api, chat, watchOrder } from "./api";
import type { Cart, GenieEvent, Message, Order, OrderStatus } from "./types";

interface Saved {
  threadId: string;
  messages: Message[];
  orderId: string | null;
  lastStatus: OrderStatus | null;
}

const newChat = () => ({ threadId: crypto.randomUUID(), messages: [] as Message[] });
const newMessage = (role: Message["role"], text: string): Message => ({ id: crypto.randomUUID(), role, text, tools: [] });

const UPDATES: Partial<Record<OrderStatus, (restaurant: string) => string>> = {
  ACCEPTED: (r) => `${r} accepted your order.`,
  PREPARING: (r) => `${r} is cooking your food. You can no longer cancel.`,
  OUT_FOR_DELIVERY: () => "Your order is on its way.",
  DELIVERED: () => "Delivered. Enjoy your meal!",
  CANCELLED: () => "Your order was cancelled.",
};

function load(key: string): Saved {
  try {
    const saved = localStorage.getItem(key);
    if (saved) return JSON.parse(saved);
  } catch {
    // Damaged or blocked storage: start fresh.
  }
  return { ...newChat(), orderId: null, lastStatus: null };
}

/** Everything the chat page needs: the conversation, the cart and the live order. */
export function useGenie(userId: string) {
  const storageKey = `twiggy_chat_${userId}`;
  const [saved, setSaved] = useState(() => load(storageKey));
  const [cart, setCart] = useState<Cart | null>(null);
  const [order, setOrder] = useState<Order | null>(null);
  const [busy, setBusy] = useState(false);
  const [canStop, setCanStop] = useState(false);
  const [error, setError] = useState("");
  const [draft, setDraft] = useState("");
  const controller = useRef<AbortController | null>(null);

  const { orderId, threadId } = saved;

  const setMessages = useCallback(
    (change: (messages: Message[]) => Message[]) => setSaved((s) => ({ ...s, messages: change(s.messages) })),
    [],
  );
  const showError = useCallback((e: unknown) => setError(e instanceof Error ? e.message : "Something went wrong."), []);
  const refreshCart = useCallback(() => api.cart().then(setCart).catch(showError), [showError]);

  useEffect(() => {
    try {
      localStorage.setItem(storageKey, JSON.stringify(saved));
    } catch {
      // The chat still works; it just won't survive a page reload.
    }
  }, [saved, storageKey]);

  useEffect(() => void refreshCart(), [refreshCart]);
  useEffect(() => () => controller.current?.abort(), []);

  // Live order updates, pushed into the chat as they happen.
  useEffect(() => {
    if (!orderId) return;
    const watching = new AbortController();
    const onUpdate = (update: Order) => {
      setOrder(update);
      setSaved((s) => {
        if (s.lastStatus === update.status) return s;
        const text = UPDATES[update.status]?.(update.restaurant_name);
        return {
          ...s,
          lastStatus: update.status,
          messages: text ? [...s.messages, newMessage("note", text)] : s.messages,
        };
      });
      if (update.status === "DELIVERED" || update.status === "CANCELLED") watching.abort();
    };
    (async () => {
      while (!watching.signal.aborted) {
        await watchOrder(orderId, watching.signal, onUpdate).catch(() => {});
        await new Promise((resolve) => setTimeout(resolve, 3000));   // reconnect if the stream drops
      }
    })();
    return () => watching.abort();
  }, [orderId]);

  async function send(text: string) {
    const message = text.trim();
    if (!message || busy) return;
    const question = newMessage("user", message);
    const reply = newMessage("genie", "");
    const update = (change: (m: Message) => Partial<Message>) =>
      setMessages((all) => all.map((m) => (m.id === reply.id ? { ...m, ...change(m) } : m)));

    let finished = false;
    let placing = false;
    let failure = "";
    setMessages((all) => [...all, question, reply]);
    setDraft("");
    setError("");
    setBusy(true);
    setCanStop(true);
    controller.current = new AbortController();

    const onEvent = (event: GenieEvent) => {
      switch (event.type) {
        case "token":
          update((m) => ({ text: m.text + event.text }));
          break;
        case "tool_call":
          if (event.name === "place_order") {
            placing = true;
            setCanStop(false);   // too late to stop: the order may already exist
          }
          update((m) => ({ text: "", tools: [...m.tools, { name: event.name, args: event.args, status: "running", error: "" }] }));
          break;
        case "tool_result":
          update((m) => ({
            tools: m.tools.map((t) =>
              t.name === event.name && t.status === "running"
                ? { ...t, status: event.ok ? "ok" : "failed", error: event.error }
                : t,
            ),
          }));
          if (event.name === "add_to_cart" || event.name === "place_order") void refreshCart();
          break;
        case "order_placed":
          setOrder(null);
          setSaved((s) => ({ ...s, orderId: event.order_id, lastStatus: null }));
          break;
        case "confirm":
          finished = true;
          update(() => ({ text: event.message, preview: event.preview }));
          break;
        case "message":
          finished = true;
          update(() => ({ text: event.text }));
          break;
        case "error":
          failure = event.message;
      }
    };

    try {
      await chat(threadId, message, controller.current.signal, onEvent);
    } catch (e) {
      if (!controller.current.signal.aborted) failure = e instanceof Error ? e.message : "Something went wrong.";
    }

    if (!finished && placing) {
      update(() => ({ text: "The connection dropped while placing your order. If your cart is empty, it went through." }));
      void refreshCart();
    } else if (!finished) {
      // A failed or stopped message is not kept. Its text goes back in the box.
      setMessages((all) => all.filter((m) => m.id !== question.id && m.id !== reply.id));
      setDraft(message);
      setError(failure);
      void refreshCart();
    }
    setBusy(false);
    setCanStop(false);
  }

  return {
    messages: saved.messages, cart, order, busy, canStop, error, draft, setDraft, send,
    stop: () => controller.current?.abort(),
    startNewChat: () => setSaved((s) => ({ ...s, ...newChat() })),
    setQuantity: (dishId: string, quantity: number) =>
      api.setQuantity(dishId, quantity).then(setCart).then(() => setError("")).catch(showError),
    cancelOrder: (id: string) => api.cancelOrder(id).then(() => setError("")).catch(showError),
  };
}
