package model;

import java.util.Objects;

/**
 * Kasir yang melayani transaksi.
 */
public class Kasir {
    private String idKasir;
    private String nama;

    public Kasir(String idKasir, String nama) {
        this.idKasir = idKasir;
        this.nama = nama;
    }

    public Kasir() {
        this("", "");
    }

    public void setIdKasir(String idKasir) { this.idKasir = idKasir; }
    public void setNama(String nama) { this.nama = nama; }

    public String getIdKasir() { return idKasir; }
    public String getNama() { return nama; }

    @Override
    public String toString() {
        return idKasir + " - " + nama;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Kasir kasir)) return false;
        return Objects.equals(idKasir, kasir.idKasir);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idKasir);
    }
}
