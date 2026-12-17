export {};

declare global {
  interface PuterAIStreamChunk {
    type: string;
    text?: string;
    message?: string;
  }

  interface PuterAI {
    chat(
      messages: Array<{ role: "system" | "user"; content: string }>,
      options: {
        model: string;
        stream: true;
        signal?: AbortSignal;
      },
    ): Promise<AsyncIterable<PuterAIStreamChunk>>;
  }

  interface Window {
    puter?: {
      ai: PuterAI;
    };
  }
}
