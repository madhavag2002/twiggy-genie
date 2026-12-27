import type { ToolStep } from "../types";

const LABELS: Record<string, [doing: string, done: string]> = {
  search_restaurants: ["Searching restaurants", "Searched restaurants"],
  get_menu: ["Reading the menu", "Read the menu"],
  add_to_cart: ["Updating your cart", "Updated your cart"],
  view_cart: ["Checking your cart", "Checked your cart"],
  preview_order: ["Preparing a preview", "Prepared a preview"],
  place_order: ["Sending your yes", "Sent your yes"],
  track_order: ["Checking your order", "Checked your order"],
  cancel_order: ["Cancelling your order", "Cancelled your order"],
};

function describe(tool: ToolStep): string {
  if (tool.name === "place_order") return "You approved the preview";   // no need to show the internal id
  const parts = Object.entries(tool.args)
    .filter(([, v]) => v !== null && !(Array.isArray(v) && v.length === 0))
    .map(([k, v]) => `${k.replaceAll("_", " ")}: ${Array.isArray(v) ? v.join(", ") : v}`);
  return parts.join("\n") || "No extra details";
}

export default function ToolTrace({ tools }: { tools: ToolStep[] }) {
  if (tools.length === 0) return null;
  return (
    <ul className="mb-2 flex flex-wrap items-start gap-1.5 text-sm">
      {tools.map((tool, i) => {
        const [doing, done] = LABELS[tool.name] ?? [tool.name, tool.name];
        return (
          <li key={i}>
            <details className={`rounded-lg border px-2.5 py-1 ${tool.status === "failed" ? "border-chilli/40 text-chilli" : "border-brinjal/20"}`}>
              <summary className="cursor-pointer list-none">
                {tool.status === "running" && `${doing}…`}
                {tool.status === "ok" && <>{done} <span className="text-leaf" aria-label="done">✓</span></>}
                {tool.status === "failed" && `${doing}: not allowed or not found`}
              </summary>
              <p className="max-w-sm py-1 whitespace-pre-line">{describe(tool)}{tool.error && `\n${tool.error}`}</p>
            </details>
          </li>
        );
      })}
    </ul>
  );
}
