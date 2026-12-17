"""Stable report formatting and explicit UTF-8 file output."""

from pathlib import Path
from types import TracebackType
from typing import TextIO

from .errors import DataError
from .models import ReportSummary


def format_report(summary: ReportSummary) -> str:
    """Preserve the exact Lab 6 report, including the historical header."""
    forms = ", ".join(sorted(summary.forms)) or "немає даних"
    nearest = summary.nearest_expiry
    average = summary.average_price
    nearest_text = f"{nearest} дн." if nearest is not None else "немає даних"
    average_text = f"{average:.2f} грн" if average is not None else "немає даних"
    lines = [
        "=== АПТЕКА: ОБРОБКА ДАНИХ PYTHON (ЛР №6) ===",
        f"Кількість записів: {summary.count}",
        f"Придатність до {summary.maximum_days} днів включно: {summary.expiring_count}",
        f"Унікальні форми: {forms}",
        "Кількість за формою:",
    ]
    counts = dict(summary.counts_by_form)
    lines.extend(f"  {form}: {counts[form]}" for form in sorted(counts))
    if not counts:
        lines.append("  немає даних")
    lines.extend(
        [
            f"Найближчий термін: {nearest_text}",
            f"Середня ціна: {average_text}",
            f"Сума цін відібраних: {summary.selected_price_total:.2f} грн",
        ]
    )
    return "\n".join(lines) + "\n"


class ReportFile:
    """Custom context manager for writing a UTF-8 LF report."""

    def __init__(self, path: Path) -> None:
        self.path = path
        self.handle: TextIO | None = None

    def __enter__(self) -> TextIO:
        self.path.parent.mkdir(parents=True, exist_ok=True)
        self.handle = self.path.open("w", encoding="utf-8", newline="\n")
        return self.handle

    def __exit__(
        self,
        exc_type: type[BaseException] | None,
        exc: BaseException | None,
        traceback: TracebackType | None,
    ) -> bool:
        if self.handle is not None:
            self.handle.close()
        return False


def write_report(path: Path, text: str) -> None:
    """Write UTF-8 LF text, creating the output directory if necessary."""
    try:
        with ReportFile(path) as target:
            target.write(text)
    except (OSError, UnicodeError) as error:
        raise DataError(f"Не вдалося записати звіт {path}: {error}") from error
