package model;

/**
 * Sundae extends Produk
 * Contoh: Boba Sundae, Boba Toffee Sundae
 */
public class Sundae extends Produk {
    private String topping;

    public Sundae(String kode, String nama, double harga, String topping) {
        super(kode, nama, harga);
        this.topping = topping;
    }

    public Sundae() {
        super();
        this.topping = "-";
    }

    public void setTopping(String topping) { this.topping = topping; }
    public String getTopping() { return topping; }

    @Override
    public String getKategori() { return "SUNDAE"; }

    @Override
    public String getDetail() { return topping; }
}
