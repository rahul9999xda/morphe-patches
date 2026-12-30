# Telegram 13.5.0 Hide Stories Read — verified migration increment

## Confirmed Android/Web mappings
| APK | Story receipt method | Request class |
|---|---|---|
| Android 13.5.0 build 74941 | `Lb2b;->X(Li6c;TL_stories$StoryItem;Z)Z` | `Lnyd;` |
| Web 13.5.0 build 74949 | `Lu2b;->X(Lf7c;TL_stories$StoryItem;Z)Z` | `Lrzd;` |

Both request classes identify themselves as `stories.readStories`, serialize the `max_id` and peer, and are sent through `ConnectionsManager.sendRequest(TLMethod, RequestDelegate)`. The sender first updates local `max_read_id` and notification state.

## Repair
Added separate 13.5.0 Android/Web fingerprints. The patch now supports 13.4.6 and 13.5.0 and suppresses only the three-code-unit network sendRequest invoke, preserving local read-marker and notification updates. The request parameter type is version-aware: 13.4.6 uses TLObject; 13.5.0 uses TLMethod.

## Verification
`tools/verify_telegram1350_stories_read.py` checks exact sender signatures, request classes, one TLMethod sendRequest call, and local max_read_id logic in both DEX dumps.

## Limits
Static DEX/source verification only. No Gradle build, patcher execution, APK rebuild, or device runtime test is claimed.
