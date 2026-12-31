# QuietBox Project Intelligence | مستندات تحقیق و ممیزی

Documentation-only archive and static website. This branch is independent and must **not** be merged into Android main. No workflows, no Android build, no release. Audit snapshot: 2026-12-30. Canonical source baseline: bd3454e21c7d1c71d795a55668548cf9fddf5db8. Design Lab: 41d8cce02f5d9ff267834a5d120902cc56692400.

- [Read the executive summary](docs/project-intelligence/00-overview/Executive-Summary.md)
- [Public documentation site](https://quietbox-docs.hamidshelf.com)
- Source documents: `docs/project-intelligence/`. Generated website: `site/`. Build: `node tools/build.cjs` with Node and Marked.
- No app code or private user data. Raw registers retain source identifiers and titles. Unknown, historical, observed, proposed and verified are separate states.

این آرشیو صرفاً تحقیق، ممیزی و مستندات دوزبانه است و برای ادغام در main ساخته نشده. شواهد، محدودیت‌های آزمون و پیشنهادهای آینده در فصل‌ها ثبت شده‌اند.

## Owner document review

- [Review system architecture and maintenance](docs/project-intelligence/08-quality/Document-Review-System.md)
- [Private review dashboard](https://quietbox-docs.hamidshelf.com/#review) (owner email OTP).
- Public static assets never contain review data or owner credentials; backend lives in `worker/`.
