package worker;

import api.LaundryApiClient;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class LoadLaporanWorker extends SwingWorker<String, Void> {
    private final LaundryApiClient apiClient;
    private final String dari;
    private final String sampai;
    private final Consumer<String> onSuccess;
    private final Consumer<Exception> onError;

    public LoadLaporanWorker(
            LaundryApiClient apiClient,
            String dari,
            String sampai,
            Consumer<String> onSuccess,
            Consumer<Exception> onError
    ) {
        this.apiClient = apiClient;
        this.dari = dari;
        this.sampai = sampai;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected String doInBackground() throws Exception {
        return apiClient.getLaporanRaw(dari, sampai);
    }

    @Override
    protected void done() {
        try {
            String json = get();
            if (onSuccess != null) {
                onSuccess.accept(json);
            }
        } catch (Exception ex) {
            if (onError != null) {
                onError.accept(ex);
            }
        }
    }
}