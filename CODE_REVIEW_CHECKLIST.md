# Looseleaf Release Verification Checklist

> Last updated: 2026-07-19
> Scope: v1.0.2-beta feature complete check

## Claude Design Theme

| Token | Light | Dark | Status |
|---|---|---|---|
| primary #D97757 | `Theme.kt:107` | — | PASS |
| background #FAF8F5 | `Theme.kt:119` | — | PASS |
| surface #FFFDF8 | `Theme.kt:120` | — | PASS |
| dark background #1A1814 | — | `Theme.kt:142` | PASS |
| dark primary #E8A088 | — | `Theme.kt:131` | PASS |
| Typography (zero letterSpacing) | `Type.kt` | | PASS |
| LooseleafTokens spacing/shapes | `LooseleafTokens.kt` | | PASS |

## iOS Card Stack

| Gate | Location | Status |
|---|---|---|
| HorizontalPager | `NotebookScreen.kt` | PASS |
| graphicsLayer transform (scale/rotation/alpha) | `NotebookScreen.kt` | PASS |
| Spring fling (300/0.8) | `NotebookScreen.kt` | PASS |
| Bottom progress slider | `NotebookScreen.kt` | PASS |
| Page title + count | `NotebookScreen.kt` | PASS |
| Page preview content | `NotebookScreen.kt` | PASS |

## Home Screen

| Gate | Location | Status |
|---|---|---|
| Bottom NavigationBar (Search + Settings) | `HomeScreen.kt` | PASS |
| Long press context menu | `HomeScreen.kt` (combinedClickable) | PASS |
| Empty state (faded opacity) | `HomeScreen.kt` | PASS |
| Rename / change color / delete menu | `HomeScreen.kt` | PASS |

## Page Operations

| Gate | Location | Status |
|---|---|---|
| swapSortOrder query | `PageDao.kt` | PASS |
| moveToNotebook query | `PageDao.kt` | PASS |
| Repository delegation | `PageRepository.kt` | PASS |
| ViewModel movePageUp/Down | `NotebookViewModel.kt` | PASS |

## AI Streaming

| Gate | Location | Status |
|---|---|---|
| chatStream() interface | `AiService.kt` | PASS |
| SSE line-by-line parsing | `DeepSeekAiService.kt` | PASS |
| performAiActionStreaming | `EditorViewModel.kt` | PASS |
| Stop / Apply / Discard controls | `EditorScreen.kt` | PASS |
| AI auto-naming (import) | `ImportViewModel.kt` | PASS |

## AI Model Update

| Gate | Location | Status |
|---|---|---|
| DEEPSEEK_DEFAULT_MODEL = deepseek-v4-flash | `AiService.kt` | PASS |
| Settings model list (v4-flash, v4-pro) | `SettingsViewModel.kt` | PASS |
| Settings screen dropdown | `SettingsScreen.kt` | PASS |

## Animation Constants

| Gate | Value | Status |
|---|---|---|
| SPRING_STIFFNESS | 300f | PASS |
| SPRING_DAMPING | 7f | PASS |
| NAVIGATION_ENTER_DURATION | 400 | PASS |
| NAVIGATION_EXIT_DURATION | 350 | PASS |
| CARD_STACK_* (scale 0.06, offset 32, rotation 3, alpha 0.15) | | PASS |

## Build Verification

| Gate | Status |
|---|---|
| compileDebugKotlin | PASS (2m 43s) |
| testDebugUnitTest | PASS |
| debug APK build | PASS (93 MB) |
| Release APK (R8) | TIMEOUT — memory constrained host |
| lint | NOT RUN |
| gitignore covers build/ | PASS |

## Runtime Verification

No emulator or physical device connected — runtime verification not performed.

## Project Cleanliness

| Gate | Status |
|---|---|
| .gitignore covers all build/output/temp | PASS |
| No signing secrets in repo | PASS |
| No hardcoded API keys | PASS |
| .kotlin/ removed from tracked | PASS |
| .superpowers/ removed | PASS |
| Build artifacts excluded | PASS |
