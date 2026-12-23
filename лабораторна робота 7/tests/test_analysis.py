"""Тести analysis: спільні функції працюють з обома підтипами без перевірки класу."""

from pathlib import Path

import pytest

from kzp_lab07.analysis import (
    average_cost_by_city,
    average_weight,
    by_cost_desc,
    count_by_city,
    longest_delivery,
    make_summary,
    unique_cities,
    with_status,
)
from kzp_lab07.loader import load_parcels
from kzp_lab07.models import CityCost, ExpressParcel, RegularParcel, Summary

PARCELS = load_parcels(Path(__file__).resolve().parent.parent / "data" / "input.csv")


def test_dictionary_model_results_are_preserved() -> None:
    # Ті самі значення, що й у ЛР 6 (словникова модель).
    assert [p.tracking for p in with_status(PARCELS)] == ["RG-001", "RG-003", "RG-005", "RG-006"]
    assert count_by_city(PARCELS)["Київ"] == 2
    assert len(unique_cities(PARCELS)) == 6
    assert average_weight(PARCELS) == pytest.approx(29.5 / 8)
    assert longest_delivery(PARCELS).tracking == "RG-005"


def test_common_function_works_on_both_subtypes() -> None:
    mixed = [
        RegularParcel("RG-1", 2.0, "Київ", "accepted", 3),
        ExpressParcel("EX-1", 2.0, "Київ", "accepted", 1),
    ]
    # (70 + 141) / 2 = 105.5
    assert average_cost_by_city(mixed) == (CityCost("Київ", 2, 105.5),)


def test_average_cost_by_city_on_control_data() -> None:
    costs = {item.city: item for item in average_cost_by_city(PARCELS)}
    assert costs["Київ"].average_cost == pytest.approx((119.4 + 200.5) / 2)
    assert costs["Київ"].count == 2
    assert list(costs) == sorted(costs)


def test_sorting_with_key_function_most_expensive_first() -> None:
    ordered = sorted(PARCELS, key=by_cost_desc)
    assert ordered[0].tracking == "EX-007"
    assert ordered[0].delivery_cost() == pytest.approx(200.5)


def test_make_summary_args_defaults_kwargs() -> None:
    summary = make_summary(PARCELS, "weight", "days", weight="Вага", days="Дні")
    assert isinstance(summary, Summary)
    assert summary.metrics == (("Вага", 29.5), ("Дні", 24.0))
    assert summary.status == "in_transit"
    assert summary.selected == ("RG-001", "RG-003", "RG-005", "RG-006")


def test_summary_is_frozen_and_comparable() -> None:
    first = make_summary(PARCELS, "weight")
    assert first == make_summary(PARCELS, "weight")
    with pytest.raises(AttributeError):
        first.count = 0


def test_empty_input() -> None:
    summary = make_summary([])
    assert summary.count == 0
    assert summary.longest is None
    assert summary.city_costs == ()
    assert average_weight([]) == 0.0


def test_analysis_module_has_no_subtype_checks() -> None:
    source = (
        Path(__file__).resolve().parent.parent / "src" / "kzp_lab07" / "analysis.py"
    ).read_text(encoding="utf-8")
    assert "isinstance" not in source
    assert "ExpressParcel" not in source
    assert "RegularParcel" not in source
