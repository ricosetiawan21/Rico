package model;

/**
 * IceCream extends Produk
 * Contoh: Mixue Ice Cream (atribut: Mix), Ice Cream Toffee
 */
public class IceCream extends Produk {
    private String atribut;

    public IceCream(String kode, String nama, double harga, String atribut) {
        super(kode, nama, harga);
        this.atribut = atribut;
    }

    public IceCream() {
        super();
        this.atribut = "Original";
    }

    public void setAtribut(String atribut) { this.atribut = atribut; }
    public String getAtribut() { return atribut; }

    @Override
    public String getKategori() { return "ICECREAM"; }

    @Override
    public String getDetail() { return atribut; }
}
