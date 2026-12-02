package model;

/**
 * Tunai implements Pembayaran
 */
public class Tunai implements Pembayaran {
    private double uangDiterima;

    public Tunai(double uangDiterima) {
        this.uangDiterima = uangDiterima;
    }

    public Tunai() {
        this(0);
    }

    public void setUangDiterima(double uangDiterima) { this.uangDiterima = uangDiterima; }
    public double getUangDiterima() { return uangDiterima; }

    @Override
    public double prosesBayar(double total) throws InputTidakValidException {
        if (uangDiterima < total) {
            throw new InputTidakValidException(String.format(
                    "Uang tunai kurang! Total Rp%,.0f, diterima Rp%,.0f", total, uangDiterima));
        }
        return uangDiterima - total;
    }

    @Override
    public String getMetode() { return "Tunai"; }
}
