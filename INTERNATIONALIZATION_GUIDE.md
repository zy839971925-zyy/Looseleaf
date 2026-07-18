# Looseleaf Internationalization Guide

## Supported Languages

| Locale | Language | Directory |
|---|---|---|
| `en-rUS` | English (United States) | `res/values-en-rUS/` |
| `zh-rCN` | Simplified Chinese (China) | `res/values-zh-rCN/` |
| `zh-rTW` | Traditional Chinese (Taiwan) | `res/values-zh-rTW/` |
| `ja-rJP` | Japanese (Japan) | `res/values-ja-rJP/` |
| `ko-rKR` | Korean (Korea) | `res/values-ko-rKR/` |

The default locale (`values/strings.xml`) serves as the source of truth and contains Simplified Chinese strings.

## String Resource Directory Structure

```
app/src/main/res/
├── values/strings.xml            # Default (Simplified Chinese)
├── values-en-rUS/strings.xml     # English (US)
├── values-zh-rCN/strings.xml     # Simplified Chinese
├── values-zh-rTW/strings.xml     # Traditional Chinese
├── values-ja-rJP/strings.xml     # Japanese
└── values-ko-rKR/strings.xml     # Korean
```

Each locale directory contains a single `strings.xml` file with the same set of string resource names. Android automatically selects the best match based on the device's current locale.

## Naming Conventions

String resources are organized by screen/module using a `screen_item` prefix:

| Prefix | Screen / Module |
|---|---|
| `nav_*` | Navigation bar (Home, Search, Settings) |
| `home_*` | Home screen (notebook grid) |
| `notebook_*` | Notebook detail screen (page list) |
| `editor_*` | Page editor screen |
| `import_*` | Import screen |
| `search_*` | Search screen |
| `settings_*` | Settings screen |
| `ai_chat_*` | AI Knowledge Base chat screen |
| `backup_*` | Backup & Restore screen |
| `batch_export_*` | Batch Export screen |
| `export_*` | Single notebook export |
| `common_*` | Shared/common strings (buttons, dialogs) |
| `page_*` | Page-related strings |
| `new_notebook_*` | New notebook dialog |
| `export_dialog_*` | Export format dialog |
| `clipboard_privacy_notice` | Android 14+ clipboard restriction notice |

### Format Strings

Strings that accept parameters use `%s` (string) or `%d` (integer) placeholders:

```xml
<string name="home_notebook_pages">%d 张活页纸</string>
<string name="home_delete_confirm">确定要删除「%s」吗？此操作不可撤销。</string>
<string name="import_success">成功导入 %d 张活页纸</string>
```

In Kotlin code, use `stringResource(id, arg1, arg2)`:

```kotlin
Text(stringResource(R.string.home_notebook_pages, pageCount))
```

## How to Add a New String

1. Choose the appropriate prefix based on which screen the string belongs to.
2. Add the string to the **default** `values/strings.xml` first:

```xml
<!-- Example: new string in the editor screen -->
<string name="editor_word_count">%d 字</string>
```

3. Add the translated equivalent to **every** locale file:

```xml
<!-- values-en-rUS/strings.xml -->
<string name="editor_word_count">%d words</string>

<!-- values-zh-rTW/strings.xml -->
<string name="editor_word_count">%d 字</string>

<!-- values-ja-rJP/strings.xml -->
<string name="editor_word_count">%d 文字</string>

<!-- values-ko-rKR/strings.xml -->
<string name="editor_word_count">%d 자</string>
```

4. Replace hardcoded literals in the Compose screen with `stringResource()`:

```kotlin
// Before (hardcoded):
Text("123 字")

// After (localized):
Text(stringResource(R.string.editor_word_count, wordCount))
```

## How to Add a New Language

1. Create a new resource directory:

```bash
mkdir -p app/src/main/res/values-{locale}-r{country}/
```

For example, for French (France):

```bash
mkdir -p app/src/main/res/values-fr-rFR/
```

2. Copy the default `strings.xml` into the new directory:

```bash
cp app/src/main/res/values/strings.xml app/src/main/res/values-fr-rFR/strings.xml
```

3. Translate every string value while keeping the `<string name="...">` keys unchanged.

4. Optionally add the locale to the app's supported locales list in `strings.xml` or `AndroidManifest.xml` for locale-selection UI.

## RTL Support

The manifest declares `android:supportsRtl="true"`. Material 3 handles RTL layout mirroring automatically. No additional code changes are needed for right-to-left languages (e.g., Arabic, Hebrew) if translations are provided.
