# فهرس المشروع الآليّ — `minbar-adkshk-admin`

> ⛔ مولَّد آلياً بـ`tools/agents/gen_project_index.py` (سير عمل `project-index` عند الدفع إلى الفرع الرئيسيّ). لا تعدّله يدوياً.
> الحالة والخطة والعمل المفتوح في `docs/PROJECT_STATE.md` (يحدّثها الوكلاء في كل تغيير).

## الإصدار
| الملف | الحزمة | versionCode | versionName |
|---|---|---|---|
| `app/build.gradle.kts` | `com.ali.ishaqiyin_admin` | 2001 | 1.8.8 |

## وحدات Gradle
`:app`

## البنية (عدد الملفات المتتبَّعة)
| المجلد | الملفات |
|---|---|
| `.agents/` | 26 |
| `.github/` | 3 |
| `app/` | 100 |
| `docs/` | 4 |
| `gradle/` | 2 |
| `tools/` | 1 |

## سير العمل (3)
| الملف | الاسم | المحفّزات | الجدول (cron UTC) | المشغّل |
|---|---|---|---|---|
| `build-publish.yml` | build-publish | push, workflow_dispatch | — | ubuntu |
| `pr-check.yml` | pr-check | pull_request | — | ubuntu |
| `project-index.yml` | project-index | push, workflow_dispatch | — | ubuntu |

## المهارات (6) — `.agents/skills/` (و`.claude/skills/` روابط لها)
`android-engineering` (مركزية) · `arabic-text-integrity` (مركزية) · `engineering-discipline` (مركزية) · `google-play` (مركزية) · `minbar-platform` (مركزية) · `mwqwf-workflow` (مركزية)

## وثائق `docs/`
[`OWNER_AUDIT_2026-10-02.md`](OWNER_AUDIT_2026-10-02.md) · [`PROJECT_STATE.md`](PROJECT_STATE.md)
