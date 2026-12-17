# Laminar — Privacy Policy

_Last updated: 2026-12-14_

Laminar is a home-screen launcher. It has **no accounts, no ads, no analytics and no tracking**, and the developer
does not collect, store or sell any personal data. Everything Laminar shows is read on your phone and stays on your phone,
with the exceptions described under *Weather* and *Web search*.

## What Laminar uses, and why

| Permission / access | Used for | Leaves the device? |
|---|---|---|
| App list (apps with a launcher icon only) | Showing and searching your installed apps | No |
| Usage access | Screen time, longest break and per-app usage for search ranking | No |
| Calendar (read) | Today's events on the Today card | No |
| Approximate location | Local weather on the Weather card | **Yes**, see *Weather* |
| Notification access | Only to find the media session for the Now-playing card. Notification contents are not read or stored | No |
| Accessibility service | Only to lock the screen (double-tap / Lock button) and open the notification shade. It subscribes to no accessibility events and cannot read screen content. No data is collected or shared through it. Laminar shows this explanation and asks you to agree before opening Accessibility settings | No |
| Modify system settings | The auto-brightness toggle | No |
| Set wallpaper | Only if you turn on *Also set as phone wallpaper*: writes Laminar's background to your home and lock screen | No |
| Internet | Weather requests, and web suggestions if you turn them on | See *Weather* and *Web search* |

Every permission is optional. Laminar asks for each one with an explanation and keeps working without it.

## Weather
If you allow location, Laminar sends your **approximate** coordinates, rounded to about 1 km, to
[Open-Meteo](https://open-meteo.com/) (`api.open-meteo.com`) to get the current weather and today's high/low.
No identifier is sent with the request. Open-Meteo's own policy: <https://open-meteo.com/en/terms>.
The latest result is cached on the phone for 30 minutes.

## Web search
Choosing "Search the web for …" opens your browser with that query. Laminar doesn't keep the query.

**Web suggestions are off by default.** If you turn them on (Settings → Search → Web suggestions), what you type in Laminar's
search is sent as you type, together with your phone's language, to Google (`suggestqueries.google.com`) to get search
suggestions. No identifier, account or cookie is sent with it. Suggestions are kept in memory only while Laminar runs.
Google's privacy policy: <https://policies.google.com/privacy>. Turning the switch off stops this immediately.

## Stored on your phone
Settings, your home layout, gated apps and the weather cache are stored in the app's private storage. They may be included
in your phone's own Android backup. Uninstalling Laminar deletes them.

## Children
Laminar is not directed at children and collects no data from anyone.

## Open source
Laminar's source code is public under the GPL-3.0 license, so anyone can check that it does what this policy says:
https://github.com/cypherab01/laminar-calm-minimal-launcher

## Contact
Questions about this policy: _add a contact e-mail before publishing_, or open an issue on the GitHub repository above.
