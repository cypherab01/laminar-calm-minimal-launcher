# Google Play listing text (en-US)

Kept here so the listing, the in-app disclosure (`ACCESSIBILITY_DISCLOSURE`), `docs/PRIVACY.md` and the Play
Accessibility declaration say the same thing. Play rejected 1.0.x on 2026-12-10 because the long description didn't
mention the AccessibilityService API; the "Accessibility service" section below is the fix.

## App name (≤30)
Laminar: Calm Launcher

## Short description (≤80)
A calm, minimal home screen: your day, your apps, and nothing to distract you.

## Full description (≤4000)

Laminar is a calm, minimal home screen for Android. It shows what matters today, keeps your apps one swipe away, and leaves out the noise.

YOUR DAY AT A GLANCE
• Date header, in AD or Bikram Sambat (BS)
• Three glance cards you choose: weather, screen time, longest break, next alarm or a world clock
• Today card with what's left of your calendar day, including Google Calendar events
• Now-playing card with play and pause for your music or podcasts

YOUR APPS, YOUR WAY
• A home grid with 4 to 7 apps per row, with or without labels
• A dock for up to 6 favourite apps
• Swipe up to search every app, or browse the A–Z list; press Enter to open the top result or search the web
• Hold any app and drag it onto home, into the dock, or off to remove it
• Quick toggles on home: Wi-Fi, mobile data, auto-brightness, flashlight and lock screen
• Built-in soft gradient backgrounds, or your own wallpaper with frosted glass

A SHORT PAUSE BEFORE DISTRACTING APPS
• Mark any app to ask for a short code before it opens, so opening it becomes a choice instead of a habit
• See how many minutes you've already spent in it today

GESTURES
• Swipe up: search and all apps
• Swipe down: notifications
• Double-tap empty space: lock the screen

ACCESSIBILITY SERVICE (OPTIONAL)
Laminar includes an optional accessibility service. It uses the Android AccessibilityService API for two actions only:
• Locking the screen when you double-tap the home screen or tap the Lock toggle
• Opening the notification shade when you swipe down on the home screen

Laminar uses the API instead of device administrator rights so fingerprint and face unlock keep working after locking.

The service does not read screen content, see what you type, watch or control other apps, or change any settings. It subscribes to no accessibility events. Laminar collects and shares no data through it.

Laminar is not an accessibility tool. Before you're taken to Android's Accessibility settings, Laminar shows a clear explanation and asks you to agree. The service is off until you turn it on, and you can turn it off at any time in Settings → Accessibility → Laminar. Everything else in Laminar works without it.

PRIVACY
• No account, no ads, no analytics, no tracking
• Everything stays on your phone. The only exception is your approximate location, which is sent to Open-Meteo to fetch the weather, and only if you allow location
• Every permission is optional and explained when Laminar asks for it

PERMISSIONS, AND WHY
• Usage access: screen time, longest break and per-app minutes
• Calendar: the Today card
• Approximate location: local weather
• Notification access: finding what's playing for the music card (notification contents are not read)
• Accessibility: lock screen and notification shade only, as described above
• Modify system settings: the auto-brightness toggle

Set Laminar as your home app and enjoy a quieter phone.
