import client from "./client";
import type { ChatMessage } from "../types/chat.types";

export const sendChatMessage = async (
  matchId: string,
  text: string,
): Promise<ChatMessage> => {
  const { data } = await client.post<ChatMessage>(`/matches/${matchId}/chat`, {
    text,
  });

  return data;
};
