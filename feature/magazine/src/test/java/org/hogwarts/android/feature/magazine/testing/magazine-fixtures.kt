package org.hogwarts.android.feature.magazine.testing

/** Invented data only: the repo is public. Mirrors the README's example shapes. */
object MagazineFixtures {
    const val ISSUES_JSON = """
    {
      "issues": [
        {
          "id": "iss_12", "number": 12, "title": "Garden issue",
          "coverUrl": "https://example.invalid/magazine/s/iss_12/pages/p1.jpg?X-Amz-Signature=fake",
          "accentColor": "#6b4a2f", "publishedAt": "2026-12-03T08:00:00.000Z",
          "pageCount": 8, "gameCount": 2, "lastPage": 2, "isRead": true
        },
        {
          "id": "iss_11", "number": 11, "title": "Back to school",
          "coverUrl": null, "accentColor": "#1f4e79", "publishedAt": "2026-11-26T08:00:00.000Z",
          "pageCount": 6, "gameCount": 0, "lastPage": null, "isRead": false
        }
      ]
    }
    """

    const val ISSUE_JSON = """
    {
      "issue": {
        "id": "iss_12", "number": 12, "title": "Garden issue",
        "coverUrl": "https://example.invalid/magazine/s/iss_12/pages/p1.jpg?X-Amz-Signature=fake",
        "accentColor": "#6b4a2f", "publishedAt": "2026-12-03T08:00:00.000Z",
        "pageCount": 8, "gameCount": 2, "lastPage": 2, "isRead": true,
        "editorLetter": "Welcome, readers! This time we walk through the garden.",
        "pdfUrl": "https://example.invalid/magazine/s/iss_12/pdf/issue-12.pdf?X-Amz-Signature=fake",
        "pages": [
          { "id": "pg_2", "order": 1, "imageUrl": "https://example.invalid/p2.jpg", "width": 1131, "height": 1600,
            "section": "Garden", "title": "Season puzzles", "summary": "A game about the seasons.", "kind": "GAME" },
          { "id": "pg_1", "order": 0, "imageUrl": "https://example.invalid/p1.jpg", "width": 1131, "height": 1600,
            "section": "Cover", "title": "Issue cover", "summary": "Welcome to the autumn issue.", "kind": "PAGE" },
          { "id": "pg_3", "order": 2, "imageUrl": null, "width": null, "height": null,
            "section": null, "title": null, "summary": null, "kind": "PAGE" }
        ]
      }
    }
    """
}
