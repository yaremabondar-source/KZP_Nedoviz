"""Форматування підсумку в детермінований текст і запис звіту у файл."""

from pathlib import Path

#: Підписи станів для звіту.
STATUS_LABELS = {"accepted": "прийнято", "in_transit": "у дорозі", "delivered": "доставлено"}


def format_report(summary: dict[str, object], source: str = "data/input.csv") -> str:
    """Форматує підсумок у текстовий звіт: стабільний порядок рядків, два знаки після крапки."""
    count = int(summary["count"])
    lines = [
        "Звіт: доставлення посилок (варіант 15)",
        f"Вхідний файл: {source}",
        "",
        f"Коректних записів: {count}",
    ]
    if count == 0:
        lines.append("Немає жодного запису, показники не обчислено.")
        return "\n".join(lines) + "\n"

    selected = summary["selected"]
    status = str(summary["status"])
    ids = ", ".join(str(record["tracking"]) for record in selected) or "—"
    lines.append(f"Посилки «{STATUS_LABELS.get(status, status)}»: {len(selected)} – {ids}")
    lines.append("Кількість за містом:")
    for city, amount in summary["by_city"].items():
        lines.append(f"  {city}: {amount}")
    cities = sorted(summary["cities"])
    # Крапка з комою: назва міста сама може містити кому («Київ, Оболонь»).
    lines.append(f"Унікальних міст: {len(cities)} – {'; '.join(cities)}")
    lines.append(f"Середня вага: {float(summary['average_weight']):.2f} кг")
    longest = summary["longest"]
    lines.append(
        f"Найдовша доставка: {longest['tracking']} – {longest['days']} дн. ({longest['city']})"
    )
    for label, value in summary["metrics"].items():
        lines.append(f"{label}: {value:.2f}")
    return "\n".join(lines) + "\n"


def write_report(path: Path, text: str) -> None:
    """Створює каталог за потреби й записує звіт у UTF-8 з роздільником рядків LF."""
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="\n") as target:
        target.write(text)
