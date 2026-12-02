package model;

/**
 * Outlet / cabang Mixue tempat transaksi terjadi.
 */
public class Outlet {
    private long id;
    private String namaOutlet;
    private String alamat;

    public Outlet(long id, String namaOutlet, String alamat) {
        this.id = id;
        this.namaOutlet = namaOutlet;
        this.alamat = alamat;
    }

    public Outlet(String namaOutlet, String alamat) {
        this(1L, namaOutlet, alamat);
    }

    public Outlet() {
        this(1L, "", "");
    }

    public void setId(long id) { this.id = id; }
    public void setNamaOutlet(String namaOutlet) { this.namaOutlet = namaOutlet; }
    public void setAlamat(String alamat) { this.alamat = alamat; }

    public long getId() { return id; }
    public String getNamaOutlet() { return namaOutlet; }
    public String getAlamat() { return alamat; }

    @Override
    public String toString() {
        return namaOutlet;
    }
}
