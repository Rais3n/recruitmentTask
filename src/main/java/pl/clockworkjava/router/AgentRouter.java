package pl.clockworkjava.router;

import okhttp3.*;
import org.json.*;

import java.util.concurrent.TimeUnit;

public class AgentRouter {

    private static final String HF_TOKEN = System.getenv("HF_TOKEN");   ;
    private static final String HF_URL = "https://router.huggingface.co/hf-inference/models/facebook/bart-large-mnli";

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build();

    public String route(String message) {

        try {

            JSONObject payload = new JSONObject();
            payload.put("inputs", message);

            JSONObject parameters = new JSONObject();
            parameters.put("candidate_labels",
                    new JSONArray()
                            .put("technical")
                            .put("billing"));

            payload.put("parameters", parameters);

            JSONObject options = new JSONObject();
            options.put("wait_for_model", true);

            payload.put("options", options);

            RequestBody body = RequestBody.create(
                    payload.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url(HF_URL)
                    .post(body)
                    .addHeader("Authorization", "Bearer " + HF_TOKEN)
                    .build();

            Response response = client.newCall(request).execute();

            String responseBody = response.body().string();

            // DEBUG
            System.out.println("HF RESPONSE: " + responseBody);

            JSONArray jsonArray = new JSONArray(responseBody);

            JSONObject bestItem = jsonArray.getJSONObject(0);
            String bestLabel = bestItem.getString("label");

            if (bestLabel.contains("technical"))
                return "TECHNICAL";

            if (bestLabel.contains("billing"))
                return "BILLING";

            return "OTHER";

        } catch (Exception e) {
            e.printStackTrace();
            return "OTHER";
        }
    }
}