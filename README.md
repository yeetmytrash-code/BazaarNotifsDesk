# BazaarNotify

Client-side Fabric mod for Hypixel SkyBlock. When a Bazaar order you chose to watch fills,
you get a desktop notification (Windows toast, with fallbacks).

Builds for Minecraft **26.1.x, 26.2 and 26.3** (one jar per version). Needs Java 25, Fabric Loader and Fabric API.

## Commands
| Command | What it does |
|---|---|
| `/bzn next [n]` | Watch the next n orders you place (one ping each) |
| `/bzn add <item>` | Ping on every fill of that item (partial name works) |
| `/bzn remove <item>` | Stop watching an item |
| `/bzn auto [on\|off]` | Watch every order you place from now on |
| `/bzn all [on\|off]` | Ping on every Bazaar fill |
| `/bzn list`, `clear` | Show / reset everything |
| `/bzn test` | Sends a test notification and tells you which method worked |
| `/bzn debug` | Prints raw Bazaar chat lines so the patterns can be checked |

SkyBlock's own Bazaar chat messages must be on, because the mod reads those lines.

## Getting your jars from GitHub (no programming tools needed)
1. Create a free account at github.com, then click **+ > New repository**. Name it `BazaarNotify`, leave it empty, click **Create repository**.
2. Easiest upload: install **GitHub Desktop** (desktop.github.com), sign in, **File > Add local repository** (choose the unzipped folder, accept "create a repository"), then **Commit to main** and **Publish repository**.
   Browser alternative: on the new repo page click **uploading an existing file** and drag in everything *inside* the folder.
   Note that the browser uploader often skips the hidden `.github` folder. If it does, click **Add file > Create new file**, type `.github/workflows/build.yml` as the name, and paste in the contents of that file.
3. Open the **Actions** tab. If asked, click **I understand my workflows, go ahead and enable them**. A run named **Build mod** starts by itself (about 3 to 8 minutes the first time).
4. When it shows a green check, open the run and scroll to **Artifacts**. Download `BazaarNotify-26.1`, `-26.2` or `-26.3`. Each is a zip containing the jar.
5. Put the jar matching your Minecraft version in `.minecraft/mods` next to Fabric API.

Optional, for a permanent download page: create a tag such as `v1.0.0` (Releases > Draft a new release > choose a new tag), and the workflow attaches all three jars to a Release.

## If the build fails
Open the failed run, click the red step, and copy the error lines. Typical causes: a Minecraft or Fabric API method that was renamed. Send the log and it can be fixed in one place (all Minecraft-touching code is in `BazaarNotifyClient`, `BznCommand` and `Chat`).

## Notes
Fill message wording is matched from memory (`[Bazaar] Your Buy Order for 64x Item was filled!`). If a fill does not trigger, run `/bzn debug`, let the order fill and send the printed line. If no toast appears, check Windows Focus Assist / Do Not Disturb and avoid exclusive fullscreen.
