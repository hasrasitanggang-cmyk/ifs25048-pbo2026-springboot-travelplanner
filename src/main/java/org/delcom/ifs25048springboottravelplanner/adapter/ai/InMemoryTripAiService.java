package org.delcom.ifs25048springboottravelplanner.adapter.ai;

import org.delcom.ifs25048springboottravelplanner.domain.entity.AiGeneratedTrip;
import org.delcom.ifs25048springboottravelplanner.domain.entity.TravelStyle;
import org.delcom.ifs25048springboottravelplanner.domain.repository.ITripAiService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Deterministic test fixture, not real AI and not a prompt parser. */
public final class InMemoryTripAiService implements ITripAiService {
    private final AiGeneratedTrip fixture;

    public InMemoryTripAiService() {
        this(new AiGeneratedTrip("Bali", LocalDate.of(2027, 7, 10),
                LocalDate.of(2027, 7, 12), TravelStyle.BUDGET,
                "Contoh simulasi perjalanan hemat selama tiga hari.",
                "Hari 1: Eksplorasi Ubud.\nHari 2: Wisata alam dan kuliner.\nHari 3: Persiapan pulang.",
                new BigDecimal("2500000"),
                "Pakaian\nBotol minum\nJas hujan\nTabir surya",
                "SIMULASI: estimasi satu orang, di luar tiket menuju Bali. Periksa kembali biaya dan jadwal."));
    }

    public InMemoryTripAiService(AiGeneratedTrip fixture) {
        this.fixture = Objects.requireNonNull(fixture);
    }

    @Override
    public AiGeneratedTrip generateTrip(String prompt) {
        return fixture;
    }
}
