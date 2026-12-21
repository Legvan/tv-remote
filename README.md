# TV Remote

A web-based remote control for **Android TV / Google TV** devices, controlled over ADB on your local network. Includes a setup wizard that finds your TV automatically.

Works with any Google TV or Android TV device — TCL, Sony, Philips, Hisense, Nvidia Shield, Chromecast with Google TV, and more.

> [!IMPORTANT]
> **Got the app from F-Droid or the APK? Install it on the TV, not on your phone.**
> The app runs on the Android TV / Google TV itself. Your phone needs no app: it opens
> `http://<TV-IP>:8080` in its browser, and the TV shows the exact address once you press
> **Start Server**. Setup steps: [On-device APK](#on-device-apk).

![Remote screenshot](docs/screenshot.png)

---

## Features

- **Auto-discovery** — scans your LAN via mDNS and ADB port scan, identifies model from TLS certificate (no pairing required)
- **Web remote** — phone- and desktop-friendly UI accessible at `http://localhost:5052` on your machine or `http://<machine-ip>:5052` from any device on your LAN
- **On-device APK** — install once on the TV; serves the remote UI on port 8080 (configurable) so any phone/tablet on your LAN can control the TV without a PC running
- **Yatse and Kore wake compatibility** — the on-device APK accepts Yatse Remote Starter and standard Wake-on-LAN packets on UDP port 5600 to wake the TV and launch Kodi
- **Full controls** — D-pad, volume, media, channel (CH▲/CH▼ + 123 numpad), app shortcuts (YouTube, Netflix, Prime, Disney+, Spotify)
- **Google Assistant** — launches via `am start` (most reliable method on Google TV)
- **Text input** — type search queries or passwords from your keyboard; modal opens with `T`
- **Keyboard shortcuts** — arrow keys, Enter, Escape, H (Home), M (Mute), PgUp/Dn (volume), T (text)
- **Desktop shortcut** — wizard creates a `.desktop` launcher for one-click start
- **CLI** — `./tv <command>` for scripting and quick control from the terminal

---

## Requirements

- Linux (tested on Ubuntu 24.04)
- Python 3.11+
- Your TV must have **ADB over network** enabled (one-time setup — see below)

---

## Installation

```bash
git clone https://github.com/Legvan/tv-remote.git
cd tv-remote

# Create virtualenv and install dependencies
python3 -m venv .venv
.venv/bin/pip install -r requirements.txt

# Run the setup wizard
./install
```

The wizard will:
1. Scan your network and find your TV
2. Generate an ADB RSA key pair (`~/.android/adbkey`)
3. Ask you to **Accept** the connection prompt on your TV screen
4. Write `config.json` with your TV's details
5. Create `~/.local/share/applications/tv-remote.desktop` for your app launcher

### Enable ADB on your TV (one-time)

1. **Settings → About → scroll to Build Number → press OK 7 times** → "You are now a developer"
2. **Settings → System → Developer options → ADB over network → On**

---

## Usage

### Web remote (recommended)

```bash
./remote-gui
```

Opens the browser automatically at `http://localhost:5052`. Use it from any device on your network by navigating to `http://<your-machine-ip>:5052`.

### CLI

```bash
./tv connect                  # test connection + show current state
./tv power                    # toggle power
./tv wake / sleep             # screen on / off
./tv vol-up [N] / vol-down [N]
./tv mute
./tv home / back / ok
./tv up / down / left / right
./tv play-pause / next / prev
./tv launch youtube           # also: netflix, prime, disney, spotify, kodi
./tv text "search query"      # send text to focused input field
./tv key <keycode>            # raw Android keycode
./tv shell <cmd>              # raw ADB shell command
./tv discover                 # re-scan network for TV devices
./tv start-server             # start the on-device HTTP server (port 8080 by default)
```

### Re-run setup

```bash
./install                     # switch TV, update config, recreate desktop shortcut
```

---

## How it works

```
./install
  ├── mDNS scan (_androidtvremote2._tcp) — finds Google TV devices on LAN
  ├── TLS cert probe (port 6467) — reads device name/MAC without pairing
  ├── ADB port scan (port 5555) — fallback for devices without mDNS
  ├── ADB RSA key generation (~/.android/adbkey)
  ├── ADB connection test — user accepts prompt on TV
  └── Writes config.json + .desktop file

./remote-gui
  └── Flask server (port 5052)
        ├── Serves static HTML remote UI
        └── REST API → adb_client.py → ADB over TCP → TV
```

All ADB communication is **direct TCP** (no system `adb` daemon needed — pure Python via `adb-shell`).

---

## On-device APK

`tv-remote-apk/` is an Android/Kotlin app that runs **on the TV itself**, embedding a Ktor HTTP server on port 8080. Once installed, any phone or tablet on your LAN can open `http://<tv-ip>:8080` — no PC required. The port is configurable in the app if something else on the TV already uses 8080.

- Auto-starts on boot via `BOOT_COMPLETED` receiver
- Foreground service + WakeLock keeps the server alive
- Uses [AdbLib](https://github.com/cgutman/AdbLib) loopback to inject key events (no root needed)
- Listens for Yatse's fixed remote-start message or Kore's Wake-on-LAN packet on UDP port 5600 and wakes/launches Kodi
- Available on [F-Droid](https://f-droid.org/packages/com.porter.tvremote/) and as a signed APK in
  [GitHub Releases](https://github.com/Legvan/tv-remote/releases). It is not on Google Play.

### Setup

1. Install the app **on the TV**. Nothing is installed on the phone; if you open the app on a
   phone, it only shows a note saying so.
2. On the TV, enable Developer options ([see above](#enable-adb-on-your-tv-one-time)) and turn
   on **Network debugging / ADB over network**.
3. Open **TV Remote** on the TV and press **Start Server**.
4. Accept the **Allow USB debugging?** prompt on the TV and tick **Always allow**.
5. On your phone, tablet or computer, open the address the TV shows (`http://<TV-IP>:8080`) in
   any browser.

### Troubleshooting

- **No "Allow USB debugging?" prompt appears.** The prompt only appears once debugging is
  switched on in Developer options; until then the TV has nothing to ask about. Turn on
  Network debugging / ADB over network, then press **Stop Server** and **Start Server** again.
- **"Allow USB debugging?" was not accepted.** The prompt was closed with Back or Cancel, or not
  answered within a minute. The TV asks only once per connection, so press **Stop Server** and
  **Start Server** to see it again, then accept it and tick **Always allow**. If no prompt comes
  up, the earlier one is still open behind another screen: leave TV Remote with Back to find it,
  or restart the TV. (v1.7 and earlier show "ADB: connecting" until Stop Server instead.)
- **No on-screen keyboard appears for the port field.** If voice input is enabled in the TV's
  keyboard settings, it can hide the on-screen keyboard completely. Turn voice input off there,
  or use the **−** / **+** buttons next to the port field (added after v1.6).
- **"HTTP unavailable on port 8080".** Another app on the TV already uses that port, most often
  Kodi's web server (Kodi: **Settings → Services → Control**), which Yatse and Kore rely on.
  Leave Kodi on 8080 and give TV Remote another port, such as 8081, before pressing
  **Start Server**. In v1.6 and earlier the same message also shows while the app is still
  waiting for the debugging prompt, so check the first point too.

To start the server remotely from the CLI (e.g. if the app was killed):

```bash
./tv start-server
```

### Yatse and Kore setup

1. On the TV, enable **Network debugging / ADB over network** in Developer Options
   and leave it enabled. On Nvidia Shield, the separate USB debugging option is not
   required.
2. Open **TV Remote** and press **Start Server** once. This starts both the web remote
   and the UDP compatibility listener.
3. Accept the one-time authorization dialog. Android may label it **Allow USB
   debugging?** even though the connection is through Network debugging; select
   **Always allow** when available. Once it is accepted, the app opens the
   battery-optimization screen the first time — exempt **TV Remote** there, or the Shield
   stops the listener in standby.
4. Configure either remote:
   - In Yatse's host settings, use the TV's IP address, enable its Wake-on-LAN/Remote
     Starter option, and set the UDP port to `5600`.
   - In Kore's host settings, provide the TV's IP and MAC address, enable Wake-on-LAN,
     and set its Wake-on-LAN port to `5600`.
5. Put the TV in normal standby (not fully powered off) and use the remote's Wake on
   LAN action. The TV should wake and Kodi should launch.

No computer or external ADB client is needed after installation. If Kodi already serves
HTTP on the TV's port `8080`, change the web remote's port in TV Remote before starting
the service — `8081` is the obvious pick. Yatse and Kore always use UDP `5600`.

The UDP protocols are unauthenticated and intended only for trusted local networks.
The listener accepts no parameters and exposes only this fixed wake-and-launch action;
unrelated datagrams are ignored.

## Project structure

```
tv-remote/
├── install          # Setup wizard (run this first)
├── remote-gui       # Launch web GUI
├── tv               # CLI wrapper
├── scripts/
│   ├── install.py          # Wizard: scan → pair → config → desktop
│   ├── discover.py         # Network scanner (importable)
│   ├── adb_client.py       # ADB connection wrapper (reads config.json)
│   ├── remote_server.py    # Flask server + REST API
│   ├── tv.py               # CLI implementation
│   ├── keygen.py           # ADB RSA key generator
│   └── static/index.html   # Web remote UI
├── tv-remote-apk/          # On-device Android APK (Ktor server on port 8080 by default)
└── docs/                   # Protocol notes, keycode reference
```

---

## Notes

- **Unicode text input is not supported** — Android's `adb shell input text` only handles ASCII. For full Unicode support, [ADBKeyBoard](https://github.com/senzhk/ADBKeyBoard) would need to be installed on the TV.
- **Google Assistant button** uses `am start` directly (more reliable than keycode 84 which is a voice-streaming protocol trigger, not a UI launcher).
- `config.json` is in `.gitignore` — it contains your TV's IP and MAC address and is never committed.

---

## Security model

The Flask server binds to `0.0.0.0` and is reachable by any device on your local network — intended so you can use it from a phone or tablet. It should not be exposed to the internet (use your router/firewall to keep it LAN-only). All ADB communication stays on your local LAN. No credentials, tokens, or personal data are stored in the repository — `config.json` (TV IP and MAC) is gitignored and written locally by `./install`.

## License

MIT
