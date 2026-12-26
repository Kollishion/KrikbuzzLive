import { useState, type SubmitEvent } from "react";
import { X, Send, Wifi, WifiOff, LoaderCircle } from "lucide-react";
import { sendChatMessage } from "../../api/chat.api";
import type { ChatMessage } from "../../types/chat.types";

type ChatProps = {
  matchId: string;
  messages: ChatMessage[];
  status: "connecting" | "connected" | "disconnected";
  onClose: () => void;
  onMessageSent: (message: ChatMessage) => void;
};

export default function Chat({
  matchId,
  messages,
  status,
  onClose,
  onMessageSent,
}: ChatProps) {
  const [text, setText] = useState("");
  const [sending, setSending] = useState(false);
  const [error, setError] = useState("");

  const handleSend = async (event: SubmitEvent<HTMLFormElement>) => {
    event.preventDefault();

    const message = text.trim();

    if (!message || sending) return;

    if (message.length > 300) {
      setError("Messages cannot exceed 300 characters.");
      return;
    }

    try {
      setSending(true);
      setError("");

      const sentMessage = await sendChatMessage(matchId, message);

      onMessageSent(sentMessage);
      setText("");
    } catch (err: any) {
      const message =
        err.response?.data?.error?.message ??
        "Unable to send message. Please try again.";

      setError(message);
    } finally {
      setSending(false);
    }
  };

  return (
    <>
      <header className="flex items-center justify-between border-b border-white/10 px-4 py-4">
        <div>
          <h2 className="font-semibold text-white">Live Chat</h2>

          <div className="mt-1 flex items-center gap-1.5 text-xs">
            {status === "connected" ? (
              <>
                <Wifi size={13} className="text-green-400" />
                <span className="text-green-400">Connected</span>
              </>
            ) : (
              <>
                <WifiOff size={13} className="text-amber-400" />
                <span className="text-amber-400">
                  {status === "connecting"
                    ? "Connecting..."
                    : "Reconnecting..."}
                </span>
              </>
            )}
          </div>
        </div>

        <button
          type="button"
          onClick={onClose}
          aria-label="Close chat"
          className="text-zinc-500 transition hover:text-white"
        >
          <X size={19} />
        </button>
      </header>

      <div role="log" className="flex-1 space-y-4 overflow-y-auto p-4">
        {messages.length === 0 ? (
          <div className="flex h-full items-center justify-center text-center text-sm text-zinc-500">
            No messages yet. Start the conversation!
          </div>
        ) : (
          messages.map((message) => (
            <article key={message.id} className="space-y-1">
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs font-semibold text-red-400">
                  {message.name}
                </span>

                <time className="text-[10px] text-zinc-600">
                  {new Date(message.createdAt).toLocaleTimeString([], {
                    hour: "2-digit",
                    minute: "2-digit",
                  })}
                </time>
              </div>

              <p className="wrap-break-word rounded-lg bg-white/5 px-3 py-2 text-sm text-zinc-200">
                {message.text}
              </p>
            </article>
          ))
        )}
      </div>

      <form onSubmit={handleSend} className="border-t border-white/10 p-4">
        {error && (
          <p role="alert" className="mb-2 text-xs text-red-400">
            {error}
          </p>
        )}

        <div className="flex items-center gap-2">
          <input
            value={text}
            aria-label="Chat message"
            onChange={(event) => setText(event.target.value)}
            maxLength={300}
            placeholder="Send a message..."
            className="min-w-0 flex-1 rounded-lg border border-white/10 bg-white/5 px-3 py-2.5 text-sm outline-none placeholder:text-zinc-600 focus:border-red-400/50"
          />

          <button
            type="submit"
            disabled={!text.trim() || sending}
            aria-label="Send message"
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-red-400 text-black transition hover:bg-red-300 disabled:cursor-not-allowed disabled:opacity-40"
          >
            {sending ? (
              <LoaderCircle size={17} className="animate-spin" />
            ) : (
              <Send size={17} />
            )}
          </button>
        </div>

        <p className="mt-2 text-right text-[10px] text-zinc-600">
          {text.length}/300
        </p>
      </form>
    </>
  );
}
