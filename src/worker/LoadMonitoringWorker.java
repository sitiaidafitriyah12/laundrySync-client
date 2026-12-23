package worker;

import api.LaundryApiClient;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class LoadMonitoringWorker extends SwingWorker<String, Void> {
    private final LaundryApiClient apiClient;
    private final Consumer<String> onSuccess;
    private final Consumer<Exception> onError;

    public LoadMonitoringWorker(
            LaundryApiClient apiClient,
            Consumer<String> onSuccess,
            Consumer<Exception> onError
    ) {
        this.apiClient = apiClient;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected String doInBackground() throws Exception {
        return apiClient.getMonitoringRaw();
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