package worker;

import api.LaundryApiClient;

import javax.swing.*;
import java.util.function.Consumer;

public class UpdateStatusWorker extends SwingWorker<String, Void> {
    private final LaundryApiClient api;
    private final String idTransaksi;
    private final String statusProses;
    private final Consumer<String> onSuccess;
    private final Consumer<String> onError;

    public UpdateStatusWorker(
            LaundryApiClient api,
            String idTransaksi,
            String statusProses,
            Consumer<String> onSuccess,
            Consumer<String> onError
    ) {
        this.api = api;
        this.idTransaksi = idTransaksi;
        this.statusProses = statusProses;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected String doInBackground() throws Exception {
        return api.ubahStatus(idTransaksi, statusProses);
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