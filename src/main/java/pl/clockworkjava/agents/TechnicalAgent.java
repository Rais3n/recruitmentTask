package pl.clockworkjava.agents;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;
import java.util.concurrent.TimeUnit;

import okhttp3.*;
import org.json.*;

public class TechnicalAgent {

    private final Map<String, String> docs = Map.of(
            "integration", "docs/technical/integration.txt",
            "setup", "docs/technical/setup_guide.txt",
            "api_usage", "docs/technical/api_guide.txt",
            "troubleshooting", "docs/technical/troubleshooting.txt"
    );

    private static final String HF_TOKEN = System.getenv("HF_TOKEN");;
    private static final String HF_EMBEDDING_URL = "https://router.huggingface.co/hf-inference/models/sentence-transformers/all-mpnet-base-v2/pipeline/sentence-similarity";
    private static final String HF_GENERATOR_URL = "https://router.huggingface.co/v1/chat/completions";

    private Map<String, List<String>> fragments;

    public TechnicalAgent() {
        this.fragments = splitDocuments(400);
    }

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build();


    private Map<String, List<String>> splitDocuments(int chunkSize) {
        Map<String, List<String>> fragments = new HashMap<>();
        for(String name : docs.keySet()) {
            try {
                String content = Files.readString(Paths.get(docs.get(name)));
                List<String> parts = new ArrayList<>();
                for(int i = 0; i < content.length(); i += chunkSize) {
                    int end = Math.min(content.length(), i + chunkSize);
                    parts.add(content.substring(i, end));
                }
                fragments.put(name, parts);
            } catch(Exception e) {
                e.printStackTrace();
            }
        }
        return fragments;
    }

    private List<String> findTopFragments(String question) {
        List<String> allFragments = fragments.values().stream()
                .flatMap(List::stream)
                .collect(Collectors.toList());

        List<String> topFragments = new ArrayList<>();

        try {
            JSONObject inputs = new JSONObject();
            inputs.put("sentences", allFragments);
            inputs.put("source_sentence", question);

            JSONObject payload = new JSONObject();
            payload.put("inputs", inputs);

            RequestBody body = RequestBody.create(
                    payload.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url(HF_EMBEDDING_URL)
                    .post(body)
                    .addHeader("Authorization", "Bearer " + HF_TOKEN)
                    .build();

            Response response = client.newCall(request).execute();
            String respBody = response.body().string();
            JSONArray arr = new JSONArray(respBody);

            List<Integer> indices = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                indices.add(i);
            }

            indices.sort((a, b) -> Double.compare(arr.getDouble(b), arr.getDouble(a)));

            double threshold = 0.6;

            for (int i = 0; i < Math.min(3, indices.size()); i++) {
                double score = arr.getDouble(indices.get(i));
                if (score >= threshold) {
                    topFragments.add(allFragments.get(indices.get(i)));
                }
            }
            System.out.println("Fragments used: " + topFragments.size());
            System.out.println("Top scores:");
            for (int i = 0; i < Math.min(3, indices.size()); i++) {
                System.out.println(arr.getDouble(indices.get(i)));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return topFragments;
    }

    private String generateAnswer(String question, List<String> fragments, List<String> history) {
        try {
            JSONArray messages = new JSONArray();

            JSONObject systemMsg = new JSONObject();
            systemMsg.put("role", "system");
            systemMsg.put("content",
                    "You are a technical support AI assistant. " +
                            "Answer ONLY using the provided documentation. " +
                            "If the answer is not in the documentation, say you don't know or ask for clarification. " +
                            "DO NOT guess or use external knowledge."
            );
            messages.put(systemMsg);

            if (history != null && !history.isEmpty()) {
                history.stream()
                        .skip(Math.max(0, history.size() - 5))
                        .forEach(msg -> {
                            JSONObject historyMsg = new JSONObject();
                            historyMsg.put("role", "user");
                            historyMsg.put("content", msg);
                            messages.put(historyMsg);
                        });
            }
            String context = String.join("\n---\n", fragments);
            JSONObject userMsg = new JSONObject();
            userMsg.put("role", "user");
            userMsg.put("content",
                    "Documentation:\n" + context + "\n\n" +
                            "Question:\n" + question
            );
            messages.put(userMsg);

            JSONObject json = new JSONObject();
            json.put("model", "meta-llama/Llama-3.1-8B-Instruct:novita");
            json.put("messages", messages);
            json.put("stream", false);

            RequestBody body = RequestBody.create(
                    json.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url(HF_GENERATOR_URL)
                    .post(body)
                    .addHeader("Authorization", "Bearer " + HF_TOKEN)
                    .addHeader("Content-Type", "application/json")
                    .build();

            Response response = client.newCall(request).execute();
            String respBody = response.body().string();
            JSONObject respJson = new JSONObject(respBody);
            JSONArray choices = respJson.getJSONArray("choices");
            if (choices.length() > 0) {
                JSONObject firstChoice = choices.getJSONObject(0);
                JSONObject message = firstChoice.getJSONObject("message");
                String content = message.getString("content");
                return content.trim();
            }

            return "I’m sorry, I cannot generate an answer.";

        } catch(Exception e){
            e.printStackTrace();
            return "I’m sorry, something went wrong with AI response.";
        }
    }

    public String respond(String question, List<String> history){
        List<String> topFragments = findTopFragments(question);

        if (topFragments.isEmpty()) {
            return "I’m sorry, I could not find relevant information in the documentation. Could you clarify your question?";
        }

        return generateAnswer(question, topFragments, history);
    }
}