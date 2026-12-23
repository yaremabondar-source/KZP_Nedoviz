"""Предметна модель: базовий клас посилки, два підтипи, протокол і підсумкові dataclass."""

import math
from abc import ABC, abstractmethod
from dataclasses import dataclass
from typing import Protocol, runtime_checkable

#: Допустимі стани посилки.
STATUSES = frozenset({"accepted", "in_transit", "delivered"})
#: Базовий тариф за відправлення, грн.
BASE_FEE = 40.0
#: Тариф за кілограм, грн.
PRICE_PER_KG = 12.0


@runtime_checkable
class Costed(Protocol):
    """Спільний контракт для аналізу: усе, що має місто й уміє порахувати вартість доставлення."""

    @property
    def city(self) -> str:
        """Місто призначення."""
        ...

    def delivery_cost(self) -> float:
        """Вартість доставлення, грн."""
        ...


class Parcel(ABC):
    """Базова посилка зі спільними полями та перевіркою значень у setter-ах.

    Номер і місто задаються один раз і доступні лише для читання. Вага, термін і стан можна
    змінювати, але кожен setter відхиляє неправильне значення ``ValueError``.
    """

    #: Підпис виду доставлення для звіту; перевизначається в підтипах.
    kind_label = "посилка"

    def __init__(self, tracking: str, weight: float, city: str, status: str, days: int) -> None:
        """Створює посилку; усі значення проходять через ті самі перевірки, що й setter-и."""
        self._tracking = self._require_text(tracking, "tracking")
        self._city = self._require_text(city, "city")
        self.weight = weight
        self.days = days
        self.status = status

    @staticmethod
    def _require_text(value: str, field: str) -> str:
        """Повертає непорожній текст без пробілів по краях."""
        if not isinstance(value, str) or not value.strip():
            raise ValueError(f"поле {field} не може бути порожнім")
        return value.strip()

    @property
    def tracking(self) -> str:
        """Номер посилки (лише читання)."""
        return self._tracking

    @property
    def city(self) -> str:
        """Місто призначення (лише читання)."""
        return self._city

    @property
    def weight(self) -> float:
        """Вага, кг."""
        return self._weight

    @weight.setter
    def weight(self, value: float) -> None:
        # Setter записує у внутрішнє поле _weight: присвоєння self.weight тут викликало б
        # цей самий setter знову й призвело б до нескінченної рекурсії.
        number = float(value)
        if not math.isfinite(number) or number <= 0:
            raise ValueError(
                f"поле weight має бути скінченним числом більшим за нуль, отримано {value!r}"
            )
        self._weight = number

    @property
    def days(self) -> int:
        """Термін доставлення, днів."""
        return self._days

    @days.setter
    def days(self, value: int) -> None:
        if isinstance(value, bool) or not isinstance(value, int):
            raise ValueError(f"поле days має бути цілим числом, отримано {value!r}")
        if value < 0:
            raise ValueError("поле days не може бути від'ємним")
        self._days = value

    @property
    def status(self) -> str:
        """Стан: ``accepted``, ``in_transit`` або ``delivered``."""
        return self._status

    @status.setter
    def status(self, value: str) -> None:
        normalized = str(value).strip().lower()
        if normalized not in STATUSES:
            allowed = ", ".join(sorted(STATUSES))
            raise ValueError(f"поле status має бути одним із {allowed}, отримано {value!r}")
        self._status = normalized

    def base_cost(self) -> float:
        """Спільна частина тарифу: ``40 + 12 × вага``."""
        return BASE_FEE + PRICE_PER_KG * self._weight

    @abstractmethod
    def delivery_cost(self) -> float:
        """Вартість доставлення; формулу визначає підтип."""

    def __eq__(self, other: object) -> bool:
        """Посилки рівні, якщо мають однаковий підтип і номер.

        Для об'єкта іншого типу повертається ``NotImplemented``, щоб Python спробував
        порівняння з іншого боку, а не одразу вирішив ``False``.
        """
        if not isinstance(other, Parcel):
            return NotImplemented
        return type(self) is type(other) and self._tracking == other._tracking

    def __hash__(self) -> int:
        """Хеш узгоджено з ``__eq__``: від підтипу й номера, які не змінюються."""
        return hash((type(self).__name__, self._tracking))

    def __str__(self) -> str:
        """Подання для людини."""
        return (
            f"{self._tracking}: {self._city}, {self._weight:.2f} кг, "
            f"{self._days} дн., {self.kind_label}"
        )

    def __repr__(self) -> str:
        """Подання для налагодження, з якого видно клас і всі значення."""
        return (
            f"{type(self).__name__}(tracking={self._tracking!r}, weight={self._weight!r}, "
            f"city={self._city!r}, status={self._status!r}, days={self._days!r})"
        )


class RegularParcel(Parcel):
    """Звичайна посилка: базовий тариф і невелика доплата за кожен день у дорозі."""

    kind_label = "звичайна"
    #: Доплата за день доставлення, грн.
    PER_DAY = 2.0

    def delivery_cost(self) -> float:
        """``40 + 12 × вага + 2 × дні``."""
        return self.base_cost() + self.PER_DAY * self.days


class ExpressParcel(Parcel):
    """Експрес-посилка: тариф ×1.5, надбавка 25 грн і доплата за швидкість."""

    kind_label = "експрес"
    #: Множник до базового тарифу.
    MULTIPLIER = 1.5
    #: Фіксована надбавка, грн.
    PRIORITY_FEE = 25.0
    #: Доплата за кожен день, на який доставка швидша за 3 дні, грн.
    SPEED_FEE = 10.0
    #: Нормативний термін, з якого рахується доплата за швидкість, днів.
    NORMAL_DAYS = 3

    def delivery_cost(self) -> float:
        """``(40 + 12 × вага) × 1.5 + 25 + 10 × max(0, 3 − дні)``."""
        speed_days = max(0, self.NORMAL_DAYS - self.days)
        return self.base_cost() * self.MULTIPLIER + self.PRIORITY_FEE + self.SPEED_FEE * speed_days


@dataclass(frozen=True)
class CityCost:
    """Незмінний підсумок по місту: кількість посилок і середня вартість доставлення."""

    city: str
    count: int
    average_cost: float


@dataclass(frozen=True)
class Summary:
    """Незмінний підсумок звіту. Колекції зберігаються як кортежі та frozenset."""

    count: int
    status: str
    selected: tuple[str, ...]
    by_city: tuple[tuple[str, int], ...]
    cities: frozenset[str]
    average_weight: float
    longest: Parcel | None
    metrics: tuple[tuple[str, float], ...]
    city_costs: tuple[CityCost, ...]
