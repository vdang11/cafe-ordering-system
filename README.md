# Cafe Ordering System

A mobile-first QR ordering platform for cafes, inspired by [123 Coffee House](https://www.123coffeehouse.com.au/s/order), [Bopple](https://bopple.app/fox-and-bow-red-hill/), Uber Eats, and DoorDash — with an Apple-style, minimal visual design.

Customers scan a QR code at their table, browse the menu, customize items, and place an order. Orders are routed to the correct preparation station (Kitchen or Front of House) and printed as dockets.

## Project Status

The **frontend** is in active development (React + Vite). The **backend** (Spring Boot 4.1 + MySQL 8.4) is being built: it starts, runs Flyway migrations and checks its module boundaries, but serves no endpoints yet. The frontend already loads the menu through the API layer described in [`docs/api-contract.md`](docs/api-contract.md), but serves it from local mock data while `VITE_USE_MOCK_MENU=true`. Checkout does not submit anywhere yet.

Sections below marked *(planned)* describe the intended design and are not implemented yet.

## Tech Stack

| Layer    | Technology |
|----------|------------|
| Frontend | React 19, Vite, Tailwind CSS v4, Zustand, React Router, Framer Motion, Radix UI / shadcn |
| Data fetching | TanStack Query, over a small `fetch` client in `api/client.js` |
| Backend  | Spring Boot 4.1, Java 21, Spring Modulith |
| Database | MySQL 8.4, Flyway |

## Project Structure

```
cafe-ordering-system/
├── docs/                     # api-contract.md
└── frontend/                 # React + Vite app (see frontend/README.md)
    └── src/
        ├── pages/            # MenuPage, CartPage, CheckoutPage, SuccessPage
        ├── components/       # cart/, menu/, ui/ (shadcn primitives)
        ├── store/            # Zustand stores (cartStore: cart lines as ids)
        ├── hooks/            # useMenu (menu query), useCart (cart joined with the menu)
        ├── api/              # HTTP client (client.js) and endpoint functions (menu.js)
        ├── lib/              # formatPrice, normalizeMenu, cart pricing (cart.js), cn
        ├── data/             # Mock menu data & modifier presets, served while VITE_USE_MOCK_MENU=true
        ├── routes/           # React Router route definitions
        └── layouts/          # MainLayout
```

## Getting Started

```bash
cd frontend
npm install
cp .env.example .env.local   # then adjust it for your machine
npm run dev       # start dev server at http://localhost:5173
npm run build     # production build
npm run lint      # run ESLint
npm run preview   # preview production build
```

| Variable | Purpose |
|----------|---------|
| `VITE_API_URL` | Base URL of the Spring Boot API. Defaults to `/api` when unset. Keep `/api` in development: the Vite dev server proxies it to Spring Boot on `http://localhost:8080`, so the backend needs no CORS and a phone on the same network reaches the API through your machine. |
| `VITE_USE_MOCK_MENU` | `true` serves the menu from `src/data/menuData.js`. Set it to `false` once `GET /api/menu` is live. There is deliberately no automatic fallback to the mock when the API fails, so an outage can never show stale prices. |

Vite reads env files only at startup: restart the dev server after changing either variable.

## Conventions

- **Language** — everything committed to this repository is written in English: code, identifiers, comments, commit messages, and docs.
- **Currency** — all prices are Australian dollars. Every price is rendered through `lib/formatPrice.js`, which pins the locale to `en-AU` and uses `currencyDisplay: "narrowSymbol"` so the output is always a plain `$8.50` — never `A$8.50` or `AUD 8.50`. Do not format prices inline.
- **Money** — the API sends prices as strings (`"6.50"`), and `lib/normalizeMenu.js` converts them to numbers once, at the boundary. Prices in the frontend are for display only: `formatPrice` rounds what is shown to two decimals, and the server recomputes every total from `DECIMAL(10,2)` / `BigDecimal` when an order is placed. The client never sends a price.

## Ordering Flow

```
Scan QR → Menu → Browse Categories → Product Modal (customize) →
Add to Cart → Floating Cart → Cart Review → Checkout (name, optional phone, table) →
Submit Order → Success Page
```

Rules:
- A sold-out product (`available: false`) stays on the menu, greyed out and marked "Sold out", but cannot be opened or added to the cart.
- Required modifiers must be selected before adding to cart. Optional modifiers can be cleared by tapping the active choice again; required ones always keep a selection.
- The Product Modal closes automatically after **Add To Cart** / **Save Changes**.
- Cart subtotal and the floating cart update instantly — no page refresh.
- Cart state survives route navigation and a full page reload; it is persisted to `localStorage` under the key `cafe-cart`.
- A cart line stores only the product id, the chosen option ids and the quantity. Names and prices are looked up in the current menu every time the cart is shown, so a price change reaches carts that already hold the product.
- A line whose product or chosen option has left the menu, whose counter is outside its group's range, or whose product is unavailable, is flagged: it is left out of the subtotal, can only be removed, and blocks checkout.
- A cart line holds at most 99 of an item.
- Checkout accepts the table number only as a whole number (`7`, not `7.5`), and caps the name, phone and notes at the lengths in [`docs/api-contract.md`](docs/api-contract.md).
- Two items with the same product and the same configuration collapse into a single line, regardless of the order the modifiers were chosen in. Editing a line re-merges it if it comes to match another line.

### Routes

| Path        | Page          |
|-------------|---------------|
| `/`         | MenuPage (entry point) |
| `/cart`     | CartPage |
| `/checkout` | CheckoutPage |
| `/success`  | SuccessPage |
| `*`         | Redirects to `/` |

Planned: `/admin`, `/kitchen`, `/orders`, `/profile`.

## Order Routing (Stations) *(planned)*

Every product will belong to a **station**, not a category. Categories change; stations don't.

- **KITCHEN** — hot food (burgers, toasties, breakfast items)
- **FRONT_OF_HOUSE** — coffee, drinks, cakes, pastries, cabinet items

When an order is placed, the backend splits items by station and generates a separate docket for each, printed on thermal docket printers. Kitchen never receives drinks; Front of House never receives kitchen food.

Products already carry a `station`: the API sends it, and for the mock menu `lib/normalizeMenu.js` derives it (Food goes to the kitchen, everything else to front of house). Splitting an order into dockets is not implemented yet.

## State Management

- **Zustand** — high-frequency, global business state: cart, and later order session, authentication, inventory cache.
- **TanStack Query** — server state: the menu today, orders later. The menu is cached for five minutes and is not refetched when the window regains focus.
- **React Context** *(planned)* — cross-cutting app configuration: theme, store info, table info, feature flags.

Context is never used as a substitute for Zustand — business state always lives in Zustand.

## Documentation

- [`docs/api-contract.md`](docs/api-contract.md) — the JSON contract between the frontend and the Spring Boot backend. Read it before changing either side.

Still to be written, under the same directory:

- `docs/architecture.md` — product inspiration & state philosophy
- `docs/business/` — ordering flow, order routing rules
- `docs/frontend/` — routing, state management, UI guidelines, product modal
- `docs/operations/` — kitchen & admin docket flows

## Roadmap

The architecture is designed to support, without major rewrites:

- Spring Boot backend with a real menu and order API
- Admin dashboard
- POS integration
- Inventory management
- Kitchen Display System (KDS) alongside printed dockets
- Multi-location support
