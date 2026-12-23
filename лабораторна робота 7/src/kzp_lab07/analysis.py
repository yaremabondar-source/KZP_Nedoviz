"""Аналіз посилок через спільний протокол без перевірок конкретного підтипу."""

from collections.abc import Iterable, Sequence

from .models import CityCost, Costed, Parcel, Summary

#: Стан, за яким відбираються посилки в дорозі.
IN_TRANSIT = "in_transit"


def with_status(parcels: Iterable[Parcel], status: str = IN_TRANSIT) -> list[Parcel]:
    """Повертає посилки із заданим станом у порядку входу."""
    return [parcel for parcel in parcels if parcel.status == status]


def count_by_city(parcels: Iterable[Parcel]) -> dict[str, int]:
    """Рахує посилки за містом; ключі – за алфавітом."""
    counts: dict[str, int] = {}
    for parcel in parcels:
        counts[parcel.city] = counts.get(parcel.city, 0) + 1
    return {city: counts[city] for city in sorted(counts)}


def unique_cities(parcels: Iterable[Parcel]) -> set[str]:
    """Повертає множину міст без повторів."""
    return {parcel.city for parcel in parcels}


def average_weight(parcels: Sequence[Parcel]) -> float:
    """Середня вага; 0.0 для порожнього набору."""
    if not parcels:
        return 0.0
    return sum(parcel.weight for parcel in parcels) / len(parcels)


def longest_delivery(parcels: Iterable[Parcel]) -> Parcel | None:
    """Посилка з найбільшим терміном; при рівності – перша з файла."""
    longest: Parcel | None = None
    for parcel in parcels:
        if longest is None or parcel.days > longest.days:
            longest = parcel
    return longest


def by_cost_desc(item: Costed) -> float:
    """Ключ сортування «найдорожчі першими» для ``sorted(..., key=by_cost_desc)``."""
    return -item.delivery_cost()


def average_cost_by_city(items: Iterable[Costed]) -> tuple[CityCost, ...]:
    """Середня вартість доставлення за містом.

    Функція бачить лише протокол :class:`Costed`: властивість ``city`` і метод
    ``delivery_cost()``. Формулу для кожного об'єкта обирає його власний клас.
    """
    totals: dict[str, list[float]] = {}
    for item in items:
        totals.setdefault(item.city, []).append(item.delivery_cost())
    return tuple(
        CityCost(city=city, count=len(costs), average_cost=sum(costs) / len(costs))
        for city, costs in sorted(totals.items())
    )


def make_summary(
    parcels: list[Parcel],
    *metrics: str,
    status: str = IN_TRANSIT,
    **labels: str,
) -> Summary:
    """Формує незмінний підсумок звіту.

    Args:
        parcels: усі коректні посилки.
        *metrics: назви числових властивостей, суму яких додати (``"weight"``, ``"days"``).
        status: стан для відбору (типово ``"in_transit"``).
        **labels: підписи метрик, наприклад ``weight="Загальна вага, кг"``.
    """
    return Summary(
        count=len(parcels),
        status=status,
        selected=tuple(parcel.tracking for parcel in with_status(parcels, status)),
        by_city=tuple(count_by_city(parcels).items()),
        cities=frozenset(unique_cities(parcels)),
        average_weight=average_weight(parcels),
        longest=longest_delivery(parcels),
        metrics=tuple(
            (labels.get(metric, metric), float(sum(getattr(parcel, metric) for parcel in parcels)))
            for metric in metrics
        ),
        city_costs=average_cost_by_city(parcels),
    )
