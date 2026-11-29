# Frontend reliability and data-entry behavior

- API transport failures are surfaced as actionable connection messages.
- A saved merchant ID is retained on transient network/server errors so the user can retry; a confirmed missing merchant clears the stale ID.
- Data loading uses one consistent refresh path; forms retain entered values when requests fail.
- Submit controls are disabled while a request is in flight, preventing accidental double submission from the UI.
- Product creation is available in the Inventory workspace, followed by inventory quantity and reorder-level updates.
- Backend remains authoritative for validation, duplicate checks, tenant scoping, price calculation and stock deduction.
- This frontend handling improves usability but is not an authorization boundary. Merchant UUID path routing remains demo-only until authentication and authorization are implemented.
