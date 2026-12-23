"""Командний рядок: ``python -m kzp_lab06.cli <вхідний.csv> <звіт.txt>``."""

import argparse
import sys
from pathlib import Path

from .analysis import make_summary
from .errors import DataError
from .loader import load_records
from .reporting import format_report, write_report

#: Код успішного завершення.
EXIT_OK = 0
#: Код завершення для очікуваної помилки даних.
EXIT_DATA_ERROR = 2


def _print_data_error(error: DataError) -> None:
    """Виводить помилку даних і її першопричину в стандартний потік помилок."""
    try:
        sys.stderr.reconfigure(encoding="utf-8")
    except (AttributeError, ValueError):
        pass
    cause = f" (причина: {error.__cause__})" if error.__cause__ else ""
    print(f"Помилка даних: {error}{cause}", file=sys.stderr)


def main(argv: list[str] | None = None) -> int:
    """Читає CSV, будує підсумок, записує звіт і повертає код завершення."""
    parser = argparse.ArgumentParser(description="Звіт про доставлення посилок (варіант 15)")
    parser.add_argument("input_csv", type=Path, help="вхідний CSV-файл")
    parser.add_argument("output_report", type=Path, help="файл текстового звіту")
    args = parser.parse_args(argv)
    try:
        records = load_records(args.input_csv)
        summary = make_summary(records, "weight", weight="Загальна вага, кг")
        text = format_report(summary, source=args.input_csv.as_posix())
        write_report(args.output_report, text)
    except DataError as error:
        _print_data_error(error)
        return EXIT_DATA_ERROR
    except OSError as error:
        print(f"Не вдалося записати звіт: {error}", file=sys.stderr)
        return EXIT_DATA_ERROR
    try:
        sys.stdout.reconfigure(encoding="utf-8")
    except (AttributeError, ValueError):
        pass
    print(text, end="")
    return EXIT_OK


if __name__ == "__main__":
    raise SystemExit(main())
