"""Тести аналізу записів."""

from pathlib import Path

from kzp_lab06.analysis import (
    average_weight,
    count_by_city,
    longest_delivery,
    make_summary,
    unique_cities,
    with_status,
)
from kzp_lab06.loader import load_records

RECORDS = load_records(Path(__file__).resolve().parent.parent / "data" / "input.csv")


def test_filter_keeps_in_transit_in_input_order() -> None:
    assert [r["tracking"] for r in with_status(RECORDS)] == ["RG-001", "RG-003", "RG-005", "RG-006"]


def test_filter_can_give_empty_result() -> None:
    delivered = with_status(RECORDS, "delivered")
    assert with_status(delivered) == []


def test_count_by_city_groups_duplicates_in_stable_order() -> None:
    counts = count_by_city(RECORDS)
    assert counts == {
        "Івано-Франківськ": 1,
        "Київ": 2,
        "Київ, Оболонь": 1,
        "Львів": 2,
        "Одеса": 1,
        "Тернопіль": 1,
    }
    assert list(counts) == sorted(counts)


def test_unique_cities_removes_duplicates() -> None:
    cities = unique_cities(RECORDS)
    assert isinstance(cities, set)
    assert len(cities) == 6
    assert "Київ, Оболонь" in cities


def test_average_weight_and_empty_input() -> None:
    assert round(average_weight(RECORDS), 4) == round(29.5 / 8, 4)
    assert average_weight([]) == 0.0


def test_longest_delivery_and_tie_keeps_first() -> None:
    assert longest_delivery(RECORDS)["tracking"] == "RG-005"
    tie = [{"tracking": "A", "days": 4}, {"tracking": "B", "days": 4}]
    assert longest_delivery(tie)["tracking"] == "A"
    assert longest_delivery([]) is None


def test_make_summary_accepts_args_defaults_and_kwargs() -> None:
    summary = make_summary(RECORDS, "weight", "days", weight="Вага", days="Дні")
    assert summary["count"] == 8
    assert summary["status"] == "in_transit"
    assert len(summary["selected"]) == 4
    assert summary["metrics"] == {"Вага": 29.5, "Дні": 24.0}


def test_make_summary_without_labels_uses_field_names_and_custom_status() -> None:
    summary = make_summary(RECORDS, "weight", status="delivered")
    assert [r["tracking"] for r in summary["selected"]] == ["EX-002", "EX-007"]
    assert summary["metrics"] == {"weight": 29.5}


def test_make_summary_of_empty_input() -> None:
    summary = make_summary([])
    assert summary["count"] == 0
    assert summary["by_city"] == {}
    assert summary["cities"] == set()
    assert summary["longest"] is None
    assert summary["metrics"] == {}
