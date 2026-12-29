# Icons: artists, sources, licences

Every icon drawing of the app is by a human artist. They are not covered by the GPL of the source
code; each keeps the licence in this table.

| File here | Used for | Artist and source | Licence |
|---|---|---|---|
| `umbrella.svg` | App icon, themed icon, store icon | Lorc, [umbrella](https://game-icons.net/1x1/lorc/umbrella.html) on game-icons.net | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) |
| `beach-ball.svg` | App icon, themed icon, store icon | Delapouite, [beach-ball](https://game-icons.net/1x1/delapouite/beach-ball.html) on game-icons.net | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) |
| `calendar-month.svg` | Shortcut "Kalender" | Terren, [calendar-month](https://pictogrammers.com/library/mdi/icon/calendar-month/), Material Design Icons by Pictogrammers | [Apache-2.0](https://www.apache.org/licenses/LICENSE-2.0) |
| `view-comfy.svg` | Shortcut "Jahresansicht" | Google, [view-comfy](https://pictogrammers.com/library/mdi/icon/view-comfy/), Material Design Icons by Pictogrammers | [Apache-2.0](https://www.apache.org/licenses/LICENSE-2.0) |
| `calendar-plus.svg` | Shortcut "Heute eintragen" | Austin Andrews, [calendar-plus](https://pictogrammers.com/library/mdi/icon/calendar-plus/), Material Design Icons by Pictogrammers | [Apache-2.0](https://www.apache.org/licenses/LICENSE-2.0) |

The files here are the unchanged drawings, for comparison; the app does not read them. The first two
are the copies in `@iconify-json/game-icons` 1.2.4, which rounds the numbers of the originals a little;
the other three are from `@mdi/svg`.

**Changed for the app:** umbrella and ball are split into their panels, coloured, given a dark outline,
turned and scaled, and put on a plain ellipse as sand, which hides the umbrella's hook. The shortcut
icons are only scaled and white. The results are
`app/src/main/res/drawable/ic_launcher_*.xml` and `ic_shortcut_*_foreground.xml`.

**Title picture of the README** (`readme/`): the same umbrella and ball, with screenshots of the
app. Sand, sky and phone frames are plain shapes (ellipses, a flat colour, rounded rectangles); the dark
version only changes colours and screenshots. The lettering is set in
[Shrikhand](https://fonts.google.com/specimen/Shrikhand) by Jonny Pinhorn, SIL Open Font License 1.1.

The icons inside the app (tabs, arrows, warning) are Google's Material Icons from
`material-icons-core`, Apache-2.0. Remph's logo has its own licence:
[`app/src/main/assets/logo/LICENSE.txt`](../app/src/main/assets/logo/LICENSE.txt).
