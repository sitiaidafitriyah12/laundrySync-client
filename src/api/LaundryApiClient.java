package api;

import model.TransaksiLaundry;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LaundryApiClient {
    private final String baseUrl;
    private final HttpClient http;

    public LaundryApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = HttpClient.newHttpClient();
    }

    public List<TransaksiLaundry> getTransaksi(String cari) throws Exception {
        String q = URLEncoder.encode(cari == null ? "" : cari, StandardCharsets.UTF_8);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/transaksi?cari=" + q))
                .GET()
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        String body = res.body();

        checkSuccess(body, "Gagal memuat data transaksi.");

        List<TransaksiLaundry> list = new ArrayList<>();
        Matcher itemMatcher = Pattern.compile("\\{[^\\{\\}]*\"id_transaksi\"[^\\{\\}]*\\}").matcher(body);
        while (itemMatcher.find()) {
            String obj = itemMatcher.group();
            list.add(new TransaksiLaundry(
                    extractString(obj, "id_transaksi", ""),
                    extractString(obj, "pelanggan", ""),
                    extractLong(obj, "total_biaya", 0),
                    extractString(obj, "status_proses", "Diterima"),
                    extractString(obj, "status_bayar", "Belum Lunas"),
                    extractLong(obj, "dibayar", 0),
                    extractNullableString(obj, "waktu_pembayaran", "-"),
                    extractNullableString(obj, "waktu_pengambilan", "-")));
        }
        return list;
    }

    public String ubahStatus(String idTransaksi, String statusProses) throws Exception {
        String form = "id_transaksi=" + enc(idTransaksi) + "&status_proses=" + enc(statusProses);
        return post("/transaksi/status", form);
    }

    public String catatPembayaran(String idTransaksi, long dibayar) throws Exception {
        String form = "id_transaksi=" + enc(idTransaksi) + "&dibayar=" + dibayar;
        return post("/transaksi/bayar", form);
    }

    public String catatPengambilan(String idTransaksi) throws Exception {
        String form = "id_transaksi=" + enc(idTransaksi);
        return post("/transaksi/ambil", form);
    }

    private String post(String path, String form) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        String body = res.body();
        checkSuccess(body, "Operasi gagal.");
        return body;
    }

    private void checkSuccess(String body, String fallbackMsg) {
        String status = extractString(body, "status", "error");
        if (!"success".equals(status)) {
            throw new RuntimeException(extractString(body, "message", fallbackMsg));
        }
    }

    private String enc(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }

    private String extractString(String json, String key, String def) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : def;
    }

    private String extractNullableString(String json, String key, String def) {
        if (Pattern.compile("\"" + key + "\"\\s*:\\s*null").matcher(json).find()) {
            return def;
        }
        return extractString(json, key, def);
    }

    private long extractLong(String json, String key, long def) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*([0-9]+)").matcher(json);
        return m.find() ? Long.parseLong(m.group(1)) : def;
    }

    public String getMonitoringRaw() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/monitoring"))
                .GET()
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        checkSuccess(res.body(), "Gagal memuat data monitoring.");
        return res.body();
    }

    public String getLaporanRaw(String dari, String sampai) throws Exception {
        String qDari = URLEncoder.encode(dari, StandardCharsets.UTF_8);
        String qSampai = URLEncoder.encode(sampai, StandardCharsets.UTF_8);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/laporan?dari=" + qDari + "&sampai=" + qSampai))
                .GET()
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        checkSuccess(res.body(), "Gagal memuat laporan periode.");
        return res.body();
    }
}