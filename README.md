# Paper Home

Paper Home is an open-source, e-ink launcher for the Viwoods AiPaper Pro. It requires Android 16 or newer. The system wallpaper shows through the transparent window. A minute tick, battery changes and calendar updates drive the header and agenda while visible. The standard Google Tasks List widget handles its own actions and scrolling. No task or calendar contents are saved by the launcher.

[Download the latest PaperHome.apk](https://github.com/vlad8110/PaperHome/releases/latest/download/PaperHome.apk) · [Release notes](https://github.com/vlad8110/PaperHome/releases/latest)

## Install or update

1. Download **PaperHome.apk** from [GitHub Releases](https://github.com/vlad8110/PaperHome/releases/latest) on the tablet. Open the APK and choose **Install**. If Android asks, allow installation from the app you used to open the file.
2. In Android settings, search for **Home app** and choose **Paper Home**. Press Home. The launcher has no separate app drawer icon.
3. Open the three-dot menu in the lower right. Choose **Widgets** to [set up your calendar and tasks](#set-up-your-own-account). **Gesture accessibility** is optional and enables the navigation gestures described [below](#navigation).

**Updating from 1.12.1?** Open the new APK and tap **Update**. Keep the existing installation to preserve your shortcuts and widget binding. Both releases use the same Android debug signing certificate.

**Sharing Paper Home?** Send the [latest release link](https://github.com/vlad8110/PaperHome/releases/latest). The recipient gets the APK, source code and [license](#license). They can choose their own apps, accounts and lists.

<p align="center">
  <a href="docs/home-screen.png"><img src="docs/home-screen.png" width="540" alt="Paper Home on the AiPaper Pro with the lower header, Quiet Circuit wallpaper, Upcoming and Tasks panels, and Rings icons"></a>
</p>

The 7 × 3 grid uses 50 dp icons on 96 dp rows. The bottom right magnifier searches installed apps. The three-dot menu offers icon styles, widget setup, Wireless debugging, gesture service settings and default Home selection.

## Date, time and battery

On tall screens, choose **⋮ → Header position** to move the clock, date and battery together. The screenshot shows **Lower** with Quiet Circuit. **Standard** is the default. Higher gives taller illustrations more space.

The large time on the left follows Android’s time format. Tap the time to open Clock or tap the weekday and full date on the right to open Google Calendar. A row of 50 marks below the date shows battery charge. Each tall mark is two percent, a half mark is one percent, and short dots show used capacity. The number gives the exact percentage. A bolt appears only while Android reports active charging. Home listens for system changes while visible and uses no polling timer.

![Time, weekday, date and battery above Quiet Circuit](docs/home-header.png)

[Sample layouts with 12-hour and 24-hour times, leap day and different charge levels](docs/header-states.png)

The [five Ink Collection wallpapers](wallpapers/Ink-Collection.zip) fit the portrait AiPaper Pro at 1920 × 2560. In Home Background, choose Files, select the PNG from Pictures → Wallpapers → Ink-Collection, set Lighten to 0% and apply to Home. The illustration fills the area between the clock and the widgets. Clock, battery, events and tasks are live launcher views.

Run `bash wallpapers/layout.sh` to lay out the five original illustrations using FFmpeg and zip. Run `bash tests/wallpapers.sh` to verify image bounds with the tablet’s observed wallpaper zoom.

## Upcoming and Tasks

### Set up your own account

Each installation uses the current Android profile. The APK contains no personal sign-in, calendar events, task lists, wallpaper settings or saved shortcuts.

1. Open **⋮ → Widgets** or swipe right on the wallpaper.
2. If you already use your Google account on this device, skip this step. Otherwise choose **Add Google account → Continue**. Android handles sign-in and adds the account to the device, where other Google apps can use it too. This requires Google account support on the device.
3. For events, enable calendar sync and make the calendars you want visible in Calendar. Choose **Widgets → Allow Calendar access**, then **Widgets → Upcoming account**. Pick one Google account or keep **All visible calendars**. If the selected account stops syncing or is removed, Paper Home keeps that selection until you change it. It never switches to a different account automatically.
4. For tasks, install Google Tasks, select your account there, then choose **Widgets → Add Google Tasks**. Approve the widget prompt and choose a list. **Change Tasks list** runs the Google Tasks widget setup again. Tasks works without Calendar access. Choosing an Upcoming account doesn’t change Google Tasks or where the event editor saves new events.

Paper Home saves your Upcoming account selection in private app preferences on this device. It does not receive Google passwords or tokens. Events and tasks can be visible to anyone who can see your Home screen.

The **Mail** shortcut opens Viwoods Mail. On devices without it, tap **Mail → All Apps**, press and hold an installed mail app, then tap the Mail slot. The same replacement gesture works for other shortcuts.

### Using the widgets

Tap the arrow beside **Tasks** to pick the list shown on Home. The first task sits directly beneath the header. Google Tasks handles the selection. Back closes the picker without changing your list.

Tap **+** on Upcoming to open a blank Google Calendar event, or **+** on Tasks to start a task. Paper Home uses the Google Tasks widget’s action for its selected list when available, with the app’s AddTask action as a fallback. The editors handle saving. Tap the heading text to open Viwoods Daily or Google Tasks as usual.

The two Roboto panels share a 72 dp row rhythm and a 40 dp gap in portrait. On the 1920 × 2560 AiPaper Pro each panel measures 380 × 432 dp and ends 24 dp above the icon grid. Each calendar event shows its day and time, or “All day”, beneath the title. Private event names remain hidden.

Paper Home adds a local “No date” line to undated task rows in the Google Tasks List widget. It does not edit Google Tasks. The host recognizes the title column in the installed Google Tasks layout. When a row has provider-supplied details or an unrecognized structure, the host leaves its contents alone. Check the layout after Google Tasks updates.

## Change Home shortcuts

Swipe up or open search. Press and hold an app in All Apps, then tap the Home shortcut you want to replace. If the app is already on Home, the two shortcuts swap places. Back or Cancel keeps the current layout. Replaced apps stay in All Apps.

Choose **⋮ → Home icon pack → Rings** for thin black circles with white centers on Home and in All Apps. Rings uses the built-in line artwork, then Android monochrome icons, then the first letter of the app label. No separate icon pack is required.

## All Apps

Swipe up from Home to see all apps or tap the magnifier to start searching. The drawer lists launchable activities for the current user alphabetically, preserving familiar Home labels. Search matches original names too. Swipe down from the top of the list, tap the arrow or use Back to return Home. The downward swipe refreshes the e-ink screen only on Home. Opening the drawer rebuilds the list, including newly installed apps. The grid scrolls if it needs more space. Ink and Outline include matching artwork for the initial 48 apps. Other apps use grayscale icons.

Choose **⋮ → Home icon pack → Obsidian Colors** to use the same monochrome palette on Home and All Apps. Paper Home selects it automatically when the Obsidian Colors pack is installed and no style has been chosen. Explicit choices of Ink, Outline, Original or Obsidian Colors take priority. Without a pack or a saved preference, Home uses Ink.

The pack supplies the colors. Paper Home draws [15 custom Viwoods symbols and the rest of the grid](docs/obsidian-icons.png) using those colors. For other apps it tries the app’s monochrome artwork, then a bundled symbol, then a grayscale copy of the original icon. No new runtime permission is needed.

All Apps prepares the first page of icons in the background and releases its icon cache when you close it. While the Home activity stays active, opening All Apps hides the widgets and returning shows the same Tasks widget. Leaving Home still releases the widgets.

The drawer runs inside the Home window. It does not start the Viwoods launcher, require an accessibility service to list apps or store an app history. Android still handles system Recents. The stock launcher stays installed for system functions.

## Navigation

- Tap the clock for Clock or the date for Google Calendar. Upcoming opens Viwoods Daily. The Tasks heading opens Google Tasks.
- The last three Home icons are Chrome, Files by Google and Google Drive. Swipe up for All Apps. Tap the three-dot menu → Android settings to open system settings. Swipe down at least 64 dp on Home for a full e-ink refresh. A pull can start on the wallpaper, Upcoming, either heading or the app grid. The Google Tasks list keeps its own scrolling gestures. Swipe right on the wallpaper for widget settings or left for Viwoods Quick Memo. These destinations replace Pro Launcher's widget and note pages.
- The bottom line supports a left-end tap for Home, right-end tap or double tap for Android Recents, and either horizontal swipe for Android Recents. Swipe up from an app for Home. An upward swipe with a pause requests Recents when the firmware delivers the full gesture. Swipe in from the middle of the left edge for Back. The right side remains available for Side Tab.
- Android binds Paper gestures separately from the Home activity. It does not subscribe to accessibility events, record screens, filter keys, read usage history or require DUMP. It checks the foreground node tree when Wireless debugging is requested. Android handles all pairing and trust prompts.

## Build and verify

Use JDK 17, Android SDK Platform 36, Build Tools 36.0.0 and an Android debug keystore at `~/.android/debug.keystore`. Set `ANDROID_HOME` if your SDK is outside `~/Library/Android/sdk`. The build runs six JVM test suites and produces a locally signed `PaperHome.apk`.

```sh
./build.sh
adb devices
adb -s SERIAL install -r PaperHome.apk
```

Replace `SERIAL` with the tablet identifier. Use a separate test device or emulator for a locally signed build if its signing key differs from the installed release. Choose Paper Home as your Home app in Android settings.

Run `bash tests/icon-render.sh SERIAL /tmp/icons.png` with Obsidian Colors installed and FFmpeg on the host. This checks automatic selection and all four manual choices in a temporary test app, renders the tablet’s icons offscreen, then uninstalls the test app. The first three rows show the Home order.

Run each remaining script with `bash tests/<name>.sh SERIAL` on the unlocked, portrait 1920 × 2560 tablet at 320 dpi with the launcher visible. The grid and gesture checks use the screen and change Recent Apps history.

- device checks the default Home role, accessibility binding, Tasks host and absence of the old panels.
- drawer checks that All Apps opens without leaving Paper Home.
- drawer-reuse checks that opening and closing All Apps keeps the same Tasks widget host.
- pull-home checks slow and fast swipes back to Home without triggering a refresh.
- battery verifies the clock, date, tap targets, charge reading and the length of the battery scale. It requires FFmpeg.
- clock checks the tablet’s 24-hour time, date, battery reading, charging state and tap targets.
- task-picker opens the Google Tasks list chooser and cancels without selecting a list.
- widgets checks compact panel bounds, accessible add buttons, the calendar’s stacked lines and task date labels on the portrait fixture. It reads the UI hierarchy in memory and prints only geometry and counts.
- grid checks all 21 shortcuts and the four headings by opening each destination and returning Home.
- refresh checks single-frame requests and rejects short or diagonal pulls. Inspect the physical panel to confirm the effect on ghosting.
- gestures checks the bottom line, Back, Side Tab and several routes to the Paper Home drawer.
- extras checks wallpaper swipes, app search, Home settings and Wireless debugging when already enabled.
- memory cycles through Settings and Home, verifying the same process, a stable window count and release of Home buffers away from Home. Six 1920 × 2560 RGBA buffers were observed on the tested firmware. Android reports shared graphics allocations separately from resident proportional memory. These metrics must not be added together.

For longer lifecycle checks, run `bash tests/repeat.sh SERIAL`. This opens Display settings and returns Home 40 times in the same process. The retained view check samples live Android object counts. Run it with the screen idle, without extra dialogs. The Tasks layout observer must be removed before the panel detaches because Android merges its observer with the window observer. Retaining the callback also retains every previously displayed widget tree.

## License

Copyright © 2026 Vladimyr Merci. Paper Home is open source under the [GNU General Public License, version 3 only](LICENSE) (`GPL-3.0-only`). See [NOTICE](NOTICE) for copyright and warranty information.

[Poppins Regular](https://github.com/google/fonts/tree/main/ofl/poppins) retains its [SIL Open Font License 1.1](licenses/Poppins-OFL.txt). The APK includes both license texts and the copyright notice in its assets.
