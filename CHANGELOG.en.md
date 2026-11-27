# WhereRebirth Changelog

[简体中文](CHANGELOG.md)

These entries recover local-demo changes using their original committed-source dates. The old services have shut down; this project does not restore real accounts, payments, transactions or push services. Package-release status is unconfirmed. Dates are not release dates, and no new version number is assigned.

## Source revision · 2026-11-07

- Replace placeholder responses for home, jobs, news, shopping, food, hotels, travel, account and order pages with browsable local demo data, reducing empty/random placeholders and mismatched fields.
- Preserve corresponding states, IDs and page relationships while continuing to serve local JSON without contacting the old server. Displayed orders, balances and payment results are demonstrations.

## Source revision · 2026-10-23

- Allow any nonempty phone number plus password or verification code, explicitly identifying local demo mode without validating a real account. Third-party sign-in returns a demo account.
- Remove the former commercial push/sharing and Facebook service dependencies instead of starting their SDKs; use the system share sheet.
- Correct numeric/Boolean types in mock JSON. Missing files or files incompatible with the declared type fall back to generated responses, reducing parsing failures.
- Use system permission requests and the project's existing video component.

## Source revision · 2026-08-05

- Update Android tooling and ViewBinding integration while retaining access to existing demo pages; minimum Android version is 10.

## Source revision · 2026-08-04

- Add local mock responses for the former APIs so offline demonstrations no longer require the discontinued backend.

## Restoration baseline · 2026-08-03

- Preserve the old local-services application's pages and interactions for learning, compatibility research and remembrance.
- Local demo images and API data are not uploaded. Live map tiles still require networking and a separately configured Maps key; they are outside offline Mock capabilities.

Displayed content is for local demonstrations and does not mean real business services have been restored.
