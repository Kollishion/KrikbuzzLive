import { useState, type FormEvent } from "react";
import { useParams } from "react-router-dom";
import { askMatch } from "../../api/ask.api.ts";

const suggestions = [
  "Summarize the match",
  "Who is the top scorer?",
  "Who is the best bowler?",
  "What happened in the last over?",
];

const AskMatch = () => {
  const { matchId } = useParams();
  const [question, setQuestion] = useState("");
  const [answer, setAnswer] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const ask = async (text: string) => {
    if (!matchId || !text.trim() || loading) return;

    setLoading(true);
    setAnswer("");
    setError("");

    try {
      setAnswer(await askMatch(matchId, text.trim()));
    } catch {
      setError("Could not get an answer");
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = (event: FormEvent) => {
    event.preventDefault();
    ask(question);
  };

  const readAloud = () => {
    window.speechSynthesis.cancel();
    window.speechSynthesis.speak(new SpeechSynthesisUtterance(answer));
  };

  return (
    <div className="max-w-2xl space-y-4">
      <h2 className="text-2xl font-semibold">Ask AI</h2>

      <div className="flex flex-wrap gap-2">
        {suggestions.map((suggestion) => (
          <button
            key={suggestion}
            type="button"
            disabled={loading}
            onClick={() => ask(suggestion)}
            className="cursor-pointer border border-white/10 px-3 py-2 text-sm hover:bg-red-900/25 disabled:opacity-50"
          >
            {suggestion}
          </button>
        ))}
      </div>

      <form onSubmit={handleSubmit} className="flex gap-2">
        <input
          value={question}
          maxLength={500}
          onChange={(event) => setQuestion(event.target.value)}
          placeholder="Ask about the match"
          aria-label="Question"
          className="min-w-0 flex-1 border border-white/10 bg-neutral-900 px-3 py-2 text-sm"
        />
        <button
          type="submit"
          disabled={loading || !question.trim()}
          className="cursor-pointer bg-red-800 px-4 py-2 text-sm disabled:opacity-50"
        >
          {loading ? "Asking..." : "Ask"}
        </button>
      </form>

      {error && (
        <p role="alert" className="text-sm text-red-400">
          {error}
        </p>
      )}

      {answer && (
        <div className="space-y-3 border border-white/10 p-4">
          <p role="status">{answer}</p>
          <button
            type="button"
            onClick={readAloud}
            className="cursor-pointer text-sm text-red-400"
          >
            Read aloud
          </button>
        </div>
      )}
    </div>
  );
};

export default AskMatch;
