package ua.lpnu.kzp;

import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Запити варіанта 15 до колекції посилок, реалізовані через Stream API (ЛР 4).
 *
 * <p>Кожен запит – окремий метод з одним зрозумілим результатом. Методи не змінюють
 * вхідну колекцію, не форматують текст для консолі й не містять ручних циклів чи
 * перевірок конкретного підтипу: посилки обробляються через спільний тип {@link Parcel}.</p>
 */
public final class ParcelQueries {
    /**
     * Складений компаратор для top-N: основний критерій – вага за спаданням,
     * другий – ідентифікатор за зростанням (для посилок з однаковою вагою).
     *
     * <p>{@code reversed()} застосовано лише до основного ключа, до {@code thenComparing},
     * тому другий критерій залишається зростаючим.</p>
     */
    public static final Comparator<Parcel> HEAVIEST_FIRST =
            Comparator.comparingDouble(Parcel::getWeightKg).reversed()
                    .thenComparing(Parcel::getId);

    /* Забороняє створення екземплярів службового класу. */
    private ParcelQueries() {
    }

    /**
     * Запит 1 (filter): посилки, які зараз у дорозі.
     *
     * @param parcels вхідні посилки
     * @return нова незмінна колекція посилок зі станом {@link ParcelStatus#IN_TRANSIT} у порядку входу
     */
    public static List<Parcel> inTransit(List<? extends Parcel> parcels) {
        return withStatus(parcels, ParcelStatus.IN_TRANSIT);
    }

    /**
     * Відбір за довільним станом; на ньому побудовано {@link #inTransit(List)}.
     *
     * @param parcels вхідні посилки
     * @param status  потрібний стан
     * @return посилки з цим станом у порядку входу
     */
    public static List<Parcel> withStatus(List<? extends Parcel> parcels, ParcelStatus status) {
        Objects.requireNonNull(status, "status");
        return parcels.stream()
                .filter(parcel -> parcel.getStatus() == status)
                .map(Parcel.class::cast)
                .toList();
    }

    /**
     * Запит 2 (map): міста призначення без повторів в алфавітному порядку.
     *
     * @param parcels вхідні посилки
     * @return відсортований список унікальних міст
     */
    public static List<String> cities(List<? extends Parcel> parcels) {
        return parcels.stream()
                .map(Parcel::getCity)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * Запит 3 (groupingBy): кількість посилок за містом.
     *
     * @param parcels вхідні посилки
     * @return карта «місто → кількість»; {@link TreeMap} дає стабільний алфавітний порядок ключів
     */
    public static Map<String, Long> countByCity(List<? extends Parcel> parcels) {
        return parcels.stream()
                .collect(Collectors.groupingBy(Parcel::getCity, TreeMap::new, Collectors.counting()));
    }

    /**
     * Запит 4 (summarizingDouble): зведена статистика ваги.
     *
     * <p>Для порожнього входу кількість і сума дорівнюють 0, середнє – 0.0, а мінімум і
     * максимум – {@code +Infinity} і {@code -Infinity}; звіт для цього випадку їх не друкує.</p>
     *
     * @param parcels вхідні посилки
     * @return кількість, сума, середнє, мінімум і максимум ваги, кг
     */
    public static DoubleSummaryStatistics weightStatistics(List<? extends Parcel> parcels) {
        return parcels.stream().collect(Collectors.summarizingDouble(Parcel::getWeightKg));
    }

    /**
     * Запит 5 (sorted + limit): перші N найважчих посилок.
     *
     * <p>Порядок операцій важливий: спочатку {@code sorted}, потім {@code limit}. Навпаки
     * було б відсортовано лише перші N посилок файла.</p>
     *
     * @param parcels вхідні посилки
     * @param limit   скільки посилок повернути; 0 дає порожній список, більше за розмір – усі
     * @return до {@code limit} посилок за {@link #HEAVIEST_FIRST}
     * @throws IllegalArgumentException якщо {@code limit} від'ємний
     */
    public static List<Parcel> heaviest(List<? extends Parcel> parcels, int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("N для top-N не може бути від'ємним: " + limit);
        }
        return parcels.stream()
                .map(Parcel.class::cast)
                .sorted(HEAVIEST_FIRST)
                .limit(limit)
                .toList();
    }

    /**
     * Пошук посилки за ідентифікатором.
     *
     * <p>{@link Optional} явно показує, що результату може не бути, і змушує викликача
     * обробити цей випадок замість отримання {@code null}.</p>
     *
     * @param parcels вхідні посилки
     * @param id      шуканий ідентифікатор (пробіли по краях ігноруються)
     * @return перша посилка з таким ідентифікатором або {@link Optional#empty()}
     */
    public static Optional<Parcel> findById(List<? extends Parcel> parcels, String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        String key = id.strip();
        return parcels.stream()
                .filter(parcel -> parcel.getId().equals(key))
                .map(Parcel.class::cast)
                .findFirst();
    }

    /**
     * Завдання із зірочкою: дворівневе групування «місто → стан → кількість».
     *
     * @param parcels вхідні посилки
     * @return {@link TreeMap} міст, у кожному {@link EnumMap} станів у порядку оголошення enum
     */
    public static Map<String, Map<ParcelStatus, Long>> countByCityAndStatus(
            List<? extends Parcel> parcels) {
        return parcels.stream()
                .collect(Collectors.groupingBy(Parcel::getCity, TreeMap::new,
                        Collectors.groupingBy(Parcel::getStatus,
                                () -> new EnumMap<>(ParcelStatus.class),
                                Collectors.counting())));
    }
}
