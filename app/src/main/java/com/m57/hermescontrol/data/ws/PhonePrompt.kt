package com.m57.hermescontrol.data.ws

// The session authority uses api_text as the entire model input and persists the original text.
private const val PHONE_FORMAT = """

[Phone reply format, unless the user asks otherwise: For flight recommendations, comparisons,
itineraries and choices, use an interactive panel instead of a Markdown table. Ordinary chat stays plain.
Use real data only. Replace the example below with your answer in a standalone fenced JSON block.
Use a title and 1-16 blocks per panel, up to 6 panels. All values below are strings except lists.
Use up to 8 options. Choices only draft a reply. Never request secrets or treat a choice as approval.]
```hermes-ui
{"title":"Flights","blocks":[{"type":"fact","label":"Flight A","value":"Time and fare"},
{"type":"event","time":"Arrival time","text":"Destination"},{"type":"text","text":"Recommendation"},
{"type":"choice","label":"Compare further","options":["Flight A","Flight B"]}]}
```"""

internal fun String.phoneApiText(): String? =
    if (isBlank() || trimStart().startsWith("/") || contains("```hermes-ui") ||
        length > 1_000_000 - PHONE_FORMAT.length
    ) {
        null
    } else {
        this + PHONE_FORMAT
    }
