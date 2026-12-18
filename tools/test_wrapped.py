"""Exercise the Wrapped query against an isolated SQLite cache, with no device data."""

import os
import re
import sqlite3
import time
import unittest
from pathlib import Path

JAVA = Path(__file__).resolve().parents[1] / "TMessagesProj/src/main/java/com/primmgram/ui"
SOURCE = (JAVA / "WrappedActivity.java").read_text()
QUERY = "".join(re.findall(r'"([^"]+)"', SOURCE.split("queryFinalized(", 1)[1].split("self,start,end", 1)[0]))
START = 1767225600  # 2026-01-01 UTC
END = START + 31 * 86400
SELF = 7


class WrappedTest(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        self.db.execute("CREATE TABLE messages_v2(uid INTEGER,mid INTEGER,send_state INTEGER,date INTEGER,out INTEGER)")

    def add(self, uid, mid=1, state=0, date=START, outgoing=1):
        self.db.execute("INSERT INTO messages_v2 VALUES(?,?,?,?,?)", (uid, mid, state, date, outgoing))

    def totals(self):
        row = self.db.execute(QUERY, (SELF, START, END)).fetchone()
        return tuple(value or 0 for value in row)

    def test_private_dialogs_only(self):
        for uid in [SELF, -123, 0, (1 << 61) | 8, (1 << 62) | 123]:
            self.add(uid)
        self.add(1, mid=-1)
        self.add(2, state=1)
        self.assertEqual(self.totals(), (0, 0, 0, 0))
        self.add(1 << 32)  # A positive 64-bit user ID can have zero low bits.
        self.assertEqual(self.totals(), (1, 0, 1, 1))

    def test_month_boundaries_and_unique_days(self):
        self.add(1, date=START - 1)
        self.add(2, date=END)
        self.add(3)
        self.add(3, mid=2, date=START + 1, outgoing=0)
        self.add(4, date=END - 1)
        self.assertEqual(self.totals(), (2, 1, 2, 2))


if __name__ == "__main__":
    os.environ["TZ"] = "UTC"
    time.tzset()
    unittest.main()
