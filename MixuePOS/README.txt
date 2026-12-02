SISTEM KASIR MIXUE (GUI JavaFX & CLI + PostgreSQL + DAO)
Nama : Dave
NIM  : 825250066

STRUKTUR PROJECT
  src/model/   -> Entity & OOP domain classes (Produk, IceCream, Sundae, Minuman,
                  Kasir, Outlet, Pembayaran, Tunai, QRIS, ItemPesanan, Pesanan,
                  InputTidakValidException, FileManager)
  src/dao/     -> Database & DAO Layer (PostgreSQLConnection, DatabaseInitializer,
                  OutletDAO, KasirDAO, ProdukDAO, PesananDAO)
  src/gui/     -> JavaFX POS GUI (MixuePOSApp, KasirTabPane, ProdukTabPane,
                  RiwayatTabPane, PengaturanTabPane, FormatUtil, mixue.css)
  src/cli/     -> Mode CLI terhubung ke PostgreSQL (AppCLI)
  src/App.java -> Entry point (GUI default, atau --cli untuk terminal)
  sql/         -> mixue_schema.sql (skema PostgreSQL oop.mixue + seed data)
  lib/         -> postgresql-42.7.14.jar
  data/        -> Data seed awal & arsip file struk (data/struk/nota_*.txt)

KONFIGURASI POSTGRESQL
  Database : oop
  Schema   : mixue (otomatis dibuat jika belum ada oleh DatabaseInitializer)
  Host/Port: localhost:5432
  User/Pass: wira / lala123

CARA MENJALANKAN
  1. GUI JavaFX : jalankan JALANKAN_GUI.bat (atau Run "MixuePOS GUI (JavaFX)" di VS Code)
  2. Mode CLI   : jalankan JALANKAN_CLI.bat (atau Run "MixuePOS CLI" di VS Code)

LOGIN AWAL
  ID Kasir: 80220180501 (Kasir Wonosari) atau 80220180502 (Dave)
