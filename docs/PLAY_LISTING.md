# Google Play listing pack

Everything the Play Console asks for, in one place. Copy is a **draft written by an engineer, not a
native marketing writer** — the Uzbek and Russian entries should be reviewed by a native speaker
before publishing, since they are what most of the audience will read.

Assets are generated to `~/Desktop/tarmoqda-play-assets/` (outside the repo, since store binaries
and graphics are not source).

## App details

| Field | Value |
|---|---|
| Package name | `uz.tarmoqda.app` (permanent — see ADR 0009) |
| Default language | Uzbek (uz) |
| App or game | App |
| Category | Business |
| Free or paid | Free |
| Contains ads | No |
| In-app purchases | No |
| Target audience | 18+ |
| Developer contact email | tarmoqdainc@gmail.com (shown publicly on the listing) |
| In-app support address | support@tarmoqda.uz (Settings → Contact support) |
| Website | https://tarmoqda.uz |
| Privacy policy | https://tarmoqda.uz/privacy |

## Store listing

### Uzbek (default)

**App name** (30 max)

```
Tarmoqda — Ish topish
```

**Short description** (80 max)

```
O'zbekistondagi vakansiyalar. Bir profil — barcha arizalar uchun.
```

**Full description** (4000 max)

```
Tarmoqda — O'zbekistonda ish qidiruvchilar uchun mo'ljallangan ilova. Tasdiqlangan
kompaniyalarning vakansiyalarini toping, bir marta profil to'ldiring va istalgan ishga bir necha
soniyada ariza yuboring.

ISH QIDIRISH
• Toifa, ish turi, tajriba darajasi, joylashuv va maosh bo'yicha filtrlash
• Masofaviy, gibrid va ofis ishlari
• Tasdiqlangan kompaniyalar va ularning ochiq o'rinlari
• Yoqqan vakansiyalarni saqlab qo'ying

BIR PROFIL — BARCHA ARIZALAR
• Ish tajribasi, ta'lim, ko'nikmalar va ish bo'yicha istaklar
• Profil to'liqligi ko'rsatkichi
• Ariza yuborishda ma'lumotlarni qayta yozish shart emas

ARIZALARINGIZNI KUZATING
• Har bir arizaning holati: ko'rib chiqilmoqda, suhbat, taklif
• Suhbatlar jadvali va eslatmalar
• Ish beruvchilar bilan to'g'ridan-to'g'ri yozishmalar

BILDIRISHNOMALAR
• Ariza holati o'zgarganda xabar oling
• Yangi xabar va suhbat taklifi haqida bildirishnoma

OFFLAYN REJIM
• Ko'rilgan vakansiyalar va arizalar internetsiz ham ochiladi
• Aloqa tiklanganda ma'lumotlar avtomatik yangilanadi

TIL VA KO'RINISH
• O'zbek, rus va ingliz tillari
• Yorug' va qorong'i rejim

Savollar bo'lsa: support@tarmoqda.uz
Maxfiylik siyosati: https://tarmoqda.uz/privacy
```

### Russian

**App name**

```
Tarmoqda — Поиск работы
```

**Short description**

```
Вакансии в Узбекистане. Один профиль — для всех откликов.
```

**Full description**

```
Tarmoqda — приложение для поиска работы в Узбекистане. Находите вакансии проверенных компаний,
заполните профиль один раз и откликайтесь за несколько секунд.

ПОИСК ВАКАНСИЙ
• Фильтры по типу занятости, опыту, местоположению и зарплате
• Удалённая, гибридная и офисная работа
• Проверенные компании и их открытые позиции
• Сохраняйте понравившиеся вакансии

ОДИН ПРОФИЛЬ — ВСЕ ОТКЛИКИ
• Опыт работы, образование, навыки и предпочтения
• Индикатор заполненности профиля
• Не нужно вводить данные заново при каждом отклике

ОТСЛЕЖИВАНИЕ ОТКЛИКОВ
• Статус каждого отклика: на рассмотрении, собеседование, оффер
• Расписание собеседований и напоминания
• Прямая переписка с работодателями

УВЕДОМЛЕНИЯ
• Сообщим об изменении статуса отклика
• Уведомления о новых сообщениях и приглашениях

ОФЛАЙН-РЕЖИМ
• Просмотренные вакансии и отклики доступны без интернета
• Данные обновляются автоматически при подключении

ЯЗЫК И ОФОРМЛЕНИЕ
• Узбекский, русский и английский
• Светлая и тёмная тема

Вопросы: support@tarmoqda.uz
Политика конфиденциальности: https://tarmoqda.uz/privacy
```

### English

**App name**

```
Tarmoqda — Job Search
```

**Short description**

```
Jobs across Uzbekistan. One profile, every application.
```

**Full description**

```
Tarmoqda is a job search app for Uzbekistan. Find roles at verified companies, build your profile
once, and apply in seconds.

FIND WORK
• Filter by job type, work mode, experience level, location and salary
• Remote, hybrid and on-site roles
• Verified companies and their open positions
• Save the roles you want to come back to

ONE PROFILE, EVERY APPLICATION
• Experience, education, skills and job preferences
• Profile completeness indicator
• Apply without re-typing your details each time

TRACK YOUR APPLICATIONS
• Status for every application: under review, interview, offer
• Interview schedule and reminders
• Message employers directly

NOTIFICATIONS
• Know when an application status changes
• Alerts for new messages and interview invitations

WORKS OFFLINE
• Jobs and applications you have already opened stay available without a connection
• Data refreshes automatically when you are back online

LANGUAGE AND APPEARANCE
• Uzbek, Russian and English
• Light and dark themes

Questions: support@tarmoqda.uz
Privacy policy: https://tarmoqda.uz/privacy
```

## Graphics

| Asset | Spec | Status |
|---|---|---|
| App icon | 512×512 PNG, 32-bit, no alpha | Generated: `play-icon-512.png` |
| Feature graphic | 1024×500 PNG/JPG, no alpha | Generated: `play-feature-graphic-1024x500.png` |
| Phone screenshots | 2–8, min 320px, 16:9 or 9:16 | 5 captured (first-run flow only — see below) |
| Tablet screenshots | Optional | Not captured |

The feature graphic carries no text on purpose: Play overlays the app title over it and crops it
differently across placements, so a clean brand field survives every crop.

**Screenshots are incomplete.** The five captured cover language selection, the three onboarding
slides and sign-in. The screens that actually sell the app — job list, job detail, applications
tracker, messages — sit behind authentication and could not be captured without signing in. Sign in
on the emulator and these can be captured in one pass.

## Data safety form

Declare **collected and linked to the user**, all of it:

| Data type | Collected | Shared | Purpose |
|---|---|---|---|
| Name | Yes | No | App functionality, account management |
| Email address | Yes | No | App functionality, account management |
| Phone number | Yes | No | App functionality, account management (sign-in identifier) |
| User IDs | Yes | No | App functionality, account management |
| CV / work history / education / skills | Yes | Yes — with employers the user applies to | App functionality |
| Messages (in-app) | Yes | Yes — with the employer in the conversation | App functionality |
| Photos (profile avatar) | Yes | No | App functionality |
| App interactions | Yes | No | Analytics |
| Crash logs | Yes | No | Crash reporting (Firebase Crashlytics) |
| Diagnostics | Yes | No | Crash reporting (Firebase Crashlytics) |
| Device or other IDs | Yes | No | App functionality (Firebase Cloud Messaging push token) |

Answers to the remaining questions:

- **Is all user data encrypted in transit?** Yes — `usesCleartextTraffic="false"`, all traffic is HTTPS.
- **Do you provide a way to request data deletion?** Yes — in-app under Settings → Delete account,
  which calls `DELETE /client/me`, plus support@tarmoqda.uz.
- **Is data collection required?** An account is required to apply; browsing does not require one.

Note the two **shared** rows. CV data and messages leave the app to reach employers, which is the
product's purpose, but Play treats that as sharing and it must be declared. Under-declaring here is
one of the most common causes of a policy strike.

## Content rating questionnaire

Category: **Reference, News, or Educational**. Expected answers — all "No" for violence, sexuality,
profanity, controlled substances, gambling and user-generated content *broadcast*; **Yes** for
"users can interact or exchange content" (direct messaging with employers) and for "shares user
location" only if that is ever added (it is not today). Expect a PEGI 3 / ESRB Everyone equivalent
with an interactive-elements notice.

## Pre-launch checklist

1. ~~Register `uz.tarmoqda.app` and `uz.tarmoqda.app.dev` in Firebase; replace `app/google-services.json`.~~ **Done** — both clients registered in `tarmoqda-b7b58`; `app/google-services.json` carries both, so one file serves debug (`.dev`) and release.
2. Set GitHub secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
   `ANDROID_KEY_PASSWORD`, `GOOGLE_SERVICES_JSON`.
3. Set repository variable `ANDROID_VERSION_CODE` (start at 1, increase every upload).
4. Set backend `FIREBASE_PROJECT_ID`, `FIREBASE_CLIENT_EMAIL`, `FIREBASE_PRIVATE_KEY` from the Firebase
   Admin SDK service account — without these the app registers push tokens successfully but no
   notification is ever delivered. The service account JSON is a **backend** secret: it grants admin
   access to the whole Firebase project and must never be added to the app or this repository.
5. Create the Play Console app entry; complete the listing, data safety and content rating above.
6. Tag `v1.0.0` to build and publish the signed AAB.
7. Upload to a **closed test track first**, not production.
8. After the first upload, take the App Signing certificate SHA-256 from Play Console → Setup → App
   signing, and publish `https://tarmoqda.uz/.well-known/assetlinks.json` with it. Until then App
   Links do not verify and `https://tarmoqda.uz/...` will not open the app. The path currently
   returns the site's `index.html`, not JSON. Format:

   ```json
   [{
     "relation": ["delegate_permission/common.handle_all_urls"],
     "target": {
       "namespace": "android_app",
       "package_name": "uz.tarmoqda.app",
       "sha256_cert_fingerprints": ["<Play App Signing SHA-256>"]
     }
   }]
   ```

9. Confirm the privacy policy names the mobile app and covers the push token and crash diagnostics
   declared above; the current page describes the platform generally.
