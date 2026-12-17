package src;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Тести ієрархії препаратів лабораторної роботи №3:
 * базовий тип, підтипи, enum, поліморфізм і рівність.
 */
class MedicineHierarchyTest {

    private static final double DELTA = 1e-9;

    /* Базовий тип відхиляє порожню форму для будь-якого підтипу. */
    @Test
    void baseTypeRejectsBlankForm() {
        assertThrows(IllegalArgumentException.class,
            () -> new PrescriptionMedicine("Ліки", " ", 50, 30));
        assertThrows(IllegalArgumentException.class,
            () -> new FreeMedicine("Ліки", "", 50, 30));
    }

    /* Базовий тип відхиляє нескінченну ціну. */
    @Test
    void baseTypeRejectsInfinitePrice() {
        assertThrows(IllegalArgumentException.class,
            () -> new FreeMedicine("Ліки", "Таблетки",
                Double.POSITIVE_INFINITY, 30));
    }

    /* Рецептурний підтип приймає коректні поля. */
    @Test
    void prescriptionMedicineAcceptsValidFields() {
        Medicine medicine =
            new PrescriptionMedicine("Амоксицилін", "Капсули", 120.0, 90);

        assertEquals("Амоксицилін", medicine.getName());
        assertEquals(MedicineKind.PRESCRIPTION, medicine.getKind());
        assertTrue(medicine.isPrescription());
    }

    /* Безрецептурний підтип приймає коректні поля. */
    @Test
    void freeMedicineAcceptsValidFields() {
        Medicine medicine =
            new FreeMedicine("Парацетамол", "Таблетки", 45.5, 300);

        assertEquals(MedicineKind.FREE, medicine.getKind());
        assertFalse(medicine.isPrescription());
    }

    /* Кожен підтип відхиляє від'ємний термін придатності. */
    @Test
    void subtypesRejectNegativeExpiry() {
        assertThrows(IllegalArgumentException.class,
            () -> new PrescriptionMedicine("Ліки", "Таблетки", 50, -1));
        assertThrows(IllegalArgumentException.class,
            () -> new FreeMedicine("Ліки", "Таблетки", 50, -1));
    }

    /* fromCsv створює підтип відповідно до ознаки рецептурності. */
    @Test
    void fromCsvCreatesMatchingSubtype() {
        assertInstanceOf(PrescriptionMedicine.class,
            Medicine.fromCsv("Азитроміцин;Таблетки;150.00;30;true"));
        assertInstanceOf(FreeMedicine.class,
            Medicine.fromCsv("Но-шпа;Таблетки;95.00;400;false"));
    }

    /* enum містить підписи для звіту та ознаку рецепта. */
    @Test
    void medicineKindHasLabelsAndPrescriptionFlag() {
        assertEquals("рецептурний", MedicineKind.PRESCRIPTION.label());
        assertEquals("безрецептурний", MedicineKind.FREE.label());
        assertTrue(MedicineKind.PRESCRIPTION.isPrescriptionRequired());
        assertFalse(MedicineKind.FREE.isPrescriptionRequired());
        assertEquals(2, MedicineKind.values().length);
    }

    /* Підтипи з однаковими полями дають різну оцінку доступності. */
    @Test
    void subtypesCalculateAvailabilityDifferently() {
        Medicine prescription =
            new PrescriptionMedicine("Ліки", "Таблетки", 100.0, 30);
        Medicine free = new FreeMedicine("Ліки", "Таблетки", 100.0, 30);

        assertEquals(25.0, prescription.availabilityScore(), DELTA);
        assertEquals(80.0, free.availabilityScore(), DELTA);
        assertNotEquals(prescription.availabilityScore(),
            free.availabilityScore());
    }

    /* Граничні випадки: нульова ціна і дуже висока ціна. */
    @Test
    void availabilityScoreBoundaries() {
        assertEquals(100.0,
            new FreeMedicine("Ліки", "Таблетки", 0, 0).availabilityScore(),
            DELTA);
        assertEquals(50.0,
            new PrescriptionMedicine("Ліки", "Таблетки", 0, 0)
                .availabilityScore(), DELTA);
        assertEquals(0.0,
            new FreeMedicine("Ліки", "Таблетки", 1000, 30)
                .availabilityScore(), DELTA);
        assertEquals(0.0,
            new PrescriptionMedicine("Ліки", "Таблетки", 1000, 30)
                .availabilityScore(), DELTA);
    }

    /* Поліморфна колекція обробляється через спільний тип. */
    @Test
    void polymorphicCollectionSumsScores() {
        List<Medicine> medicines = List.of(
            new FreeMedicine("Парацетамол", "Таблетки", 45.5, 300),
            new PrescriptionMedicine("Азитроміцин", "Таблетки", 150.0, 30));

        double total = 0;
        for (Medicine medicine : medicines) {
            total += medicine.availabilityScore();
        }

        assertEquals(90.9 + 12.5, total, DELTA);
    }

    /* Рівні об'єкти мають однаковий хеш-код. */
    @Test
    void equalObjectsHaveSameHashCode() {
        Medicine first = new FreeMedicine("Ліки", "Таблетки", 50, 30);
        Medicine second = new FreeMedicine("Ліки", "Таблетки", 70, 10);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    /* HashSet не дублює логічно рівні об'єкти. */
    @Test
    void hashSetKeepsOneEqualMedicine() {
        Set<Medicine> medicines = new HashSet<>();
        medicines.add(new FreeMedicine("Ліки", "Таблетки", 50, 30));
        medicines.add(new FreeMedicine("Ліки", "Таблетки", 50, 30));

        assertEquals(1, medicines.size());
    }

    /* HashMap знаходить значення за логічно рівним ключем. */
    @Test
    void hashMapFindsValueByEqualKey() {
        Map<Medicine, Integer> stock = new HashMap<>();
        stock.put(new PrescriptionMedicine("Ліки", "Капсули", 50, 30), 7);

        assertEquals(Integer.valueOf(7), stock.get(
            new PrescriptionMedicine("Ліки", "Капсули", 50, 30)));
    }

    /* Різні підтипи з однаковою назвою та формою не рівні. */
    @Test
    void differentSubtypesAreNotEqual() {
        Medicine prescription =
            new PrescriptionMedicine("Ліки", "Таблетки", 50, 30);
        Medicine free = new FreeMedicine("Ліки", "Таблетки", 50, 30);

        assertNotEquals(prescription, free);
        assertEquals(2, new HashSet<>(List.of(prescription, free)).size());
    }

    /* Різна форма випуску робить препарати нерівними. */
    @Test
    void differentFormsAreNotEqual() {
        assertNotEquals(new FreeMedicine("Ліки", "Таблетки", 50, 30),
            new FreeMedicine("Ліки", "Капсули", 50, 30));
    }
}
