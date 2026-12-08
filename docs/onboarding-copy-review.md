# Onboarding copy: review before release

The conversational onboarding added 12 ARB messages (`onboarding*` in `lib/l10n/app_*.arb`).
The English is final draft. Every other language is a **draft translation** and needs a
human review before release, the clinical strings by someone who knows ERP and OCD
terminology in that language.

`app_pt.arb` uses the same Brazilian Portuguese text as `app_pt_BR.arb`, as the existing
Portuguese strings already do. A European Portuguese pass is optional.

## Rules every translation must keep

- No promises of recovery or less anxiety.
- No reassurance about the content of intrusive thoughts.
- The Y-BOCS self-check is never a diagnosis; the "not a diagnosis" sentence must survive.
- Every Pro tool stays labelled as Pro; no paid tool reads as free.
- Patterns is not therapy and not an emergency service.
- No em dashes; curly apostrophes.
- Gender-neutral wording for the reader and the founder (Spanish, French and Portuguese
  were written to avoid gendered agreement; German, Spanish and French signatures avoid a
  gendered job title).
- Tool names must match the app's own names for that language (`recoveryToolTitle`, the
  `Track` and `Journal` tab names, the Settings and Today names).

## Clinical strings: review first

| Key (message › select key) | Why it needs care |
|---|---|
| `onboardingResponseText › erp_newBody` | Explains what ERP is |
| `onboardingResponseText › diagnosis_suspectBody` | Y-BOCS framing and "not a diagnosis" |
| `onboardingResponseText › brings_understandBody` | Y-BOCS framing |
| `onboardingResponseText › themes_someTitle/Body`, `themes_unsure*`, `themes_private*` | No assumptions, no reassurance |
| `onboardingResponseText › values_chosenBody` | Values must not read as a neutralising ritual |
| `onboardingQuestionText › diagnosis*`, `themes*` | Must read as optional |
| `onboardingOptionText › themes_*` | OCD theme names |
| `onboardingOptionText › diagnosis_*` | Diagnosis answers |
| `onboardingText › safetyBody` | Care and emergency boundary |
| `onboardingText › analyticsBody`, `privacy*` | Must match the privacy policy |
| `onboardingPreviewText › *` | Fictional examples; must stay neutral and non-graphic |
| `onboardingPaywallText › *` | No urgency, guilt or fear; one-time purchase, no subscription |

## Founder text

`onboardingText › whyBody1–3` and `whySignature` are the founder's own words in English.
Translations of them need the founder's approval. The English signature line has no em dash
("Aftaab, Creator of Patterns"). Draft signatures in other languages:

| Language | Draft |
|---|---|
| de | Aftaab, der Mensch hinter Patterns |
| es | Aftaab, quien creó Patterns |
| fr | Aftaab, à l’origine de Patterns |
| ja | Patterns制作者 Aftaab |
| pt / pt-BR | Aftaab, quem criou o Patterns |

## Where the claims come from

| Claim on screen | Source in the app |
|---|---|
| No account, data on the device | `privacyLocalContent`, no sign-in anywhere |
| No cloud sync; backups are files you create | Settings › Data export and import |
| Answers stored only on this device | `onb_profile_*` and `onb_interests` preferences, never sent |
| Analytics off unless turned on; no journal, OCD data or answers | `privacyAnalytics`, `UsageAnalytics` sends only event names and a step number |
| Export, change or delete at any time in Settings | Settings › Data (export, wipe) and Settings › Your preferences |
| Pro is a one-time purchase | Single non-consumable product on both stores |
