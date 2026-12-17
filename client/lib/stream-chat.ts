import { api, type ChatMessage } from "@/lib/api";

export type StreamChatHandlers = {
  onUserMessage?: (message: ChatMessage) => void;
  onToken?: (token: string) => void;
  onAssistantMessage?: (message: ChatMessage) => void;
  onDone?: () => void;
  signal?: AbortSignal;
};

export async function streamChatMessage(
  sessionId: string,
  content: string,
  handlers: StreamChatHandlers = {}
): Promise<void> {
  const preparation = await api.prepareChatMessage(
    sessionId,
    content,
    handlers.signal,
  );
  handlers.onUserMessage?.(preparation.userMessage);

  const puter = window.puter;
  if (!puter) {
    throw new Error("Puter AI did not load. Refresh the page and try again.");
  }

  const stream = await puter.ai.chat(
    [
      { role: "system", content: preparation.systemPrompt },
      { role: "user", content: preparation.userPrompt },
    ],
    {
      model: "gpt-4o-mini",
      stream: true,
      signal: handlers.signal,
    },
  );

  let fullReply = "";
  for await (const chunk of stream) {
    if (chunk.type === "error") {
      throw new Error(chunk.message || "Puter could not generate a response");
    }
    if (chunk.type === "text" && chunk.text) {
      fullReply += chunk.text;
      handlers.onToken?.(chunk.text);
    }
  }

  if (handlers.signal?.aborted) return;
  if (!fullReply.trim()) {
    throw new Error("Puter returned an empty response");
  }

  const assistantMessage = await api.saveAssistantMessage(
    sessionId,
    preparation.userMessage.id,
    fullReply,
  );
  handlers.onAssistantMessage?.(assistantMessage);
  handlers.onDone?.();
}