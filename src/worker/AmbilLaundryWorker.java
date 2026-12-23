package worker;

import api.LaundryApiClient;

import javax.swing.*;
import java.util.function.Consumer;

public class AmbilLaundryWorker extends SwingWorker<String, Void> {
    private final LaundryApiClient api;
    private final String idTransaksi;
    private final Consumer<String> onSuccess;
    private final Consumer<String> onError;

    public AmbilLaundryWorker(
            LaundryApiClient api,
            String idTransaksi,
            Consumer<String> onSuccess,
            Consumer<String> onError
    ) {
        this.api = api;
        this.idTransaksi = idTransaksi;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected String doInBackground() throws Exception {
        return api.catatPengambilan(idTransaksi);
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