package com.edu.parking_api.reservations.domain.pricing;

import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.parkings.domain.model.NightPackage;
import com.edu.parking_api.reservations.domain.model.ReservationType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class PricingPolicyTest {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    // Por hora 2.00; paquete nocturno 5.00 de 20:00 a 08:00.
    private static final NightPackage NIGHT = new NightPackage(new BigDecimal("5.00"), LocalTime.of(20, 0), LocalTime.of(8, 0));

    // ---- Por hora, sin paquete nocturno ----

    @Test
    void anyPartOfAnHourIsBilledAsAWholeHour() {
        PricingTerms terms = hourly("4.50", null, LIMA);

        assertEquals(money("4.50"), PricingPolicy.total(terms, lima("2026-06-01T10:00"), lima("2026-06-01T10:01")));
        assertEquals(money("4.50"), PricingPolicy.total(terms, lima("2026-06-01T10:00"), lima("2026-06-01T11:00")));
        assertEquals(money("9.00"), PricingPolicy.total(terms, lima("2026-06-01T10:00"), lima("2026-06-01T11:01")));
        assertEquals(money("13.50"), PricingPolicy.total(terms, lima("2026-06-01T10:00"), lima("2026-06-01T12:30")));
    }

    @Test
    void staysLongerThan24HoursBillEveryHour() {
        PricingTerms terms = hourly("2.00", null, LIMA);

        assertEquals(money("100.00"), PricingPolicy.total(terms, lima("2026-06-01T10:00"), lima("2026-06-03T12:00")));
        assertEquals(money("98.00"), PricingPolicy.total(terms, lima("2026-06-01T10:00"), lima("2026-06-03T11:00")));
    }

    @Test
    void theTotalHasTwoDecimals() {
        PricingTerms terms = hourly("3", null, LIMA);

        BigDecimal total = PricingPolicy.total(terms, lima("2026-06-01T10:00"), lima("2026-06-01T12:00"));

        assertEquals(2, total.scale());
        assertEquals(money("6.00"), total);
    }

    // ---- Por noche (OVERNIGHT): tarifa nocturna + horas extra fuera de la ventana ----

    @Test
    void hourlyAtNightAlwaysBillsByTheHour() {
        PricingTerms terms = hourly("5.00", NIGHT, LIMA);

        // 20:11 a 22:11 en modalidad HOURLY: 2 horas x 5.00 = 10.00 (no aplica paquete nocturno).
        assertEquals(money("10.00"), PricingPolicy.total(terms, lima("2026-06-01T20:11"), lima("2026-06-01T22:11")));
    }

    @Test
    void aFullNightIsChargedAsThePackage() {
        PricingTerms terms = overnight("2.00", NIGHT, LIMA);

        // Dejo el auto a las 20:00 y lo retiro a las 08:00: 5.00.
        assertEquals(money("5.00"), PricingPolicy.total(terms, lima("2026-06-01T20:00"), lima("2026-06-02T08:00")));
    }

    @Test
    void afterThePackageEndsTheHourlyRateApplies() {
        PricingTerms terms = overnight("2.00", NIGHT, LIMA);

        // Hasta las 10:00: paquete 5.00 más dos horas (08:00 y 09:00) a 2.00.
        assertEquals(money("9.00"), PricingPolicy.total(terms, lima("2026-06-01T20:00"), lima("2026-06-02T10:00")));
    }

    @Test
    void hoursBeforeThePackageStartsAreBilledByTheHour() {
        PricingTerms terms = overnight("2.00", NIGHT, LIMA);

        // 19:00 a 08:00: una hora normal (19:00) más el paquete.
        assertEquals(money("7.00"), PricingPolicy.total(terms, lima("2026-06-01T19:00"), lima("2026-06-02T08:00")));
    }

    @Test
    void anHourThatStartsOutsideTheWindowIsNotPartOfThePackage() {
        PricingTerms terms = hourly("2.00", NIGHT, LIMA);

        // 19:30 a 20:30: un solo bloque de una hora que empieza a las 19:30, fuera de la ventana.
        assertEquals(money("2.00"), PricingPolicy.total(terms, lima("2026-06-01T19:30"), lima("2026-06-01T20:30")));
    }

    @Test
    void overnightChargesTheNightRateForTheWindow() {
        PricingTerms terms = overnight("2.00", NIGHT, LIMA);

        // Cuatro horas nocturnas cruzando la medianoche: se cobra la tarifa nocturna (5.00).
        assertEquals(money("5.00"), PricingPolicy.total(terms, lima("2026-06-01T21:00"), lima("2026-06-02T01:00")));
    }

    @Test
    void eachNightIsChargedAsItsOwnPackage() {
        PricingTerms terms = overnight("2.00", NIGHT, LIMA);

        // Noche 5.00 + día 08:00 a 20:00 (12 horas a 2.00 = 24.00) + noche 5.00.
        assertEquals(money("34.00"), PricingPolicy.total(terms, lima("2026-06-01T20:00"), lima("2026-06-03T08:00")));
    }

    @Test
    void theEarlyMorningBelongsToTheNightThatStartedTheDayBefore() {
        PricingTerms terms = overnight("2.00", NIGHT, LIMA);

        // Entro 02:00 y salgo 08:00: seis horas de la madrugada, un solo paquete.
        assertEquals(money("5.00"), PricingPolicy.total(terms, lima("2026-06-02T02:00"), lima("2026-06-02T08:00")));
    }

    @Test
    void aWindowThatDoesNotCrossMidnightWorksToo() {
        NightPackage earlyMorning = new NightPackage(new BigDecimal("3.00"), LocalTime.of(1, 0), LocalTime.of(6, 0));
        PricingTerms terms = overnight("2.00", earlyMorning, LIMA);

        // 00:00 a 07:00: hora 00:00 normal (2.00), 01:00 a 05:00 en ventana (3.00), 06:00 normal (2.00).
        assertEquals(money("7.00"), PricingPolicy.total(terms, lima("2026-06-02T00:00"), lima("2026-06-02T07:00")));
    }

    @Test
    void noPackageMeansPureHourlyBilling() {
        PricingTerms terms = hourly("2.00", null, LIMA);

        assertEquals(money("24.00"), PricingPolicy.total(terms, lima("2026-06-01T20:00"), lima("2026-06-02T08:00")));
    }

    @Test
    void theNightIsDefinedInTheParkingTimeZoneNotInUtc() {
        Instant start = lima("2026-06-01T20:00");
        Instant end = lima("2026-06-02T08:00");

        assertEquals(money("5.00"), PricingPolicy.total(overnight("2.00", NIGHT, LIMA), start, end));
        // Los mismos instantes vistos en UTC (01:00Z a 13:00Z) caen en otra parte del día.
        assertEquals(money("15.00"), PricingPolicy.total(overnight("2.00", NIGHT, ZoneId.of("UTC")), start, end));
    }

    @Test
    void aDaylightSavingChangeInsideTheNightDoesNotBreakTheCount() {
        PricingTerms terms = overnight("2.00", NIGHT, MADRID);

        // 2026-03-29 en Madrid: a las 02:00 los relojes saltan a las 03:00.
        // 22:00 del sábado a 09:00 del domingo son 10 horas reales: nueve en la noche (paquete 5.00)
        // y la de las 08:00 fuera de ella (2.00).
        Instant start = LocalDateTime.parse("2026-03-28T22:00").atZone(MADRID).toInstant();
        Instant end = LocalDateTime.parse("2026-03-29T09:00").atZone(MADRID).toInstant();

        assertEquals(10, java.time.Duration.between(start, end).toHours());
        assertEquals(money("7.00"), PricingPolicy.total(terms, start, end));
    }

    // ---- Por día ----

    @Test
    void dailyBillsOneDayPerBlockOf24HoursRoundingUp() {
        PricingTerms terms = daily();

        assertEquals(money("30.00"), PricingPolicy.total(terms, lima("2026-06-01T10:00"), lima("2026-06-01T10:01")));
        assertEquals(money("30.00"), PricingPolicy.total(terms, lima("2026-06-01T10:00"), lima("2026-06-02T10:00")));
        assertEquals(money("60.00"), PricingPolicy.total(terms, lima("2026-06-01T10:00"), lima("2026-06-02T10:01")));
        assertEquals(money("90.00"), PricingPolicy.total(terms, lima("2026-06-01T10:00"), lima("2026-06-03T12:00")));
    }

    @Test
    void dailyIgnoresThePackageAndTheHourlyRate() {
        PricingTerms terms = new PricingTerms(
                ReservationType.DAILY, new BigDecimal("2.00"), new BigDecimal("30.00"), NIGHT, LIMA);

        assertEquals(money("30.00"), PricingPolicy.total(terms, lima("2026-06-01T20:00"), lima("2026-06-02T08:00")));
    }

    // ---- Reproducibilidad y validación ----

    @Test
    void sameTermsAndIntervalAlwaysGiveTheSameTotal() {
        PricingTerms terms = hourly("2.00", NIGHT, LIMA);
        Instant start = lima("2026-06-01T19:30");
        Instant end = lima("2026-06-02T09:15");

        assertEquals(PricingPolicy.total(terms, start, end), PricingPolicy.total(terms, start, end));
    }

    @Test
    void aLaterRateChangeDoesNotAffectTheTotalCalculatedWithTheOldTerms() {
        Instant start = lima("2026-06-01T10:00");
        Instant end = lima("2026-06-01T12:00");
        PricingTerms oldTerms = hourly("2.00", null, LIMA);
        PricingTerms newTerms = hourly("3.00", null, LIMA);

        assertEquals(money("4.00"), PricingPolicy.total(oldTerms, start, end));
        assertEquals(money("6.00"), PricingPolicy.total(newTerms, start, end));
        // Conservar los términos originales (la instantánea) reproduce el importe histórico.
        assertEquals(money("4.00"), PricingPolicy.total(oldTerms, start, end));
    }

    @Test
    void theIntervalMustBeValid() {
        PricingTerms terms = hourly("2.00", null, LIMA);
        Instant t = lima("2026-06-01T10:00");

        assertThrows(InvalidInputException.class, () -> PricingPolicy.total(terms, t, t));
        assertThrows(InvalidInputException.class, () -> PricingPolicy.total(terms, t, t.minusSeconds(60)));
        assertThrows(InvalidInputException.class, () -> PricingPolicy.total(terms, null, t));
        assertThrows(InvalidInputException.class, () -> PricingPolicy.total(terms, t, null));
    }

    @Test
    void theStayIsLimitedTo366Days() {
        PricingTerms terms = daily();
        Instant start = lima("2026-06-01T10:00");

        assertDoesNotThrow(() -> PricingPolicy.total(terms, start, start.plus(PricingPolicy.MAX_STAY)));
        assertThrows(InvalidInputException.class,
                () -> PricingPolicy.total(terms, start, start.plus(PricingPolicy.MAX_STAY).plusSeconds(1)));
    }

    @Test
    void theRateForTheTypeIsRequired() {
        assertThrows(InvalidInputException.class,
                () -> new PricingTerms(ReservationType.HOURLY, null, new BigDecimal("30"), null, LIMA));
        assertThrows(InvalidInputException.class,
                () -> new PricingTerms(ReservationType.DAILY, new BigDecimal("2"), null, null, LIMA));
        assertThrows(InvalidInputException.class,
                () -> new PricingTerms(null, new BigDecimal("2"), new BigDecimal("30"), null, LIMA));
        assertThrows(InvalidInputException.class,
                () -> new PricingTerms(ReservationType.HOURLY, new BigDecimal("2"), null, null, null));
    }

    // ---- Apoyo ----

    private static PricingTerms hourly(String hourlyRate, NightPackage night, ZoneId zone) {
        return new PricingTerms(ReservationType.HOURLY, new BigDecimal(hourlyRate), null, night, zone);
    }

    private static PricingTerms overnight(String hourlyRate, NightPackage night, ZoneId zone) {
        return new PricingTerms(ReservationType.OVERNIGHT, new BigDecimal(hourlyRate), null, night, zone);
    }

    /** Tarifa diaria de 30.00 en Lima. */
    private static PricingTerms daily() {
        return new PricingTerms(ReservationType.DAILY, null, new BigDecimal("30.00"), null, LIMA);
    }

    private static Instant lima(String localDateTime) {
        return LocalDateTime.parse(localDateTime).atZone(LIMA).toInstant();
    }

    private static BigDecimal money(String amount) {
        return new BigDecimal(amount);
    }
}
