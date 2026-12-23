"""Форматування підсумку в детермінований текст і безпечний запис звіту."""

import os
from pathlib import Path
from types import TracebackType
from typing import TextIO

from .models import Summary

#: Підписи станів для звіту.
STATUS_LABELS = {"accepted": "прийнято", "in_transit": "у дорозі", "delivered": "доставлено"}


def format_report(summary: Summary, source: str = "data/input.csv") -> str:
    """Форматує звіт: перша частина збігається зі звітом ЛР 6, далі – розділ ЛР 7."""
    lines = [
        "Звіт: доставлення посилок (варіант 15)",
        f"Вхідний файл: {source}",
        "",
        f"Коректних записів: {summary.count}",
    ]
    if summary.count == 0:
        lines.append("Немає жодного запису, показники не обчислено.")
        return "\n".join(lines) + "\n"

    label = STATUS_LABELS.get(summary.status, summary.status)
    ids = ", ".join(summary.selected) or "—"
    lines.append(f"Посилки «{label}»: {len(summary.selected)} – {ids}")
    lines.append("Кількість за містом:")
    lines.extend(f"  {city}: {amount}" for city, amount in summary.by_city)
    cities = sorted(summary.cities)
    # Крапка з комою: назва міста сама може містити кому («Київ, Оболонь»).
    lines.append(f"Унікальних міст: {len(cities)} – {'; '.join(cities)}")
    lines.append(f"Середня вага: {summary.average_weight:.2f} кг")
    longest = summary.longest
    if longest is not None:
        lines.append(f"Найдовша доставка: {longest.tracking} – {longest.days} дн. ({longest.city})")
    lines.extend(f"{name}: {value:.2f}" for name, value in summary.metrics)

    lines.append("Середня вартість доставлення за містом (ЛР 7):")
    lines.extend(
        f"  {item.city}: {item.average_cost:.2f} грн ({item.count} шт.)"
        for item in summary.city_costs
    )
    return "\n".join(lines) + "\n"


class SafeReportWriter:
    """Контекстний менеджер (завдання із зірочкою): пише звіт у тимчасовий файл.

    Лише після успішного виходу з блоку ``with`` тимчасовий файл замінює цільовий
    (``os.replace``). Якщо в блоці стався виняток, файл закривається й видаляється, а
    попередній звіт залишається неушкодженим. Виняток не поглинається.
    """

    def __init__(self, path: Path) -> None:
        """Запам'ятовує цільовий шлях."""
        self.path = path
        self.temporary = path.with_name(path.name + ".tmp")
        self.stream: TextIO | None = None

    def __enter__(self) -> TextIO:
        """Створює каталог і відкриває тимчасовий файл у UTF-8 з роздільником LF."""
        self.path.parent.mkdir(parents=True, exist_ok=True)
        self.stream = self.temporary.open("w", encoding="utf-8", newline="\n")
        return self.stream

    def __exit__(
        self,
        exc_type: type[BaseException] | None,
        exc: BaseException | None,
        traceback: TracebackType | None,
    ) -> bool:
        """Закриває файл; при успіху підміняє ним цільовий, при помилці – видаляє."""
        if self.stream is not None:
            self.stream.close()
        if exc_type is None:
            os.replace(self.temporary, self.path)
        else:
            self.temporary.unlink(missing_ok=True)
        return False


def write_report(path: Path, text: str) -> None:
    """Записує звіт через :class:`SafeReportWriter` (with, Path, UTF-8, LF)."""
    with SafeReportWriter(path) as target:
        target.write(text)
