package model;

/**
 * Minuman extends Produk
 * Contoh: Lemon Tea, Boba Milk Tea
 */
public class Minuman extends Produk {
    private String ukuran;

    public Minuman(String kode, String nama, double harga, String ukuran) {
        super(kode, nama, harga);
        this.ukuran = ukuran;
    }

    public Minuman() {
        super();
        this.ukuran = "Regular";
    }

    public void setUkuran(String ukuran) { this.ukuran = ukuran; }
    public String getUkuran() { return ukuran; }

    @Override
    public String getKategori() { return "MINUMAN"; }

    @Override
    public String getDetail() { return ukuran; }
}
