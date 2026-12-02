package model;

import java.util.Objects;

/**
 * Abstract class Produk
 * Class induk untuk semua produk yang dijual di outlet Mixue.
 * Tidak bisa dibuat object-nya secara langsung (abstract).
 */
public abstract class Produk {
    private String kode;
    private String nama;
    private double harga;

    /* constructor (protected: hanya bisa dipanggil oleh subclass) */
    protected Produk(String kode, String nama, double harga) {
        this.kode = kode;
        this.nama = nama;
        this.harga = harga;
    }

    protected Produk() {
        this("", "", 0);
    }

    /* setters */
    public void setKode(String kode) { this.kode = kode; }
    public void setNama(String nama) { this.nama = nama; }
    public void setHarga(double harga) { this.harga = harga; }

    /* getters */
    public String getKode() { return kode; }
    public String getNama() { return nama; }
    public double getHarga() { return harga; }

    /* abstract method: wajib di-override oleh subclass */
    public abstract String getKategori();
    public abstract String getDetail();

    /* format satu baris untuk disimpan ke file produk.txt */
    public String toFileString() {
        return getKategori() + ";" + kode + ";" + nama + ";" + (long) harga + ";" + getDetail();
    }

    @Override
    public String toString() {
        return String.format("%-5s %-22s %-9s Rp%,9.0f  (%s)",
                kode, nama, getKategori(), harga, getDetail());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Produk produk)) return false;
        return kode != null && produk.kode != null && kode.equalsIgnoreCase(produk.kode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kode == null ? null : kode.toUpperCase());
    }
}
