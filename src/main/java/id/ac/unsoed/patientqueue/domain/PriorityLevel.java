package id.ac.unsoed.patientqueue.domain;

/**
 * Tingkat prioritas pasien. Semakin kecil {@code rank}, semakin dulu dipanggil.
 */
public enum PriorityLevel {
    EMERGENCY(1),
    ELDERLY(2),
    NORMAL(3);

    private final int rank;

    PriorityLevel(int rank) {
        this.rank = rank;
    }

    public int getRank() {
        return rank;
    }
}
