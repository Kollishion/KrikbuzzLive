import { useCallback, useEffect, useRef, useState } from "react";
import { getMatchBalls } from "../api/matches.api";
import type { Ball } from "../types/match.types";
import type { ChatMessage } from "../types/chat.types";

type SocketStatus = "connecting" | "connected" | "disconnected";

export function useMatchSocket(matchId: string | undefined) {
  const [status, setStatus] = useState<SocketStatus>("connecting");
  const [latestBall, setLatestBall] = useState<Ball | null>(null);
  const [messages, setMessages] = useState<ChatMessage[]>([]);

  const lastSeq = useRef(0);
  const addMessage = useCallback((message: ChatMessage) => {
    setMessages((previous) => {
      if (previous.some((item) => item.id === message.id)) {
        return previous;
      }

      return [...previous, message];
    });
  }, []);
  useEffect(() => {
    if (!matchId) return;

    let active = true;
    let socket: WebSocket | null = null;
    let reconnectTimer: ReturnType<typeof setTimeout>;
    let reconnectAttempts = 0;
    lastSeq.current = 0;
    const connect = async () => {
      setStatus("connecting");

      if (lastSeq.current === 0) {
        try {
          const balls = await getMatchBalls(matchId, 0);

          if (!active) return;

          if (balls.length > 0) {
            const latest = balls.reduce((a, b) => (a.seq > b.seq ? a : b));

            lastSeq.current = latest.seq;
            setLatestBall(latest);
          }
        } catch (error) {
          console.error("Could not initialise match sequence:", error);
        }
      }
      if (!active) return;

      const apiBase =
        import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080/api";

      const url = new URL(apiBase, window.location.origin);

      url.protocol = url.protocol === "https:" ? "wss:" : "ws:";
      url.pathname = `${url.pathname.replace(/\/api\/?$/, "")}/ws`;
      url.search = "";
      url.searchParams.set("matchId", matchId);
      url.searchParams.set("since", String(lastSeq.current));

      socket = new WebSocket(url.toString());

      socket.onopen = () => {
        if (!active) return;

        reconnectAttempts = 0;
        setStatus("connected");
      };

      socket.onmessage = (event) => {
        if (!active) return;

        try {
          const data = JSON.parse(event.data);

          if (data.type === "ball") {
            const ball = data as Ball;

            if (ball.seq <= lastSeq.current) return;

            lastSeq.current = ball.seq;
            setLatestBall(ball);
          }

          if (data.type === "chat") {
            addMessage(data as ChatMessage);
          }
        } catch (error) {
          console.error("Invalid WebSocket message:", error);
        }
      };

      socket.onclose = () => {
        if (!active) return;

        setStatus("disconnected");

        const delay = Math.min(1000 * 2 ** reconnectAttempts, 10000);

        reconnectAttempts++;

        reconnectTimer = setTimeout(connect, delay);
      };

      socket.onerror = () => {
        socket?.close();
      };
    };

    void connect();

    return () => {
      active = false;
      clearTimeout(reconnectTimer);
      socket?.close();
    };
  }, [matchId]);

  return {
    status,
    latestBall,
    messages,
    lastSeq: lastSeq.current,
    addMessage,
  };
}
