package model;

/**
 * QRIS implements Pembayaran
 */
public class QRIS implements Pembayaran {
    private String idTransaksi;

    public QRIS(String idTransaksi) {
        this.idTransaksi = idTransaksi;
    }

    public QRIS() {
        this("-");
    }

    public void setIdTransaksi(String idTransaksi) { this.idTransaksi = idTransaksi; }
    public String getIdTransaksi() { return idTransaksi; }

    @Override
    public double prosesBayar(double total) throws InputTidakValidException {
        if (idTransaksi == null || idTransaksi.trim().isEmpty()) {
            throw new InputTidakValidException("ID transaksi QRIS tidak boleh kosong!");
        }
        return 0; // QRIS dibayar pas, tidak ada kembalian
    }

    @Override
    public String getMetode() { return "QRIS"; }
}
