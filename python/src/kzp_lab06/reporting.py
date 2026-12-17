"""Stable report formatting and explicit UTF-8 file output."""

from pathlib import Path

from .errors import DataError
from .models import Summary


def format_report(summary: Summary) -> str:
    """Return the deterministic text report with sorted forms and LF."""
    forms = ", ".join(sorted(summary["forms"])) or "немає даних"
    nearest = summary["nearest_expiry"]
    average = summary["average_price"]
    nearest_text = f"{nearest} дн." if nearest is not None else "немає даних"
    average_text = f"{average:.2f} грн" if average is not None else "немає даних"
    lines = [
        "=== АПТЕКА: ОБРОБКА ДАНИХ PYTHON (ЛР №6) ===",
        f"Кількість записів: {summary['count']}",
        f"Придатність до {summary['maximum_days']} днів включно: {summary['expiring_count']}",
        f"Унікальні форми: {forms}",
        "Кількість за формою:",
    ]
    counts = summary["counts_by_form"]
    lines.extend(f"  {form}: {counts[form]}" for form in sorted(counts))
    if not counts:
        lines.append("  немає даних")
    lines.extend(
        [
            f"Найближчий термін: {nearest_text}",
            f"Середня ціна: {average_text}",
            f"Сума цін відібраних: {summary['selected_price_total']:.2f} грн",
        ]
    )
    return "\n".join(lines) + "\n"


def write_report(path: Path, text: str) -> None:
    """Write UTF-8 LF text, creating the output directory if necessary."""
    try:
        path.parent.mkdir(parents=True, exist_ok=True)
        with path.open("w", encoding="utf-8", newline="\n") as target:
            target.write(text)
    except (OSError, UnicodeError) as error:
        raise DataError(f"Не вдалося записати звіт {path}: {error}") from error
