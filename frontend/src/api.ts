import type { Cart, GenieEvent, Order, Profile, ProfileInput } from "./types";

const API = import.meta.env.VITE_API_URL ?? "http://localhost:8080";
const AGENT = import.meta.env.VITE_AGENT_URL ?? "http://localhost:8000";
const TOKEN_KEY = "twiggy_token";

export const getToken = () => localStorage.getItem(TOKEN_KEY);
export const saveToken = (token: string) => localStorage.setItem(TOKEN_KEY, token);
export const clearToken = () => localStorage.removeItem(TOKEN_KEY);

export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message);
  }
}

async function send(url: string, init: RequestInit = {}): Promise<Response> {
  const headers = new Headers(init.headers);
  const token = getToken();
  if (token) headers.set("Authorization", `Bearer ${token}`);
  if (init.body) headers.set("Content-Type", "application/json");

  let response: Response;
  try {
    response = await fetch(url, { ...init, headers });
  } catch (error) {
    if (init.signal?.aborted) throw error;
    throw new ApiError(0, "Can't reach Twiggy. Check your connection and try again.");
  }
  if (response.ok) return response;

  // An old token: go back to the login page.
  if (response.status === 401 && token) window.dispatchEvent(new Event("twiggy:logout"));
  const body = await response.json().catch(() => ({}));
  throw new ApiError(response.status, body.message ?? "Something went wrong. Try again.");
}

async function json<T>(path: string, method = "GET", body?: unknown): Promise<T> {
  const response = await send(API + path, { method, body: body === undefined ? undefined : JSON.stringify(body) });
  return response.json();
}

export const api = {
  signUp: (email: string, password: string, profile: ProfileInput) =>
    json<{ token: string }>("/api/auth/signup", "POST", { email, password, profile }),
  logIn: (email: string, password: string) => json<{ token: string }>("/api/auth/login", "POST", { email, password }),
  profile: () => json<Profile>("/api/me"),
  saveProfile: (profile: ProfileInput) => json<Profile>("/api/me", "PUT", profile),
  cart: () => json<Cart>("/api/cart"),
  setQuantity: (dishId: string, quantity: number) =>
    json<Cart>("/api/cart/items", "POST", { dish_id: dishId, quantity, set_quantity: true }),
  cancelOrder: (id: string) => json<Order>(`/api/orders/${id}/cancel`, "POST"),
};

/** Reads a server-sent event stream. We use fetch because EventSource cannot send a bearer token. */
async function readEvents<T>(response: Response, onEvent: (event: T) => void) {
  const reader = response.body!.pipeThrough(new TextDecoderStream()).getReader();
  let buffer = "";
  while (true) {
    const { done, value } = await reader.read();
    if (done) return;
    buffer += value;
    const lines = buffer.split(/\r?\n/);
    buffer = lines.pop()!;
    for (const line of lines) {
      if (line.startsWith("data:")) onEvent(JSON.parse(line.slice(5)) as T);
    }
  }
}

export async function chat(threadId: string, message: string, signal: AbortSignal, onEvent: (e: GenieEvent) => void) {
  const body = JSON.stringify({ thread_id: threadId, message });
  await readEvents(await send(`${AGENT}/chat`, { method: "POST", body, signal }), onEvent);
}

export async function watchOrder(id: string, signal: AbortSignal, onEvent: (order: Order) => void) {
  await readEvents(await send(`${API}/api/orders/${id}/events`, { signal }), onEvent);
}
