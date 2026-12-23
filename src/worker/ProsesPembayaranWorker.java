package worker;

import api.LaundryApiClient;

import javax.swing.*;
import java.util.function.Consumer;

public class ProsesPembayaranWorker extends SwingWorker<String, Void> {
    private final LaundryApiClient api;
    private final String idTransaksi;
    private final long dibayar;
    private final Consumer<String> onSuccess;
    private final Consumer<String> onError;

    public ProsesPembayaranWorker(
            LaundryApiClient api,
            String idTransaksi,
            long dibayar,
            Consumer<String> onSuccess,
            Consumer<String> onError
    ) {
        this.api = api;
        this.idTransaksi = idTransaksi;
        this.dibayar = dibayar;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected String doInBackground() throws Exception {
        return api.catatPembayaran(idTransaksi, dibayar);
    }

    @Override
    protected void done() {
        try {
            onSuccess.accept(get());
        } catch (Exception e) {
            onError.accept(e.getCause() != null ? e.getCause().getMessage() : e.getMessage());
        }
    }
}