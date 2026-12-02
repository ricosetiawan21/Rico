package model;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;

/**
 * FileManager
 * Utilitas untuk membaca data awal dari file teks (data/*.txt) dan menyimpan arsip struk ke data/struk/.
 */
public class FileManager {
    private static final String FOLDER_DATA = cariFolderData();
    private static final String FILE_PRODUK = FOLDER_DATA + "produk.txt";
    private static final String FILE_KASIR = FOLDER_DATA + "kasir.txt";
    private static final String FILE_OUTLET = FOLDER_DATA + "outlet.txt";
    private static final String FILE_TRANSAKSI = FOLDER_DATA + "transaksi.txt";
    private static final String FILE_DETAIL = FOLDER_DATA + "detail_transaksi.txt";
    private static final String FOLDER_STRUK = FOLDER_DATA + "struk/";

    public static boolean isDataFolderAvailable() {
        return new File(FOLDER_DATA).isDirectory();
    }

    public static ArrayList<Produk> bacaProduk() throws IOException {
        ArrayList<Produk> list = new ArrayList<>();
        if (!new File(FILE_PRODUK).exists()) return list;
        for (String[] d : bacaBaris(FILE_PRODUK, 5)) {
            try {
                double harga = Double.parseDouble(d[3]);
                switch (d[0].toUpperCase()) {
                    case "ICECREAM" -> list.add(new IceCream(d[1], d[2], harga, d[4]));
                    case "SUNDAE" -> list.add(new Sundae(d[1], d[2], harga, d[4]));
                    case "MINUMAN" -> list.add(new Minuman(d[1], d[2], harga, d[4]));
                    default -> System.out.println("[!] Kategori tidak dikenal: " + d[0]);
                }
            } catch (NumberFormatException e) {
                System.out.println("[!] Harga tidak valid untuk produk " + d[1] + ", dilewati.");
            }
        }
        return list;
    }

    public static ArrayList<Kasir> bacaKasir() throws IOException {
        ArrayList<Kasir> list = new ArrayList<>();
        if (!new File(FILE_KASIR).exists()) return list;
        for (String[] d : bacaBaris(FILE_KASIR, 2)) {
            list.add(new Kasir(d[0], d[1]));
        }
        return list;
    }

    public static Outlet bacaOutlet() throws IOException {
        if (!new File(FILE_OUTLET).exists()) return null;
        ArrayList<String[]> data = bacaBaris(FILE_OUTLET, 2);
        if (data.isEmpty()) return null;
        return new Outlet(data.get(0)[0], data.get(0)[1]);
    }

    public static ArrayList<String[]> bacaRiwayat() throws IOException {
        File f = new File(FILE_TRANSAKSI);
        if (!f.exists()) return new ArrayList<>();
        return bacaBaris(FILE_TRANSAKSI, 8);
    }

    public static void simpanProduk(ArrayList<Produk> list) throws IOException {
        new File(FOLDER_DATA).mkdirs();
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(FILE_PRODUK))) {
            bw.write("# kategori;kode;nama;harga;detail(atribut/topping/ukuran)");
            bw.newLine();
            for (Produk p : list) {
                bw.write(p.toFileString());
                bw.newLine();
            }
        }
    }

    /** Simpan arsip file struk dan log teks lokal */
    public static void simpanStrukFile(Pesanan pesanan) throws IOException {
        new File(FOLDER_DATA).mkdirs();
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(FILE_TRANSAKSI, true))) {
            bw.write(pesanan.toFileString());
            bw.newLine();
        }
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(FILE_DETAIL, true))) {
            for (ItemPesanan item : pesanan.getListItem()) {
                bw.write(pesanan.getNomorNota() + ";" + item.getKodeProduk() + ";"
                        + item.getKuantitas() + ";"
                        + (item.getSpesifikasi().isEmpty() ? "-" : item.getSpesifikasi()) + ";"
                        + (long) item.getBiayaTambahan() + ";" + (long) item.getSubtotal());
                bw.newLine();
            }
        }
        new File(FOLDER_STRUK).mkdirs();
        String namaFile = FOLDER_STRUK + "nota_" + pesanan.getNomorNota() + ".txt";
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(namaFile))) {
            bw.write(pesanan.getStrukTeks());
        }
    }

    private static String cariFolderData() {
        if (new File("data").isDirectory()) return "data/";
        if (new File("../data").isDirectory()) return "../data/";
        return "data/";
    }

    private static ArrayList<String[]> bacaBaris(String path, int jumlahKolom) throws IOException {
        ArrayList<String[]> hasil = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String baris;
            while ((baris = br.readLine()) != null) {
                baris = baris.trim();
                if (baris.isEmpty() || baris.startsWith("#")) continue;
                String[] d = baris.split(";");
                if (d.length < jumlahKolom) {
                    System.out.println("[!] Format baris salah di " + path + ": " + baris);
                    continue;
                }
                hasil.add(d);
            }
        }
        return hasil;
    }
}
