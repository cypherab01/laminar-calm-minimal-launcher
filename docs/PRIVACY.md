# Laminar — Privacy Policy

_Last updated: 2027-01-01_

Laminar is a home-screen launcher. It has **no accounts, no ads, no analytics and no tracking**, and the developer
does not collect, store or sell any personal data. Everything Laminar shows is read on your phone and stays on your phone,
with the one exception described under *Weather*.

## What Laminar uses, and why

| Permission / access | Used for | Leaves the device? |
|---|---|---|
| App list (apps with a launcher icon only) | Showing and searching your installed apps | No |
| Usage access | Screen time, longest break, per-app usage and opens (search ranking, suggestions, daily limits) | No |
| Calendar (read) | Your events on the Today card (this week and the next 32 days). New events you fill in are handed to your calendar app, which saves them; Laminar doesn't keep them | No |
| Approximate location | Local weather on the Weather card | **Yes**, see *Weather* |
| Notification access | Only to find the media session for the Now-playing card. Notification contents are not read or stored | No |
| Accessibility service | Only to lock the screen (double-tap / Lock button / Lock tile) and open the notification shade. It subscribes to no accessibility events and cannot read screen content. No data is collected or shared through it. Laminar shows this explanation and asks you to agree before opening Accessibility settings | No |
| Modify system settings | The auto-brightness toggle | No |
| Set wallpaper | Only if you turn on *Also set as phone wallpaper*: writes Laminar's background to your home and lock screen | No |
| Internet | Weather requests only | See *Weather* |

Every permission is optional. Laminar asks for each one with an explanation and keeps working without it.

## Weather
If you allow location, Laminar sends your **approximate** coordinates, rounded to about 1 km, to
[Open-Meteo](https://open-meteo.com/) (`api.open-meteo.com`) to get the current weather and today's high/low.
No identifier is sent with the request. Open-Meteo's own policy: <https://open-meteo.com/en/terms>.
The latest result is cached on the phone for 30 minutes.

## Google search bar
The optional search bar on the home screen (off by default) only opens the Google app. With the Google style, the bar is the
Google app's own widget, drawn and run by that app. Either way Laminar sends nothing to Google and doesn't see what you type there; Google's own privacy policy applies inside its app: <https://policies.google.com/privacy>.

Versions up to 1.2.0 had an optional *Web suggestions* setting instead (off by default). With it on, text typed in Laminar's search and the
phone's language were sent to Google (`suggestqueries.google.com`), without any identifier. Later versions don't have it.

## Stored on your phone
Settings, your home layout, gated, hidden and limited apps, today's opens and the weather cache are stored in the app's private storage. They may be included
in your phone's own Android backup. Uninstalling Laminar deletes them.

## Children
Laminar is not directed at children and collects no data from anyone.

## Open source
Laminar's source code is public under the GPL-3.0 license, so anyone can check that it does what this policy says:
https://github.com/cypherab01/laminar-calm-minimal-launcher

## Contact
Questions about this policy: _add a contact e-mail before publishing_, or open an issue on the GitHub repository above.
