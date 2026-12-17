 # 📚 Classic Reader

> **An offline-first, distraction-free Android e-book reader built with Jetpack Compose (Material 3), Room, and DataStore.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20M3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Persistence](https://img.shields.io/badge/Database-Room%20SQLite-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20Repository-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)

---

## ✨ Highlights

- **Zero-Network Reading** — Ships with a bundled catalog (`classic_books.json`), local drawables, and custom bundled fonts seeded automatically on first launch.
- **Fast Full-Text Search** — Indexed chapter storage lets you search across books or jump straight to matching passages inside a book.
- **Personal Study Tools** — Bookmark pages, highlight passages, add reading notes, and filter everything from a dedicated **Notes** tab.
- **Tailored Typography & Themes** — Customize app-wide Light/Dark mode, reader surfaces (including Sepia), font family, font size, and line spacing on the fly.

---

## 📱 Core Screens & Features

| Screen | Capabilities |
| :--- | :--- |
| **Library Tab** | Search catalog, filter by genre, toggle Offline Mode, and switch Light/Dark app themes. |
| **Notes Tab** | Browse and filter saved **Bookmarks**, **Highlights**, and **Reading Notes** in one place. |
| **Book Detail & Reader** | Immersive reading view with modal sheets for **Chapter Index**, **In-Book Search**, and **Typography & Theme** controls. |

---

## 🏛️ Architecture

Classic Reader follows a clean, reactive **Unidirectional Data Flow (UDF)** architecture powered by **ViewModels**, **StateFlow**, and a **Repository Layer** backed by **Room** and **DataStore**:

```text
┌───────────────────────────────────────────────────────────────────────┐
│                          UI Layer (Compose M3)                        │
│                                                                       │
│  ┌──────────────┐   ┌──────────────┐   ┌───────────────────────────┐  │
│  │ Library Tab  │   │  Notes Tab   │   │   Book Detail & Reader    │  │
│  │ Search/Genre │   │ Bookmarks /  │   │  - Chapter Index Sheet    │  │
│  │ Offline Mode │   │ Highlights / │   │  - In-Book Search Sheet   │  │
│  │ Light/Dark   │   │ Notes Filter │   │  - Typography/Theme Sheet │  │
│  └──────┬───────┘   └──────┬───────┘   └─────────────┬─────────────┘  │
│         │                  │                         │                │
│         └──────────────────┼─────────────────────────┘                │
│                            ▼                                          │
│               StateFlow UI State (ViewModels)                         │
└────────────────────────────┬──────────────────────────────────────────┘
                             │
                             ▼
┌───────────────────────────────────────────────────────────────────────┐
│                       Repository Layer                                │
│                                                                       │
│  ┌──────────────────────────────────┐   ┌──────────────────────────┐  │
│  │         LibraryRepository        │   │  PreferencesRepository   │  │
│  │  - Seed bundled JSON catalog     │   │  - App Theme (Light/Dark)│  │
│  │  - Full-text chapter search      │   │  - Reader Surface/Sepia  │  │
│  │  - Reading progress & bookmarks  │   │  - Font family/size/gap  │  │
│  │  - Highlights & reading notes    │   │  - Offline mode flag     │  │
│  └────────────────┬─────────────────┘   └─────────────┬────────────┘  │
└───────────────────┼───────────────────────────────────┼───────────────┘
                    │                                   │
                    ▼                                   ▼
┌───────────────────────────────────────┐ ┌─────────────────────────────┐
│        Room Database (SQLite)         │ │   DataStore Preferences     │
│  - BookEntity                         │ │  - User typography & theme  │
│  - ChapterEntity (indexed text)       │ │  - Offline mode preference  │
│  - BookmarkEntity                     │ └─────────────────────────────┘
│  - AnnotationEntity (highlights/notes)│
└───────────────────▲───────────────────┘
                    │ (Initial one-time seed)
┌───────────────────┴───────────────────┐
│   Bundled Assets (classic_books.json) │
│   + Local Drawables & Bundled Fonts   │
└───────────────────────────────────────┘
