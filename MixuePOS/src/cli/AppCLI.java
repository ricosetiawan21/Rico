package cli;

import dao.DatabaseInitializer;
import dao.KasirDAO;
import dao.OutletDAO;
import dao.PesananDAO;
import dao.ProdukDAO;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;
import model.IceCream;
import model.InputTidakValidException;
import model.ItemPesanan;
import model.Kasir;
import model.Minuman;
import model.Outlet;
import model.Pembayaran;
import model.Pesanan;
import model.Produk;
import model.QRIS;
import model.Sundae;
import model.Tunai;

/**
 * Mode CLI Sistem Kasir Mixue yang terhubung langsung ke PostgreSQL lewat DAO.
 */
public class AppCLI {
    private static final double BIAYA_EXTRA_PACKAGING = 2000;

    private static final Scanner input = new Scanner(System.in);
    private static final OutletDAO outletDAO = new OutletDAO();
    private static final KasirDAO kasirDAO = new KasirDAO();
    private static final ProdukDAO produkDAO = new ProdukDAO();
    private static final PesananDAO pesananDAO = new PesananDAO();

    private static List<Produk> daftarProduk;
    private static List<Kasir> daftarKasir;
    private static Outlet outlet;
    private static Kasir kasirAktif;

    public static void main(String[] args) {
        try {
            DatabaseInitializer.ensureInitialized();
            outlet = outletDAO.getDefaultOutlet();
            daftarKasir = kasirDAO.getAll();
            daftarProduk = produkDAO.getAll();
        } catch (SQLException e) {
            System.out.println("Gagal terhubung ke PostgreSQL: " + e.getMessage());
            return;
        }

        System.out.println("==============================================");
        System.out.println("     SISTEM KASIR MIXUE (CLI + PostgreSQL)    ");
        System.out.println("   " + (outlet != null ? outlet.getNamaOutlet() : "Mixue"));
        System.out.println("==============================================");
        System.out.println(daftarProduk.size() + " produk dan " + daftarKasir.size()
                + " kasir berhasil dimuat dari PostgreSQL.");

        loginKasir();

        int pilihan;
        do {
            System.out.println("\n================ MENU UTAMA ================");
            System.out.println("Kasir aktif: " + kasirAktif);
            System.out.println("1. Lihat Menu Produk");
            System.out.println("2. Tambah Produk Baru");
            System.out.println("3. Buat Pesanan Baru");
            System.out.println("4. Lihat Riwayat Transaksi");
            System.out.println("5. Demo Struk #129 (sesuai nota asli)");
            System.out.println("0. Keluar");
            pilihan = bacaInt("Pilih menu: ");

            switch (pilihan) {
                case 1 -> tampilkanProduk();
                case 2 -> tambahProduk();
                case 3 -> buatPesanan();
                case 4 -> tampilkanRiwayat();
                case 5 -> demoStruk129();
                case 0 -> System.out.println("Terima kasih, program selesai.");
                default -> System.out.println("Menu tidak tersedia!");
            }
        } while (pilihan != 0);
    }

    private static void loginKasir() {
        System.out.println("\nDaftar kasir:");
        for (Kasir k : daftarKasir) {
            System.out.println(" - " + k);
        }
        while (kasirAktif == null) {
            String id = bacaString("Masukkan ID Kasir: ");
            for (Kasir k : daftarKasir) {
                if (k.getIdKasir().equals(id)) {
                    kasirAktif = k;
                    break;
                }
            }
            if (kasirAktif == null) {
                System.out.println("ID kasir tidak ditemukan, coba lagi.");
            }
        }
        System.out.println("Login berhasil. Selamat bertugas, " + kasirAktif.getNama() + "!");
    }

    private static void tampilkanProduk() {
        try {
            daftarProduk = produkDAO.getAll();
        } catch (SQLException e) {
            System.out.println("Gagal memuat produk: " + e.getMessage());
            return;
        }
        System.out.println("\n----------------------- MENU PRODUK -----------------------");
        System.out.printf("%-5s %-22s %-9s %11s  %s%n", "Kode", "Nama", "Kategori", "Harga", "(Detail)");
        System.out.println("-----------------------------------------------------------");
        for (Produk p : daftarProduk) {
            System.out.println(p);
        }
    }

    private static void tambahProduk() {
        System.out.println("\n--- Tambah Produk Baru ---");
        System.out.println("Kategori: 1. Ice Cream  2. Sundae  3. Minuman");
        int kategori = bacaInt("Pilih kategori: ");
        if (kategori < 1 || kategori > 3) {
            System.out.println("Kategori tidak valid.");
            return;
        }
        String kode = bacaString("Kode produk  : ").toUpperCase();
        try {
            if (produkDAO.findByKode(kode) != null) {
                System.out.println("Kode " + kode + " sudah dipakai!");
                return;
            }
            String nama = bacaString("Nama produk  : ");
            double harga = bacaDouble("Harga        : ");

            Produk baru;
            if (kategori == 1) {
                baru = new IceCream(kode, nama, harga, bacaString("Atribut (Original/Mix/...) : "));
            } else if (kategori == 2) {
                baru = new Sundae(kode, nama, harga, bacaString("Topping       : "));
            } else {
                baru = new Minuman(kode, nama, harga, bacaString("Ukuran (Regular/Large) : "));
            }
            produkDAO.insert(baru);
            daftarProduk = produkDAO.getAll();
            System.out.println("Produk " + nama + " berhasil disimpan ke PostgreSQL.");
        } catch (SQLException e) {
            System.out.println("Gagal menyimpan produk ke PostgreSQL: " + e.getMessage());
        }
    }

    private static void buatPesanan() {
        int nomorAntrian;
        try {
            nomorAntrian = pesananDAO.getNextNomorAntrian();
        } catch (SQLException e) {
            nomorAntrian = 1;
        }
        System.out.println("\n--- Pesanan Baru #" + nomorAntrian + " ---");
        int tipe = bacaInt("Tipe layanan (1. DINE IN / 2. TAKE AWAY): ");
        String tipeLayanan = (tipe == 2) ? "TAKE AWAY" : "DINE IN";

        LocalDateTime sekarang = LocalDateTime.now();
        String nomorNota = sekarang.format(DateTimeFormatter.ofPattern("yyMMddHHmmss"))
                + String.format("%03d", nomorAntrian % 1000);
        Pesanan pesanan = new Pesanan(nomorNota, nomorAntrian, tipeLayanan, sekarang, kasirAktif, outlet);

        tampilkanProduk();
        while (true) {
            String kode = bacaString("\nKode produk (0 = selesai): ").toUpperCase();
            if (kode.equals("0")) break;

            Produk p = cariProduk(kode);
            if (p == null) {
                System.out.println("Produk dengan kode " + kode + " tidak ditemukan.");
                continue;
            }
            int qty = bacaInt("Kuantitas: ");
            if (qty <= 0) {
                System.out.println("Kuantitas harus lebih dari 0.");
                continue;
            }
            int extra = bacaInt("Extra packaging (jumlah, 0 jika tidak): ");
            if (extra > 0) {
                pesanan.tambahItem(new ItemPesanan(p, qty, "Extra Packaging*" + extra,
                        extra * BIAYA_EXTRA_PACKAGING));
            } else {
                pesanan.tambahItem(new ItemPesanan(p, qty));
            }
            System.out.printf("+ %d x %s ditambahkan. Total sementara: Rp%,.0f%n",
                    qty, p.getNama(), pesanan.hitungTotal());
        }

        if (pesanan.getListItem().isEmpty()) {
            System.out.println("Pesanan dibatalkan (tidak ada item).");
            return;
        }

        System.out.printf("%nTotal yang harus dibayar: Rp%,.0f%n", pesanan.hitungTotal());
        boolean lunas = false;
        while (!lunas) {
            int metode = bacaInt("Metode bayar (1. Tunai / 2. QRIS): ");
            Pembayaran pembayaran;
            if (metode == 1) {
                pembayaran = new Tunai(bacaDouble("Uang diterima: "));
            } else if (metode == 2) {
                pembayaran = new QRIS(bacaString("ID transaksi QRIS: "));
            } else {
                System.out.println("Metode tidak tersedia.");
                continue;
            }
            try {
                pesanan.bayar(pembayaran);
                lunas = true;
            } catch (InputTidakValidException e) {
                System.out.println("[!] " + e.getMessage());
            }
        }

        System.out.println("\n" + pesanan.cetakStruk());

        try {
            pesananDAO.simpanTransaksi(pesanan);
            System.out.println("Transaksi " + nomorNota + " berhasil disimpan ke PostgreSQL.");
        } catch (SQLException e) {
            System.out.println("Gagal menyimpan transaksi ke PostgreSQL: " + e.getMessage());
        }
    }

    private static void tampilkanRiwayat() {
        try {
            List<Pesanan> riwayat = pesananDAO.getAllRiwayat();
            if (riwayat.isEmpty()) {
                System.out.println("Belum ada transaksi.");
                return;
            }
            System.out.println("\n-------------------------- RIWAYAT TRANSAKSI --------------------------");
            System.out.printf("%-16s %-5s %-10s %-20s %-5s %12s %-6s%n",
                    "Nomor Nota", "No.", "Layanan", "Waktu", "Qty", "Total", "Bayar");
            double omzet = 0;
            for (Pesanan p : riwayat) {
                double total = p.hitungTotal();
                omzet += total;
                System.out.printf("%-16s #%-4d %-10s %-20s %-5d %,12.0f %-6s%n",
                        p.getNomorNota(), p.getNomorAntrian(), p.getTipeLayanan(),
                        p.getWaktuPesan().format(Pesanan.FORMAT_WAKTU),
                        p.getJumlahProduk(), total,
                        p.getPembayaran() != null ? p.getPembayaran().getMetode() : "-");
            }
            System.out.println("-----------------------------------------------------------------------");
            System.out.printf("Jumlah transaksi: %d | Total omzet: Rp%,.0f%n", riwayat.size(), omzet);
        } catch (SQLException e) {
            System.out.println("Gagal membaca riwayat dari PostgreSQL: " + e.getMessage());
        }
    }

    private static void demoStruk129() {
        Produk iceToffee = cariProduk("IC02");
        Produk mixueIce = cariProduk("IC01");
        Produk bobaSundae = cariProduk("SD01");
        Produk bobaToffee = cariProduk("SD02");
        if (iceToffee == null || mixueIce == null || bobaSundae == null || bobaToffee == null) {
            System.out.println("Produk demo (IC01, IC02, SD01, SD02) tidak tersedia di database.");
            return;
        }

        Kasir kasirDemo = kasirAktif != null ? kasirAktif : new Kasir("80220180501", "Kasir Wonosari");
        Pesanan nota = new Pesanan("250421114810029", 129, "DINE IN",
                LocalDateTime.of(2025, 4, 21, 11, 42, 47), kasirDemo, outlet);
        nota.tambahItem(new ItemPesanan(iceToffee, 20));
        nota.tambahItem(new ItemPesanan(mixueIce, 14));
        nota.tambahItem(new ItemPesanan(bobaSundae, 1));
        nota.tambahItem(new ItemPesanan(bobaToffee, 1));
        nota.tambahItem(new ItemPesanan(iceToffee, 1, "Extra Packaging*1", BIAYA_EXTRA_PACKAGING));

        try {
            nota.bayar(new Tunai(314000));
        } catch (InputTidakValidException e) {
            System.out.println("[!] " + e.getMessage());
        }
        System.out.println("\n" + nota.cetakStruk());

        String simpan = bacaString("Simpan struk demo ke PostgreSQL? (y/n): ");
        if (simpan.equalsIgnoreCase("y")) {
            try {
                if (pesananDAO.existsByNomorNota(nota.getNomorNota())) {
                    System.out.println("Struk demo sudah tersimpan di PostgreSQL.");
                } else {
                    pesananDAO.simpanTransaksi(nota);
                    System.out.println("Struk demo berhasil disimpan ke PostgreSQL.");
                }
            } catch (SQLException e) {
                System.out.println("Gagal menyimpan: " + e.getMessage());
            }
        }
    }

    private static Produk cariProduk(String kode) {
        for (Produk p : daftarProduk) {
            if (p.getKode().equalsIgnoreCase(kode)) return p;
        }
        return null;
    }

    private static String bacaString(String prompt) {
        System.out.print(prompt);
        if (!input.hasNextLine()) {
            System.out.println("\nInput berakhir, program selesai.");
            System.exit(0);
        }
        return input.nextLine().replace("\uFEFF", "").trim();
    }

    private static int bacaInt(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(bacaString(prompt));
            } catch (NumberFormatException e) {
                System.out.println("Input harus berupa angka bulat!");
            }
        }
    }

    private static double bacaDouble(String prompt) {
        while (true) {
            try {
                double nilai = Double.parseDouble(bacaString(prompt));
                if (nilai < 0) throw new InputTidakValidException("Nilai tidak boleh negatif!");
                return nilai;
            } catch (NumberFormatException e) {
                System.out.println("Input harus berupa angka!");
            } catch (InputTidakValidException e) {
                System.out.println(e.getMessage());
            }
        }
    }
}
