# Document review system | سامانه بازبینی مستندات

## Purpose | هدف

The public reader remains read-only for visitors. Owner review is independent of local bookmarks and reading marks. An approval is a product decision about a document version, not permission to change Android code, close issues, merge, or release.

خواندن مستندات عمومی است؛ بازبینی، تاریخچه و خروجی‌ها خصوصی‌اند. تأیید یک سند صرفاً تصمیم مالک درباره همان نسخه محتواست و مجوز توسعه، انتشار یا بستن Issue نیست.

## Architecture | معماری

- Vanilla reader: `site/assets/review.js` and `review.css`; dynamic panel beside the reader on desktop, below the document on mobile. Themes and Vazirmatn are inherited.
- Cloudflare Worker: `worker/worker.mjs`, static Assets binding, D1 binding `REVIEW_DB`. Public routes fall through to static assets. Only `/review` and descendants are protected by a dedicated Cloudflare Access application.
- Owner sign-in uses the existing email one-time PIN identity provider and an exact owner-email allow policy. The Worker independently verifies RS256 JWT signature, issuer, audience, expiry, identity and canonical hostname. Private responses are never cached; writes require same origin and JSON. The owner email is a server configuration value, not a public asset.
- D1 database: `quietbox-doc-review`; schema `worker/migrations/0001_review.sql`. Append-only review events, with primary key `(doc_id, revision)` and unique request ID. The database decides optimistic concurrency in a single conditional INSERT. Identical retries are idempotent.
- IDs are assigned in `tools/document-identities.json`. Title edits do not alter IDs. On a file rename move the registry key, preserving its value. New documents require a new explicit ID. Never reuse retired IDs; preserve historical event IDs. Content version: SHA-256 of source bytes.
- A non-unreviewed decision on older source bytes is displayed as **needs_review**; its actual status and reviewed hash remain unchanged. Current-version decisions count toward progress: approved, needs changes, needs more review, rejected. In-progress, unreviewed and stale decisions do not.
- The six writable review states use native radio chips with semantic colors and an explicit selection indicator. Dashboard filters use the same chips, including the computed re-review state. Owner sign-in is a direct top-level navigation, available during API loading and after network/invalid-response errors; no credentials or private review fields appear to unauthenticated visitors. If the owner session expires during history pagination, the history panel provides a direct sign-in action.
- Each draft records content version, expected server revision, status, text and request ID on the current browser. The panel requires authentication to show drafts. LocalStorage is not encrypted: use a trusted device; local drafts are not server backups. On error or conflict the draft remains; resolve explicitly. Saving clears the matching draft only after confirmed success. A server save is visible across devices.

## API | رابط برنامه‌نویسی

All routes require the owner Access session. JSON responses are private and non-cacheable.

| Method | Path | Behavior |
| --- | --- | --- |
| GET | /review/login | Access sign-in then safe return to document hash |
| GET | /review/api/session | Authenticated session check |
| GET | /review/api/document/:id | Latest revision, effective status, current and reviewed hashes, comments, 50 history events |
| GET | /review/api/document/:id?before=N | Older history |
| PUT | /review/api/document/:id | Save status, feedback, expected_revision, content_version, request_id |
| GET | /review/api/dashboard | Current catalogue, effective statuses, progress and recent events |
| GET | /review/api/export?format=json | Private current states and complete history |
| GET | /review/api/export?format=md | Private Markdown history |

Status values: unreviewed, in_progress, approved, needs_changes, needs_more_review, rejected. needs_review is computed, not directly writable. Feedback length is limited to 20,000 UTF-16 units; no HTML interpretation. Server responses include 400 invalid input, 401 unauthenticated, 403 forbidden origin or host, 404 unknown document, 409 stale revision or document, 413 oversized request, 415 wrong content type, 500 storage or service error.

## Maintenance | نگهداری

Build with Node, Marked and `npm run build`; run `npm run verify` and `npm run test:review`. Publish assets and Worker together. Bind `ASSETS`, `REVIEW_DB`, `PUBLIC_HOST`, `ACCESS_ISSUER`, `ACCESS_AUD`, `OWNER_EMAIL` in the deployment environment (no owner identity or secrets committed). Run Worker first on /review and /review/*; keep public asset routes unchanged. Keep Access protection limited to the review path; no changes to other applications.

Before a schema migration, back up D1 using Cloudflare's supported backup/export process and preserve the append-only event table. Review exports contain private feedback; never copy them into the public branch or public assets. No cron, GitHub Action, app code change or automatic issue modification is required. Check Cloudflare Access and D1 quotas as usage grows; history reads are paginated, exports are intended for a single owner's small document catalogue.

برای نگهداری، شناسه سند را ثابت نگه دارید و Worker و فایل‌های سایت را هم‌زمان منتشر کنید. متن‌های بازبینی را در GitHub یا فایل‌های عمومی قرار ندهید. وضعیت‌ها با چیپ‌های رنگی و قابل انتخاب با صفحه‌کلید نمایش داده می‌شوند؛ در صورت خطای دریافت اطلاعات، لینک ورود مالک در کنار تلاش دوباره حفظ می‌شود. آزمون ورود واقعی مالک نیازمند نشست OTP مالک است؛ تست‌های محلی از JWT آزمایشی امضاشده و SQLite موقت استفاده می‌کنند و داده واقعی ایجاد نمی‌کنند.

## Design and implementation skills | اسکیل‌ها

Impeccable (Operate, Craft floor): existing semantic palette and reader layout; focus, status, responsive and reduced-motion behavior. Cloudflare Workers best practices: bindings, prepared statements, private responses. Cloudflare One: reusable exact-email policy and narrow application paths. Cloudflare D1: immutable events, prepared SQL and conflict control. The automated Impeccable context launcher was unavailable; committed brand tokens and the existing reader were inspected directly.
