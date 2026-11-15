# Project memory

## Product intent & audience

- App includes a Leads page for managing trial leads (likely trial class/booking leads).
- A public web booking link previously allowed external users to book trials; removed from Leads page to focus it on internal lead management.

## Brand personality & voice

- Not yet inferred.

## Visual design & UX direction

- Leads page layout: CSV export button → search field → filter chips → leads list.
- Removed UI pattern: standalone booking-link card with copy/share/open-in-browser actions.
- Components used on Leads page: CSV export, search input, filter chips, list/table of leads.
- Cleanup discipline: remove unused imports and dead component functions after removing UI.

## Decisions, constraints & rationale

- Public web booking link removed from Leads page to keep the page focused on managing trial leads rather than distribution/sharing of a booking URL.
- Booking link feature itself was not necessarily deleted app-wide; only its card on the Leads page was removed.

## Open questions & assumptions

- Whether the public web booking link is still surfaced elsewhere in the app (e.g., settings or booking page) is unknown.
- Audience, brand voice, color/typography system, and broader app structure not yet established in memory.