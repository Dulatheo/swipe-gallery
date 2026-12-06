#!/usr/bin/env python3
"""Edge-case tests for generate.py. Run: python3 design/tools/test_generate.py"""
import importlib.util
import unittest
from pathlib import Path

_spec = importlib.util.spec_from_file_location("generate", Path(__file__).with_name("generate.py"))
gen = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(gen)


class FormatTests(unittest.TestCase):
    def test_plain_string_keeps_percent(self):
        self.assertEqual(gen.to_format("100% ready", [], "@"), "100% ready")

    def test_formatted_string_escapes_percent_and_numbers_args(self):
        self.assertEqual(gen.to_format("{a} 5% {b}", ["a", "b"], "s"), "%1$s 5%% %2$s")

    def test_reordered_arguments_keep_base_positions(self):
        self.assertEqual(gen.to_format("{b} / {a}", ["a", "b"], "@"), "%2$@ / %1$@")

    def test_plural_reuses_first_argument(self):
        self.assertEqual(gen.plural_format("{n} of {n}", "lld"), "%1$lld of %1$lld")

    def test_android_escapes_backslash_newline_quotes(self):
        self.assertEqual(gen.android_escape("C:\\new"), "C:\\\\new")
        self.assertEqual(gen.android_escape("a\nb"), "a\\nb")
        self.assertEqual(gen.android_escape("it's \"x\" & y?"), "it\\'s \\\"x\\\" &amp; y\\?")

    def test_android_names(self):
        self.assertEqual(gen.android_name("keepAlert.title"), "keep_alert_title")

    def test_colors(self):
        self.assertEqual(gen.kotlin_color("rgba(34,197,94,0.38)"), "Color(0x6122C55E)")
        self.assertEqual(gen.swift_color("#C6F432"), "Color(sgHex: 0xC6F432)")

    def test_string_tables_are_consistent(self):
        tables = gen.load_strings()
        self.assertEqual(set(tables["en"]), set(tables["ru"]))


if __name__ == "__main__":
    unittest.main()
