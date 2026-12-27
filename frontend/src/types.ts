export type Diet = "veg" | "jain" | "eggetarian" | "nonveg";

export interface ProfileInput {
  diet: Diet;
  allergens: string[];
  city: string;
  address: string;
  budget: number;
  lat: number | null;
  lng: number | null;
}

export interface Profile extends ProfileInput {
  id: string;
  email: string | null;
}

export interface CartLine {
  dish_id: string;
  name: string;
  quantity: number;
  unit_price: number;
  line_total: number;
  blocked_reason: string;
}

export interface Cart {
  restaurant_id: string;
  restaurant_name: string;
  items: CartLine[];
  total: number;
  eta_minutes: number;
}

export interface Preview {
  cart: Cart;
  delivery_address: string;
  over_budget: boolean;
  second_time?: boolean;
}

export type OrderStatus = "PLACED" | "ACCEPTED" | "PREPARING" | "OUT_FOR_DELIVERY" | "DELIVERED" | "CANCELLED";

export interface Order {
  order_id: string;
  status: OrderStatus;
  restaurant_name: string;
  total: number;
  can_cancel: boolean;
}

export interface ToolStep {
  name: string;
  args: Record<string, unknown>;
  status: "running" | "ok" | "failed";
  error: string;
}

export interface Message {
  id: string;
  role: "user" | "genie" | "note";   // a note is an order update
  text: string;
  tools: ToolStep[];
  preview?: Preview;
}

/** What the agent streams while it answers. */
export type GenieEvent =
  | { type: "token"; text: string }
  | { type: "tool_call"; name: string; args: Record<string, unknown> }
  | { type: "tool_result"; name: string; ok: boolean; error: string }
  | { type: "confirm"; message: string; preview: Preview }
  | { type: "message"; text: string }
  | { type: "order_placed"; order_id: string }
  | { type: "error"; message: string }
  | { type: "done" };
