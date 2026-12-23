"""Завантаження CSV і перетворення рядків на записи з типізованими полями."""

import csv
from pathlib import Path

from .errors import DataError

#: Обов'язкові стовпці CSV у порядку файла.
FIELDS = ("tracking", "weight", "city", "status", "days")
#: Допустимі стани посилки.
STATUSES = frozenset({"accepted", "in_transit", "delivered"})

Record = dict[str, object]


def _text(row: dict[str, str | None], field: str, row_number: int) -> str:
    """Повертає обов'язкове текстове значення без пробілів по краях."""
    value = row.get(field)
    if value is None or not value.strip():
        raise DataError(f"Рядок {row_number}: порожнє поле {field}")
    return value.strip()


def _positive_float(row: dict[str, str | None], field: str, row_number: int) -> float:
    """Перетворює поле на додатне число з крапкою."""
    text = _text(row, field, row_number)
    try:
        number = float(text)
    except ValueError as error:
        raise DataError(
            f"Рядок {row_number}: поле {field} має бути числом, отримано {text!r}"
        ) from error
    if number != number or number in (float("inf"), float("-inf")):
        raise DataError(f"Рядок {row_number}: поле {field} має бути скінченним числом")
    if number <= 0:
        raise DataError(f"Рядок {row_number}: поле {field} має бути більшим за нуль")
    return number


def _non_negative_int(row: dict[str, str | None], field: str, row_number: int) -> int:
    """Перетворює поле на ціле число, не менше нуля."""
    text = _text(row, field, row_number)
    try:
        number = int(text)
    except ValueError as error:
        raise DataError(
            f"Рядок {row_number}: поле {field} має бути цілим числом, отримано {text!r}"
        ) from error
    if number < 0:
        raise DataError(f"Рядок {row_number}: поле {field} не може бути від'ємним")
    return number


def parse_row(row: dict[str, str | None], row_number: int) -> Record:
    """Перетворює один рядок ``csv.DictReader`` на запис із перевіреними полями.

    Зайві значення в рядку (більше полів, ніж у заголовку) ``DictReader`` складає під ключ
    ``None`` – такий рядок вважається пошкодженим.
    """
    extra = row.get(None)
    if extra:
        raise DataError(f"Рядок {row_number}: зайві значення {extra!r}")
    status = _text(row, "status", row_number).lower()
    if status not in STATUSES:
        allowed = ", ".join(sorted(STATUSES))
        raise DataError(
            f"Рядок {row_number}: поле status має бути одним із {allowed}, отримано {status!r}"
        )
    return {
        "tracking": _text(row, "tracking", row_number),
        "weight": _positive_float(row, "weight", row_number),
        "city": _text(row, "city", row_number),
        "status": status,
        "days": _non_negative_int(row, "days", row_number),
    }


def load_records(path: Path) -> list[Record]:
    """Читає CSV-файл, перевіряє заголовок і повертає список записів.

    Порожній файл без заголовка – помилка; файл лише із заголовком дає порожній список.
    Дубльований номер посилки також вважається помилкою даних.

    Raises:
        DataError: якщо файл неможливо прочитати, заголовок хибний або значення некоректне.
    """
    try:
        with path.open("r", encoding="utf-8", newline="") as source:
            reader = csv.DictReader(source)
            if reader.fieldnames is None:
                raise DataError(f"Файл {path} порожній: немає рядка заголовка")
            missing = [field for field in FIELDS if field not in reader.fieldnames]
            if missing:
                raise DataError(f"У заголовку CSV немає стовпців: {', '.join(missing)}")
            records = [parse_row(row, row_number) for row_number, row in enumerate(reader, start=2)]
    except OSError as error:
        raise DataError(f"Не вдалося прочитати файл: {path}") from error
    except csv.Error as error:
        raise DataError(f"Пошкоджений CSV у файлі {path}: {error}") from error

    seen: set[str] = set()
    for row_number, record in enumerate(records, start=2):
        tracking = str(record["tracking"])
        if tracking in seen:
            raise DataError(f"Рядок {row_number}: дубльований номер посилки {tracking}")
        seen.add(tracking)
    return records
