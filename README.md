# Conversational AI Support Agents

This project implements a **conversational support system** with two AI agents collaborating within a single conversation:

- **Technical Specialist** – answers technical questions strictly using local documentation.
- **Billing Specialist** – handles billing requests and has implemented ability to invoke backend tools for tasks such as retrieving user plan, viewing billing history, or opening refund cases.

The system supports **multi-turn conversations**, **dynamic agent switching**, and preserves conversation context.

---

## Technical Documentation

The Technical Specialist uses the following local documentation files:

- `integration.txt` – integration troubleshooting
- `setup_guide.txt` – setup instructions
- `api_guide.txt` – API usage and limits
- `troubleshooting.txt` – common issues and fixes

## Features

- Dynamic routing of user messages to the most appropriate agent.
- Technical Specialist answers only using documentation, never hallucinates.
- Fallback responses for questions outside the agents' expertise.
- Multi-turn conversation support with context preservation.

---

## Requirements

- Java 17+
- HuggingFace API token (`HF_TOKEN` environment variable)
- Internet connection (for embeddings and LLM API calls)
- Dependencies: OkHttp, org.json (already included in project)

---
## Running the Project

1. Set your HuggingFace token as an environment variable:

   - Linux/macOS: `export HF_TOKEN=<your_token>`
   - Windows: `set HF_TOKEN=<your_token>`

2. Make sure example documentation files are in `docs/technical/`:

   - `integration.txt`
   - `setup_guide.txt`
   - `api_guide.txt`
   - `troubleshooting.txt`
    
3. Compile the project using Maven or Gradle.
   
4. Enter messages and observe agent responses in the console.

## Limitations

- Some requests may take longer to process due to external API calls (embeddings and LLM inference).
- Billing Specialist tool-calling depends on LLM decision-making. In some cases, the model may respond directly instead of invoking a tool, despite the capability being implemented.
- The Technical Specialist strictly relies on provided documentation and will not answer questions outside of it.
   
## Example Conversations
(Based on scores of each label, the agent is chosen)

1. User: Hi, I have problem with my platform integration
→ Routed to: Technical Specialist  
Agent: I’m sorry, I could not find relevant information in the documentation. Could you clarify your question?
User: Also, I think I was charged twice this month.
→ Routed to: None
Agent: I’m sorry, I cannot assist with that request. Please contact our general support team
User: Also, I think I was charged twice this month.
→ Routed to: Billing Specialist  
Agent: I apologize for any inconvenience you've experienced. To help resolve the issue of being charged twice this month, I'll need to look into our billing records for you.

To verify the charge, can you please provide me with the following information:

  - Your account name (or the name associated with the account).
  - The billing cycle for which you're disputing the double charge (e.g., this month's billing cycle).
  - The account number or any other relevant details.

Once I have this information, I'll be happy to assist you in reviewing the charges and resolving the issue as quickly as possible.
User: What are API rate limits?
→ Routed to: Technical Specialist 
Agent: API rate limits refer to the maximum number of requests that can be made to an API within a specific time frame. The limits are as follows:

- Free plan: 1,000 requests per day
- Pro plan: 10,000 requests per day

Exceeding these limits results in a 429 Too Many Requests response code.

2. User: I have a problem with my HubSpot integration
→ Routed to: Technical Specialist 
Agent: I'd be happy to help you troubleshoot the issue.  Can you please tell me what's happening with your HubSpot integration? Is it not syncing data, or is there an error message you're seeing?
User: My API key is invalid
→ Routed to: Technical Specialist 
User: What's my subscription plan?
→ Routed to: Billing Specialist  
Agent: To check your subscription plan, I can help you in a few ways.

 **Log in to your account**: You can log in to your account on our website or mobile app to view your subscription plan details. If you need help with logging in, please let me know.

 **Check your email**: We usually send a confirmation email with your subscription plan details when you sign up. You can also check your email for any recent updates or notifications related to your subscription.

 **Contact our support team**: If you're unable to find your subscription plan details yourself, you can reach out to our support team, and we'll be happy to help you. Just let us know your account information, and we'll look up your subscription plan for you.

