package model;

public class TransaksiLaundry {
    private final String idTransaksi;
    private final String pelanggan;
    private final long totalBiaya;
    private final String statusProses;
    private final String statusBayar;
    private final long dibayar;
    private final String waktuPembayaran;
    private final String waktuPengambilan;

    public TransaksiLaundry(
            String idTransaksi,
            String pelanggan,
            long totalBiaya,
            String statusProses,
            String statusBayar,
            long dibayar,
            String waktuPembayaran,
            String waktuPengambilan
    ) {
        this.idTransaksi = idTransaksi;
        this.pelanggan = pelanggan;
        this.totalBiaya = totalBiaya;
        this.statusProses = statusProses;
        this.statusBayar = statusBayar;
        this.dibayar = dibayar;
        this.waktuPembayaran = waktuPembayaran;
        this.waktuPengambilan = waktuPengambilan;
    }

    public String getIdTransaksi() { return idTransaksi; }
    public String getPelanggan() { return pelanggan; }
    public long getTotalBiaya() { return totalBiaya; }
    public String getStatusProses() { return statusProses; }
    public String getStatusBayar() { return statusBayar; }
    public long getDibayar() { return dibayar; }
    public String getWaktuPembayaran() { return waktuPembayaran; }
    public String getWaktuPengambilan() { return waktuPengambilan; }
}