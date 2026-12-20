# 📸 MyStrip — Photobooth App

> **Create. Capture. Customize. Remember.**

**MyStrip** is a modern Android photobooth application built with **Kotlin** and **Jetpack Compose**. It allows users to capture photos, arrange them into customizable photostrips, edit their compositions, and manage photobooth projects directly from their mobile device.

The project is designed around a simple idea: **turn everyday photos into beautiful, personalized photostrips.**

[![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge\&logo=kotlin\&logoColor=white)](https://kotlinlang.org/)
[![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge\&logo=android\&logoColor=white)](https://developer.android.com/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge\&logo=jetpackcompose\&logoColor=white)](https://developer.android.com/compose)
[![Gson](https://img.shields.io/badge/Gson-4285F4?style=for-the-badge)](https://github.com/google/gson)

---

## ✨ Features

### 📷 Photobooth Camera

Capture photos directly from the device camera and use them as the foundation for your photostrip.

* Camera capture workflow
* Photo preview
* Photobooth-oriented capture experience
* Integration with the editing workflow

### 🎨 Photostrip Editor

Create and customize your own photostrip compositions.

* Arrange photos on a canvas
* Customize photo placement
* Edit your photostrip before exporting
* Build personalized layouts
* Create unique visual compositions

### 🗂️ Project Management

MyStrip treats each photostrip as a project, making it easier to organize multiple creations.

* Create new projects
* Open existing projects
* Search projects
* Select multiple projects
* Delete projects
* Organize projects by title and date

### 📤 Project Import & Export

Projects can be transferred and backed up using MyStrip's project file format.

* Export projects to `.pbstrip`
* Import existing `.pbstrip` projects
* Project data is serialized using Gson
* Imported projects receive a new local project ID

This makes it possible to move photostrip projects between supported installations without rebuilding them from scratch.

### 🌙 Modern UI

The application is built using **Jetpack Compose** and Material 3, providing a modern Android UI foundation.

* Declarative UI
* Material 3 components
* Responsive layouts
* Modern Android architecture
* Custom typography and theming

---

## 🧭 Application Flow

```text
                    ┌─────────────────┐
                    │    Home Screen  │
                    │                 │
                    │ Manage Projects │
                    └────────┬────────┘
                             │
                  ┌──────────┴──────────┐
                  │                     │
                  ▼                     ▼
          ┌───────────────┐     ┌────────────────┐
          │ Camera Screen │     │ Existing       │
          │               │     │ Project        │
          │ Capture Photos│     │                │
          └───────┬───────┘     └───────┬────────┘
                  │                     │
                  └──────────┬──────────┘
                             ▼
                    ┌──────────────────┐
                    │  Pre-Edit Screen │
                    │                  │
                    │ Prepare Photos   │
                    └────────┬─────────┘
                             │
                             ▼
                 ┌────────────────────────┐
                 │ Editable Canvas Screen │
                 │                        │
                 │ Customize Photostrip   │
                 └────────────┬───────────┘
                              │
                              ▼
                    ┌──────────────────┐
                    │ Saved Project /  │
                    │ Export `.pbstrip`│
                    └──────────────────┘
```

---

## 🛠️ Tech Stack

| Technology                      | Purpose                                 |
| ------------------------------- | --------------------------------------- |
| **Kotlin**                      | Primary programming language            |
| **Android**                     | Mobile application platform             |
| **Jetpack Compose**             | Declarative UI framework                |
| **Material 3**                  | UI components and design system         |
| **Gson**                        | Project serialization & deserialization |
| **Android Activity Result API** | Import/export file handling             |
| **Coroutines**                  | Asynchronous operations                 |

The repository's source package contains dedicated screens for the home, camera, pre-edit, and editable-canvas workflows, alongside backend and UI packages.

---

## App Screenshots
<img width="1220" height="2712" alt="Phone6 1" src="https://github.com/user-attachments/assets/c0d46696-be56-4d96-88aa-2bb5d7ce5550" />
<img width="575" height="1280" alt="Phone6 5" src="https://github.com/user-attachments/assets/6764473d-497c-43f6-90af-eb631e797d77" />
<img width="575" height="1280" alt="Phone6 4" src="https://github.com/user-attachments/assets/76a3fa3e-d058-4a39-8226-e28ee4cc27b8" />
<img width="575" height="1280" alt="Phone6 3" src="https://github.com/user-attachments/assets/6432d064-9c5b-4ac0-8cf7-51d0d5a91e98" />
<img width="575" height="1280" alt="Phone6 2" src="https://github.com/user-attachments/assets/1669634c-00b9-490a-9c5a-b949818aa37c" />


## 📂 Project Structure

```text
MyStrip-Photobooth_App/
│
├── app/
│   └── src/
│       └── main/
│           └── java/
│               └── com/
│                   └── abdul/
│                       └── mystrip/
│                           │
│                           ├── api/
│                           │
│                           ├── backend/
│                           │
│                           ├── extension/
│                           │
│                           ├── ui/
│                           │
│                           ├── CameraScreen.kt
│                           ├── EditableCanvasScreen.kt
│                           ├── HomeScreen.kt
│                           ├── MainActivity.kt
│                           └── PreEditScreen.kt
│
└── README.md
```

### Core Screens

#### `HomeScreen.kt`

The project management dashboard.

It handles project listing, searching, selection, deletion, importing, exporting, and navigation into individual projects.

#### `CameraScreen.kt`

Responsible for the camera and photo-capture workflow.

#### `PreEditScreen.kt`

Acts as the preparation stage before entering the main photostrip editor.

#### `EditableCanvasScreen.kt`

Provides the main canvas-based editing experience where photostrip compositions can be customized.

#### `MainActivity.kt`

Application entry point and navigation host.

---

## 🚀 Getting Started

### Prerequisites

Before running the project, make sure you have:

* Android Studio
* Android SDK
* Kotlin support
* A physical Android device or Android Emulator
* Git

### Clone the Repository

```bash
git clone https://github.com/abedehakims/MyStrip-Photobooth_App.git
```

Navigate into the project:

```bash
cd MyStrip-Photobooth_App
```

### Open in Android Studio

1. Open **Android Studio**
2. Select **Open**
3. Choose the `MyStrip-Photobooth_App` directory
4. Allow Gradle to synchronize
5. Connect an Android device or start an emulator
6. Press **Run ▶**

---

## 📸 Basic Usage

### 1. Create a Project

From the home screen, create a new photobooth project and provide the required project information.

### 2. Capture Photos

Open the camera workflow and capture the photos you want to use.

### 3. Prepare Your Photos

Review the captured images in the pre-edit stage.

### 4. Customize Your Photostrip

Open the editable canvas and arrange your photos into your desired composition.

### 5. Save Your Project

Save your work as a MyStrip project so it can be reopened and edited later.

### 6. Export Your Project

Projects can be exported using the `.pbstrip` file format.

```text
my-photostrip.pbstrip
```

### 7. Import a Project

Previously exported `.pbstrip` files can be imported from the device's file picker.

---

## 💾 `.pbstrip` Project Format

MyStrip uses a custom project file extension:

```text
.pbstrip
```

The project data is serialized into JSON using **Gson**.

Conceptually, the workflow looks like:

```text
MyStrip Project
      │
      ▼
StripProject Object
      │
      ▼
     Gson
      │
      ▼
 JSON Data
      │
      ▼
.pbstrip File
```

When importing, the process is reversed:

```text
.pbstrip File
      │
      ▼
 JSON Data
      │
      ▼
     Gson
      │
      ▼
StripProject Object
      │
      ▼
New Local Project
```

This allows a project to be exported, shared, backed up, and imported again.

---

## 🎯 Design Goals

MyStrip is built around several principles:

### Simplicity

The photobooth workflow should be easy to understand without requiring professional photo-editing knowledge.

### Creativity

Users should have freedom to create their own photostrip compositions rather than being restricted to a single layout.

### Portability

Projects should be easy to save and move between installations through a dedicated project format.

### Modern Android Development

The application uses Kotlin and Jetpack Compose to build a modern, maintainable Android interface.

---

## 🔮 Roadmap

Potential future improvements include:

* [ ] More photostrip templates
* [ ] Additional background styles
* [ ] Stickers and decorative elements
* [ ] Text customization
* [ ] More image adjustment tools
* [ ] Direct image export
* [ ] High-resolution print support
* [ ] Social-media optimized layouts
* [ ] Project thumbnails
* [ ] Cloud backup
* [ ] More customization options
* [ ] Improved onboarding experience

> Roadmap items are subject to change as the project evolves.

---

## 🧪 Development

For development and experimentation, the recommended workflow is:

```text
Feature Idea
    ↓
Create / modify Compose UI
    ↓
Implement application logic
    ↓
Test on emulator
    ↓
Test on physical device
    ↓
Review UX
    ↓
Commit changes
```

When contributing code, try to keep UI, application logic, and reusable components separated into their respective packages.

---

## 🤝 Contributing

Contributions, suggestions, and improvements are welcome.

### Contribution Workflow

```bash
# Fork the repository

# Clone your fork
git clone https://github.com/<your-username>/MyStrip-Photobooth_App.git

# Create a feature branch
git checkout -b feature/my-new-feature

# Make your changes

# Commit
git add .
git commit -m "feat: add my new feature"

# Push
git push origin feature/my-new-feature
```

Then open a Pull Request on GitHub.

### Commit Convention

Consider using conventional commit prefixes:

```text
feat:     New feature
fix:      Bug fix
refactor: Code restructuring
style:    UI / formatting changes
docs:     Documentation changes
test:     Testing changes
chore:    Maintenance
```

Example:

```bash
git commit -m "feat: add new photostrip template"
```

---

## 🐛 Issues & Bug Reports

If you encounter a bug, please open an issue and include:

* Android version
* Device model
* Steps to reproduce
* Expected behavior
* Actual behavior
* Screenshots or recordings when applicable
* Relevant error logs

This makes it much easier to reproduce and resolve the problem.

---

## 🔐 Privacy

MyStrip is designed as a mobile photobooth application where photos and project data are handled by the application on the user's device.

If the application is distributed publicly, review the application's current privacy policy and Android permissions before deployment.

---

## 📄 License

Please check the repository for the current license before redistributing or modifying the application.

If you intend to publish MyStrip as an open-source project, adding a `LICENSE` file to the repository is recommended.

---

## 👨‍💻 Author

**Abdul Hakim**

GitHub:
https://github.com/abedehakims

Project:
https://github.com/abedehakims/MyStrip-Photobooth_App

---

## ⭐ Support the Project

If you find **MyStrip** useful or interesting:

* ⭐ Star the repository
* 🐛 Report bugs
* 💡 Suggest improvements
* 🤝 Contribute code
* 📢 Share the project

Every contribution helps improve the project.

---

<div align="center">

### 📸 MyStrip

**Turn your moments into memories.**

Made with ❤️ using Kotlin & Jetpack Compose.

</div>
