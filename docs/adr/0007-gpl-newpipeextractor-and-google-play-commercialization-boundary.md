---
status: accepted
---

# Direct-Distribution GPL Boundary and Google Play Commercialization Risks

Peekturn's own authored source code is Apache-2.0, but the current direct-distribution APK bundles unmodified `NewPipeExtractor` (`v0.26.5`, GPL-3.0-or-later) for unofficial YouTube extraction and calls unofficial public speech endpoints (Youdao, Microsoft Read Aloud, Baidu Translate). Because of GPL-3.0 copyleft propagation, the combined APK is conveyed under GPL-3.0-or-later (requiring corresponding source availability), and it cannot be uploaded unchanged as a closed-source or policy-compliant commercial Google Play release.

## Considered Options

- **Publish the current direct-distribution APK directly to Google Play**: Rejected because YouTube extraction/downloading via an unofficial scraper violates Google Play's Device and Network Abuse / YouTube Terms of Service policies, unofficial public speech endpoints carry stability and licensing risk, and bundling GPL-3.0-or-later requires full GPL source compliance for the combined app.
- **Maintain direct-distribution GitHub releases through v2.10.x while isolating commercialization requirements for the Google Play transition**: Accepted so current users keep full functionality while every blocking dependency is tracked explicitly before Play submission.

## Consequences

- Any post-v2.10.x Google Play commercialization build must resolve four gates before Play Console upload:
  1. **Remove or decouple `NewPipeExtractor` (GPL-3.0-or-later)** and unofficial YouTube stream/download extraction, or move to a Play-compliant video/subtitle architecture.
  2. **Replace unlicensed public speech endpoints** (Youdao, Microsoft Read Aloud, Baidu Translate) with licensed APIs, user-supplied providers, or on-device system TTS.
  3. **Audit combined license obligations** across remaining dependencies (Readium BSD-3-Clause, ECDICT MIT, Phosphor MIT, ML Kit terms, `save-as-ebook`/Readability/JSZip) and keep `THIRD_PARTY_NOTICES.md` accurate.
  4. **Complete Play Console legal and privacy artifacts**: hosted HTTPS privacy policy (not the repo README), Data safety disclosures (including user-configured LLM context transfer and on-device OCR), content rating, and Play App Signing enrollment using the existing upload key (`RELEASE.md`).
