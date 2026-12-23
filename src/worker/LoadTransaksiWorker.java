package worker;

import api.LaundryApiClient;
import model.TransaksiLaundry;

import javax.swing.*;
import java.util.List;
import java.util.function.Consumer;

public class LoadTransaksiWorker extends SwingWorker<List<TransaksiLaundry>, Void> {
    private final LaundryApiClient api;
    private final String cari;
    private final Consumer<List<TransaksiLaundry>> onSuccess;
    private final Consumer<String> onError;

    public LoadTransaksiWorker(
            LaundryApiClient api,
            String cari,
            Consumer<List<TransaksiLaundry>> onSuccess,
            Consumer<String> onError
    ) {
        this.api = api;
        this.cari = cari;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected List<TransaksiLaundry> doInBackground() throws Exception {
        return api.getTransaksi(cari);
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