package pl.clockworkjava.agents;

import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;
import pl.clockworkjava.backend.BillingBackend;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class BillingAgent {

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build();

    private static final String HF_TOKEN = System.getenv("HF_TOKEN");
    private static final String HF_CHAT_URL = "https://router.huggingface.co/v1/chat/completions";

    static {
        if (HF_TOKEN == null) {
            throw new RuntimeException("HF_TOKEN environment variable not set");
        }
    }

    public String respond(String userQuestion, List<String> history) {
        try {
            JSONObject toolDecision = decideTool(userQuestion, history);

            String backendResult = null;

            if (toolDecision.has("tool")) {
                String toolName = toolDecision.getString("tool");
                JSONObject args = toolDecision.getJSONObject("arguments");
                System.out.println("LLM decided to call tool: " + toolName);
                backendResult = executeTool(toolName, args);
            }

            return finalizeResponse(userQuestion, backendResult, history);

        } catch (Exception e) {
            e.printStackTrace();
            return "I’m sorry, something went wrong with the billing agent.";
        }
    }


    private JSONObject decideTool(String userQuestion, List<String> history) throws Exception {
        JSONArray messages = new JSONArray();

        JSONObject system = new JSONObject();
        system.put("role", "system");
        system.put("content",
                "You are a billing assistant.\n" +
                        "Available tools:\n" +
                        "1. getUserPlan(userId) → returns user's current plan\n" +
                        "2. billingHistory(userId) → returns user's payment history\n" +
                        "3. openRefundCase(userId) → opens a refund request and returns case ID\n\n" +
                        "Rules:\n" +
                        "- If the user's question requires accessing real data or performing an action, respond ONLY with a JSON object specifying the tool and all required arguments:\n" +
                        "  {\"tool\":\"<tool_name>\", \"arguments\": {\"userId\":\"<user_id>\", ...}}\n" +
                        "- Do NOT include any text outside the JSON.\n" +
                        "- ALWAYS return JSON for tool-required questions.\n" +
                        "- If the question does NOT require a tool (e.g., general info about refund policy), answer normally in plain text.\n\n" +
                        "Few-shot examples:\n" +
                        "Q: \"What is my current plan?\" (userId=U123)\n" +
                        "A: {\"tool\":\"getUserPlan\", \"arguments\":{\"userId\":\"U123\"}}\n\n" +
                        "Q: \"Show me my billing history\" (userId=U123)\n" +
                        "A: {\"tool\":\"billingHistory\", \"arguments\":{\"userId\":\"U123\"}}\n\n" +
                        "Q: \"I want a refund for order ORD123\" (userId=U123)\n" +
                        "A: {\"tool\":\"openRefundCase\", \"arguments\":{\"userId\":\"U123\",\"orderId\":\"ORD123\"}}\n\n" +
                        "Q: \"What is your refund policy?\"\n" +
                        "A: \"Our refund policy is 30 days from the purchase date.\""
        );
        messages.put(system);

        if (history != null && !history.isEmpty()) {
            history.stream()
                    .skip(Math.max(0, history.size() - 5))
                    .forEach(msg -> {
                        JSONObject histMsg = new JSONObject();
                        histMsg.put("role", "user");
                        histMsg.put("content", msg);
                        messages.put(histMsg);
                    });
        }

        JSONObject userMsg = new JSONObject();
        userMsg.put("role", "user");
        userMsg.put("content", "User question: " + userQuestion);
        messages.put(userMsg);

        JSONObject body = new JSONObject();
        body.put("model", "meta-llama/Llama-3.1-8B-Instruct:novita");
        body.put("messages", messages);
        body.put("stream", false);

        return callHFChatAPI(body);
    }

    private String executeTool(String toolName, JSONObject args) {
        switch (toolName) {
            case "getUserPlan":
                return BillingBackend.getUserPlan(args.getString("userId"));
            case "getBillingHistory":
                return BillingBackend.billingHistory(args.getString("userEmail"));
            case "openRefundCase":
                return BillingBackend.openRefundCase(
                        args.getString("userId")
                );
            default:
                return "Unknown tool";
        }
    }

    private String finalizeResponse(String userQuestion, String backendResult, List<String> history) throws Exception {
        JSONArray messages = new JSONArray();

        JSONObject system = new JSONObject();
        system.put("role", "system");
        system.put("content", "You are a friendly billing assistant. Write a clear, user-friendly answer to the user.");
        messages.put(system);

        JSONObject userMsg = new JSONObject();
        userMsg.put("role", "user");

        String content = "User question: " + userQuestion;
        if (backendResult != null) {
            content += "\nBackend result: " + backendResult;
        }
        userMsg.put("content", content);
        messages.put(userMsg);

        JSONObject body = new JSONObject();
        body.put("model", "meta-llama/Llama-3.1-8B-Instruct:novita");
        body.put("messages", messages);
        body.put("stream", false);

        JSONObject response = callHFChatAPI(body);

        return response.getString("content").trim();
    }

    private JSONObject callHFChatAPI(JSONObject body) throws Exception {
        Request request = new Request.Builder()
                .url(HF_CHAT_URL)
                .post(RequestBody.create(body.toString(), MediaType.parse("application/json")))
                .addHeader("Authorization", "Bearer " + HF_TOKEN)
                .addHeader("Content-Type", "application/json")
                .build();

        Response response = client.newCall(request).execute();

        if (!response.isSuccessful()) {
            throw new RuntimeException("HF API failed: " + response.code() + " " + response.message());
        }

        String respBody = response.body().string();
        JSONObject respJson = new JSONObject(respBody);

        return respJson.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message");
    }
}