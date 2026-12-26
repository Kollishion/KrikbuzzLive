import { useState } from "react";
import Sidebar from "./components/sidebar/Sidebar";
import AppRoutes from "./routes/AppRoutes";

const App = () => {
  const [chatOpen, setChatOpen] = useState(false);

  const toggleChat = () => setChatOpen((previous) => !previous);
  const closeChat = () => setChatOpen(false);

  return (
    <div className="flex h-dvh min-h-dvh w-full bg-gray-900 text-gray-100">
      <Sidebar chatOpen={chatOpen} onChatToggle={toggleChat} />

      <main className="min-w-0 flex-1">
        <AppRoutes chatOpen={chatOpen} onCloseChat={closeChat} />
      </main>
    </div>
  );
};

export default App;
