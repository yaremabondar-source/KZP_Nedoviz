"""Завантаження CSV і перетворення рядків на об'єкти підтипів :class:`Parcel`."""

import csv
from pathlib import Path

from .errors import DataError
from .models import ExpressParcel, Parcel, RegularParcel

#: Обов'язкові стовпці CSV (формат не змінився з ЛР 6).
FIELDS = ("tracking", "weight", "city", "status", "days")
#: Префікс номера експрес-посилки.
EXPRESS_PREFIX = "EX"


def _value(row: dict[str, str | None], field: str, row_number: int) -> str:
    """Повертає обов'язкове значення рядка або кидає DataError."""
    value = row.get(field)
    if value is None or not value.strip():
        raise DataError(f"Рядок {row_number}: порожнє поле {field}")
    return value.strip()


def create_parcel(row: dict[str, str | None], row_number: int) -> Parcel:
    """Перетворює рядок CSV на посилку потрібного підтипу.

    Єдине місце, де обирається підтип: номер з префіксом ``EX`` – :class:`ExpressParcel`,
    інший – :class:`RegularParcel`. Далі аналіз працює з обома через спільний протокол.
    """
    extra = row.get(None)
    if extra:
        raise DataError(f"Рядок {row_number}: зайві значення {extra!r}")
    values = {field: _value(row, field, row_number) for field in FIELDS}
    try:
        weight = float(values["weight"])
    except ValueError as error:
        raise DataError(
            f"Рядок {row_number}: поле weight має бути числом, отримано {values['weight']!r}"
        ) from error
    try:
        days = int(values["days"])
    except ValueError as error:
        raise DataError(
            f"Рядок {row_number}: поле days має бути цілим числом, отримано {values['days']!r}"
        ) from error
    parcel_type = (
        ExpressParcel if values["tracking"].upper().startswith(EXPRESS_PREFIX) else RegularParcel
    )
    try:
        return parcel_type(values["tracking"], weight, values["city"], values["status"], days)
    except ValueError as error:
        raise DataError(f"Рядок {row_number}: {error}") from error


def load_parcels(path: Path) -> list[Parcel]:
    """Читає CSV і повертає список посилок.

    Raises:
        DataError: якщо файл неможливо прочитати, заголовок хибний, значення некоректне
            або номер посилки повторюється.
    """
    try:
        with path.open("r", encoding="utf-8", newline="") as source:
            reader = csv.DictReader(source)
            if reader.fieldnames is None:
                raise DataError(f"Файл {path} порожній: немає рядка заголовка")
            missing = [field for field in FIELDS if field not in reader.fieldnames]
            if missing:
                raise DataError(f"У заголовку CSV немає стовпців: {', '.join(missing)}")
            parcels = [create_parcel(row, number) for number, row in enumerate(reader, start=2)]
    except OSError as error:
        raise DataError(f"Не вдалося прочитати файл: {path}") from error
    except csv.Error as error:
        raise DataError(f"Пошкоджений CSV у файлі {path}: {error}") from error

    seen: set[str] = set()
    for row_number, parcel in enumerate(parcels, start=2):
        if parcel.tracking in seen:
            raise DataError(f"Рядок {row_number}: дубльований номер посилки {parcel.tracking}")
        seen.add(parcel.tracking)
    return parcels
