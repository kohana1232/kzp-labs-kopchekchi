"""Read CSV and construct the appropriate validated medicine subtype."""

import csv
from collections.abc import Iterator, Mapping
from pathlib import Path

from .errors import DataError, FieldValueError
from .models import FreeMedicine, Medicine, PrescriptionMedicine

FIELDS = ("name", "form", "price", "days_left", "prescription")


def _field(row: Mapping[str, str | None], field: str, row_number: int) -> str:
    try:
        value = row[field]
        if value is None or not value.strip():
            raise ValueError("порожнє або відсутнє значення")
        return value.strip()
    except (KeyError, ValueError) as error:
        raise DataError(f"Рядок {row_number}: поле {field}: {error}") from error


def parse_record(row: Mapping[str, str | None], row_number: int) -> Medicine:
    """Convert text fields; retain a cause and field name on invalid input."""
    name = _field(row, "name", row_number)
    form = _field(row, "form", row_number)
    price_text = _field(row, "price", row_number)
    days_text = _field(row, "days_left", row_number)
    flag = _field(row, "prescription", row_number).lower()

    try:
        price = float(price_text)
    except ValueError as error:
        raise DataError(f"Рядок {row_number}: поле price: некоректне число") from error

    try:
        days = int(days_text)
    except ValueError as error:
        raise DataError(f"Рядок {row_number}: поле days_left: некоректне ціле число") from error

    if flag not in {"true", "false"}:
        raise DataError(
            f"Рядок {row_number}: поле prescription: очікується true або false"
        ) from ValueError(flag)

    factory = PrescriptionMedicine if flag == "true" else FreeMedicine
    try:
        return factory(name, form, price, days)
    except FieldValueError as error:
        raise DataError(f"Рядок {row_number}: поле {error.field}: {error}") from error


def _check_header(header: list[str]) -> None:
    missing = sorted(set(FIELDS) - set(header))
    extra = sorted(set(header) - set(FIELDS))
    if missing or extra or len(header) != len(set(header)):
        message = (
            f"Рядок 1: заголовок CSV: відсутні={missing}, зайві={extra}, "
            f"дубльовані={len(header) != len(set(header))}"
        )
        raise DataError(message) from ValueError("invalid header")


def iter_records(path: Path) -> Iterator[Medicine]:
    """Yield normalized records; empty files and header-only CSVs are valid."""
    line_number = 1
    try:
        with path.open("r", encoding="utf-8", newline="") as source:
            reader = csv.DictReader(source, strict=True)
            try:
                header = reader.fieldnames
                if header is None:
                    return
                _check_header(header)
                for row in reader:
                    line_number = reader.line_num
                    if None in row:
                        raise DataError(f"Рядок {line_number}: зайві значення CSV") from ValueError(
                            "too many fields"
                        )
                    yield parse_record(row, line_number)
            except csv.Error as error:
                raise DataError(
                    f"Рядок {max(reader.line_num, line_number)}: помилка формату CSV: {error}"
                ) from error
    except (OSError, UnicodeError) as error:
        raise DataError(f"Не вдалося прочитати UTF-8 CSV {path}: {error}") from error


def load_records(path: Path) -> list[Medicine]:
    """Load a normal-sized CSV as a list, preserving order and duplicates."""
    return list(iter_records(path))
