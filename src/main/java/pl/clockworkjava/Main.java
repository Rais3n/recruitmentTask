package pl.clockworkjava;
import pl.clockworkjava.orchestrator.ChatOrchestrator;
import java.util.Scanner;


public class Main {
    public static void main(String[] args) {
        ChatOrchestrator orchestrator = new ChatOrchestrator();
        String sessionId = "session1";
        Scanner scanner = new Scanner(System.in);

        while(true) {

            System.out.print("User: ");
            String message = scanner.nextLine();

            String response = orchestrator.handleMessage(sessionId, message);
            System.out.println("Agent: " + response);
        }
    }
}