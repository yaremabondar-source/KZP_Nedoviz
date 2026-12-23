package ua.lpnu.kzp;

/**
 * Поліморфні показники ЛР 3: вартість доставлення всіх посилок.
 *
 * <p>Окремий record, щоб не змінювати {@link ParcelSummary} і тести ЛР 2.</p>
 *
 * @param totalCost загальна вартість доставлення, грн (0, якщо посилок немає)
 * @param maxCost   найвища вартість однієї посилки, грн (0, якщо посилок немає)
 * @param maxCostId ідентифікатор найдорожчої посилки (порожній, якщо посилок немає)
 */
public record CostSummary(double totalCost, double maxCost, String maxCostId) {
}
