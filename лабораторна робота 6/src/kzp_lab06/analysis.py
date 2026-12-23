"""Аналіз записів: відбір, агрегування, унікальні значення та підсумок."""

from collections.abc import Iterable

from .loader import Record

#: Стан, за яким відбираються посилки в дорозі.
IN_TRANSIT = "in_transit"


def with_status(records: Iterable[Record], status: str = IN_TRANSIT) -> list[Record]:
    """Повертає записи із заданим станом (за замовчуванням – «у дорозі») у порядку входу."""
    return [record for record in records if record["status"] == status]


def count_by_city(records: Iterable[Record]) -> dict[str, int]:
    """Рахує посилки за містом; ключі впорядковано за алфавітом."""
    counts: dict[str, int] = {}
    for record in records:
        city = str(record["city"])
        counts[city] = counts.get(city, 0) + 1
    return {city: counts[city] for city in sorted(counts)}


def unique_cities(records: Iterable[Record]) -> set[str]:
    """Повертає множину міст призначення без повторів."""
    return {str(record["city"]) for record in records}


def average_weight(records: list[Record]) -> float:
    """Обчислює середню вагу; для порожнього списку повертає 0.0."""
    if not records:
        return 0.0
    return sum(float(record["weight"]) for record in records) / len(records)


def longest_delivery(records: list[Record]) -> Record | None:
    """Повертає посилку з найбільшим терміном; при рівності – першу з файла."""
    longest: Record | None = None
    for record in records:
        if longest is None or int(record["days"]) > int(longest["days"]):
            longest = record
    return longest


def make_summary(
    records: list[Record],
    *metrics: str,
    status: str = IN_TRANSIT,
    **labels: str,
) -> dict[str, object]:
    """Формує підсумок звіту та довільні суми числових полів.

    Args:
        records: усі коректні записи.
        *metrics: назви числових полів, суму яких треба додати до підсумку (наприклад ``"weight"``).
        status: стан для відбору (типове значення – ``"in_transit"``).
        **labels: підписи метрик у звіті, наприклад ``weight="Загальна вага, кг"``.

    Returns:
        Словник із кількістю записів, відібраними записами, агрегатом за містом, множиною міст,
        середньою вагою, найдовшою доставкою та сумами метрик за підписами.
    """
    selected = with_status(records, status)
    summary: dict[str, object] = {
        "count": len(records),
        "status": status,
        "selected": selected,
        "by_city": count_by_city(records),
        "cities": unique_cities(records),
        "average_weight": average_weight(records),
        "longest": longest_delivery(records),
        "metrics": {
            labels.get(metric, metric): sum(float(record[metric]) for record in records)
            for metric in metrics
        },
    }
    return summary
