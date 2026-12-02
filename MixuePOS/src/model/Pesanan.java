package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

/**
 * Pesanan (nota / struk)
 * Menyimpan seluruh data satu transaksi di outlet Mixue.
 */
public class Pesanan {
    public static final DateTimeFormatter FORMAT_WAKTU =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String nomorNota;
    private int nomorAntrian;
    private String tipeLayanan;                 // DINE IN / TAKE AWAY
    private LocalDateTime waktuPesan;
    /** Association **/
    private Kasir kasir;
    private Outlet outlet;
    private ArrayList<ItemPesanan> listItem;
    private Pembayaran pembayaran;
    /*****************/
    private double kembalian;
    private Integer jumlahProdukTersimpan;
    private Double totalTersimpan;
    private String strukTeks;

    public Pesanan(String nomorNota, int nomorAntrian, String tipeLayanan,
                   LocalDateTime waktuPesan, Kasir kasir, Outlet outlet) {
        this.nomorNota = nomorNota;
        this.nomorAntrian = nomorAntrian;
        this.tipeLayanan = tipeLayanan;
        this.waktuPesan = waktuPesan;
        this.kasir = kasir;
        this.outlet = outlet;
        this.listItem = new ArrayList<>();
    }

    public Pesanan(String nomorNota, int nomorAntrian, String tipeLayanan,
                   Kasir kasir, Outlet outlet) {
        this(nomorNota, nomorAntrian, tipeLayanan, LocalDateTime.now(), kasir, outlet);
    }

    public void tambahItem(ItemPesanan item) {
        listItem.add(item);
        jumlahProdukTersimpan = null;
        totalTersimpan = null;
    }

    public double hitungTotal() {
        if (listItem.isEmpty() && totalTersimpan != null) {
            return totalTersimpan;
        }
        double total = 0;
        for (ItemPesanan item : listItem) {
            total += item.getSubtotal();
        }
        return total;
    }

    public int getJumlahProduk() {
        if (listItem.isEmpty() && jumlahProdukTersimpan != null) {
            return jumlahProdukTersimpan;
        }
        int jumlah = 0;
        for (ItemPesanan item : listItem) {
            jumlah += item.getKuantitas();
        }
        return jumlah;
    }

    /** polymorphism: object Tunai / QRIS diperlakukan sebagai Pembayaran */
    public void bayar(Pembayaran p) throws InputTidakValidException {
        if (listItem.isEmpty()) {
            throw new InputTidakValidException("Pesanan masih kosong, tidak bisa dibayar!");
        }
        this.kembalian = p.prosesBayar(hitungTotal());
        this.pembayaran = p;
        this.strukTeks = cetakStruk();
    }

    public double getUangBayar() {
        if (pembayaran instanceof Tunai t) {
            return t.getUangDiterima();
        }
        return hitungTotal() + kembalian;
    }

    public String cetakStruk() {
        if (listItem.isEmpty() && strukTeks != null && !strukTeks.isEmpty()) {
            return strukTeks;
        }
        String garis = ulang("-", 46) + "\n";
        StringBuilder sb = new StringBuilder();
        sb.append(ulang("=", 46)).append("\n");
        sb.append(tengah("MIXUE ICE CREAM & TEA")).append("\n");
        sb.append(tengah(outlet != null ? outlet.getNamaOutlet() : "Mixue Outlet")).append("\n");
        sb.append(ulang("=", 46)).append("\n");
        int pad = Math.max(1, 38 - tipeLayanan.length());
        sb.append(String.format("Lokal [%s]%" + pad + "s%n", tipeLayanan, "#" + nomorAntrian));
        sb.append("Nomor nota      : ").append(nomorNota).append("\n");
        sb.append("Waktu pemesanan : ").append(waktuPesan.format(FORMAT_WAKTU)).append("\n");
        sb.append(garis);
        sb.append(String.format("%-20s %8s %5s %10s%n", "Nama", "Harga", "Qty", "Subtotal"));
        sb.append(garis);
        for (ItemPesanan item : listItem) {
            Produk p = item.getProduk();
            String nama = item.getNamaProduk();
            double harga = item.getHargaSatuan();
            sb.append(String.format("%-20.20s %,8.0f %5d %,10.0f%n",
                    nama, harga, item.getKuantitas(),
                    harga * item.getKuantitas()));
            if (p instanceof IceCream ic) {
                sb.append("   Atribut: ").append(ic.getAtribut()).append("\n");
            }
            if (!item.getSpesifikasi().isEmpty()) {
                sb.append(String.format("   Spesifikasi: %-25s %,5.0f%n",
                        item.getSpesifikasi(), item.getBiayaTambahan()));
            }
        }
        sb.append(garis);
        sb.append(String.format("%-25s %5d %,14.0f%n", "Jumlah produk", getJumlahProduk(), hitungTotal()));
        if (pembayaran != null) {
            sb.append(String.format("%-31s %,14.0f%n", "Bayar (" + pembayaran.getMetode() + ")",
                    getUangBayar()));
            sb.append(String.format("%-31s %,14.0f%n", "Kembalian", kembalian));
            if (pembayaran instanceof QRIS q) {
                sb.append("ID QRIS: ").append(q.getIdTransaksi()).append("\n");
            }
        }
        sb.append(garis);
        if (kasir != null) {
            sb.append("Kasir  : ").append(kasir.getIdKasir()).append(" (").append(kasir.getNama()).append(")\n");
        }
        if (outlet != null) {
            sb.append("Alamat : ").append(outlet.getAlamat()).append("\n");
        }
        sb.append("Waktu  : ").append(waktuPesan.format(FORMAT_WAKTU)).append("\n");
        sb.append(ulang("=", 46)).append("\n");
        sb.append(tengah("Terima kasih telah berbelanja!")).append("\n");
        return sb.toString();
    }

    private String tengah(String teks) {
        int kiri = Math.max(0, (46 - teks.length()) / 2);
        return ulang(" ", kiri) + teks;
    }

    private static String ulang(String s, int n) {
        return s.repeat(Math.max(0, n));
    }

    /** format satu baris untuk kompatibilitas file transaksi.txt */
    public String toFileString() {
        return nomorNota + ";" + nomorAntrian + ";" + tipeLayanan + ";"
                + waktuPesan.format(FORMAT_WAKTU) + ";" + (kasir != null ? kasir.getIdKasir() : "-") + ";"
                + getJumlahProduk() + ";" + (long) hitungTotal() + ";"
                + (pembayaran == null ? "-" : pembayaran.getMetode());
    }

    /* getters */
    public String getNomorNota() { return nomorNota; }
    public int getNomorAntrian() { return nomorAntrian; }
    public String getTipeLayanan() { return tipeLayanan; }
    public LocalDateTime getWaktuPesan() { return waktuPesan; }
    public Kasir getKasir() { return kasir; }
    public Outlet getOutlet() { return outlet; }
    public ArrayList<ItemPesanan> getListItem() { return listItem; }
    public Pembayaran getPembayaran() { return pembayaran; }
    public double getKembalian() { return kembalian; }
    public String getStrukTeks() { return strukTeks != null ? strukTeks : cetakStruk(); }

    /* setters */
    public void setTipeLayanan(String tipeLayanan) { this.tipeLayanan = tipeLayanan; }
    public void setKasir(Kasir kasir) { this.kasir = kasir; }
    public void setOutlet(Outlet outlet) { this.outlet = outlet; }
    public void setPembayaran(Pembayaran pembayaran) { this.pembayaran = pembayaran; }
    public void setKembalian(double kembalian) { this.kembalian = kembalian; }
    public void setJumlahProdukTersimpan(int jumlahProdukTersimpan) { this.jumlahProdukTersimpan = jumlahProdukTersimpan; }
    public void setTotalTersimpan(double totalTersimpan) { this.totalTersimpan = totalTersimpan; }
    public void setStrukTeks(String strukTeks) { this.strukTeks = strukTeks; }
}
