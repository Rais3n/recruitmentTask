package pl.clockworkjava.backend;

public class BillingBackend {

    public static String getUserPlan(String userId) {
        // Simulation: returning a fixed plan
        return "User's plan: Premium, price: $49/month";
    }

    public static String openRefundCase(String userId) {
        // Simulation: generate a fake refund case ID
        return "A refund request for order " + " has been opened. Case ID: REF12345";
    }


    public static String billingHistory(String userId) {
        // Simulation: payment history
        return "Payment history:\n- 01/2026: $49\n- 12/2025: $49\n- 11/2025: $49";
    }
}
