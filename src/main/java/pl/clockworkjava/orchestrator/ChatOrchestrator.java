package pl.clockworkjava.orchestrator;

import pl.clockworkjava.router.AgentRouter;
import pl.clockworkjava.agents.TechnicalAgent;
import pl.clockworkjava.agents.BillingAgent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatOrchestrator {
    private AgentRouter router = new AgentRouter();
    private TechnicalAgent technicalAgent = new TechnicalAgent();
    private BillingAgent billingAgent = new BillingAgent();
    private Map<String, List<String>> history = new HashMap<>();

    public String handleMessage(String sessionId, String message) {

        history.putIfAbsent(sessionId, new ArrayList<>());
        List<String> sessionHistory = history.get(sessionId);

        sessionHistory.add("User: " + message);
        String agent = router.route(message);

        String response;
        if(agent.equals("TECHNICAL")) {
            response = technicalAgent.respond(message, sessionHistory);
        } else if(agent.equals("BILLING")) {
            response = billingAgent.respond(message, sessionHistory);
        } else {
            response = "I’m sorry, I cannot assist with that request. Please contact our general support team";
        }

        sessionHistory.add("Agent " + response);
        response = "[" + agent + "]: " + response;
        return response;
    }
}
