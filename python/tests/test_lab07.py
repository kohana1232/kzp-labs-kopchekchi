"""Behavioral tests for the object model, protocol, compatibility and CLI."""

import dataclasses
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from kzp_lab06.analysis import make_summary as legacy_summary
from kzp_lab06.loader import load_records as legacy_load
from kzp_lab06.reporting import format_report as legacy_report
from kzp_lab07.analysis import make_summary, near_expiry, rank_expiring
from kzp_lab07.errors import DataError, FieldValueError
from kzp_lab07.loader import iter_records, load_records, parse_record
from kzp_lab07.models import FreeMedicine, Medicine, MedicineLike, PrescriptionMedicine
from kzp_lab07.reporting import ReportFile, format_report, write_report

BASE = Path(__file__).resolve().parents[1]


class Lab07Test(unittest.TestCase):
    """Exercise the public contract without relying on private attributes."""

    def setUp(self) -> None:
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.path = Path(self.temp.name)

    def cli(self, *args: str) -> subprocess.CompletedProcess[str]:
        return subprocess.run(
            [sys.executable, "-m", "kzp_lab07.cli", *args],
            cwd=BASE,
            capture_output=True,
            encoding="utf-8",
            check=False,
        )

    def test_base_abstract_and_concrete(self) -> None:
        with self.assertRaises(TypeError):
            Medicine("A", "F", 10, 30)
        self.assertIsInstance(FreeMedicine("A", "F", 10, 30), Medicine)
        self.assertIsInstance(PrescriptionMedicine("A", "F", 10, 30), Medicine)

    def test_price_setter_correct_zero_boundary(self) -> None:
        medicine = FreeMedicine("A", "F", 5, 30)
        for value in (0, 0.01, 500, 1000):
            medicine.price = value
            self.assertEqual(medicine.price, float(value))

    def test_price_rejects_bad_value_without_mutation(self) -> None:
        medicine = FreeMedicine("A", "F", 10, 30)
        for value in (-1, float("nan"), float("inf"), True, "5"):
            with self.subTest(value=value), self.assertRaises(FieldValueError) as error:
                medicine.price = value
            self.assertEqual(error.exception.field, "price")
            self.assertEqual(medicine.price, 10)

    def test_expiry_setter_boundary(self) -> None:
        medicine = FreeMedicine("A", "F", 10, 30)
        for days in (0, 29, 30, 31, 365):
            medicine.days_left = days
            self.assertEqual(medicine.days_left, days)

    def test_expiry_setter_invalid(self) -> None:
        medicine = FreeMedicine("A", "F", 10, 30)
        for value in (-1, True, 2.5, "30"):
            with self.subTest(value=value), self.assertRaises(FieldValueError):
                medicine.days_left = value
            self.assertEqual(medicine.days_left, 30)

    def test_constructor_trims_and_rejects_empty(self) -> None:
        medicine = FreeMedicine("  A  ", " F ", 0, 0)
        self.assertEqual((medicine.name, medicine.form), ("A", "F"))
        with self.assertRaises(FieldValueError):
            FreeMedicine("", "F", 0, 0)

    def test_str_and_repr(self) -> None:
        medicine = PrescriptionMedicine("A", "F", 20, 30)
        self.assertIn("20.00", str(medicine))
        self.assertIn("PrescriptionMedicine(name='A'", repr(medicine))

    def test_equality_values_and_different_subtypes(self) -> None:
        a = FreeMedicine("A", "F", 10, 30)
        self.assertEqual(a, FreeMedicine("A", "F", 10, 30))
        self.assertNotEqual(a, FreeMedicine("A", "F", 10, 29))
        self.assertNotEqual(a, FreeMedicine("A", "F", 20, 30))
        self.assertNotEqual(a, PrescriptionMedicine("A", "F", 10, 30))
        self.assertIs(a.__eq__("A"), NotImplemented)
        with self.assertRaises(TypeError):
            hash(a)

    def test_prescription_read_only(self) -> None:
        a = PrescriptionMedicine("A", "F", 10, 30)
        self.assertTrue(a.prescription)
        with self.assertRaises(AttributeError):
            a.prescription = False

    def test_scores_differ_by_subtype(self) -> None:
        a = FreeMedicine("A", "F", 100, 30)
        b = PrescriptionMedicine("A", "F", 100, 30)
        self.assertEqual(a.availability_score(), 80.0)
        self.assertEqual(b.availability_score(), 25.0)

    def test_score_expiry_and_clamp(self) -> None:
        a = FreeMedicine("A", "F", 100, 15)
        self.assertEqual(a.availability_score(), 40)
        a.days_left = 0
        self.assertEqual(a.availability_score(), 0)
        a.days_left = 60
        self.assertEqual(a.availability_score(), 80)
        a.price = 900
        self.assertEqual(a.availability_score(), 0)

    def test_complete_protocol_on_unrelated_object(self) -> None:
        class Independent:
            name = "Mock"
            form = "Other"
            price = 50.0
            days_left = 5
            prescription = False

            def availability_score(self) -> float:
                return 123.0

        record = Independent()
        self.assertIsInstance(record, MedicineLike)
        summary = make_summary([record, FreeMedicine("A", "F", 0, 30)])
        self.assertEqual(summary.selected_score_total, 223.0)
        self.assertEqual(summary.expiring_count, 2)

    def test_dataclass_frozen_and_deeply_immutable(self) -> None:
        result = make_summary([FreeMedicine("A", "F", 10, 30)])
        self.assertTrue(dataclasses.is_dataclass(result))
        self.assertEqual(result, make_summary([FreeMedicine("A", "F", 10, 30)]))
        self.assertIsInstance(result.forms, frozenset)
        self.assertIsInstance(result.counts_by_form, tuple)
        with self.assertRaises(dataclasses.FrozenInstanceError):
            result.count = 2

    def test_ordering_and_boundary(self) -> None:
        a = FreeMedicine("A", "F", 10, 30)
        b = PrescriptionMedicine("B", "F", 10, 0)
        c = PrescriptionMedicine("C", "F", 10, 30)
        d = FreeMedicine("D", "F", 10, 31)
        self.assertEqual(rank_expiring([c, d, a, b]), [b, a, c])
        self.assertEqual(near_expiry([d]), [])
        with self.assertRaises(ValueError):
            make_summary([], -1)

    def test_objects_loader_subtypes_and_multiline(self) -> None:
        items = load_records(BASE / "data/input.csv")
        self.assertEqual(len(items), 7)
        self.assertIsInstance(items[0], FreeMedicine)
        self.assertIsInstance(items[2], PrescriptionMedicine)
        self.assertEqual(items[-1].name, 'Вітамін, "С"\nдитячий')

    def test_object_fixture_duplicates_and_boundary(self) -> None:
        items = load_records(BASE / "data/object-cases.csv")
        self.assertEqual(len(items), 6)
        self.assertEqual(items[0], items[1])
        self.assertNotEqual(items[0], items[2])
        self.assertEqual(make_summary(items).expiring_count, 5)

    def test_loader_field_and_cause(self) -> None:
        row = {"name": "A", "form": "F", "price": "1", "days_left": "30", "prescription": "false"}
        for field, value in (
            ("price", "-1"),
            ("price", "NaN"),
            ("price", "no"),
            ("days_left", "-1"),
            ("days_left", "1.5"),
            ("prescription", "maybe"),
            ("name", ""),
        ):
            with self.subTest(field=field, value=value), self.assertRaises(DataError) as error:
                parse_record({**row, field: value}, 7)
            self.assertIn("Рядок 7", str(error.exception))
            self.assertIn(field, str(error.exception))
            self.assertIsNotNone(error.exception.__cause__)

    def test_loader_missing_header_value_and_malformed_csv(self) -> None:
        path = self.path / "bad.csv"
        cases = (
            "name,form,price,days_left\nA,F,1,30\n",
            "name,form,price,days_left,prescription\nA,F,1,30\n",
            'name,form,price,days_left,prescription\n"A,F,1,30,false',
        )
        for bad in cases:
            path.write_text(bad, encoding="utf-8")
            with self.assertRaises(DataError) as error:
                load_records(path)
            self.assertIn("Рядок", str(error.exception))

    def test_empty_summary(self) -> None:
        result = make_summary(load_records(BASE / "data/empty.csv"))
        self.assertEqual(result.count, 0)
        self.assertEqual(result.expiring_count, 0)
        self.assertIsNone(result.average_price)
        self.assertIsNone(result.nearest_expiry)
        self.assertIsNone(result.average_selected_score)
        self.assertEqual(result.selected_score_total, 0.0)

    def test_legacy_text_identical_all_fixtures_thresholds(self) -> None:
        for name in ("input.csv", "empty.csv", "boundaries.csv", "object-cases.csv"):
            path = BASE / "data" / name
            for limit in (0, 30, 400):
                with self.subTest(name=name, threshold=limit):
                    expected = legacy_report(legacy_summary(legacy_load(path), limit))
                    actual = format_report(make_summary(load_records(path), limit))
                    self.assertEqual(actual.encode("utf-8"), expected.encode("utf-8"))

    def test_stream_summary_equals_list(self) -> None:
        path = BASE / "data/input.csv"
        self.assertEqual(make_summary(iter_records(path)), make_summary(load_records(path)))

    def test_report_context_manager_normal_and_exception(self) -> None:
        path = self.path / "nested/report.txt"
        with ReportFile(path) as target:
            target.write("Звіт\n")
        self.assertTrue(target.closed)
        self.assertEqual(path.read_bytes(), "Звіт\n".encode("utf-8"))
        with self.assertRaisesRegex(RuntimeError, "controlled"):
            with ReportFile(path) as target:
                target.write("partial")
                raise RuntimeError("controlled")
        self.assertTrue(target.closed)

    def test_write_failure_keeps_cause(self) -> None:
        path = self.path / "non_directory"
        path.write_text("x", encoding="utf-8")
        with self.assertRaises(DataError) as error:
            write_report(path / "report.txt", "test")
        self.assertIsInstance(error.exception.__cause__, OSError)

    def test_cli_success_scores_and_legacy_exact_bytes(self) -> None:
        output = self.path / "report.txt"
        data = BASE / "data/input.csv"
        result = self.cli(str(data), str(output), "--scores", "--stream")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("12.50", result.stdout)
        expected = (BASE / "reports/expected-summary.txt").read_text(encoding="utf-8")
        self.assertEqual(output.read_bytes(), expected.encode("utf-8"))

    def test_cli_failure_and_input_protection(self) -> None:
        output = self.path / "invalid.txt"
        result = self.cli(str(BASE / "data/invalid.csv"), str(output))
        self.assertEqual(result.returncode, 1)
        self.assertIn("price", result.stderr)
        self.assertFalse(output.exists())
        source = self.path / "source.csv"
        source.write_text("name,form,price,days_left,prescription\n", encoding="utf-8")
        original = source.read_bytes()
        self.assertEqual(self.cli(str(source), str(source)).returncode, 1)
        self.assertEqual(source.read_bytes(), original)


if __name__ == "__main__":
    unittest.main()
