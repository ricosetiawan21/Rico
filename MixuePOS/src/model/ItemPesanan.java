package model;

/**
 * ItemPesanan
 * Satu baris pada struk: produk + kuantitas + spesifikasi tambahan.
 */
public class ItemPesanan {
    private Produk produk;          // association ke Produk
    private String kodeProdukSnapshot;
    private String namaProdukSnapshot;
    private double hargaSatuanSnapshot;
    private int kuantitas;
    private String spesifikasi;     // contoh: "Extra Packaging*1"
    private double biayaTambahan;   // contoh: 2000

    public ItemPesanan(Produk produk, int kuantitas, String spesifikasi, double biayaTambahan) {
        this.produk = produk;
        this.kodeProdukSnapshot = produk != null ? produk.getKode() : "";
        this.namaProdukSnapshot = produk != null ? produk.getNama() : "";
        this.hargaSatuanSnapshot = produk != null ? produk.getHarga() : 0;
        this.kuantitas = kuantitas;
        this.spesifikasi = spesifikasi == null ? "" : spesifikasi;
        this.biayaTambahan = biayaTambahan;
    }

    public ItemPesanan(Produk produk, int kuantitas) {
        this(produk, kuantitas, "", 0);
    }

    /** Constructor untuk rekonstruksi dari database PostgreSQL */
    public ItemPesanan(Produk produk, String kodeProduk, String namaProduk,
                       double hargaSatuan, int kuantitas, String spesifikasi, double biayaTambahan) {
        this.produk = produk;
        this.kodeProdukSnapshot = kodeProduk;
        this.namaProdukSnapshot = namaProduk;
        this.hargaSatuanSnapshot = hargaSatuan;
        this.kuantitas = kuantitas;
        this.spesifikasi = spesifikasi == null ? "" : spesifikasi;
        this.biayaTambahan = biayaTambahan;
    }

    /* setters */
    public void setProduk(Produk produk) {
        this.produk = produk;
        if (produk != null) {
            this.kodeProdukSnapshot = produk.getKode();
            this.namaProdukSnapshot = produk.getNama();
            this.hargaSatuanSnapshot = produk.getHarga();
        }
    }

    public void setKuantitas(int kuantitas) { this.kuantitas = kuantitas; }
    public void setSpesifikasi(String spesifikasi) { this.spesifikasi = spesifikasi == null ? "" : spesifikasi; }
    public void setBiayaTambahan(double biayaTambahan) { this.biayaTambahan = biayaTambahan; }

    /* getters */
    public Produk getProduk() { return produk; }
    public String getKodeProduk() { return produk != null ? produk.getKode() : kodeProdukSnapshot; }
    public String getNamaProduk() { return produk != null ? produk.getNama() : namaProdukSnapshot; }
    public double getHargaSatuan() { return produk != null ? produk.getHarga() : hargaSatuanSnapshot; }
    public int getKuantitas() { return kuantitas; }
    public String getSpesifikasi() { return spesifikasi; }
    public double getBiayaTambahan() { return biayaTambahan; }

    public double getSubtotal() {
        return getHargaSatuan() * kuantitas + biayaTambahan;
    }
}
