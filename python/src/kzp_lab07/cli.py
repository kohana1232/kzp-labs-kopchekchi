"""Argument parsing and CLI-level handling of expected errors."""

import argparse
import sys
from pathlib import Path

from .analysis import make_summary
from .errors import DataError
from .loader import iter_records, load_records
from .reporting import format_report, write_report


def main(argv: list[str] | None = None) -> int:
    """Run analysis and return 0 on success or 1 on an expected data error."""
    for stream in (sys.stdout, sys.stderr):
        if hasattr(stream, "reconfigure"):
            stream.reconfigure(encoding="utf-8")

    parser = argparse.ArgumentParser(description="KZP Lab 7: Apteka (variant 11)")
    parser.add_argument("input", type=Path, help="input UTF-8 CSV")
    parser.add_argument("output", type=Path, help="output UTF-8 report")
    parser.add_argument("--maximum-days", type=int, default=30, help="expiry threshold")
    parser.add_argument("--stream", action="store_true", help="use bounded-memory analysis")
    parser.add_argument("--scores", action="store_true", help="display selected availability score")
    args = parser.parse_args(argv)

    try:
        if args.input.resolve() == args.output.resolve():
            raise DataError("Вхідний CSV і вихідний звіт повинні бути різними файлами")
        if args.maximum_days < 0:
            raise DataError("Поріг придатності не може бути від'ємним")
        if args.stream:
            summary = make_summary(iter_records(args.input), args.maximum_days)
        else:
            summary = make_summary(load_records(args.input), args.maximum_days)
        report = format_report(summary)
        write_report(args.output, report)
        print(report, end="")
        if args.scores:
            average = summary.average_selected_score
            value = f"{average:.2f}" if average is not None else "немає даних"
            print(f"Середня оцінка доступності відібраних (ЛР №7): {value}")
        print(f"Звіт збережено: {args.output}")
        return 0
    except DataError as error:
        print(f"Помилка: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
