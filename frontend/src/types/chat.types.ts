export type ChatMessage = {
  id: string;
  type: "chat";
  matchId: string;
  userId: string;
  name: string;
  text: string;
  createdAt: string;
};
