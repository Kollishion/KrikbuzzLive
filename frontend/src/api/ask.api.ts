import client from "./client";

export const askMatch = async (
  matchId: string,
  question: string,
): Promise<string> => {
  const { data } = await client.post<{ answer: string }>(
    `/matches/${matchId}/ask`,
    { question },
  );

  return data.answer;
};
