"""Run the local bin queries against disposable SQLite databases."""

import re
import sqlite3
import unittest
from pathlib import Path

SOURCE = Path(__file__).resolve().parents[1] / "TMessagesProj/src/main/java/com/primmgram/GhostArchive.java"
SQL = dict(re.findall(r'private static final String (\w+) = "([^"]+)";', SOURCE.read_text()))


class GhostArchiveTest(unittest.TestCase):
    def database(self):
        db = sqlite3.connect(":memory:")
        self.addCleanup(db.close)
        db.execute(SQL["CREATE"])
        return db

    def test_dialog_and_account_isolation(self):
        first, second = self.database(), self.database()
        text = "🗑 Привет '\nDROP TABLE primm_bin"
        first.execute(SQL["INSERT"], (11, 1, 100, text))
        first.execute(SQL["INSERT"], (22, 1, 200, "other chat"))
        self.assertEqual(first.execute(SQL["HISTORY"], (11,)).fetchall(), [(1, 100, text)])
        self.assertEqual(second.execute(SQL["HISTORY"], (11,)).fetchall(), [])

    def test_replayed_deletion_and_preview(self):
        db = self.database()
        for mid in (1, 2, 1):
            db.execute(SQL["INSERT"], (11, mid, mid, "sample"))
        self.assertEqual(db.execute(SQL["PREVIEW"], (11,)).fetchall(), [(2, 2, "sample")])
        db.execute("UPDATE primm_bin SET seen=1 WHERE uid=11")
        db.execute(SQL["INSERT"], (11, 2, 2, "sample"))
        self.assertEqual(db.execute(SQL["PREVIEW"], (11,)).fetchall(), [])
        self.assertEqual(len(db.execute(SQL["HISTORY"], (11,)).fetchall()), 2)

    def test_account_limit(self):
        db = self.database()
        for mid in range(1, 211):
            db.execute(SQL["INSERT"], (10 + mid % 2, mid, mid, "body"))
        db.execute(SQL["TRIM"])
        self.assertEqual(db.execute("SELECT count(*),min(mid),max(mid) FROM primm_bin").fetchone(), (200, 11, 210))


if __name__ == "__main__":
    unittest.main()
