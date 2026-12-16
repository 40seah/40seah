import os
import unittest
from pathlib import Path

from ui import Node, app_lang, find, input_text_arg, load_strings, parse_nodes, resolve

ROOT = Path(os.environ["WORKTREE"])


class UiTest(unittest.TestCase):
    def test_parse_nodes_takes_text_then_description_and_centres(self):
        xml = '<hierarchy><node text="Calendar" content-desc="" clickable="true" bounds="[0,100][200,300]"/>' \
              '<node text="" content-desc="Back" clickable="false" bounds="[10,10][30,50]"/></hierarchy>'
        self.assertEqual(parse_nodes(xml), [Node("Calendar", 100, 200, True, (0, 100, 200, 300)),
                                            Node("Back", 20, 30, False, (10, 10, 30, 50))])

    def test_find_prefers_exact_then_substring_then_raises(self):
        nodes = [Node("Calendar key", 1, 1, True, (0, 0, 2, 2)), Node("Calendar", 5, 5, True, (4, 4, 6, 6)),
                 Node("Calendar", 9, 9, True, (8, 8, 10, 10))]
        self.assertEqual(find(nodes, "Calendar").x, 5)
        self.assertEqual(find(nodes, "Calendar", 1).x, 9)
        self.assertEqual(find(nodes, "calendar k").x, 1)
        with self.assertRaises(LookupError):
            find(nodes, "Calendar", 3)
        with self.assertRaises(LookupError):
            find(nodes, "Zmanim")

    def test_resolve_named_string_and_placeholder_prefix(self):
        s = {"tab_calendar": "לוח", "status_next_onah_today": "Onah today · from %1$s"}
        self.assertEqual(resolve("@tab_calendar", s), "לוח")
        self.assertEqual(resolve("@status_next_onah_today", s), "Onah today · from ")
        self.assertEqual(resolve("Calendar", s), "Calendar")
        with self.assertRaises(KeyError):
            resolve("@nope", s)

    def test_load_strings_reads_the_repos_files(self):
        self.assertEqual(load_strings(ROOT, "en")["tab_calendar"], "Calendar")
        self.assertNotEqual(load_strings(ROOT, "he")["tab_calendar"], "Calendar")
        self.assertEqual(load_strings(ROOT, "en")["tab_settings"], "Settings")

    def test_app_lang(self):
        for out, lang in [("Locales for app.fortyseah for user 0 are []", "en"),
                          ("Locales for app.fortyseah for user 0 are [iw]", "he"),
                          ("Locales for app.fortyseah for user 0 are [yi]", "yi"),
                          ("Locales for app.fortyseah for user 0 are [ji]", "yi")]:
            self.assertEqual(app_lang(out), lang)

    def test_input_text_arg_escapes_ascii_and_refuses_hebrew(self):
        self.assertEqual(input_text_arg("Brooklyn, NY"), "Brooklyn,%sNY")
        self.assertEqual(input_text_arg("it's"), "it\\'s")
        with self.assertRaises(ValueError):
            input_text_arg("ברוקלין")


if __name__ == "__main__":
    unittest.main()
