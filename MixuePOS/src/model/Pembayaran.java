package model;

/**
 * Interface Pembayaran
 * Setiap metode pembayaran wajib mengimplementasikan method di bawah.
 */
public interface Pembayaran {
    /** memproses pembayaran dan mengembalikan nilai kembalian */
    double prosesBayar(double total) throws InputTidakValidException;

    String getMetode();
}
