"""Behavioral tests discovered by pytest and compatible with unittest."""

import csv
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from kzp_lab06.analysis import (
    count_by_form,
    filter_expiring,
    make_stream_summary,
    make_summary,
    summarize_metrics,
    unique_forms,
)
from kzp_lab06.errors import DataError
from kzp_lab06.loader import FIELDS, iter_records, load_records, parse_record
from kzp_lab06.reporting import format_report, write_report

BASE = Path(__file__).resolve().parents[1]
VALID = {
    "name": "Назва",
    "form": "Форма",
    "price": "7.5",
    "days_left": "30",
    "prescription": " TRUE ",
}


class Lab06Test(unittest.TestCase):
    """Verify parsing, analysis, error causes and installed CLI behavior."""

    def setUp(self) -> None:
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.path = Path(self.temp.name)

    def _csv(self, rows: list[list[str]]) -> Path:
        path = self.path / "input.csv"
        with path.open("w", encoding="utf-8", newline="") as target:
            csv.writer(target, lineterminator="\r\n").writerows(rows)
        return path

    def _run_cli(self, *args: str) -> subprocess.CompletedProcess[str]:
        return subprocess.run(
            [sys.executable, "-m", "kzp_lab06.cli", *args],
            cwd=BASE,
            capture_output=True,
            encoding="utf-8",
            check=False,
        )

    def test_typed_normalized_record(self) -> None:
        record = parse_record({**VALID, "name": "  Назва  "}, 2)
        self.assertEqual(record["name"], "Назва")
        self.assertIsInstance(record["price"], float)
        self.assertIsInstance(record["days_left"], int)
        self.assertIs(record["prescription"], True)

    def test_fixture_contains_multiline_and_quotes(self) -> None:
        records = load_records(BASE / "data/input.csv")
        self.assertEqual(len(records), 7)
        self.assertEqual(records[-1]["name"], 'Вітамін, "С"\nдитячий')
        self.assertEqual(records[-1]["days_left"], 46)

    def test_crlf_and_reordered_header(self) -> None:
        path = self._csv(
            [
                ["form", "name", "prescription", "days_left", "price"],
                ["Сироп", 'A, "B"\r\nC', "false", "0", "0.50"],
            ]
        )
        self.assertEqual(load_records(path)[0]["name"], 'A, "B"\r\nC')
        self.assertEqual(load_records(path)[0]["price"], 0.5)

    def test_empty_header_and_empty_file(self) -> None:
        self.assertEqual(load_records(BASE / "data/empty.csv"), [])
        path = self.path / "zero.csv"
        path.write_text("", encoding="utf-8")
        self.assertEqual(load_records(path), [])
        self.assertEqual(list(iter_records(path)), [])

    def test_missing_header_field(self) -> None:
        path = self._csv([list(FIELDS[:-1]), ["A", "F", "1", "5"]])
        with self.assertRaises(DataError) as caught:
            load_records(path)
        self.assertIn("Рядок 1", str(caught.exception))
        self.assertIn("prescription", str(caught.exception))
        self.assertIsInstance(caught.exception.__cause__, ValueError)

    def test_duplicate_or_extra_header(self) -> None:
        for header in [list(FIELDS) + ["name"], list(FIELDS) + ["unexpected"]]:
            with self.subTest(header=header), self.assertRaises(DataError):
                load_records(self._csv([header]))

    def test_missing_value_in_row(self) -> None:
        path = self._csv([list(FIELDS), ["A", "F", "1", "5"]])
        with self.assertRaises(DataError) as caught:
            load_records(path)
        self.assertIn("Рядок 2", str(caught.exception))
        self.assertIn("prescription", str(caught.exception))

    def test_blank_field(self) -> None:
        with self.assertRaises(DataError) as caught:
            parse_record({**VALID, "name": "  "}, 3)
        self.assertIn("name", str(caught.exception))
        self.assertIn("Рядок 3", str(caught.exception))

    def test_extra_value_in_row(self) -> None:
        path = self._csv([list(FIELDS), ["A", "F", "1", "5", "true", "extra"]])
        with self.assertRaises(DataError) as caught:
            load_records(path)
        self.assertIn("Рядок 2", str(caught.exception))

    def test_invalid_number_and_cause(self) -> None:
        with self.assertRaises(DataError) as caught:
            load_records(BASE / "data/invalid.csv")
        self.assertIn("price", str(caught.exception))
        self.assertIn("Рядок 2", str(caught.exception))
        self.assertIsInstance(caught.exception.__cause__, ValueError)

    def test_nonfinite_negative_and_fractional_days(self) -> None:
        for changes in [
            {"price": "-1"},
            {"price": "NaN"},
            {"price": "Infinity"},
            {"days_left": "-1"},
            {"days_left": "2.5"},
        ]:
            with self.subTest(changes=changes), self.assertRaises(DataError):
                parse_record({**VALID, **changes}, 2)

    def test_invalid_prescription(self) -> None:
        with self.assertRaises(DataError) as caught:
            parse_record({**VALID, "prescription": "maybe"}, 2)
        self.assertIn("prescription", str(caught.exception))
        self.assertIsInstance(caught.exception.__cause__, ValueError)

    def test_unclosed_quotes(self) -> None:
        path = self.path / "broken.csv"
        path.write_text(",".join(FIELDS) + '\n"unclosed\n', encoding="utf-8")
        with self.assertRaises(DataError) as caught:
            load_records(path)
        self.assertIsInstance(caught.exception.__cause__, csv.Error)

    def test_file_and_encoding_errors(self) -> None:
        with self.assertRaises(DataError) as caught:
            load_records(self.path / "missing.csv")
        self.assertIsInstance(caught.exception.__cause__, OSError)
        path = self.path / "invalid-encoding.csv"
        path.write_bytes(b"\xff")
        with self.assertRaises(DataError) as caught:
            load_records(path)
        self.assertIsInstance(caught.exception.__cause__, UnicodeError)

    def test_boundary_filter_counts_and_duplicates(self) -> None:
        records = load_records(BASE / "data/boundaries.csv")
        self.assertEqual([r["days_left"] for r in filter_expiring(records)], [0, 29, 30, 0])
        self.assertEqual(len(filter_expiring(records, 29)), 3)
        self.assertEqual(count_by_form(records), {"Капсули": 1, "Сироп": 1, "Таблетки": 3})
        self.assertEqual(unique_forms(records), {"Капсули", "Сироп", "Таблетки"})

    def test_summary_and_no_mutation(self) -> None:
        records = load_records(BASE / "data/input.csv")
        saved = [record.copy() for record in records]
        summary = make_summary(records)
        self.assertEqual(summary["count"], 7)
        self.assertEqual(summary["expiring_count"], 1)
        self.assertEqual(summary["nearest_expiry"], 30)
        self.assertAlmostEqual(summary["average_price"], 650.5 / 7)
        self.assertEqual(summary["selected_price_total"], 150.0)
        self.assertEqual(records, saved)

    def test_empty_summary_and_single_record(self) -> None:
        summary = make_summary([])
        self.assertEqual(summary["count"], 0)
        self.assertIsNone(summary["nearest_expiry"])
        self.assertIsNone(summary["average_price"])
        self.assertEqual(summary["forms"], set())
        self.assertIn("Середня ціна: немає даних", format_report(summary))
        single = make_summary([parse_record(VALID, 2)])
        self.assertEqual(single["average_price"], 7.5)
        self.assertEqual(single["nearest_expiry"], 30)

    def test_args_kwargs_and_keyword_default(self) -> None:
        records = load_records(BASE / "data/boundaries.csv")
        self.assertEqual(
            summarize_metrics(records, "price", "days_left", price="Сума", days_left="Дні"),
            {"count": 4, "Сума": 30.0, "Дні": 59.0},
        )
        self.assertEqual(summarize_metrics([], "price"), {"count": 0, "price": 0.0})
        self.assertEqual(
            summarize_metrics(records, "price", maximum_days=0),
            {"count": 2, "price": 0.0},
        )

    def test_bad_metrics_and_threshold(self) -> None:
        with self.assertRaises(ValueError):
            summarize_metrics([], "unknown")
        with self.assertRaises(ValueError):
            summarize_metrics([], "price", invalid="label")
        with self.assertRaises(ValueError):
            summarize_metrics([], "price", price="count")
        with self.assertRaises(ValueError):
            make_summary([], -1)

    def test_stream_equivalence_with_small_batches(self) -> None:
        for name in ("input.csv", "boundaries.csv", "empty.csv"):
            path = BASE / "data" / name
            self.assertEqual(
                make_summary(load_records(path)),
                make_stream_summary(iter_records(path), batch_size=2),
            )
        with self.assertRaises(ValueError):
            make_stream_summary([], batch_size=0)

    def test_report_utf8_lf_and_expected_text(self) -> None:
        text = format_report(make_summary(load_records(BASE / "data/input.csv")))
        expected = (BASE / "reports/expected-summary.txt").read_text(encoding="utf-8")
        self.assertEqual(text, expected)
        path = self.path / "nested/report.txt"
        write_report(path, text)
        self.assertEqual(path.read_bytes(), text.encode("utf-8"))
        self.assertNotIn(b"\r", path.read_bytes())

    def test_failed_write_keeps_cause(self) -> None:
        parent = self.path / "file"
        parent.write_text("data", encoding="utf-8")
        with self.assertRaises(DataError) as caught:
            write_report(parent / "child.txt", "test")
        self.assertIsInstance(caught.exception.__cause__, OSError)

    def test_cli_ok_and_stream_match(self) -> None:
        input_file = str(BASE / "data/input.csv")
        ordinary = self.path / "ordinary.txt"
        streamed = self.path / "streamed.txt"
        result = self._run_cli(input_file, str(ordinary))
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("92.93", result.stdout)
        self.assertEqual(self._run_cli(input_file, str(streamed), "--stream").returncode, 0)
        self.assertEqual(ordinary.read_bytes(), streamed.read_bytes())

    def test_cli_invalid_returns_nonzero_without_report(self) -> None:
        output = self.path / "must-not-exist.txt"
        result = self._run_cli(str(BASE / "data/invalid.csv"), str(output))
        self.assertEqual(result.returncode, 1)
        self.assertIn("price", result.stderr)
        self.assertFalse(output.exists())

    def test_cli_never_overwrites_input(self) -> None:
        path = self._csv([list(FIELDS), ["A", "F", "1", "5", "false"]])
        original = path.read_bytes()
        result = self._run_cli(str(path), str(path))
        self.assertEqual(result.returncode, 1)
        self.assertEqual(path.read_bytes(), original)
