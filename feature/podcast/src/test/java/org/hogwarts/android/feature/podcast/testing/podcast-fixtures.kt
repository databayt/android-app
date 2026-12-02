package org.hogwarts.android.feature.podcast.testing

/** Invented data only: the repo is public. Mirrors the README's example shape. */
object PodcastFixtures {
    const val HOME_JSON = """
    {
      "upNext": {
        "id": "ep_1", "showId": "sh_1", "showTitle": "Morning Radio", "showAccentColor": "#6b4a2f",
        "title": "Good morning, school", "description": "A sample episode",
        "mediaUrl": "https://example.invalid/podcast/media/ep1.mp3?X-Amz-Signature=fake", "mediaType": "AUDIO",
        "durationSec": 1800, "coverUrl": null, "publishedAt": "2026-12-02T08:00:00.000Z",
        "progress": { "positionSec": 312, "completed": false }
      },
      "shows": [
        { "id": "sh_1", "title": "Morning Radio", "author": "School office", "description": "The school radio",
          "coverUrl": null, "accentColor": "#6b4a2f", "category": "Education", "cadence": "Weekly",
          "episodeCount": 2, "latestPublishedAt": "2026-12-02T08:00:00.000Z" }
      ],
      "latest": [
        { "id": "ep_2", "showId": "sh_1", "showTitle": "Morning Radio", "showAccentColor": "#6b4a2f",
          "title": "A video episode", "description": null, "mediaUrl": "https://example.invalid/v.mp4",
          "mediaType": "VIDEO", "durationSec": 600, "coverUrl": "https://example.invalid/c.jpg",
          "publishedAt": null, "progress": { "positionSec": 600, "completed": true } }
      ]
    }
    """
}
