# 🎵 EchoBeat

### Your music. Your space. Your vibe.

EchoBeat is a desktop music player built with **Java and JavaFX**, featuring a modern, pastel-inspired interface. It combines local music playback, online music discovery, custom playlists and an immersive Now Playing experience in one application.

## ✨ Features

- 🎧 **Local Music Playback** — Open folders and play your local audio collection.
- 🌐 **Explore Music** — Discover and stream independent music using the Jamendo API.
- 💜 **Favorites** — Save your favourite tracks for quick access.
- 📂 **Custom Playlists** — Create, rename, delete and manage your own playlists.
- 🎨 **Dynamic Album Artwork** — Display embedded album artwork from audio files.
- 🎵 **Now Playing** — Dedicated immersive playback screen.
- 🔀 **Playback Controls** — Shuffle, repeat, volume and track navigation.
- 📋 **Up Next Queue** — View your current playback queue.
- 🕒 **Recently Played** — Keep track of your listening history.
- 💾 **Persistent Preferences** — Remember playback settings between sessions.
- 🔔 **Toast Notifications** — Get feedback when performing common actions.

## 🖥️ Screenshots

### 🎧 Music Library
Your personal listening space with album artwork, playback controls and queue management.

![EchoBeat Music Library](docs/library.png)

### 🎵 Now Playing
An immersive playback experience with large album artwork and dedicated controls.

![EchoBeat Now Playing](docs/now-playing.png)

### 🌐 Explore Music
Discover independent music and stream tracks through Jamendo.

![EchoBeat Explore](docs/explore.png)

### 📂 Your Playlists
Create and manage your personal music collections.

![EchoBeat Playlists](docs/playlist.png)

### 🎶 Custom Playlist
View playlist details, play all tracks, shuffle and browse individual songs.

![EchoBeat Custom Playlist](docs/playlist-view.png)

## 🛠️ Tech Stack

| Technology | Purpose |
|---|---|
| Java | Core application logic |
| JavaFX | Desktop user interface |
| FXML | UI layout |
| CSS | Interface styling |
| Maven | Dependency and build management |
| Jamendo API | Online music discovery and streaming |
| Git & GitHub | Version control |

## 🚀 Getting Started

### Prerequisites

- Java JDK compatible with the project
- IntelliJ IDEA (recommended)
- Maven
- Jamendo API Client ID for online music features

### Installation

**1. Clone the repository**

```bash
git clone https://github.com/Siddharth-ui2/EchoBeat.git
```

**2. Open the project**

Open the cloned folder in IntelliJ IDEA and allow Maven to load the dependencies.

**3. Configure Jamendo API**

Create a `.env` file in the project root:

```env
JAMENDO_CLIENT_ID=your_client_id
```

Replace `your_client_id` with your own Jamendo API Client ID.

**4. Run the application**

Run the `Main.java` class from IntelliJ IDEA or use the JavaFX Maven plugin.

## 📁 Project Structure

```text
EchoBeat/
├── docs/
│   ├── explore.png
│   ├── library.png
│   ├── now-playing.png
│   ├── playlist.png
│   └── playlist-view.png
├── src/
│   └── main/
│       ├── java/
│       │   └── org/example/
│       └── resources/
├── .gitignore
├── pom.xml
└── README.md
```

## 📌 Project Status

EchoBeat is a personal project built to explore Java desktop application development, music playback, API integration and UI design.

---

**Built with ☕ Java and 🎵 a love for music.**
